#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# Samsung Galaxy Note Pro 12.2 Wi-Fi (SM-P900, v1awifi), mainline kernel,
# booted by lk2nd:
#   BOOT partition     = lk2nd boot image (first 1 MiB) + boot.img ("boot")
#   RECOVERY partition = recovery.img
# Until the PIT gets a bigger BOOT/RECOVERY (8 / 19 MiB), boot and recovery
# images are started with `fastboot boot` from lk2nd; "boot" stays zeroed.
#

DEVICE_PATH := device/samsung/v1awifi_mainline
TARGET_INITIAL_BRINGUP := true

# Inherit from mainline/exynos542x-common
include device/mainline/exynos542x-common/BoardConfigMainlineExynos542xCommon.mk

# A/B
AB_OTA_UPDATER := false

# Bootloader (lk2nd): boot.img = lk2nd (1 MiB) + mkbootimg image, see mkbootimg.mk
BOARD_CUSTOM_BOOTIMG := true
BOARD_CUSTOM_BOOTIMG_MK := $(DEVICE_PATH)/mkbootimg.mk
TARGET_BOOTLOADER_BOARD_NAME := v1awifi
TARGET_NO_RADIOIMAGE := true

# Boot parameters
BOARD_KERNEL_CMDLINE := \
    $(MAINLINE_COMMON_ANDROIDBOOT_PARAMS) \
    $(MAINLINE_COMMON_KERNEL_PARAMS) \
    $(MAINLINE_EXYNOS_KERNEL_PARAMS) \
    androidboot.hardware=v1awifi \
    androidboot.super_partition=SYSTEM \
    androidboot.verifiedbootstate=orange

# Display: 2560x1600, 12.2"
TARGET_SCREEN_DENSITY := 320

# Filesystem
TARGET_USERIMAGES_USE_EXT4 := true
TARGET_USERIMAGES_USE_F2FS := true
BOARD_FLASH_BLOCK_SIZE := 4096

# Kernel
TARGET_KERNEL_SOURCE := kernel/mainline/exynos5-mainline
BOARD_KERNEL_APPEND_DTBS := samsung/exynos5420-v1a-wifi.dtb
TARGET_KERNEL_CONFIG_EXT += \
    $(DEVICE_PATH)/kconfigs/v1awifi.config

# Kernel modules: storage, display, touch, keys and USB are built in, so
# nothing has to load early.  The rest loads late from modules.load.normal;
# firmware-requesting drivers are blocklisted for ueventd.
BOARD_VENDOR_KERNEL_MODULES_LOAD := \
    $(strip $(shell cat $(DEVICE_PATH)/modprobe/modules.load.basic))
BOARD_RECOVERY_RAMDISK_KERNEL_MODULES_LOAD := \
    $(BOARD_VENDOR_KERNEL_MODULES_LOAD)
RECOVERY_KERNEL_MODULES := \
    $(strip $(shell cat $(DEVICE_PATH)/modprobe/modules.include_dep.basic)) \
    $(BOARD_RECOVERY_RAMDISK_KERNEL_MODULES_LOAD)
BOARD_VENDOR_KERNEL_MODULES_BLOCKLIST_FILE := $(DEVICE_PATH)/modprobe/modules.blocklist
TARGET_AUTO_COLLECT_KERNEL_MODULE_DEPS := true

# OTA
TARGET_OTA_ASSERT_DEVICE := v1awifi,SM-P900,v1awifi_mainline

# Partitions (SM-P900 GPT as named by Samsung's PIT)
#   boot      = BOOT (8 MiB): lk2nd + boot image (mkbootimg.mk)
#   recovery  = RECOVERY (19 MiB)
#   super     = SYSTEM (2376 MiB), single block device
#   metadata  = HIDDEN (20 MiB Samsung preload, unused by custom ROMs)
#   userdata  = USERDATA, cache = CACHE, misc = OTA (1 MiB)
# Image size limits are build-time only while boot/recovery images are
# started with `fastboot boot` (the physical partitions are too small).
BOARD_BOOTIMAGE_PARTITION_SIZE := 67108864
BOARD_RECOVERYIMAGE_PARTITION_SIZE := 67108864
BOARD_CACHEIMAGE_PARTITION_SIZE := 209715200
BOARD_CACHEIMAGE_FILE_SYSTEM_TYPE := ext4

BOARD_SUPER_PARTITION_METADATA_DEVICE := SYSTEM
BOARD_SUPER_PARTITION_BLOCK_DEVICES := SYSTEM
BOARD_SUPER_PARTITION_SYSTEM_DEVICE_SIZE := 2491416576
BOARD_SUPER_PARTITION_SIZE := 2491416576
BOARD_SUPER_PARTITION_GROUPS := v1awifi_dynamic_partitions
BOARD_V1AWIFI_DYNAMIC_PARTITIONS_SIZE := 2487222272
BOARD_V1AWIFI_DYNAMIC_PARTITIONS_PARTITION_LIST := system vendor product system_ext

BOARD_USES_METADATA_PARTITION := true

BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_VENDORIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_PRODUCTIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_SYSTEM_EXTIMAGE_FILE_SYSTEM_TYPE := ext4
TARGET_COPY_OUT_VENDOR := vendor
TARGET_COPY_OUT_PRODUCT := product
TARGET_COPY_OUT_SYSTEM_EXT := system_ext

# Recovery
TARGET_RECOVERY_FSTAB := $(DEVICE_PATH)/fstab/fstab.v1awifi

# VINTF
DEVICE_MANIFEST_FILE := \
    $(DEVICE_PATH)/vintf/manifest.xml

# Properties
TARGET_SYSTEM_PROP += $(DEVICE_PATH)/system.prop
TARGET_VENDOR_PROP += $(DEVICE_PATH)/vendor.prop
TARGET_PRODUCT_PROP += $(DEVICE_PATH)/product.prop
