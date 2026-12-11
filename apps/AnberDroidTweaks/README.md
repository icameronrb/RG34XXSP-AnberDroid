# AnberDroid Tweaks

Controller-friendly Android system and kernel tuning utility built specifically for **AnberDroid** on the **Anbernic RG34XX SP** (Allwinner H700, 4× Cortex-A53, ARM Mali-G31 MP2, 1 GB RAM, 720×480 3:2 landscape display).

> **Disclaimer:** Use at your own risk. Modifying CPU/GPU frequencies, governors, memory/ZRAM parameters, or storage I/O settings can cause overheating, instability, or data loss. The developer (`icameronrb` / AnberDroid) is **not responsible** for any devices being damaged because of kernel tweaks.

## Features
- **Quick Presets:** `Max Perf`, `Balanced`, and `Battery`
- **Magisk Boot Persistence:** `Boot: ON/OFF` toggle writes/removes `/data/adb/service.d/99-anberdroid-tweaks.sh`
- **GPU (Mali-G31 MP2):** Min/Max frequency (`420`–`648 MHz`), polling interval (`10`–`100 ms`)
- **CPU (4× Cortex-A53):** Governor (`performance`, `schedutil`, `interactive`, `ondemand`, `conservative`, `powersave`), Min/Max frequency (`480`–`1512 MHz`), online cores (`1`–`4`), CPU deep idle (`state1`)
- **Memory & ZRAM:** `vm.swappiness`, `vm.vfs_cache_pressure`, `vm.page-cluster`, SD swapfile toggle
- **Storage I/O (`mmcblk*`):** I/O scheduler (`noop`, `deadline`, `cfq`) and `read_ahead_kb` (`64`–`1024 KB`)
- **Android UI:** System animation scale (`0x`, `0.5x`, `1x`)

## Requirements
- AnberDroid (or rooted Android 11+ on RG34XX SP) with **Magisk** root access.

## Building
Requires Android SDK (`build-tools/36.0.0`, `platforms/android-35`) and JDK 11+:
```bash
./build.sh
```
