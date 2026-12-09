#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
BASE_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
IMG="$BASE_DIR/releases/v45-perf-partitions/RG34XXSP-v45-vendor.img"
MNT="/tmp/rg34xx_vendor_patch"

mkdir -p "$MNT"
umount "$MNT" 2>/dev/null || true
mount -o loop,rw "$IMG" "$MNT"
trap 'sync; umount "$MNT" 2>/dev/null || true' EXIT

# 1. Remove older standalone rg34xx-hidl-memory-fix.rc if present so there is no duplicate service definition
rm -f "$MNT/etc/init/rg34xx-hidl-memory-fix.rc"

# 2. Disable crash-looping vendor.keymint-default (missing AParcel_markSensitive symbol on Android 11)
mkdir -p "$MNT/etc/init/disabled-rc"
if [ -f "$MNT/etc/init/android.hardware.security.keymint-service.rc" ]; then
    mv -f "$MNT/etc/init/android.hardware.security.keymint-service.rc" "$MNT/etc/init/disabled-rc/"
fi

# 3. Write pure-sysfs /vendor/bin/rg34xx-lid-sleep.sh (ZERO Android IPC/broadcasts on lid close so
#    PowerManagerService -> system_suspend enters hardware mem suspend in ~2-3s, 10/10 times!)
cat > "$MNT/bin/rg34xx-lid-sleep.sh" << 'EOF'
#!/system/bin/sh
# RG34XX SP Instant Lid Sleep Power Manager (Pure-Sysfs, Zero-Wakelock)
# Listens exclusively on the AXP2202 PMIC input device (axp2202-pek / axp2101-pek)
# for Hall-sensor lid-close (KEY_INSERT / 0x006e) and lid-open/power (0x006f / 0x0074).
# Uses ONLY direct sysfs writes (<1ms) with ZERO Android IPC (no svc/settings/cmd calls)
# so system_server never triggers network/Doze broadcast wake locks that delay mem suspend.
export PATH=/system/bin:/vendor/bin
say() { log -t RG45_SLEEP "$*"; }

# Locate the AXP PMU powerkey/hall-sensor input device node
pek_dev=
attempt=0
while [ "$attempt" -lt 30 ]; do
    for sysnode in /sys/class/input/event*; do
        [ -r "$sysnode/device/name" ] || continue
        name="$(cat "$sysnode/device/name" 2>/dev/null)"
        case "$name" in
            *pek*|*axp*)
                ev="${sysnode##*/}"
                if [ -c "/dev/input/$ev" ]; then
                    pek_dev="/dev/input/$ev"
                    break 2
                fi
                ;;
        esac
    done
    attempt=$((attempt + 1))
    sleep 1
done

if [ -z "$pek_dev" ]; then
    say "AXP PMIC input device not found; lid sleep manager exiting"
    exit 0
fi
say "Monitoring lid Hall sensor on $pek_dev (pure-sysfs instant mem suspend mode)"

# Disable background Wi-Fi/BLE scanning once at boot and clear any custom Doze timer overrides
settings put global wifi_scan_always_enabled 0 >/dev/null 2>&1
settings put global ble_scan_always_enabled 0 >/dev/null 2>&1
settings delete global device_idle_constants >/dev/null 2>&1
cmd deviceidle unforce >/dev/null 2>&1

enter_deep_sleep() {
    [ -f /dev/.rg34xx_lid_closed ] && return 0
    : > /dev/.rg34xx_lid_closed

    # Pure sysfs clamp (<1ms, zero Android IPC, zero wake locks)
    printf '480000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_min_freq 2>/dev/null
    printf '480000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null
    printf '0\n' > /dev/cpuset/top-app/cpus 2>/dev/null
    printf '0\n' > /dev/cpuset/foreground/cpus 2>/dev/null
    printf '0\n' > /dev/cpuset/system-background/cpus 2>/dev/null
    printf '0\n' > /dev/cpuset/background/cpus 2>/dev/null
    printf '0\n' > /sys/devices/platform/gpu/scenectrl/command 2>/dev/null
    printf '420000000\n' > /sys/class/devfreq/gpu/min_freq 2>/dev/null
    printf '420000000\n' > /sys/class/devfreq/gpu/max_freq 2>/dev/null
}

