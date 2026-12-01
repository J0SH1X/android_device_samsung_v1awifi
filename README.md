# Samsung Galaxy Note Pro 12.2 Wi-Fi (SM-P900, v1awifi), mainline

**TL;DR:** Exynos5420 tablet on the mainline kernel
(`kernel/mainline/exynos5-mainline`, exynos5-mainline `exynos5/6.18.63` +
patches), booted by lk2nd, Wi-Fi only (no telephony).  Builds on
`device/mainline/exynos542x-common`.

| Item | Value |
|------|-------|
| Lunch | `lineage_v1awifi_mainline-userdebug` |
| DTB | `samsung/exynos5420-v1a-wifi.dtb` |
| super | `SYSTEM` (2376 MiB) |
| Boot | lk2nd in `BOOT`'s first MiB; boot/recovery via `fastboot boot` |
