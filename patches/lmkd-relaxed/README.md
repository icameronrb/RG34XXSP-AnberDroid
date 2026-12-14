# AnberDroid Relaxed `lmkd` Thresholds (1 GB RAM + ZRAM)

On `ro.config.low_ram=true` builds, Android 11's `lmkd` defaults (`psi_partial_stall_ms=70`, `thrashing_limit=30`, `swap_free_low_percentage=20`) are very aggressive and can kill foreground games or launchers during brief loading/ZRAM compression spikes.

## Tuned Properties
- `ro.lmk.psi_partial_stall_ms=200`
- `ro.lmk.psi_complete_stall_ms=1200`
- `ro.lmk.thrashing_limit=80`
- `ro.lmk.thrashing_limit_decay=25`
- `ro.lmk.swap_free_low_percentage=10`
- `ro.lmk.kill_timeout_ms=500`
- `ro.lmk.kill_heaviest_task=true`

## Integrating Into Future Builds
Apply directly to `vendor/build.prop` (or `product/etc/build.prop`) before repacking:
```bash
python3 apply_lmkd_props.py /path/to/vendor/build.prop
```

## Existing Device Workaround (Magisk)
Copy `99-lmkd-relaxed.sh` to `/data/adb/post-fs-data.d/99-lmkd-relaxed.sh` (`chmod 755`).
