"""Catálogos extensibles: switches y controladores. Añadir una entrada basta para soportar otro modelo."""
SWITCHES = {
    "mx": dict(name="Cherry MX compatible", body=15.6, cutout=14.0, pitch=19.05,
               pins=[(-3.81, 2.54), (2.54, 5.08)], pin_hole=2.0, notch_depth=3.5, notch_w=5.0),
}

# length (eje largo), width, pcb_t, top_h (altura sobre PCB), bottom_h (pines/soldaduras bajo PCB)
CONTROLLERS = {
    "esp32_devkit_v1_30": dict(name="ESP32 DevKit V1 (30 pines)", length=51.5, width=28.5, pcb_t=1.6,
                               top_h=5.0, bottom_h=2.5, usb=(12.0, 7.0), hole_inset=None),
    "esp32_devkitc_v4": dict(name="ESP32-DevKitC V4", length=54.4, width=27.9, pcb_t=1.6,
                             top_h=5.0, bottom_h=2.5, usb=(12.0, 7.0), hole_inset=None),
    "esp32_s3_devkitc_1": dict(name="ESP32-S3-DevKitC-1", length=69.6, width=25.4, pcb_t=1.6,
                               top_h=5.0, bottom_h=2.5, usb=(12.0, 7.0), hole_inset=None),
    "custom": dict(name="Personalizado", length=50.0, width=25.0, pcb_t=1.6,
                   top_h=5.0, bottom_h=2.5, usb=(12.0, 7.0), hole_inset=None),
}
