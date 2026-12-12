#!/system/bin/sh
# Stop incompatible Android 12 donor keymint-service crash loop (keymaster-3-0 handles Android 11)
stop vendor.keymint-default
