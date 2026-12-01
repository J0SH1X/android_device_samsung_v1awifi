# Agents must read this before touching the tree

**TL;DR:** Samsung Galaxy Note Pro 12.2 Wi-Fi SM-P900 (Exynos5420, 32-bit
userspace) on a mainline kernel, booted by lk2nd.

## Hard rules

| Rule | Why |
|------|-----|
| Keep lk2nd's `boot` (BOOT + 1 MiB) zeroed; start images with `fastboot boot` | lk2nd then always stays in fastboot; BOOT (8 MiB) is too small for boot.img |
| Do not touch `BOOT`'s first MiB except to update lk2nd | sboot loads lk2nd's boot image from there |
| Do not change the PIT without asking | `mmcblk0pN` numbers would shift |
| Never touch `EFS` | calibration data |

## Reference paths

| What | Path |
|------|------|
| SoC common | `device/mainline/exynos542x-common` (on `device/mainline/exynos-common`) |
| Kernel | `kernel/mainline/exynos5-mainline` (branch `v1awifi`) |
| Sister device | `device/samsung/n7000_mainline` |
