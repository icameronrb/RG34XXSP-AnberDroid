#!/system/bin/sh
# Disable unused background apps and clone utilities on AnberDroid (RG34XX SP).
# Safe to run on first boot or as a Magisk /data/adb/service.d/ script.

PKGS="
com.google.android.syncadapters.calendar
com.google.android.syncadapters.contacts
com.android.gallery3d
org.andr36oid.rgblights
org.andr36oid.statuslight
org.andr36oid.emmc
org.andr36oid.cardcheck
"

# Wait until package manager is ready during early boot
i=0
while [ "$i" -lt 30 ]; do
  pm list packages android >/dev/null 2>&1 && break
  sleep 2
  i=$((i + 1))
done

for p in $PKGS; do
  if pm list packages "$p" 2>/dev/null | grep -qx "package:$p"; then
    pm disable-user --user 0 "$p" >/dev/null 2>&1 || true
    am force-stop "$p" >/dev/null 2>&1 || true
  fi
done
