package com.anberdroid.tweaks;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FakeSuspendService extends Service {

    public static final String PREFS = "anberdroid_tweaks_prefs";
    public static final String KEY_ENABLED = "fake_suspend_enabled";
    public static final String KEY_PARK_CORES = "fake_suspend_park_cores";
    public static final String KEY_SHUTDOWN_MIN = "fake_suspend_shutdown_min";

    private static final String CHANNEL_ID = "anberdroid_fake_suspend";
    private static final int NOTIF_ID = 3401;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private PowerManager.WakeLock wakeLock;
    private BroadcastReceiver screenReceiver;
    private boolean isSuspended = false;

    private String savedCpuGov = "performance";
    private String savedCpuMin = "480000";
    private String savedCpuMax = "1512000";
    private int savedCores = 4;
    private String savedGpuMin = "648000000";
    private String savedGpuMax = "648000000";

    private final Runnable shutdownRunnable = () -> {
        if (!isSuspended || isCharging()) return;
        executor.execute(() -> KernelController.runRoot("svc power shutdown 2>/dev/null || reboot -p"));
    };

    public static boolean isEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_ENABLED, false);
    }

    public static boolean isCoreParkingEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_PARK_CORES, true);
    }

    public static int getShutdownMinutes(Context ctx) {
        return ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getInt(KEY_SHUTDOWN_MIN, 15);
    }

    public static void setEnabled(Context ctx, boolean enabled) {
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply();
        Intent i = new Intent(ctx, FakeSuspendService.class);
        if (enabled) {
            ctx.startForegroundService(i);
        } else {
            ctx.stopService(i);
        }
    }

    public static void setCoreParkingEnabled(Context ctx, boolean enabled) {
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_PARK_CORES, enabled).apply();
    }

    public static void setShutdownMinutes(Context ctx, int minutes) {
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(KEY_SHUTDOWN_MIN, minutes).apply();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(NOTIF_ID, buildNotification());

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AnberDroidTweaks::FakeSuspend");
            wakeLock.acquire();
        }

        screenReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                    enterFakeSuspend();
                } else if (Intent.ACTION_SCREEN_ON.equals(action)) {
                    exitFakeSuspend();
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        registerReceiver(screenReceiver, filter);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(shutdownRunnable);
        if (screenReceiver != null) {
            try {
                unregisterReceiver(screenReceiver);
            } catch (Exception ignored) {
            }
            screenReceiver = null;
        }
        if (isSuspended) {
            exitFakeSuspend();
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        executor.shutdown();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private Notification buildNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Fake Suspend", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Keeps USB (MTP/ADB) and Wi-Fi alive during screen-off sleep");
            nm.createNotificationChannel(ch);
        }
        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Fake Suspend Active")
                .setContentText("USB & Wi-Fi stay alive on screen off")
                .setSmallIcon(R.drawable.ic_launcher)
                .setOngoing(true)
                .build();
    }

    private void enterFakeSuspend() {
        if (isSuspended) return;
        isSuspended = true;
        final boolean park = isCoreParkingEnabled(this);

        executor.execute(() -> {
            KernelController.Snapshot s = KernelController.readSnapshot(this);
            if (s.hasRoot) {
                if (!"?".equals(s.cpuGov)) savedCpuGov = s.cpuGov;
                if (!"?".equals(s.cpuMin)) savedCpuMin = s.cpuMin;
                if (!"?".equals(s.cpuMax)) savedCpuMax = s.cpuMax;
                try {
                    savedCores = Integer.parseInt(s.onlineCores);
                } catch (NumberFormatException ignored) {
                    savedCores = 4;
                }
                if (!"?".equals(s.gpuMin) && !"0".equals(s.gpuMin)) savedGpuMin = s.gpuMin;
                if (!"?".equals(s.gpuMax) && !"0".equals(s.gpuMax)) savedGpuMax = s.gpuMax;
            }

            StringBuilder cmd = new StringBuilder();
            cmd.append("echo powersave > /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor 2>/dev/null\n")
               .append("echo 480000 > /sys/devices/system/cpu/cpu0/cpufreq/scaling_min_freq 2>/dev/null\n")
               .append("echo 420000000 > /sys/class/devfreq/gpu/min_freq 2>/dev/null\n")
               .append("echo 420000000 > /sys/class/devfreq/gpu/max_freq 2>/dev/null\n");
            if (park) {
                cmd.append("for c in 1 2 3; do echo 0 > /sys/devices/system/cpu/cpu$c/online 2>/dev/null; done\n");
            }
            KernelController.runRoot(cmd.toString());
        });

        int mins = getShutdownMinutes(this);
        handler.removeCallbacks(shutdownRunnable);
        if (mins > 0) {
            handler.postDelayed(shutdownRunnable, mins * 60_000L);
        }
    }

    private void exitFakeSuspend() {
        handler.removeCallbacks(shutdownRunnable);
        if (!isSuspended) return;
        isSuspended = false;

        final String gov = savedCpuGov;
        final String minF = savedCpuMin;
        final String maxF = savedCpuMax;
        final int cores = savedCores;
        final String gMin = savedGpuMin;
        final String gMax = savedGpuMax;

        executor.execute(() -> {
            StringBuilder cmd = new StringBuilder();
            for (int c = 1; c <= 3; c++) {
                cmd.append("echo ").append(c < cores ? "1" : "0")
                   .append(" > /sys/devices/system/cpu/cpu").append(c).append("/online 2>/dev/null\n");
            }
            cmd.append("for c in 0 1 2 3; do\n")
               .append("  echo ").append(gov).append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_governor 2>/dev/null\n")
               .append("  echo ").append(minF).append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_min_freq 2>/dev/null\n")
               .append("  echo ").append(maxF).append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_max_freq 2>/dev/null\n")
               .append("done\n")
               .append("echo ").append(gMax).append(" > /sys/class/devfreq/gpu/max_freq 2>/dev/null\n")
               .append("echo ").append(gMin).append(" > /sys/class/devfreq/gpu/min_freq 2>/dev/null\n");
            KernelController.runRoot(cmd.toString());
        });
    }

    private boolean isCharging() {
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batt = registerReceiver(null, f);
        if (batt == null) return false;
        int plugged = batt.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        return plugged != 0;
    }
}
