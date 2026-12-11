package com.anberdroid.tweaks;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public final class KernelController {

    private static final String PREFS = "anberdroid_tweaks_prefs";
    private static final String KEY_BOOT = "apply_on_boot";
    private static final String BOOT_SCRIPT = "/data/adb/service.d/99-anberdroid-tweaks.sh";
    private static final String SWAPFILE = "/data/vendor/rg34xx-memory/swapfile";

    public static final String[] CPU_GOVS = {
            "performance", "schedutil", "interactive", "ondemand", "conservative", "powersave"
    };
    public static final String[] CPU_FREQS = {
            "480000", "720000", "936000", "1008000", "1104000", "1200000", "1320000", "1416000", "1512000"
    };
    public static final String[] CPU_FREQ_LABELS = {
            "480 MHz", "720 MHz", "936 MHz", "1008 MHz", "1104 MHz", "1200 MHz", "1320 MHz", "1416 MHz", "1512 MHz"
    };

    public static final String[] GPU_FREQS = {
            "420000000", "456000000", "504000000", "552000000", "600000000", "648000000"
    };
    public static final String[] GPU_FREQ_LABELS = {
            "420 MHz", "456 MHz", "504 MHz", "552 MHz", "600 MHz", "648 MHz"
    };

    public static final String[] GPU_POLL_MS = {"10", "20", "50", "100"};
    public static final String[] CORE_COUNTS = {"1", "2", "3", "4"};
    public static final String[] IO_SCHEDS = {"noop", "deadline", "cfq"};
    public static final String[] IO_READ_AHEAD = {"64", "128", "256", "512", "1024"};
    public static final String[] SWAPPINESS_VALS = {"40", "60", "80", "100", "120", "150"};
    public static final String[] CACHE_PRESSURE_VALS = {"50", "100", "150", "200"};
    public static final String[] PAGE_CLUSTER_VALS = {"0", "1", "3"};
    public static final String[] PAGE_CLUSTER_LABELS = {"0 (1 page - ZRAM)", "1 (2 pages)", "3 (8 pages)"};
    public static final String[] ANIM_SCALES = {"0.0", "0.5", "1.0"};
    public static final String[] ANIM_LABELS = {"Off (0x)", "Fast (0.5x)", "Normal (1x)"};

    public static final class Snapshot {
        public boolean hasRoot;
        public String cpuGov = "?";
        public String cpuMin = "?";
        public String cpuMax = "?";
        public String cpuCur = "?";
        public String onlineCores = "4";
        public String cpuIdleDisable = "0";
        public String gpuMin = "?";
        public String gpuMax = "?";
        public String gpuCur = "?";
        public String gpuPoll = "?";
        public String cpuTempC = "?";
        public String gpuTempC = "?";
        public String memAvailMb = "?";
        public String zramUsedMb = "?";
        public String zramRatio = "?";
        public String swappiness = "?";
        public String cachePressure = "?";
        public String pageCluster = "?";
        public String swapfileOn = "0";
        public String ioSched = "?";
        public String ioReadAhead = "?";
        public String animScale = "?";
        public boolean bootScriptExists;
    }

    public static final class CmdResult {
        public final int code;
        public final String out;

        public CmdResult(int code, String out) {
            this.code = code;
            this.out = out;
        }
    }

    public static CmdResult runRoot(String script) {
        StringBuilder sb = new StringBuilder();
        try {
            Process p = new ProcessBuilder("su", "-c", script)
                    .redirectErrorStream(true)
                    .start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            int code = p.waitFor();
            return new CmdResult(code, sb.toString().trim());
        } catch (Exception e) {
            return new CmdResult(-1, e.getMessage() == null ? "su error" : e.getMessage());
        }
    }

    public static Snapshot readSnapshot() {
        Snapshot s = new Snapshot();
        String cmd =
                "echo \"cpu_gov=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor 2>/dev/null)\"\n" +
                "echo \"cpu_min=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_min_freq 2>/dev/null)\"\n" +
                "echo \"cpu_max=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq 2>/dev/null)\"\n" +
                "echo \"cpu_cur=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq 2>/dev/null)\"\n" +
                "c=1; for i in 1 2 3; do [ \"$(cat /sys/devices/system/cpu/cpu$i/online 2>/dev/null)\" = \"1\" ] && c=$((c+1)); done; echo \"cores=$c\"\n" +
                "echo \"idle_dis=$(cat /sys/devices/system/cpu/cpu0/cpuidle/state1/disable 2>/dev/null)\"\n" +
                "echo \"gpu_min=$(cat /sys/class/devfreq/gpu/min_freq 2>/dev/null)\"\n" +
                "echo \"gpu_max=$(cat /sys/class/devfreq/gpu/max_freq 2>/dev/null)\"\n" +
                "echo \"gpu_cur=$(cat /sys/class/devfreq/gpu/cur_freq 2>/dev/null)\"\n" +
                "echo \"gpu_poll=$(cat /sys/class/devfreq/gpu/polling_interval 2>/dev/null)\"\n" +
                "echo \"cpu_temp=$(cat /sys/class/thermal/thermal_zone0/temp 2>/dev/null)\"\n" +
                "echo \"gpu_temp=$(cat /sys/class/thermal/thermal_zone1/temp 2>/dev/null)\"\n" +
                "echo \"mem_avail=$(awk '/MemAvailable/{print int($2/1024)}' /proc/meminfo 2>/dev/null)\"\n" +
                "echo \"zram_stat=$(cat /sys/block/zram0/mm_stat 2>/dev/null)\"\n" +
                "echo \"swappiness=$(cat /proc/sys/vm/swappiness 2>/dev/null)\"\n" +
                "echo \"cache_press=$(cat /proc/sys/vm/vfs_cache_pressure 2>/dev/null)\"\n" +
                "echo \"page_clust=$(cat /proc/sys/vm/page-cluster 2>/dev/null)\"\n" +
                "if grep -q '" + SWAPFILE + "' /proc/swaps 2>/dev/null; then echo \"swapfile=1\"; else echo \"swapfile=0\"; fi\n" +
                "echo \"io_sched=$(sed -n 's/.*\\[\\([^]]*\\)\\].*/\\1/p' /sys/block/mmcblk0/queue/scheduler 2>/dev/null)\"\n" +
                "echo \"io_ra=$(cat /sys/block/mmcblk0/queue/read_ahead_kb 2>/dev/null)\"\n" +
                "echo \"anim=$(settings get global window_animation_scale 2>/dev/null)\"\n" +
                "if [ -f '" + BOOT_SCRIPT + "' ]; then echo \"boot=1\"; else echo \"boot=0\"; fi\n";

        CmdResult res = runRoot(cmd);
        s.hasRoot = (res.code == 0);
        if (!s.hasRoot) return s;

        Map<String, String> kv = new HashMap<>();
        for (String line : res.out.split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                kv.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
            }
        }

        s.cpuGov = val(kv, "cpu_gov", "?");
        s.cpuMin = val(kv, "cpu_min", "?");
        s.cpuMax = val(kv, "cpu_max", "?");
        s.cpuCur = val(kv, "cpu_cur", "?");
        s.onlineCores = val(kv, "cores", "4");
        s.cpuIdleDisable = val(kv, "idle_dis", "0");
        s.gpuMin = val(kv, "gpu_min", "?");
        s.gpuMax = val(kv, "gpu_max", "?");
        s.gpuCur = val(kv, "gpu_cur", "?");
        s.gpuPoll = val(kv, "gpu_poll", "?");
        s.cpuTempC = formatTemp(kv.get("cpu_temp"));
        s.gpuTempC = formatTemp(kv.get("gpu_temp"));
        s.memAvailMb = val(kv, "mem_avail", "?") + " MB";
        parseZram(kv.get("zram_stat"), s);
        s.swappiness = val(kv, "swappiness", "?");
        s.cachePressure = val(kv, "cache_press", "?");
        s.pageCluster = val(kv, "page_clust", "?");
        s.swapfileOn = val(kv, "swapfile", "0");
        s.ioSched = val(kv, "io_sched", "?");
        s.ioReadAhead = val(kv, "io_ra", "?");
        s.animScale = val(kv, "anim", "1.0");
        if ("null".equals(s.animScale) || s.animScale.isEmpty()) s.animScale = "1.0";
        s.bootScriptExists = "1".equals(kv.get("boot"));
        return s;
    }

    private static String val(Map<String, String> kv, String key, String def) {
        String v = kv.get(key);
        return (v == null || v.isEmpty()) ? def : v;
    }

    private static String formatTemp(String raw) {
        if (raw == null || raw.isEmpty()) return "?";
        try {
            int t = Integer.parseInt(raw.trim());
            if (t > 1000) return (t / 1000) + "°C";
            return t + "°C";
        } catch (NumberFormatException e) {
            return "?";
        }
    }

    private static void parseZram(String stat, Snapshot s) {
        if (stat == null || stat.isEmpty()) {
            s.zramUsedMb = "?";
            s.zramRatio = "?";
            return;
        }
        String[] parts = stat.trim().split("\\s+");
        if (parts.length >= 2) {
            try {
                long orig = Long.parseLong(parts[0]);
                long comp = Long.parseLong(parts[1]);
                s.zramUsedMb = (comp / (1024 * 1024)) + " MB";
                if (comp > 0) {
                    s.zramRatio = String.format("%.1fx", (double) orig / (double) comp);
                } else {
                    s.zramRatio = "0x";
                }
                return;
            } catch (NumberFormatException ignored) {
            }
        }
        s.zramUsedMb = "?";
        s.zramRatio = "?";
    }

    public static boolean isBootEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_BOOT, false);
    }

    public static void setBootEnabled(Context ctx, boolean enabled) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_BOOT, enabled).apply();
        if (enabled) {
            syncBootScriptFromCurrent();
        } else {
            runRoot("rm -f '" + BOOT_SCRIPT + "'");
        }
    }

    public static CmdResult applyTweak(Context ctx, String key, String value) {
        StringBuilder cmd = new StringBuilder();
        switch (key) {
            case "cpu_gov":
                cmd.append("for c in 0 1 2 3; do echo ").append(value)
                   .append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_governor 2>/dev/null; done\n");
                break;
            case "cpu_min":
                cmd.append("for c in 0 1 2 3; do echo ").append(value)
                   .append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_min_freq 2>/dev/null; done\n");
                break;
            case "cpu_max":
                cmd.append("for c in 0 1 2 3; do echo ").append(value)
                   .append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_max_freq 2>/dev/null; done\n");
                break;
            case "cores":
                int target = Integer.parseInt(value);
                for (int i = 1; i <= 3; i++) {
                    cmd.append("echo ").append(i < target ? "1" : "0")
                       .append(" > /sys/devices/system/cpu/cpu").append(i).append("/online 2>/dev/null\n");
                }
                break;
            case "cpu_idle_dis":
                cmd.append("for c in 0 1 2 3; do echo ").append(value)
                   .append(" > /sys/devices/system/cpu/cpu$c/cpuidle/state1/disable 2>/dev/null; done\n");
                break;
            case "gpu_min":
                cmd.append("echo ").append(value).append(" > /sys/class/devfreq/gpu/min_freq\n");
                break;
            case "gpu_max":
                cmd.append("echo ").append(value).append(" > /sys/class/devfreq/gpu/max_freq\n");
                break;
            case "gpu_poll":
                cmd.append("echo ").append(value).append(" > /sys/class/devfreq/gpu/polling_interval\n");
                break;
            case "swappiness":
                cmd.append("echo ").append(value).append(" > /proc/sys/vm/swappiness\n");
                break;
            case "cache_pressure":
                cmd.append("echo ").append(value).append(" > /proc/sys/vm/vfs_cache_pressure\n");
                break;
            case "page_cluster":
                cmd.append("echo ").append(value).append(" > /proc/sys/vm/page-cluster\n");
                break;
            case "swapfile":
                if ("1".equals(value)) {
                    cmd.append("swapon '").append(SWAPFILE).append("' 2>/dev/null || true\n");
                } else {
                    cmd.append("swapoff '").append(SWAPFILE).append("' 2>/dev/null || true\n");
                }
                break;
            case "io_sched":
                cmd.append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/scheduler\" ] && echo ")
                   .append(value).append(" > \"$b/queue/scheduler\"; done\n");
                break;
            case "io_ra":
                cmd.append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/read_ahead_kb\" ] && echo ")
                   .append(value).append(" > \"$b/queue/read_ahead_kb\"; done\n");
                break;
            case "anim":
                cmd.append("settings put global window_animation_scale ").append(value).append('\n')
                   .append("settings put global transition_animation_scale ").append(value).append('\n')
                   .append("settings put global animator_duration_scale ").append(value).append('\n');
                break;
            default:
                return new CmdResult(-1, "Unknown tweak: " + key);
        }

        CmdResult res = runRoot(cmd.toString());
        if (isBootEnabled(ctx)) {
            syncBootScriptFromCurrent();
        }
        return res;
    }

    public static CmdResult applyPreset(Context ctx, String preset) {
        StringBuilder cmd = new StringBuilder();
        switch (preset) {
            case "max":
                cmd.append("for c in 0 1 2 3; do echo 1 > /sys/devices/system/cpu/cpu$c/online 2>/dev/null; ")
                   .append("echo performance > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_governor 2>/dev/null; ")
                   .append("echo 480000 > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_min_freq 2>/dev/null; ")
                   .append("echo 1512000 > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_max_freq 2>/dev/null; done\n")
                   .append("echo 648000000 > /sys/class/devfreq/gpu/max_freq\n")
                   .append("echo 648000000 > /sys/class/devfreq/gpu/min_freq\n")
                   .append("echo 20 > /sys/class/devfreq/gpu/polling_interval\n")
                   .append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/scheduler\" ] && echo noop > \"$b/queue/scheduler\"; ")
                   .append("[ -w \"$b/queue/read_ahead_kb\" ] && echo 256 > \"$b/queue/read_ahead_kb\"; done\n")
                   .append("echo 100 > /proc/sys/vm/swappiness\n")
                   .append("echo 100 > /proc/sys/vm/vfs_cache_pressure\n")
                   .append("echo 0 > /proc/sys/vm/page-cluster\n")
                   .append("settings put global window_animation_scale 0.5\n")
                   .append("settings put global transition_animation_scale 0.5\n")
                   .append("settings put global animator_duration_scale 0.5\n");
                break;
            case "balanced":
                cmd.append("for c in 0 1 2 3; do echo 1 > /sys/devices/system/cpu/cpu$c/online 2>/dev/null; ")
                   .append("echo schedutil > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_governor 2>/dev/null; ")
                   .append("echo 480000 > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_min_freq 2>/dev/null; ")
                   .append("echo 1512000 > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_max_freq 2>/dev/null; done\n")
                   .append("echo 420000000 > /sys/class/devfreq/gpu/min_freq\n")
                   .append("echo 648000000 > /sys/class/devfreq/gpu/max_freq\n")
                   .append("echo 50 > /sys/class/devfreq/gpu/polling_interval\n")
                   .append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/scheduler\" ] && echo deadline > \"$b/queue/scheduler\"; ")
                   .append("[ -w \"$b/queue/read_ahead_kb\" ] && echo 128 > \"$b/queue/read_ahead_kb\"; done\n")
                   .append("echo 80 > /proc/sys/vm/swappiness\n")
                   .append("echo 100 > /proc/sys/vm/vfs_cache_pressure\n")
                   .append("echo 0 > /proc/sys/vm/page-cluster\n")
                   .append("settings put global window_animation_scale 0.5\n")
                   .append("settings put global transition_animation_scale 0.5\n")
                   .append("settings put global animator_duration_scale 0.5\n");
                break;
            case "battery":
                cmd.append("for c in 0 1 2 3; do echo 1 > /sys/devices/system/cpu/cpu$c/online 2>/dev/null; ")
                   .append("echo schedutil > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_governor 2>/dev/null; ")
                   .append("echo 480000 > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_min_freq 2>/dev/null; ")
                   .append("echo 1200000 > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_max_freq 2>/dev/null; done\n")
                   .append("echo 420000000 > /sys/class/devfreq/gpu/min_freq\n")
                   .append("echo 504000000 > /sys/class/devfreq/gpu/max_freq\n")
                   .append("echo 100 > /sys/class/devfreq/gpu/polling_interval\n")
                   .append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/scheduler\" ] && echo deadline > \"$b/queue/scheduler\"; ")
                   .append("[ -w \"$b/queue/read_ahead_kb\" ] && echo 128 > \"$b/queue/read_ahead_kb\"; done\n")
                   .append("echo 60 > /proc/sys/vm/swappiness\n")
                   .append("echo 100 > /proc/sys/vm/vfs_cache_pressure\n")
                   .append("echo 0 > /proc/sys/vm/page-cluster\n")
                   .append("settings put global window_animation_scale 1.0\n")
                   .append("settings put global transition_animation_scale 1.0\n")
                   .append("settings put global animator_duration_scale 1.0\n");
                break;
            default:
                return new CmdResult(-1, "Unknown preset");
        }
        CmdResult res = runRoot(cmd.toString());
        if (isBootEnabled(ctx)) {
            syncBootScriptFromCurrent();
        }
        return res;
    }

    public static void syncBootScriptFromCurrent() {
        Snapshot s = readSnapshot();
        if (!s.hasRoot) return;
        String gpuMin = "0".equals(s.gpuMin) ? "420000000" : s.gpuMin;
        String gpuMax = "0".equals(s.gpuMax) ? "648000000" : s.gpuMax;
        StringBuilder script = new StringBuilder();
        script.append("#!/system/bin/sh\n")
              .append("# Generated by AnberDroid Tweaks\n")
              .append("sleep 10\n")
              .append("for c in 0 1 2 3; do\n")
              .append("  echo ").append(s.cpuGov).append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_governor 2>/dev/null\n")
              .append("  echo ").append(s.cpuMin).append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_min_freq 2>/dev/null\n")
              .append("  echo ").append(s.cpuMax).append(" > /sys/devices/system/cpu/cpu$c/cpufreq/scaling_max_freq 2>/dev/null\n")
              .append("  echo ").append(s.cpuIdleDisable).append(" > /sys/devices/system/cpu/cpu$c/cpuidle/state1/disable 2>/dev/null\n")
              .append("done\n")
              .append("echo ").append(gpuMax).append(" > /sys/class/devfreq/gpu/max_freq 2>/dev/null\n")
              .append("echo ").append(gpuMin).append(" > /sys/class/devfreq/gpu/min_freq 2>/dev/null\n")
              .append("echo ").append(s.gpuPoll).append(" > /sys/class/devfreq/gpu/polling_interval 2>/dev/null\n")
              .append("echo ").append(s.swappiness).append(" > /proc/sys/vm/swappiness 2>/dev/null\n")
              .append("echo ").append(s.cachePressure).append(" > /proc/sys/vm/vfs_cache_pressure 2>/dev/null\n")
              .append("echo ").append(s.pageCluster).append(" > /proc/sys/vm/page-cluster 2>/dev/null\n")
              .append("for b in /sys/block/mmcblk*; do\n")
              .append("  [ -w \"$b/queue/scheduler\" ] && echo ").append(s.ioSched).append(" > \"$b/queue/scheduler\"\n")
              .append("  [ -w \"$b/queue/read_ahead_kb\" ] && echo ").append(s.ioReadAhead).append(" > \"$b/queue/read_ahead_kb\"\n")
              .append("done\n");
        if ("0".equals(s.swapfileOn)) {
            script.append("swapoff '").append(SWAPFILE).append("' 2>/dev/null || true\n");
        }
        String writeCmd = "mkdir -p /data/adb/service.d\n" +
                "cat << 'EOF' > '" + BOOT_SCRIPT + "'\n" +
                script +
                "EOF\n" +
                "chmod 755 '" + BOOT_SCRIPT + "'\n";
        runRoot(writeCmd);
    }

    public static String formatHzToMhz(String hz, boolean isKhz) {
        if (hz == null || hz.isEmpty() || "?".equals(hz)) return "?";
        if ("0".equals(hz)) return "Auto";
        try {
            long val = Long.parseLong(hz.trim());
            return (isKhz ? val / 1000 : val / 1000000) + " MHz";
        } catch (NumberFormatException e) {
            return hz;
        }
    }
}
