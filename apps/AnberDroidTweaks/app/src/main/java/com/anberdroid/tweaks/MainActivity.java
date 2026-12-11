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
    private boolean isVisible = false;

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isVisible) return;
            refreshState(false);
            handler.postDelayed(this, 2500);
        }
    };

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

        bar.addView(maxBtn, weightLp(1f, dp(4)));
        bar.addView(balBtn, weightLp(1f, dp(4)));
        bar.addView(batBtn, weightLp(1f, dp(4)));
        bar.addView(bootBtn, weightLp(1f, 0));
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

        addCategory(list, "Memory & ZRAM (1 GB RAM + 2 GB LZ4 ZRAM)");
        addTweakRow(list, "swappiness", "VM Swappiness", "Higher (100) prefers LZ4 ZRAM over dropping cache",
                () -> showPicker("VM Swappiness", KernelController.SWAPPINESS_VALS, KernelController.SWAPPINESS_VALS, "swappiness"));
        addTweakRow(list, "cache_pressure", "VFS Cache Pressure", "Lower keeps file/ROM directory cache longer",
                () -> showPicker("VFS Cache Pressure", KernelController.CACHE_PRESSURE_VALS, KernelController.CACHE_PRESSURE_VALS, "cache_pressure"));
        addTweakRow(list, "page_cluster", "Swap Page Cluster", "0 (1 page) is fastest for ZRAM",
                () -> showPicker("Page Cluster", KernelController.PAGE_CLUSTER_LABELS, KernelController.PAGE_CLUSTER_VALS, "page_cluster"));
        addTweakRow(list, "swapfile", "SD Card Swapfile (1 GB)", "Disable to prevent ZRAM overflow onto slow microSD",
                () -> showPicker("SD Swapfile", new String[]{"Disabled", "Enabled"}, new String[]{"0", "1"}, "swapfile"));

        addCategory(list, "Storage I/O — microSD (TF1 / TF2)");
        addTweakRow(list, "io_sched", "I/O Scheduler", "noop or deadline is best for flash/microSD",
                () -> showPicker("I/O Scheduler", KernelController.IO_SCHEDS, KernelController.IO_SCHEDS, "io_sched"));
        addTweakRow(list, "io_ra", "Read-Ahead Buffer (KB)", "256–512 KB helps large ROM/asset reads",
                () -> showPicker("Read-Ahead (KB)", KernelController.IO_READ_AHEAD, KernelController.IO_READ_AHEAD, "io_ra"));

        addCategory(list, "Android UI");
        addTweakRow(list, "anim", "System Animation Scale", "0.5x or Off feels snappier on 720×480",
                () -> showPicker("Animation Scale", KernelController.ANIM_LABELS, KernelController.ANIM_SCALES, "anim"));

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
        isVisible = true;
        handler.post(pollRunnable);
    }

    @Override
    protected void onPause() {
        isVisible = false;
        handler.removeCallbacks(pollRunnable);
        super.onPause();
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
            KernelController.Snapshot s = KernelController.readSnapshot();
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
                        " (" + s.gpuTempC + ") · Free " + s.memAvailMb +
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
                case "swappiness":
                    r.valueView.setText(s.swappiness);
                    break;
                case "cache_pressure":
                    r.valueView.setText(s.cachePressure);
                    break;
                case "page_cluster":
                    r.valueView.setText("0".equals(s.pageCluster) ? "0 (1 page)" : s.pageCluster);
                    break;
                case "swapfile":
                    r.valueView.setText("1".equals(s.swapfileOn) ? "Enabled" : "Disabled");
                    break;
                case "io_sched":
                    r.valueView.setText(s.ioSched);
                    break;
                case "io_ra":
                    r.valueView.setText(s.ioReadAhead + " KB");
                    break;
                case "anim":
                    r.valueView.setText(s.animScale + "x");
                    break;
            }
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
