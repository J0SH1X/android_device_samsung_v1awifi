#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# Physical BOOT partition (= /boot):
#   0..1M  lk2nd boot image (Samsung sboot loads it from the start of BOOT)
#   1M..   mkbootimg boot image (lk2nd's "boot")
# recovery.img is a plain mkbootimg image for the RECOVERY partition.
#

ifneq ($(INSTALLED_LK2NDIMAGE_TARGET),)
MKBOOTIMG_LK2ND_IMAGE_PATH := $(INSTALLED_LK2NDIMAGE_TARGET)
else
MKBOOTIMG_LK2ND_IMAGE_PATH := $(DEVICE_PATH)/prebuilts/lk2nd-v1awifi.img
endif

TARGET_LK2ND_BOOTIMG_OFFSET := 1048576

# $(1): output image, $(2): mkbootimg image, $(3): lk2nd image
define build-lk2nd-boot-image
	cp $(3) $(1)
	$(call assert-max-image-size,$(1),$(TARGET_LK2ND_BOOTIMG_OFFSET))
	lk2nd_size=$$(stat -c%s $(1)); \
	dd if=/dev/zero bs=1 count=$$(expr $(TARGET_LK2ND_BOOTIMG_OFFSET) - $$lk2nd_size) 2>/dev/null >> $(1)
	cat $(2) >> $(1)
endef

$(foreach b,$(INSTALLED_BOOTIMAGE_TARGET), $(eval $(call add-dependency,$(b),$(call bootimage-to-kernel,$(b)))))

$(INSTALLED_BOOTIMAGE_TARGET): $(MKBOOTIMG) $(INTERNAL_BOOTIMAGE_FILES) $(BOOTIMAGE_EXTRA_DEPS) $(MKBOOTIMG_LK2ND_IMAGE_PATH)
	$(call pretty,"Target boot image with lk2nd: $@")
	$(MKBOOTIMG) --kernel $(call bootimage-to-kernel,$@) $(INTERNAL_BOOTIMAGE_ARGS) $(INTERNAL_MKBOOTIMG_VERSION_ARGS) $(BOARD_MKBOOTIMG_ARGS) --output $@.mkbootimg
	$(call build-lk2nd-boot-image,$@,$@.mkbootimg,$(MKBOOTIMG_LK2ND_IMAGE_PATH))
	$(call assert-max-image-size,$@,$(call get-bootimage-partition-size,$@,boot))

$(INSTALLED_RECOVERYIMAGE_TARGET): $(recoveryimage-deps) $(RECOVERYIMAGE_EXTRA_DEPS)
	$(call pretty,"Target recovery image: $@")
	$(call build-recoveryimage-target,$@,$(recovery_kernel))
