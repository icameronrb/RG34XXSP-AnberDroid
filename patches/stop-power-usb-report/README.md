# Disable Leftover `rg34xx-power-usb-report` Diagnostic

## Why Remove It
`/vendor/bin/rg34xx-power-usb-report.sh` is a leftover development diagnostic script (`RG30_DIAG`, writing to `/data/local/tmp/rg34xx-power-usb-v30.log`). On every boot it runs for 4–5 minutes:
- `timeout 300 getevent -lt` continuously in the background
- `settings get global power_button_long_press` every 10 seconds (24 iterations)
- `dumpsys window policy` and device-tree dumps

Its only functional action is ensuring `power_button_long_press` is `1` (already persisted in Android settings). Removing it reduces boot-time CPU/RAM churn and prevents `eventpoll`/`NETLINK` activity from aborting early sleep.

## Permanent Fix for Future Builds
```bash
python3 apply_power_usb_report_fix.py /path/to/vendor_root
```
This scans `vendor_root/etc/init/*.rc`, backs up any matching file to `.rc.orig`, and comments out `start rg34xx-power-usb-report`.

## Existing Device Workaround (No `/vendor` Modification)
Copy `99-stop-power-usb-report.sh` to `/data/adb/service.d/99-stop-power-usb-report.sh` (`chmod 755`).