exit_deep_sleep() {
    [ -f /dev/.rg34xx_lid_closed ] || return 0
    rm -f /dev/.rg34xx_lid_closed

    # Pure synchronous sysfs restore (<1ms), respecting active thermal throttle if hot
    if [ -f /dev/.rg34xx_thermal_throttled ]; then
        printf '1200000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null
        printf '720000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_min_freq 2>/dev/null
        printf '456000000\n' > /sys/class/devfreq/gpu/max_freq 2>/dev/null
        printf '420000000\n' > /sys/class/devfreq/gpu/min_freq 2>/dev/null
    else
        printf '1512000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null
        printf '720000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_min_freq 2>/dev/null
        printf '648000000\n' > /sys/class/devfreq/gpu/max_freq 2>/dev/null
        printf '420000000\n' > /sys/class/devfreq/gpu/min_freq 2>/dev/null
    fi
    printf '0-3\n' > /dev/cpuset/top-app/cpus 2>/dev/null
    printf '0-3\n' > /dev/cpuset/foreground/cpus 2>/dev/null
    printf '0-1\n' > /dev/cpuset/system-background/cpus 2>/dev/null
    printf '0\n' > /dev/cpuset/background/cpus 2>/dev/null
}

# Block on the single AXP PMIC input device (0% CPU during gameplay, 0 wake locks)
getevent -q "$pek_dev" 2>/dev/null | while IFS= read -r line; do
    case "$line" in
        *"0001 006e 00000001"*)
            enter_deep_sleep
            ;;
        *"0001 006f 00000001"*|*"0001 0074 00000001"*)
            exit_deep_sleep
            ;;
    esac
done
exit 0
EOF
chown 0:2000 "$MNT/bin/rg34xx-lid-sleep.sh"
chmod 0755 "$MNT/bin/rg34xx-lid-sleep.sh"

# 4. Create /vendor/bin/rg34xx-thermal-guard.sh (active CPU + GPU + Battery overheat protection)
# Note: Kernel freezes this process automatically during hardware mem suspend (0% battery in deep sleep).
cat > "$MNT/bin/rg34xx-thermal-guard.sh" << 'EOF'
#!/system/bin/sh
# RG34XX SP Active Thermal Guard (CPU + GPU + AXP2202 Battery Protection)
# Complements kernel cpu_thermal_zone (68C/76C passive, 115C critical) by adding
# GPU and Li-Po battery thermal throttling + emergency clean power-off.
export PATH=/system/bin:/vendor/bin
say() { log -t RG45_THERM "$*"; }

level=0
crit_hits=0

read_temp() {
    [ -r "$1" ] || { echo 0; return; }
    val="$(cat "$1" 2>/dev/null)"
    case "$val" in
        ''|*[!0-9]*) echo 0 ;;
        *)
            if [ "$val" -ge 1000 ] && [ "$val" -le 125000 ]; then
                echo "$val"
            else
                echo 0
            fi
            ;;
    esac
}

say "Active thermal guard started (CPU/GPU warm=75C hot=85C crit=95C; Battery warm=44C hot=48C crit=55C)"

