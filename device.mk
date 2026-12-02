#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

DEVICE_PATH := device/samsung/v1awifi_mainline
PRODUCT_USE_DYNAMIC_PARTITIONS := true

# Bring-up
TARGET_SUPPORTS_SUSPEND := false

# Audio HAL: mainline AIDL (ALSA UCM); profiles installed below
TARGET_AUDIO_HAL := mainline
TARGET_AUDIO_MAINLINE_UCM_PROFILES := none

# Inherit from mainline/exynos542x-common
$(call inherit-product, device/mainline/exynos542x-common/mainline_exynos542x-common.mk)

# AAPT / display: 2560x1600, 12.2" tablet
PRODUCT_CHARACTERISTICS := tablet
PRODUCT_AAPT_CONFIG := normal large xlarge
PRODUCT_AAPT_PREF_CONFIG := xhdpi
TARGET_SCREEN_HEIGHT := 1600
TARGET_SCREEN_WIDTH := 2560

# Dalvik heap (3 GiB RAM)
$(call inherit-product, frameworks/native/build/tablet-10in-xhdpi-2048-dalvik-heap.mk)

# Fstab: first stage mount from the boot ramdisk (boot header v1)
PRODUCT_COPY_FILES += \
    $(DEVICE_PATH)/fstab/fstab.v1awifi:$(TARGET_COPY_OUT_VENDOR)/etc/fstab.v1awifi \
    $(DEVICE_PATH)/fstab/fstab.v1awifi:$(TARGET_COPY_OUT_RAMDISK)/fstab.v1awifi \
    $(DEVICE_PATH)/init/init.v1awifi.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.v1awifi.rc \
    $(DEVICE_PATH)/init/ueventd.v1awifi.rc:$(TARGET_COPY_OUT_VENDOR)/etc/ueventd.v1awifi.rc

# Hardware keys: home (gpio), back/menu (maXTouch touchbuttons), volume
DEVICE_PACKAGE_OVERLAYS += \
    $(DEVICE_PATH)/overlays/overlay

PRODUCT_COPY_FILES += \
    $(DEVICE_PATH)/keylayout/gpio-keys.kl:$(TARGET_COPY_OUT_VENDOR)/usr/keylayout/gpio-keys.kl

# MFC v7 firmware (linux-firmware). Without it s5p-mfc probe sits in the
# 60 s sysfs firmware fallback and blocks init (modules.load.normal).
PRODUCT_COPY_FILES += \
    $(DEVICE_PATH)/firmware/s5p-mfc-v7.fw:$(TARGET_COPY_OUT_VENDOR)/firmware/s5p-mfc-v7.fw

# Wi-Fi: upstream Cypress BCM4354 firmware + CLM (linux-firmware)
PRODUCT_PACKAGES += \
    linux_firmware_cypress-bcm4354

# Wi-Fi (BCM4354 A1, brcmfmac) and Bluetooth (BCM4354/BCM4350C0 patch RAM)
# firmware from stock P900XXS0BPL2 (/system/etc/wifi, /system/vendor/firmware)
PRODUCT_COPY_FILES += \
    $(DEVICE_PATH)/firmware/brcm/brcmfmac4354-sdio.txt:$(TARGET_COPY_OUT_VENDOR)/firmware/brcm/brcmfmac4354-sdio.txt \
    $(DEVICE_PATH)/firmware/brcm/BCM4354.hcd:$(TARGET_COPY_OUT_VENDOR)/firmware/brcm/BCM4354.hcd

# Audio: mainline AIDL HAL (ALSA UCM), WM5102 card V1A-WM5102 (ALSA driver name)
PRODUCT_PACKAGES += \
    alsa-ucm-conf-files-codecs_wm5102
PRODUCT_COPY_FILES += \
    $(DEVICE_PATH)/audio/ucm2/conf.d/V1A-WM5102/V1A-WM5102.conf:$(TARGET_COPY_OUT_VENDOR)/etc/alsa/ucm2/conf.d/V1A-WM5102/V1A-WM5102.conf \
    $(DEVICE_PATH)/audio/ucm2/Samsung/v1a-wm5102/HiFi.conf:$(TARGET_COPY_OUT_VENDOR)/etc/alsa/ucm2/Samsung/v1a-wm5102/HiFi.conf

# Sensors: real IIO/input sensors only (the mainline HAL adds mock ones by default)
PRODUCT_VENDOR_PROPERTIES += \
    vendor.sensors.backends=iio,input

# Permissions: tablet feature set (app widgets, touchscreen, ...)
PRODUCT_COPY_FILES += \
    frameworks/native/data/etc/tablet_core_hardware.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/tablet_core_hardware.xml

# APEX: ship uncompressed (no capex decompression to /data on first boot)
PRODUCT_COMPRESSED_APEX := false

# Kernel modules
PRODUCT_PACKAGES += \
    modules.load.normal

# Soong namespaces
PRODUCT_SOONG_NAMESPACES += \
    $(DEVICE_PATH) \
    kernel/mainline/configs
