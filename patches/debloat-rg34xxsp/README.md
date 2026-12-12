# AnberDroid RG34XX SP Background Debloat Patch

Reduces boot-time RAM spikes, ANRs, and `am_proc_died` thrashing on the 1 GB RAM Anbernic RG34XX SP by disabling unused sync adapters and hardware-irrelevant clone apps.

## Packages Disabled
- `com.google.android.syncadapters.calendar` — Google Calendar sync
- `com.google.android.syncadapters.contacts` — Google Contacts sync
- `com.android.gallery3d` — Gallery/Camera boot receiver (observed ANR'ing on boot)
- `org.andr36oid.rgblights` — RGB stick LED app (RG34XX SP has no RGB LED sticks)
- `org.andr36oid.statuslight` — Clone status LED app
- `org.andr36oid.emmc` — Built-in eMMC probe (RG34XX SP boots from TF1 microSD)
- `org.andr36oid.cardcheck` — Background card-check app

*(Leaves `org.lineageos.lineageparts`, controller/audio apps, Settings, and launchers untouched.)*

## Integrating Into Future Builds
- **First-boot / Magisk script:** Install `debloat-rg34xxsp.sh` to `/data/adb/service.d/98-debloat-rg34xxsp.sh` (or call it once after `sys.boot_completed=1` from an `init` service) with `chmod 755`.
- **Direct image build:** Exclude the APKs listed in `disabled-packages.txt` when assembling `system`/`product`/`vendor` images.

## Rollback
Run `enable-all.sh` as root (or `adb shell pm enable <package_name>` for individual packages).
