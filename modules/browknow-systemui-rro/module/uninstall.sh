#!/system/bin/sh
# Restores system defaults when uninstalling BrowKnow SystemUI Overlay
settings delete global disable_window_blurs 2>/dev/null
settings delete secure theme_customization_overlay_packages 2>/dev/null
rm -rf /data/adb/browknow
