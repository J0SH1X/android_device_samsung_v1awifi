#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

DEVICE_PATH := device/samsung/v1awifi_mainline
PRODUCT_USE_DYNAMIC_PARTITIONS := true

# Bring-up
TARGET_AUDIO_HAL := default-aidl
TARGET_SUPPORTS_SUSPEND := false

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
    $(DEVICE_PATH)/init/init.v1awifi.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.v1awifi.rc

# Hardware keys: home (gpio), back/menu (maXTouch touchbuttons), volume
DEVICE_PACKAGE_OVERLAYS += \
    $(DEVICE_PATH)/overlays/overlay

PRODUCT_COPY_FILES += \
    $(DEVICE_PATH)/keylayout/gpio-keys.kl:$(TARGET_COPY_OUT_VENDOR)/usr/keylayout/gpio-keys.kl

# APEX: ship uncompressed (no capex decompression to /data on first boot)
PRODUCT_COMPRESSED_APEX := false

# Kernel modules
PRODUCT_PACKAGES += \
    modules.load.normal

# Soong namespaces
PRODUCT_SOONG_NAMESPACES += \
    $(DEVICE_PATH) \
    kernel/mainline/configs
