#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

# Wi-Fi only tablet (Exynos5420, 3 GiB RAM, 32-bit userspace): no telephony
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base.mk)
$(call inherit-product, vendor/lineage/config/common_full_tablet_wifionly.mk)

# Inherit from device
$(call inherit-product, device/samsung/v1awifi_mainline/device.mk)

PRODUCT_NAME := lineage_v1awifi_mainline
PRODUCT_DEVICE := v1awifi_mainline
PRODUCT_BRAND := samsung
PRODUCT_MANUFACTURER := samsung
PRODUCT_MODEL := SM-P900
PRODUCT_CHARACTERISTICS := tablet
