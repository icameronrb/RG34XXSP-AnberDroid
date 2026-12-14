# AnberDroid Tweaks (v1.1.0)

Controller-friendly Android system and kernel tuning utility built specifically for **AnberDroid** on the **Anbernic RG34XX SP** (Allwinner H700, 4× Cortex-A53, ARM Mali-G31 MP2, 1 GB RAM, 720×480 3:2 landscape display).

> **Disclaimer:** Use at your own risk. Modifying CPU/GPU frequencies, thermal throttle limits, governors, memory/ZRAM parameters, or storage I/O settings can cause overheating, instability, or data loss. The developer (`icameronrb` / AnberDroid) is **not responsible** for any devices being damaged because of kernel tweaks.

## Features
- **Quick Presets & Persistence:** `Max Perf`, `Balanced`, and `Battery` presets + `Boot: ON/OFF` Magisk persistence (`/data/adb/service.d/99-anberdroid-tweaks.sh`)
- **Live Telemetry:** Real-time CPU/GPU frequencies, CPU/GPU/DDR/Battery temperatures, Free RAM, and ZRAM usage/ratio
- **GPU (Mali-G31 MP2):** Min/Max frequency (`420`–`648 MHz`), polling interval (`10`–`100 ms`)
- **CPU & Thermals:** Governor (`performance`, `schedutil`, `interactive`, `ondemand`, `conservative`, `powersave`), Min/Max frequency (`480`–`1512 MHz`), online cores (`1`–`4`), CPU deep idle (`state1`), and Thermal Throttle Limits (`60/70°C` up to `75/85°C`)
- **Memory, ZRAM & RAM Expansion (merged):**
  - ZRAM Size (`Off`, `512 MB`, `1024 MB`, `1536 MB`, `2048 MB`) & Compression (`lz4`, `lzo`, `deflate`)
  - SD Memory Extension Swapfile (`Off`, `512 MB`, `1024 MB`, `2048 MB`)
  - `vm.swappiness`, `vm.min_free_kbytes`, `vm.vfs_cache_pressure`, `vm.page-cluster`
- **Storage I/O (`mmcblk*`):** I/O scheduler (`noop`, `deadline`, `cfq`), `read_ahead_kb` (`64`–`1024 KB`), SD Dirty Ratio / Background Ratio, and SD Queue Overhead (`iostats` / `add_random` off)
- **Gaming & Services:** One-tap **Free RAM / Boost Now** (`am kill-all` + `compact_memory` + `drop_caches`) and **Play Store / GMS ON-OFF** toggle
- **Android UI & Diagnostics:** System animation scale (`0x`, `0.5x`, `1x`), Kernel Log Level (`printk` `3`/`4`/`7`), and read-only status checks for `vendor.keymint-default` and `rg34xx-power-usb-report`

## Requirements
- AnberDroid (or rooted Android 11+ on RG34XX SP) with **Magisk** root access.

## Building
Requires Android SDK (`build-tools/36.0.0`, `platforms/android-35`) and JDK 11+:
```bash
./build.sh
```
