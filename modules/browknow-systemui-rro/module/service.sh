#!/system/bin/sh
# BrowKnow SystemUI Overlay - Boot persistence script
# Waits for Android boot completion, then re-applies persisted settings if present.
while [ "$(getprop sys.boot_completed)" != "1" ]; do
  sleep 2
done
sleep 3

CONF="/data/adb/browknow/systemui.conf"
if [ -f "$CONF" ]; then
  # shellcheck disable=SC1090
  . "$CONF"
  [ -n "$QS_TILES" ] && settings put secure sysui_qs_tiles "$QS_TILES"
  [ -n "$ICON_BLACKLIST" ] && settings put secure icon_blacklist "$ICON_BLACKLIST"
  [ -n "$DISABLE_BLURS" ] && settings put global disable_window_blurs "$DISABLE_BLURS"
  [ -n "$MONET_JSON" ] && settings put secure theme_customization_overlay_packages "$MONET_JSON"
fi