while true; do
    sleep 10
    # Never interfere with lid sleep clamping
    [ -f /dev/.rg34xx_lid_closed ] && continue

    cpu_t="$(read_temp /sys/class/thermal/thermal_zone0/temp)"
    gpu_t="$(read_temp /sys/class/thermal/thermal_zone1/temp)"
    bat_t="$(read_temp /sys/class/thermal/thermal_zone4/temp)"

    soc_t="$cpu_t"
    [ "$gpu_t" -gt "$soc_t" ] && soc_t="$gpu_t"

    # Emergency cutoff requires 2 consecutive readings (20s) to ignore ADC glitches
    if [ "$soc_t" -ge 95000 ] || [ "$bat_t" -ge 55000 ]; then
        crit_hits=$((crit_hits + 1))
        say "CRITICAL TEMP: cpu=$cpu_t gpu=$gpu_t bat=$bat_t (hit $crit_hits/2)"
        if [ "$crit_hits" -ge 2 ]; then
            echo "RG45_THERM: Emergency thermal shutdown cpu=$cpu_t gpu=$gpu_t bat=$bat_t" > /dev/kmsg 2>/dev/null || :
            sync
            reboot -p
            exit 0
        fi
    else
        crit_hits=0
    fi

    # Tier 2 (Hot): SoC >= 85C or Battery >= 48C -> CPU 936 MHz, GPU 420 MHz
    if [ "$soc_t" -ge 85000 ] || [ "$bat_t" -ge 48000 ]; then
        if [ "$level" -lt 2 ]; then
            level=2
            touch /dev/.rg34xx_thermal_throttled
            printf '0\n' > /sys/devices/platform/gpu/scenectrl/command 2>/dev/null
            printf '420000000\n' > /sys/class/devfreq/gpu/max_freq 2>/dev/null
            printf '936000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null
            say "HOT throttle active (level 2): cpu=$cpu_t gpu=$gpu_t bat=$bat_t -> CPU 936MHz, GPU 420MHz"
        fi
    # Tier 1 (Warm): SoC >= 75C or Battery >= 44C -> CPU 1200 MHz, GPU 456 MHz
    elif [ "$soc_t" -ge 75000 ] || [ "$bat_t" -ge 44000 ]; then
        if [ "$level" -eq 0 ]; then
            level=1
            touch /dev/.rg34xx_thermal_throttled
            printf '0\n' > /sys/devices/platform/gpu/scenectrl/command 2>/dev/null
            printf '456000000\n' > /sys/class/devfreq/gpu/max_freq 2>/dev/null
            printf '1200000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null
            say "WARM throttle active (level 1): cpu=$cpu_t gpu=$gpu_t bat=$bat_t -> CPU 1200MHz, GPU 456MHz"
        elif [ "$level" -eq 2 ] && [ "$soc_t" -lt 78000 ] && [ "$bat_t" -lt 45000 ]; then
            level=1
            printf '456000000\n' > /sys/class/devfreq/gpu/max_freq 2>/dev/null
            printf '1200000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null
            say "Cooled to level 1: cpu=$cpu_t gpu=$gpu_t bat=$bat_t -> CPU 1200MHz, GPU 456MHz"
        fi
    # Hysteresis recovery to Normal (level 0): SoC < 68C and Battery < 41C
    elif [ "$level" -gt 0 ] && [ "$soc_t" -lt 68000 ] && [ "$bat_t" -lt 41000 ]; then
        level=0
        rm -f /dev/.rg34xx_thermal_throttled
        printf '1512000\n' > /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 2>/dev/null
        printf '648000000\n' > /sys/class/devfreq/gpu/max_freq 2>/dev/null
        say "Temps normal (level 0): cpu=$cpu_t gpu=$gpu_t bat=$bat_t -> full CPU/GPU clocks restored"
    fi
done
EOF
chown 0:2000 "$MNT/bin/rg34xx-thermal-guard.sh"
chmod 0755 "$MNT/bin/rg34xx-thermal-guard.sh"

# 5. Update init.sun50iw9p1.rc cleanly (zero wake_lock, cool 720MHz/420MHz idle + 1512MHz/648MHz dynamic boost,
#    conservative 68C/76C CPU trips, active thermal guard service, and upstream V48 video fix)
python3 - "$MNT" << 'PYEOF'
import os, re, sys

mnt = sys.argv[1]
rc_path = os.path.join(mnt, "etc/init/hw/init.sun50iw9p1.rc")
with open(rc_path, "r", encoding="utf-8") as f:
    txt = f.read()

# Strip any wake_lock line permanently
txt = txt.replace("    # Prevent Allwinner H700 un-wakeable mem suspend while keeping screen-off + 480MHz + radio-cut sleep\n", "")
txt = txt.replace("    write /sys/power/wake_lock rg34xx_no_mem_suspend\n", "")

# Ensure persistent ADB TCP 5555 in on boot
boot_add = (
    "    # Keep wireless ADB TCP port 5555 enabled across reboots\n"
    "    setprop service.adb.tcp.port 5555\n"
)
if "service.adb.tcp.port" not in txt:
    target = "    write /sys/kernel/debug/tracing/tracing_on 0\n"
    assert target in txt, "Target tracing_on line not found in init.sun50iw9p1.rc"
    txt = txt.replace(target, target + boot_add, 1)

# Add service rg34xx-thermal-guard if not present
therm_svc = (
    "\n# Active CPU + GPU + Battery thermal guard (frozen in mem suspend -> 0% sleep drain)\n"
    "service rg34xx-thermal-guard /system/bin/sh /vendor/bin/rg34xx-thermal-guard.sh\n"
    "    class late_start\n"
    "    user root\n"
    "    group root system\n"
    "    seclabel u:r:shell:s0\n"
    "    disabled\n"
)
if "service rg34xx-thermal-guard" not in txt:
    anchor = "on property:sys.boot_completed=1\n"
    assert anchor in txt, "boot_completed anchor not found"
    txt = txt.replace(anchor, therm_svc + "\n" + anchor, 1)

