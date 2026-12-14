package com.anberdroid.tweaks;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView telemetryView;
    private Button bootBtn;
    private final List<RowHolder> rows = new ArrayList<>();
    private KernelController.Snapshot latestSnapshot = new KernelController.Snapshot();

    private static final class RowHolder {
        final String key;
        final TextView valueView;

        RowHolder(String key, TextView valueView) {
            this.key = key;
            this.valueView = valueView;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0D1117"));
        root.setPadding(dp(12), dp(8), dp(12), dp(8));

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(6));

        TextView title = new TextView(this);
        title.setText("AnberDroid Tweaks");
        title.setTextColor(Color.parseColor("#76FF03"));
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(title, titleLp);

        telemetryView = new TextView(this);
        telemetryView.setText("Reading H700 sensors...");
        telemetryView.setTextColor(Color.parseColor("#C9D1D9"));
        telemetryView.setTextSize(11);
        telemetryView.setGravity(Gravity.END);
        header.addView(telemetryView);
        root.addView(header);

        // Preset & Boot Bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(0, 0, 0, dp(8));

        Button maxBtn = makePresetButton("Max Perf", v -> runPreset("max", "Max Performance"));
        Button balBtn = makePresetButton("Balanced", v -> runPreset("balanced", "Balanced"));
        Button batBtn = makePresetButton("Battery", v -> runPreset("battery", "Battery Saver"));
        bootBtn = makePresetButton("Boot: OFF", v -> toggleBoot());
        Button refreshBtn = makePresetButton("Refresh", v -> refreshState(true));

        bar.addView(maxBtn, weightLp(1f, dp(4)));
        bar.addView(balBtn, weightLp(1f, dp(4)));
        bar.addView(batBtn, weightLp(1f, dp(4)));
        bar.addView(bootBtn, weightLp(1f, dp(4)));
        bar.addView(refreshBtn, weightLp(1f, 0));
        root.addView(bar);

        // Scrollable Tweak List
        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        addCategory(list, "GPU — Mali-G31 MP2 (420–648 MHz)");
        addTweakRow(list, "gpu_min", "GPU Min Frequency", "Higher floor prevents 3D/shader frame drops",
                () -> showPicker("GPU Min Frequency", KernelController.GPU_FREQ_LABELS, KernelController.GPU_FREQS, "gpu_min"));
        addTweakRow(list, "gpu_max", "GPU Max Frequency", "648 MHz is the maximum exposed clock",
                () -> showPicker("GPU Max Frequency", KernelController.GPU_FREQ_LABELS, KernelController.GPU_FREQS, "gpu_max"));
        addTweakRow(list, "gpu_poll", "GPU Polling Interval", "Lower ms reacts faster to load spikes",
                () -> showPicker("GPU Polling (ms)", KernelController.GPU_POLL_MS, KernelController.GPU_POLL_MS, "gpu_poll"));

        addCategory(list, "CPU — 4× Cortex-A53 (480–1512 MHz)");
        addTweakRow(list, "cpu_gov", "CPU Governor", "performance = locked max; schedutil = dynamic",
                () -> showPicker("CPU Governor", KernelController.CPU_GOVS, KernelController.CPU_GOVS, "cpu_gov"));
        addTweakRow(list, "cpu_min", "CPU Min Frequency", "Minimum clock when idle",
                () -> showPicker("CPU Min Frequency", KernelController.CPU_FREQ_LABELS, KernelController.CPU_FREQS, "cpu_min"));
        addTweakRow(list, "cpu_max", "CPU Max Frequency", "Maximum clock under load (1512 MHz stock max)",
                () -> showPicker("CPU Max Frequency", KernelController.CPU_FREQ_LABELS, KernelController.CPU_FREQS, "cpu_max"));
        addTweakRow(list, "cores", "Online CPU Cores", "Number of active A53 cores (1–4)",
                () -> showPicker("Online Cores", KernelController.CORE_COUNTS, KernelController.CORE_COUNTS, "cores"));
        addTweakRow(list, "cpu_idle_dis", "CPU Deep Idle (state1)", "Disable for lowest latency; enable to save battery",
                () -> showPicker("CPU Deep Idle", new String[]{"Enabled (0)", "Disabled (1)"}, new String[]{"0", "1"}, "cpu_idle_dis"));
        addTweakRow(list, "thermal_trip", "Thermal Throttle Limit", "Higher limit delays throttling (watch shell heat above 75°C)",
                () -> showPicker("Thermal Throttle Limit", KernelController.THERMAL_TRIP_LABELS, KernelController.THERMAL_TRIP_VALS, "thermal_trip"));

        addCategory(list, "Memory, ZRAM & RAM Expansion");
        addTweakRow(list, "zram_size", "ZRAM Size (RAM Expansion)", "Virtual compressed RAM swap (persists via rg34xx-zram-controls)",
                () -> showPicker("ZRAM Size", KernelController.ZRAM_SIZE_LABELS, KernelController.ZRAM_SIZES_MB, "zram_size"));
        addTweakRow(list, "zram_algo", "ZRAM Compression", "lz4 is fastest on Cortex-A53",
                () -> showPicker("ZRAM Algorithm", KernelController.ZRAM_ALGOS, KernelController.ZRAM_ALGOS, "zram_algo"));
        addTweakRow(list, "mem_ext", "SD Memory Extension (Swapfile)", "Create/resize/remove SD-backed swap (rg34xx-memory-extension)",
                () -> showPicker("SD Memory Extension", KernelController.MEM_EXT_LABELS, KernelController.MEM_EXT_SIZES_MB, "mem_ext"));
        addTweakRow(list, "swappiness", "VM Swappiness", "60 avoids ZRAM thrashing and stuck controls in games",
                () -> showPicker("VM Swappiness", KernelController.SWAPPINESS_VALS, KernelController.SWAPPINESS_VALS, "swappiness"));
        addTweakRow(list, "min_free", "VM Min Free Memory (KB)", "12288 (12 MB) gives kswapd headroom before stalls",
                () -> showPicker("Min Free Memory (KB)", KernelController.MIN_FREE_VALS, KernelController.MIN_FREE_VALS, "min_free"));
        addTweakRow(list, "cache_pressure", "VFS Cache Pressure", "Lower keeps file/ROM directory cache longer",
                () -> showPicker("VFS Cache Pressure", KernelController.CACHE_PRESSURE_VALS, KernelController.CACHE_PRESSURE_VALS, "cache_pressure"));
        addTweakRow(list, "page_cluster", "Swap Page Cluster", "0 (1 page) is fastest for ZRAM",
                () -> showPicker("Page Cluster", KernelController.PAGE_CLUSTER_LABELS, KernelController.PAGE_CLUSTER_VALS, "page_cluster"));

        addCategory(list, "Storage I/O — microSD (TF1 / TF2)");
        addTweakRow(list, "io_sched", "I/O Scheduler", "noop or deadline is best for flash/microSD",
                () -> showPicker("I/O Scheduler", KernelController.IO_SCHEDS, KernelController.IO_SCHEDS, "io_sched"));
        addTweakRow(list, "io_ra", "Read-Ahead Buffer (KB)", "256–512 KB helps large ROM/asset reads",
                () -> showPicker("Read-Ahead (KB)", KernelController.IO_READ_AHEAD, KernelController.IO_READ_AHEAD, "io_ra"));
        addTweakRow(list, "dirty_ratio", "SD Dirty Ratio (%)", "10% flushes writes sooner to reduce mid-game stalls",
                () -> showPicker("Dirty Ratio (%)", KernelController.DIRTY_RATIO_VALS, KernelController.DIRTY_RATIO_VALS, "dirty_ratio"));
        addTweakRow(list, "dirty_bg", "SD Dirty Background (%)", "3% starts background flushes early on TF1 microSD",
                () -> showPicker("Dirty Background (%)", KernelController.DIRTY_BG_RATIO_VALS, KernelController.DIRTY_BG_RATIO_VALS, "dirty_bg"));
        addTweakRow(list, "mmc_overhead", "SD Queue Overhead", "Optimized (Off) disables iostats & add_random on mmcblk*",
                () -> showPicker("SD Queue Overhead", new String[]{"Optimized (Off)", "Stock (On)"}, new String[]{"1", "0"}, "mmc_overhead"));

        addCategory(list, "Power & Fake Suspend");
        addTweakRow(list, "fake_suspend", "Fake Suspend (Keep USB/Wi-Fi Alive)", "Avoids deep sleep on lid close so MTP/ADB & Wi-Fi stay working",
                () -> toggleFakeSuspend());
        addTweakRow(list, "fake_park", "Fake Suspend Core Parking", "Parks CPU cores 1–3 offline while screen is off",
                () -> toggleFakePark());
        addTweakRow(list, "fake_shutdown", "Fake Suspend Auto-Shutdown", "Shuts down after delay on battery (skipped while charging)",
                () -> pickFakeShutdown());

        addCategory(list, "Gaming & Services");
        addTweakRow(list, "boost_ram", "Free RAM / Boost Now", "Kills idle background apps, compacts RAM, and drops caches",
                () -> boostRam());
        addTweakRow(list, "gms", "Play Store / GMS", "One-tap toggle: OFF reclaims ~300–800 MB RAM for gaming",
                () -> toggleGms());

        addCategory(list, "Android UI & Kernel");
        addTweakRow(list, "anim", "System Animation Scale", "0.5x or Off feels snappier on 720×480",
                () -> showPicker("Animation Scale", KernelController.ANIM_LABELS, KernelController.ANIM_SCALES, "anim"));
        addTweakRow(list, "printk", "Kernel Log Level", "4 (Warnings) or 3 (Errors) reduces kernel log noise",
                () -> showPicker("Kernel Log Level", KernelController.PRINTK_LABELS, KernelController.PRINTK_VALS, "printk"));

        addCategory(list, "Diagnostics (Read-Only)");
        addTweakRow(list, "diag_keymint", "KeyMint Service", "Should be stopped (prevents 5-second crash loop)",
                () -> refreshState(false));
        addTweakRow(list, "diag_pusb", "Power/USB Boot Report", "Should be stopped (leftover 5-min diagnostic)",
                () -> refreshState(false));

        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView disclaimerFooter = new TextView(this);
        disclaimerFooter.setText("Disclaimer: Use at your own risk. The developer is not responsible for any device damage.");
        disclaimerFooter.setTextColor(Color.parseColor("#8B949E"));
        disclaimerFooter.setTextSize(10);
        disclaimerFooter.setGravity(Gravity.CENTER);
        disclaimerFooter.setPadding(0, dp(4), 0, 0);
        root.addView(disclaimerFooter);

        setContentView(root);
        maxBtn.requestFocus();
        maybeShowDisclaimer();
    }

    private void maybeShowDisclaimer() {
        SharedPreferences prefs = getSharedPreferences("anberdroid_tweaks_prefs", MODE_PRIVATE);
        if (prefs.getBoolean("disclaimer_ack", false)) return;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Use at Your Own Risk")
                .setMessage("AnberDroid Tweaks modifies live kernel, CPU/GPU clock, thermal, memory, and I/O settings.\n\n" +
                        "The developer (icameronrb / AnberDroid) is not responsible for any device damage, overheating, instability, or data loss caused by using these tweaks.")
                .setCancelable(false)
                .setPositiveButton("I Understand", (d, w) ->
                        prefs.edit().putBoolean("disclaimer_ack", true).apply())
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (FakeSuspendService.isEnabled(this)) {
            startForegroundService(new android.content.Intent(this, FakeSuspendService.class));
        }
        refreshState(false);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private Button makePresetButton(String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setBackgroundResource(R.drawable.btn_bg);
        b.setFocusable(true);
        b.setFocusableInTouchMode(false);
        b.setPadding(dp(6), dp(4), dp(6), dp(4));
        b.setOnFocusChangeListener((v, hasFocus) ->
                b.setTextColor(hasFocus ? Color.BLACK : Color.WHITE));
        b.setOnClickListener(listener);
        return b;
    }

    private void addCategory(LinearLayout parent, String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(Color.parseColor("#8B949E"));
        tv.setTextSize(11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(4), dp(8), dp(4), dp(3));
        parent.addView(tv);
    }

    private void addTweakRow(LinearLayout parent, String key, String title, String desc, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.row_bg);
        row.setPadding(dp(10), dp(7), dp(10), dp(7));
        row.setFocusable(true);
        row.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(Color.parseColor("#8B949E"));
        d.setTextSize(10.5f);

        textCol.addView(t);
        textCol.addView(d);
        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView valView = new TextView(this);
        valView.setText("...");
        valView.setTextColor(Color.parseColor("#76FF03"));
        valView.setTextSize(12);
        valView.setTypeface(Typeface.DEFAULT_BOLD);
        valView.setPadding(dp(8), 0, 0, 0);
        row.addView(valView);

        row.setOnClickListener(v -> onClick.run());
        rows.add(new RowHolder(key, valView));
        parent.addView(row, lp);
    }

    private void showPicker(String title, String[] labels, String[] values, String key) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setItems(labels, (dialog, which) -> applySingleTweak(key, values[which]))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void applySingleTweak(String key, String value) {
        executor.execute(() -> {
            KernelController.CmdResult res = KernelController.applyTweak(this, key, value);
            handler.post(() -> {
                if (res.code != 0) {
                    Toast.makeText(this, "Failed: " + res.out, Toast.LENGTH_SHORT).show();
                }
                refreshState(false);
            });
        });
    }

    private void runPreset(String preset, String label) {
        executor.execute(() -> {
            KernelController.CmdResult res = KernelController.applyPreset(this, preset);
            handler.post(() -> {
                Toast.makeText(this, res.code == 0 ? "Applied: " + label : "Error: " + res.out, Toast.LENGTH_SHORT).show();
                refreshState(false);
            });
        });
    }

    private void toggleFakeSuspend() {
        boolean next = !FakeSuspendService.isEnabled(this);
        FakeSuspendService.setEnabled(this, next);
        Toast.makeText(this, next ? "Fake Suspend enabled" : "Fake Suspend disabled", Toast.LENGTH_SHORT).show();
        updateRowValues(latestSnapshot);
    }

    private void toggleFakePark() {
        boolean next = !FakeSuspendService.isCoreParkingEnabled(this);
        FakeSuspendService.setCoreParkingEnabled(this, next);
        Toast.makeText(this, next ? "Core parking enabled" : "Core parking disabled", Toast.LENGTH_SHORT).show();
        updateRowValues(latestSnapshot);
    }

    private void pickFakeShutdown() {
        final String[] labels = {"Off (Stay in Fake Suspend)", "5 minutes", "15 minutes", "30 minutes"};
        final int[] mins = {0, 5, 15, 30};
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Fake Suspend Auto-Shutdown")
                .setItems(labels, (d, which) -> {
                    FakeSuspendService.setShutdownMinutes(this, mins[which]);
                    updateRowValues(latestSnapshot);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void boostRam() {
        Toast.makeText(this, "Freeing RAM & compacting memory...", Toast.LENGTH_SHORT).show();
        executor.execute(() -> {
            KernelController.CmdResult res = KernelController.applyTweak(this, "boost_ram", "1");
            handler.post(() -> {
                Toast.makeText(this,
                        res.code == 0 ? "RAM boosted & caches dropped" : "Boost failed: " + res.out,
                        Toast.LENGTH_SHORT).show();
                refreshState(false);
            });
        });
    }

    private void toggleGms() {
        boolean nextEnable = !latestSnapshot.gmsEnabled;
        executor.execute(() -> {
            KernelController.CmdResult res = KernelController.applyTweak(this, "gms", nextEnable ? "1" : "0");
            handler.post(() -> {
                if (res.code == 0) {
                    Toast.makeText(this,
                            nextEnable ? "Play Store / GMS enabled" : "Play Store / GMS disabled (RAM freed)",
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Failed: " + res.out, Toast.LENGTH_SHORT).show();
                }
                refreshState(false);
            });
        });
    }

    private void toggleBoot() {
        boolean next = !KernelController.isBootEnabled(this);
        executor.execute(() -> {
            KernelController.setBootEnabled(this, next);
            handler.post(() -> {
                Toast.makeText(this, next ? "Boot script enabled" : "Boot script removed", Toast.LENGTH_SHORT).show();
                refreshState(false);
            });
        });
    }

    private void refreshState(boolean showRootWarning) {
        executor.execute(() -> {
            KernelController.Snapshot s = KernelController.readSnapshot(this);
            handler.post(() -> {
                latestSnapshot = s;
                if (!s.hasRoot) {
                    telemetryView.setText("Root (Magisk) required");
                    if (showRootWarning) {
                        Toast.makeText(this, "Grant Magisk root access to apply tweaks", Toast.LENGTH_LONG).show();
                    }
                    return;
                }
                telemetryView.setText(
                        "CPU " + KernelController.formatHzToMhz(s.cpuCur, true) +
                        " (" + s.cpuTempC + ") · GPU " + KernelController.formatHzToMhz(s.gpuCur, false) +
                        " (" + s.gpuTempC + ") · DDR " + s.ddrTempC + " · Bat " + s.batTempC +
                        "\nFree " + s.memAvailMb +
                        " · ZRAM " + s.zramUsedMb + " (" + s.zramRatio + ")"
                );
                boolean bootOn = KernelController.isBootEnabled(this) || s.bootScriptExists;
                bootBtn.setText(bootOn ? "Boot: ON" : "Boot: OFF");
                updateRowValues(s);
            });
        });
    }

    private void updateRowValues(KernelController.Snapshot s) {
        for (RowHolder r : rows) {
            switch (r.key) {
                case "gpu_min":
                    r.valueView.setText(KernelController.formatHzToMhz(s.gpuMin, false));
                    break;
                case "gpu_max":
                    r.valueView.setText(KernelController.formatHzToMhz(s.gpuMax, false));
                    break;
                case "gpu_poll":
                    r.valueView.setText(s.gpuPoll + " ms");
                    break;
                case "cpu_gov":
                    r.valueView.setText(s.cpuGov);
                    break;
                case "cpu_min":
                    r.valueView.setText(KernelController.formatHzToMhz(s.cpuMin, true));
                    break;
                case "cpu_max":
                    r.valueView.setText(KernelController.formatHzToMhz(s.cpuMax, true));
                    break;
                case "cores":
                    r.valueView.setText(s.onlineCores + " / 4");
                    break;
                case "cpu_idle_dis":
                    r.valueView.setText("1".equals(s.cpuIdleDisable) ? "Disabled" : "Enabled");
                    break;
                case "thermal_trip":
                    r.valueView.setText(formatThermal(s.thermalTrip0));
                    break;
                case "zram_size":
                    r.valueView.setText("0".equals(s.zramSizeMb) ? "Off" : s.zramSizeMb + " MB");
                    break;
                case "zram_algo":
                    r.valueView.setText(s.zramAlgo);
                    break;
                case "mem_ext":
                    r.valueView.setText("0".equals(s.memExtMb) ? "Off" : s.memExtMb + " MB");
                    break;
                case "swappiness":
                    r.valueView.setText(s.swappiness);
                    break;
                case "min_free":
                    r.valueView.setText(s.minFreeKb + " KB");
                    break;
                case "cache_pressure":
                    r.valueView.setText(s.cachePressure);
                    break;
                case "page_cluster":
                    r.valueView.setText("0".equals(s.pageCluster) ? "0 (1 page)" : s.pageCluster);
                    break;
                case "io_sched":
                    r.valueView.setText(s.ioSched);
                    break;
                case "io_ra":
                    r.valueView.setText(s.ioReadAhead + " KB");
                    break;
                case "dirty_ratio":
                    r.valueView.setText(s.dirtyRatio + "%");
                    break;
                case "dirty_bg":
                    r.valueView.setText(s.dirtyBgRatio + "%");
                    break;
                case "mmc_overhead":
                    r.valueView.setText("1".equals(s.mmcOverheadOff) ? "Optimized" : "Stock");
                    break;
                case "fake_suspend": {
                    boolean on = FakeSuspendService.isEnabled(this);
                    r.valueView.setText(on ? "ON" : "OFF");
                    r.valueView.setTextColor(Color.parseColor(on ? "#76FF03" : "#8B949E"));
                    break;
                }
                case "fake_park":
                    r.valueView.setText(FakeSuspendService.isCoreParkingEnabled(this) ? "ON" : "OFF");
                    break;
                case "fake_shutdown": {
                    int m = FakeSuspendService.getShutdownMinutes(this);
                    r.valueView.setText(m <= 0 ? "Off" : m + " min");
                    break;
                }
                case "boost_ram":
                    r.valueView.setText("Run");
                    break;
                case "diag_keymint":
                    r.valueView.setText(s.keymintSvc);
                    r.valueView.setTextColor(Color.parseColor("stopped".equals(s.keymintSvc) ? "#76FF03" : "#FF5252"));
                    break;
                case "diag_pusb":
                    r.valueView.setText(s.powerUsbSvc);
                    r.valueView.setTextColor(Color.parseColor("stopped".equals(s.powerUsbSvc) ? "#76FF03" : "#FF5252"));
                    break;
                case "gms":
                    r.valueView.setText(s.gmsEnabled ? "ON" : "OFF (Saved RAM)");
                    r.valueView.setTextColor(Color.parseColor(s.gmsEnabled ? "#FFB300" : "#76FF03"));
                    break;
                case "anim":
                    r.valueView.setText(s.animScale + "x");
                    break;
                case "printk":
                    r.valueView.setText(s.printkLevel);
                    break;
            }
        }
    }

    private static String formatThermal(String raw) {
        try {
            int t0 = Integer.parseInt(raw.trim()) / 1000;
            return t0 + "°C / " + (t0 + 10) + "°C";
        } catch (NumberFormatException e) {
            return "?";
        }
    }

    private LinearLayout.LayoutParams weightLp(float weight, int rightMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), weight);
        lp.rightMargin = rightMargin;
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
