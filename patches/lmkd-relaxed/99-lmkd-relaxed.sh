#!/system/bin/sh
# Relax Android 11 lmkd PSI/thrashing thresholds so foreground games are not killed prematurely
resetprop ro.lmk.psi_partial_stall_ms 200
resetprop ro.lmk.psi_complete_stall_ms 1200
resetprop ro.lmk.thrashing_limit 80
resetprop ro.lmk.thrashing_limit_decay 25
resetprop ro.lmk.swap_free_low_percentage 10
resetprop ro.lmk.kill_timeout_ms 500
resetprop ro.lmk.kill_heaviest_task true