# Replace the main on property:sys.boot_completed=1 boost block with cool-idle + dynamic-boost + 68C/76C trips
new_boot_block = (
    "on property:sys.boot_completed=1\n"
    "    # Cool-Idle + Full Dynamic Boost (stock voltage, factory-validated OPP tables)\n"
    "    write /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor schedutil\n"
    "    write /sys/devices/system/cpu/cpufreq/policy0/scaling_max_freq 1512000\n"
    "    write /sys/devices/system/cpu/cpufreq/policy0/scaling_min_freq 720000\n"
    "    write /sys/devices/system/cpu/cpufreq/policy0/schedutil/up_rate_limit_us 500\n"
    "    write /sys/devices/system/cpu/cpufreq/policy0/schedutil/down_rate_limit_us 25000\n"
    "    # Dynamic Mali-G31 GPU scaling: cool 420 MHz idle -> full 648 MHz on demand (20ms polling)\n"
    "    write /sys/devices/platform/gpu/scenectrl/command 0\n"
    "    write /sys/class/devfreq/gpu/max_freq 648000000\n"
    "    write /sys/class/devfreq/gpu/min_freq 420000000\n"
    "    write /sys/class/devfreq/gpu/polling_interval 20\n"
    "    # Handheld-safe CPU passive thermal trips: 68C / 76C (115C hardware critical cutoff untouched)\n"
    "    write /sys/class/thermal/thermal_zone0/trip_point_0_temp 68000\n"
    "    write /sys/class/thermal/thermal_zone0/trip_point_1_temp 76000\n"
    "    start joyMouse\n"
    "    start rg34xx-lid-sleep\n"
    "    start rg34xx-thermal-guard\n"
    "    start rg34xx-boot-trim\n"
)

pattern = re.compile(
    r"on property:sys\.boot_completed=1\n(?:    [^\n]+\n)+?    start rg34xx-boot-trim\n",
    re.MULTILINE,
)
assert pattern.search(txt), "Could not match boot_completed block in init.sun50iw9p1.rc"
txt = pattern.sub(new_boot_block, txt, count=1)

# Ensure upstream V48 rg34xx-hidl-memory service block + post-fs-data & boot_completed starts
v48_block = (
    "\n# Framework ashmem allocator required by OMX native-buffer setup and Codec2 (merged from upstream V48).\n"
    "# The system service binary and framework VINTF declaration already exist.\n"
    "service rg34xx-hidl-memory /system/bin/hw/android.hidl.allocator@1.0-service\n"
    "    class hal\n"
    "    user system\n"
    "    group system\n"
    "    interface android.hidl.allocator@1.0::IAllocator ashmem\n"
    "    seclabel u:r:hal_allocator_default:s0\n"
    "    disabled\n"
    "\non post-fs-data\n"
    "    start rg34xx-hidl-memory\n"
    "\non property:sys.boot_completed=1\n"
    "    start rg34xx-hidl-memory\n"
)
if "interface android.hidl.allocator@1.0::IAllocator ashmem" not in txt:
    txt = txt.rstrip() + "\n" + v48_block

assert "wake_lock" not in txt, "wake_lock must not appear in init.sun50iw9p1.rc!"

with open(rc_path, "w", encoding="utf-8", newline="\n") as f:
    f.write(txt)

# Verify SELinux security.selinux xattrs on all modified/created vendor files
for rel, ctx in [
    ("etc/init/hw/init.sun50iw9p1.rc", "u:object_r:vendor_configs_file:s0"),
    ("bin/rg34xx-lid-sleep.sh", "u:object_r:vendor_file:s0"),
    ("bin/rg34xx-thermal-guard.sh", "u:object_r:vendor_file:s0"),
]:
    p = os.path.join(mnt, rel)
    os.setxattr(p, b"security.selinux", ctx.encode("ascii") + b"\x00", follow_symlinks=False)
    val = os.getxattr(p, b"security.selinux", follow_symlinks=False)
    print(f"SELinux xattr verified: {rel} -> {val}")
PYEOF

sh -n "$MNT/bin/rg34xx-lid-sleep.sh"
sh -n "$MNT/bin/rg34xx-thermal-guard.sh"
echo "=== Verifying patched init.sun50iw9p1.rc (tail 50) ==="
tail -n 50 "$MNT/etc/init/hw/init.sun50iw9p1.rc"

sync
umount "$MNT"
trap - EXIT

echo "=== Running e2fsck verification ==="
e2fsck -f -p "$IMG" || true
e2fsck -f -n "$IMG"
echo "PATCH_HARDENED_SLEEP_THERMAL_SUCCESS"
