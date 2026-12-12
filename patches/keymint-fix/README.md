# AnberDroid KeyMint Crash-Loop Fix (Build 108 / 112+)

## Root Cause
The donor vendor partition includes `/vendor/etc/init/android.hardware.security.keymint-service.rc` (from Android 12 / VNDK 31), which launches `vendor.keymint-default` in `class early_hal` with no `interface` declaration and no VINTF manifest entry.

On Android 11 (SDK 30), `/system/lib64/libbinder_ndk.so` does not export `AParcel_markSensitive@LIBBINDER_NDK31`, so `android.hardware.security.keymint-service` fails to link and `init` restarts it every 5 seconds indefinitely. Meanwhile, Android 11's `vendor.keymaster-3-0` is already running and handles keystore duties.

## Permanent Fix for Future Firmware Builds
Apply this during vendor image build/staging before repacking `vendor`:

```bash
python3 apply_keymint_fix.py /path/to/vendor_root
```

This backs up `etc/init/android.hardware.security.keymint-service.rc` to `.orig` (if not already backed up) and ensures `disabled` is set on `service vendor.keymint-default`, while preserving ownership/permissions.

You can also replace the file directly with the included `android.hardware.security.keymint-service.rc` (`chmod 0644`, `chown root:root`, SELinux label matching existing `vendor_configs_file` / `u:object_r:vendor_configs_file:s0`).

## Existing Device Workaround (No `/vendor` Modification)
Install `99-stop-keymint.sh` to `/data/adb/service.d/99-stop-keymint.sh` (`chmod 755`) via Magisk to run `stop vendor.keymint-default` on every boot.
