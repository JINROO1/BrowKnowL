#!/system/bin/sh
SKIPUNZIP=0
ui_print "*********************************************"
ui_print "  BrowKnow SystemUI RRO Overlay v1.0"
ui_print "  Android 12-16 (Magisk / KernelSU / APatch)"
ui_print "*********************************************"

if [ "$API" -lt 31 ]; then
  abort "! Se requiere Android 12 (API 31) o superior. API detectada: $API"
fi

ui_print "- Instalando overlay en /system/product/overlay/"
mkdir -p "$MODPATH/system/product/overlay"
mkdir -p /data/adb/browknow

set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755
set_perm "$MODPATH/system/product/overlay/BrowKnowSystemUIOverlay.apk" 0 0 0644

ui_print "- Listo. Reinicia el dispositivo para activar el RRO de SystemUI."
ui_print "- Las preferencias de Monet, blur y tiles se aplicaran al arrancar."
