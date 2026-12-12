#!/system/bin/sh
# Re-enable all packages disabled by debloat-rg34xxsp.sh

PKGS="
com.google.android.syncadapters.calendar
com.google.android.syncadapters.contacts
com.android.gallery3d
org.andr36oid.rgblights
org.andr36oid.statuslight
org.andr36oid.emmc
org.andr36oid.cardcheck
"

for p in $PKGS; do
  pm enable "$p" >/dev/null 2>&1 || true
done
