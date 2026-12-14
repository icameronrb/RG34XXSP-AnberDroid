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
    private static final String MEM_EXT_CONF = "/data/vendor/rg34xx-memory/configured-mb";
    private static final String ZRAM_SIZE_FILE = "/data/user_de/0/org.andr36oid.ramexpansion/files/zram-size";
    private static final String[] GMS_PKGS = {
            "com.android.vending",
            "com.google.android.gms",
            "com.google.android.verifier"
    };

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
    public static final String[] DIRTY_RATIO_VALS = {"5", "10", "15", "20"};
    public static final String[] DIRTY_BG_RATIO_VALS = {"2", "3", "5", "10"};
    public static final String[] THERMAL_TRIP_LABELS = {"60°C / 70°C (Stock)", "65°C / 75°C", "70°C / 80°C", "75°C / 85°C"};
    public static final String[] THERMAL_TRIP_VALS = {"60000", "65000", "70000", "75000"};
    public static final String[] PRINTK_LABELS = {"3 (Errors only)", "4 (Warnings)", "7 (Verbose - Stock)"};
    public static final String[] PRINTK_VALS = {"3", "4", "7"};
    public static final String[] SWAPPINESS_VALS = {"40", "60", "80", "100", "120", "150"};
    public static final String[] MIN_FREE_VALS = {"3848", "8192", "12288", "16384"};
    public static final String[] ZRAM_SIZES_MB = {"0", "512", "1024", "1536", "2048"};
    public static final String[] ZRAM_SIZE_LABELS = {"Off (0 MB)", "512 MB", "1024 MB (1 GB)", "1536 MB (1.5 GB)", "2048 MB (2 GB)"};
    public static final String[] ZRAM_ALGOS = {"lz4", "lzo", "deflate"};
    public static final String[] MEM_EXT_SIZES_MB = {"0", "512", "1024", "2048"};
    public static final String[] MEM_EXT_LABELS = {"Off (0 MB)", "512 MB", "1024 MB (1 GB)", "2048 MB (2 GB)"};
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
        public String ddrTempC = "?";
        public String batTempC = "?";
        public String keymintSvc = "?";
        public String powerUsbSvc = "?";
        public String memAvailMb = "?";
        public String zramUsedMb = "?";
        public String zramRatio = "?";
        public String zramSizeMb = "0";
        public String zramAlgo = "lz4";
        public String memExtMb = "0";
        public String swappiness = "?";
        public String minFreeKb = "?";
        public String cachePressure = "?";
        public String pageCluster = "?";
        public String swapfileOn = "0";
        public String ioSched = "?";
        public String ioReadAhead = "?";
        public String dirtyRatio = "?";
        public String dirtyBgRatio = "?";
        public String thermalTrip0 = "60000";
        public String printkLevel = "7";
        public String mmcOverheadOff = "0";
        public String animScale = "?";
        public boolean gmsEnabled = true;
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

    public static Snapshot readSnapshot(Context ctx) {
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
                "echo \"ddr_temp=$(cat /sys/class/thermal/thermal_zone3/temp 2>/dev/null)\"\n" +
                "echo \"bat_temp=$(cat /sys/class/thermal/thermal_zone4/temp 2>/dev/null)\"\n" +
                "echo \"keymint_svc=$(getprop init.svc.vendor.keymint-default)\"\n" +
                "echo \"pusb_svc=$(getprop init.svc.rg34xx-power-usb-report)\"\n" +
                "echo \"mem_avail=$(awk '/MemAvailable/{print int($2/1024)}' /proc/meminfo 2>/dev/null)\"\n" +
                "echo \"zram_stat=$(cat /sys/block/zram0/mm_stat 2>/dev/null)\"\n" +
                "echo \"zram_size=$(awk '{print int($1/1048576)}' /sys/block/zram0/disksize 2>/dev/null)\"\n" +
                "echo \"zram_algo=$(sed -n 's/.*\\[\\([^]]*\\)\\].*/\\1/p' /sys/block/zram0/comp_algorithm 2>/dev/null)\"\n" +
                "echo \"mem_ext=$(cat '" + MEM_EXT_CONF + "' 2>/dev/null)\"\n" +
                "echo \"swappiness=$(cat /proc/sys/vm/swappiness 2>/dev/null)\"\n" +
                "echo \"min_free=$(cat /proc/sys/vm/min_free_kbytes 2>/dev/null)\"\n" +
                "echo \"cache_press=$(cat /proc/sys/vm/vfs_cache_pressure 2>/dev/null)\"\n" +
                "echo \"page_clust=$(cat /proc/sys/vm/page-cluster 2>/dev/null)\"\n" +
                "if grep -q '" + SWAPFILE + "' /proc/swaps 2>/dev/null; then echo \"swapfile=1\"; else echo \"swapfile=0\"; fi\n" +
                "echo \"io_sched=$(sed -n 's/.*\\[\\([^]]*\\)\\].*/\\1/p' /sys/block/mmcblk0/queue/scheduler 2>/dev/null)\"\n" +
                "echo \"io_ra=$(cat /sys/block/mmcblk0/queue/read_ahead_kb 2>/dev/null)\"\n" +
                "echo \"dirty_ratio=$(cat /proc/sys/vm/dirty_ratio 2>/dev/null)\"\n" +
                "echo \"dirty_bg=$(cat /proc/sys/vm/dirty_background_ratio 2>/dev/null)\"\n" +
                "echo \"trip0=$(cat /sys/class/thermal/thermal_zone0/trip_point_0_temp 2>/dev/null)\"\n" +
                "echo \"printk=$(awk '{print $1}' /proc/sys/kernel/printk 2>/dev/null)\"\n" +
                "echo \"iostats=$(cat /sys/block/mmcblk0/queue/iostats 2>/dev/null)\"\n" +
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
        s.ddrTempC = formatTemp(kv.get("ddr_temp"));
        s.batTempC = formatTemp(kv.get("bat_temp"));
        s.keymintSvc = val(kv, "keymint_svc", "?");
        s.powerUsbSvc = val(kv, "pusb_svc", "?");
        s.memAvailMb = val(kv, "mem_avail", "?") + " MB";
        parseZram(kv.get("zram_stat"), s);
        s.zramSizeMb = val(kv, "zram_size", "0");
        s.zramAlgo = val(kv, "zram_algo", "lz4");
        s.memExtMb = val(kv, "mem_ext", "0");
        s.swappiness = val(kv, "swappiness", "?");
        s.minFreeKb = val(kv, "min_free", "?");
        s.cachePressure = val(kv, "cache_press", "?");
        s.pageCluster = val(kv, "page_clust", "?");
        s.swapfileOn = val(kv, "swapfile", "0");
        s.ioSched = val(kv, "io_sched", "?");
        s.ioReadAhead = val(kv, "io_ra", "?");
        s.dirtyRatio = val(kv, "dirty_ratio", "?");
        s.dirtyBgRatio = val(kv, "dirty_bg", "?");
        s.thermalTrip0 = val(kv, "trip0", "60000");
        s.printkLevel = val(kv, "printk", "7");
        s.mmcOverheadOff = "0".equals(kv.get("iostats")) ? "1" : "0";
        try {
            float anim = android.provider.Settings.Global.getFloat(
                    ctx.getContentResolver(),
                    android.provider.Settings.Global.WINDOW_ANIMATION_SCALE, 1.0f);
            s.animScale = String.valueOf(anim);
        } catch (Exception e) {
            s.animScale = "1.0";
        }
        try {
            int state = ctx.getPackageManager().getApplicationEnabledSetting("com.google.android.gms");
            s.gmsEnabled = (state != android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                    && state != android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED);
        } catch (Exception e) {
            s.gmsEnabled = true;
        }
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
            syncBootScriptFromCurrent(ctx);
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
            case "min_free":
                cmd.append("echo ").append(value).append(" > /proc/sys/vm/min_free_kbytes\n");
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
            case "zram_size": {
                long mb = Long.parseLong(value);
                long bytes = mb * 1024L * 1024L;
                cmd.append("mkdir -p /data/user_de/0/org.andr36oid.ramexpansion/files\n")
                   .append("echo ").append(mb).append(" > '").append(ZRAM_SIZE_FILE).append("'\n")
                   .append("swapoff /dev/block/zram0 2>/dev/null || true\n")
                   .append("echo 1 > /sys/block/zram0/reset 2>/dev/null || true\n");
                if (mb > 0) {
                    cmd.append("echo ").append(bytes).append(" > /sys/block/zram0/disksize\n")
                       .append("/system/bin/mkswap /dev/block/zram0 >/dev/null 2>&1 || mkswap /dev/block/zram0 >/dev/null 2>&1\n")
                       .append("swapon -p 100 /dev/block/zram0 >/dev/null 2>&1 || swapon /dev/block/zram0 >/dev/null 2>&1\n")
                       .append("setprop sys.rg34xx.zram_control active_").append(mb).append("\n");
                } else {
                    cmd.append("setprop sys.rg34xx.zram_control disabled\n");
                }
                break;
            }
            case "zram_algo":
                cmd.append("CUR=$(cat /sys/block/zram0/disksize 2>/dev/null || echo 0)\n")
                   .append("swapoff /dev/block/zram0 2>/dev/null || true\n")
                   .append("echo 1 > /sys/block/zram0/reset 2>/dev/null || true\n")
                   .append("echo ").append(value).append(" > /sys/block/zram0/comp_algorithm\n")
                   .append("if [ \"$CUR\" -gt 0 ] 2>/dev/null; then\n")
                   .append("  echo \"$CUR\" > /sys/block/zram0/disksize\n")
                   .append("  /system/bin/mkswap /dev/block/zram0 >/dev/null 2>&1 || mkswap /dev/block/zram0 >/dev/null 2>&1\n")
                   .append("  swapon -p 100 /dev/block/zram0 >/dev/null 2>&1 || swapon /dev/block/zram0 >/dev/null 2>&1\n")
                   .append("fi\n");
                break;
            case "mem_ext": {
                int mb = Integer.parseInt(value);
                cmd.append("mkdir -p /data/vendor/rg34xx-memory\n")
                   .append("swapoff '").append(SWAPFILE).append("' 2>/dev/null || true\n");
                if (mb <= 0) {
                    cmd.append("rm -f '").append(SWAPFILE).append("'\n")
                       .append("echo 0 > '").append(MEM_EXT_CONF).append("'\n")
                       .append("setprop sys.rg34xx.swap_status Off\n");
                } else {
                    cmd.append("dd if=/dev/zero of='").append(SWAPFILE).append("' bs=1M count=").append(mb).append(" >/dev/null 2>&1\n")
                       .append("chmod 600 '").append(SWAPFILE).append("'\n")
                       .append("/system/bin/mkswap '").append(SWAPFILE).append("' >/dev/null 2>&1 || mkswap '").append(SWAPFILE).append("' >/dev/null 2>&1\n")
                       .append("swapon -p -1 '").append(SWAPFILE).append("' >/dev/null 2>&1 || swapon '").append(SWAPFILE).append("' >/dev/null 2>&1\n")
                       .append("echo ").append(mb).append(" > '").append(MEM_EXT_CONF).append("'\n")
                       .append("setprop sys.rg34xx.swap_status \"Active: ").append(mb).append(" MB SD-backed swap\"\n");
                }
                break;
            }
            case "io_sched":
                cmd.append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/scheduler\" ] && echo ")
                   .append(value).append(" > \"$b/queue/scheduler\"; done\n");
                break;
            case "io_ra":
                cmd.append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/read_ahead_kb\" ] && echo ")
                   .append(value).append(" > \"$b/queue/read_ahead_kb\"; done\n");
                break;
            case "dirty_ratio":
                cmd.append("echo ").append(value).append(" > /proc/sys/vm/dirty_ratio\n");
                break;
            case "dirty_bg":
                cmd.append("echo ").append(value).append(" > /proc/sys/vm/dirty_background_ratio\n");
                break;
            case "thermal_trip": {
                int t0 = Integer.parseInt(value);
                int t1 = t0 + 10000;
                cmd.append("echo ").append(t0).append(" > /sys/class/thermal/thermal_zone0/trip_point_0_temp\n")
                   .append("echo ").append(t1).append(" > /sys/class/thermal/thermal_zone0/trip_point_1_temp\n");
                break;
            }
            case "printk":
                cmd.append("echo ").append(value).append(" > /proc/sys/kernel/printk\n");
                break;
            case "mmc_overhead": {
                String v = "1".equals(value) ? "0" : "1";
                cmd.append("for b in /sys/block/mmcblk*; do ")
                   .append("[ -w \"$b/queue/iostats\" ] && echo ").append(v).append(" > \"$b/queue/iostats\"; ")
                   .append("[ -w \"$b/queue/add_random\" ] && echo ").append(v).append(" > \"$b/queue/add_random\"; done\n");
                break;
            }
            case "boost_ram":
                cmd.append("am kill-all 2>/dev/null || true\n")
                   .append("sync\n")
                   .append("echo 1 > /proc/sys/vm/compact_memory 2>/dev/null || true\n")
                   .append("echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true\n");
                break;
            case "anim":
                cmd.append("settings put global window_animation_scale ").append(value).append('\n')
                   .append("settings put global transition_animation_scale ").append(value).append('\n')
                   .append("settings put global animator_duration_scale ").append(value).append('\n');
                break;
            case "gms":
                boolean enable = "1".equals(value);
                for (String pkg : GMS_PKGS) {
                    cmd.append("if pm list packages ").append(pkg).append(" 2>/dev/null | grep -qx 'package:").append(pkg).append("'; then ");
                    if (enable) {
                        cmd.append("pm enable ").append(pkg).append(" >/dev/null 2>&1 || true; ");
                    } else {
                        cmd.append("pm disable-user --user 0 ").append(pkg).append(" >/dev/null 2>&1 || true; ");
                        cmd.append("am force-stop ").append(pkg).append(" >/dev/null 2>&1 || true; ");
                    }
                    cmd.append("fi\n");
                }
                break;
            default:
                return new CmdResult(-1, "Unknown tweak: " + key);
        }

        CmdResult res = runRoot(cmd.toString());
        if (isBootEnabled(ctx)) {
            syncBootScriptFromCurrent(ctx);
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
                   .append("for b in /sys/block/mmcblk*; do [ -w \"$b/queue/scheduler\" ] && echo cfq > \"$b/queue/scheduler\"; ")
                   .append("[ -w \"$b/queue/read_ahead_kb\" ] && echo 128 > \"$b/queue/read_ahead_kb\"; ")
                   .append("[ -w \"$b/queue/iostats\" ] && echo 0 > \"$b/queue/iostats\"; ")
                   .append("[ -w \"$b/queue/add_random\" ] && echo 0 > \"$b/queue/add_random\"; done\n")
                   .append("echo 4 > /proc/sys/kernel/printk 2>/dev/null || true\n")
                   .append("echo 60 > /proc/sys/vm/swappiness\n")
                   .append("echo 12288 > /proc/sys/vm/min_free_kbytes\n")
                   .append("echo 20 > /proc/sys/vm/dirty_ratio\n")
                   .append("echo 5 > /proc/sys/vm/dirty_background_ratio\n")
                   .append("echo 100 > /proc/sys/vm/vfs_cache_pressure\n")
                   .append("echo 0 > /proc/sys/vm/page-cluster\n")
                   .append("swapoff '").append(SWAPFILE).append("' 2>/dev/null || true\n")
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
            syncBootScriptFromCurrent(ctx);
        }
        return res;
    }

    public static void syncBootScriptFromCurrent(Context ctx) {
        Snapshot s = readSnapshot(ctx);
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
              .append("echo ").append(s.minFreeKb).append(" > /proc/sys/vm/min_free_kbytes 2>/dev/null\n")
              .append("echo ").append(s.dirtyRatio).append(" > /proc/sys/vm/dirty_ratio 2>/dev/null\n")
              .append("echo ").append(s.dirtyBgRatio).append(" > /proc/sys/vm/dirty_background_ratio 2>/dev/null\n")
              .append("echo ").append(s.cachePressure).append(" > /proc/sys/vm/vfs_cache_pressure 2>/dev/null\n")
              .append("echo ").append(s.pageCluster).append(" > /proc/sys/vm/page-cluster 2>/dev/null\n")
              .append("for b in /sys/block/mmcblk*; do\n")
              .append("  [ -w \"$b/queue/scheduler\" ] && echo ").append(s.ioSched).append(" > \"$b/queue/scheduler\"\n")
              .append("  [ -w \"$b/queue/read_ahead_kb\" ] && echo ").append(s.ioReadAhead).append(" > \"$b/queue/read_ahead_kb\"\n")
              .append("  [ -w \"$b/queue/iostats\" ] && echo ").append("1".equals(s.mmcOverheadOff) ? "0" : "1").append(" > \"$b/queue/iostats\"\n")
              .append("  [ -w \"$b/queue/add_random\" ] && echo ").append("1".equals(s.mmcOverheadOff) ? "0" : "1").append(" > \"$b/queue/add_random\"\n")
              .append("done\n")
              .append("echo ").append(s.thermalTrip0).append(" > /sys/class/thermal/thermal_zone0/trip_point_0_temp 2>/dev/null\n")
              .append("echo ").append(safePlus10k(s.thermalTrip0)).append(" > /sys/class/thermal/thermal_zone0/trip_point_1_temp 2>/dev/null\n")
              .append("echo ").append(s.printkLevel).append(" > /proc/sys/kernel/printk 2>/dev/null\n");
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

    private static int safePlus10k(String val) {
        try {
            return Integer.parseInt(val.trim()) + 10000;
        } catch (NumberFormatException e) {
            return 70000;
        }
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
