# AnberDroid for Anbernic RG34XX SP

![AnberDroid logo](assets/branding/anberdroid-logo.jpeg)




**AnberDroid** is an experimental community Android 11 port for the **Anbernic RG34XX SP (Allwinner H700)**, with Daijishō as the initial launcher. It builds on Andr36oid and other upstream projects credited below.

This is standard Android 11. The current development build uses the existing Linux 4.9.170 kernel with device-specific adaptations.

## Downloads and release status

**[Browse releases and installation instructions](https://github.com/icameronrb/RG34XXSP-AnberDroid/releases)**

The repository has been renamed to AnberDroid. Older release filenames still contain Andr36oid; those files have not been rebuilt simply by renaming the project.

- **[v43 complete image](https://github.com/icameronrb/RG34XXSP-AnberDroid/releases/tag/v43):** the previously published full Android 11 image.
- **[v48 video-playback patch](https://github.com/icameronrb/RG34XXSP-AnberDroid/releases/tag/v48-video-patch):** a vendor-only patch for the original v43 image. Follow its compatibility checks and instructions.
- **New AnberDroid build:** development and device testing are in progress. The combined build with root, ZRAM controls, updated branding and the updater has **not yet been published**. The older downloads do not contain every feature described below.

Use each release's own instructions and checksums. A partition patch or APK is not a complete bootable SD-card image.

## New AnberDroid development features

| Feature | Current status |
| --- | --- |
| RAM Expansion 2.0 | Working ZRAM with adjustable presets; 2 GiB logical LZ4 ZRAM tested on the development handheld. |
| Optional SD-backed swap | Available as an experimental option; disabled in the current configuration to avoid additional SD writes. |
| Magisk root | Integrated and tested with an Android app root request. Apps require approval through Magisk. |
| RetroArch controller fix | Tested live; a built-in controller profile and persistent setup are prepared for the next build. |
| Video playback fix | Allocator service starts automatically on the tested firmware; hardware-decoded 720p AVC playback verified. |
| YouTube TV volume fix | Companion accessibility service tested with the handheld's physical volume buttons. |
| AnberDroid branding and quick start | Updated apps installed and checked on the device, with an RG34XX SP-specific guide and About console labels. |
| Settings cleanup | Unused USB mode beta entry disabled on the test device; permanent startup configuration remains part of build integration. |
| AnberDroid Updater | Installed and successfully checks this repository. Signed update packaging is implemented; installation and recovery testing remain before release. |

These results describe the development handheld and prepared changes, not a completed public release or a guarantee for every hardware revision.

### RAM Expansion 2.0: how ZRAM works

ZRAM stores compressed memory pages in physical RAM. A **2 GiB ZRAM setting is a logical capacity**, not 2 GiB of additional physical RAM. Actual memory savings depend on compression, workload and CPU overhead.

The control app supports logical presets from **256 MiB to 2 GiB** in the current implementation. The 2 GiB preset has booted and worked under light use on the tested 1 GB handheld; sustained heavy-load validation is still pending. Larger settings are not automatically faster or more stable.

SD-backed swap is separate from ZRAM. It uses card storage and creates additional writes; it is optional and currently off. ZRAM alone does not write swapped pages to the SD card.

### Root access

The development build includes Magisk and its manager app so Android apps can request root. Review requests in Magisk's Superuser section and grant access only to apps you intend to trust.

Root requests have been tested. Magisk still reports a preinit-related environment warning, and general module compatibility has not been established. This is being checked before the first updater-enabled release.

### AnberDroid Updater and RC1 checkpoint

The hardware-tested development checkpoint is **Android 11 RC1 Build 106**, with sanitized vendor, **recovery v22**, **Magisk 30.7**, and **updater v9**. The private signed 105-to-106 OTA installed and booted successfully. Rollback was verified, the completed 106 transaction was archived, and the legacy finalization guard was removed. Unattended boot-only v9 finalization still needs independent verification.

A **complete fresh-install RC1 image candidate** has now been assembled and uploaded to a private GitHub release draft with SHA-256 checksums and release notes. Both GPT copies, component readback and full gzip decompression passed offline verification. Spare-card boot testing and redistribution review remain pending. The candidate is not yet a public download.

The candidate includes public updater v10, the approved boot splash and updater/guide emblem, non-debuggable helper release builds, and a fresh userdata filesystem. Public update discovery uses this repository without a token. The generalized installer and finalizer retain signed metadata, payload hashes, source-partition checks and rollback verification. Public v10 installation and background finalization still need their own end-to-end hardware test.

The raw image is **12,240,027,648 bytes**, requiring a card with at least that usable capacity, normally nominal **16 GB or larger**. Layout and expansion checks cover simulated nominal 16 GB through 1 TB capacities, including a 15,931,539,456-byte card. Physical testing across capacities remains pending. The candidate places misc and recovery before userdata so expansion can preserve them.

The updater and volume helper use a dedicated release certificate. System-integrated guide/branding apps retain the inherited Android platform test certificate for compatibility. Private signing keys and passwords are excluded from image assets. Third-party redistribution permissions and corresponding-source packaging remain under review, so this is a preparation draft.

## Handheld features

Previously tested features include:

- Display and graphics on the v2 LCD panel, plus audio.
- D-pad, buttons, Home/menu and volume controls.
- Both analog sticks with full-range calibration.
- Lid-close sleep, lid-open wake and the long-press power menu.
- Wi-Fi and built-in Bluetooth.
- USB file transfer (MTP) and ADB debugging, including the v43 USB startup correction.
- Joystick mouse/cursor mode.
- Daijishō as the initial launcher, with the original upstream launcher available as an alternative.
- Controller Tester for checking buttons and stick movement.
- Automatic first-boot storage expansion for apps and ROMs.

Stock CPU frequency settings are retained. The port does not add an overclock. A tested 64 GB card reported approximately 56 GB total Android storage after expansion.

The development unit has a v2 panel and 1 GB RAM. Other panel and memory variants, including 512 MB and 2 GB units, have not been independently validated by this project. Do not assume the same ZRAM preset suits every variant.

## Installation

For the currently published **v43 complete image**:

1. Back up the selected microSD card. **Flashing erases that card.** Use a spare, reliable card of at least 32 GB.
2. Download the complete image from the [v43 release](https://github.com/icameronrb/RG34XXSP-AnberDroid/releases/tag/v43) and verify its checksum.
3. Flash the complete `.img.gz` with a compatible image writer. If necessary, extract the `.img` first. Select the correct card carefully.
4. Safely eject the card and insert it into **TF1**.
5. Allow up to 15 minutes on first boot for storage checks and expansion. Restart once if requested.
6. Configure the launcher and add your own games. No personal ROM collection is included.

For the v48 patch, use its release-specific instructions. New AnberDroid releases will supply their own installation and upgrade instructions.

Android app storage uses ext4. For Windows file access, boot Android, connect a USB data cable and select **File transfer/MTP**. Windows cannot browse the Android partition directly through a card reader. Intermittent USB resume/MTP behavior remains under investigation.

## Controls and quick start

- **Menu (M):** Home.
- **Menu + X:** toggle cursor mode.
- In cursor mode, the right stick moves the pointer, the left stick scrolls, and **A or R1** left-clicks.
- Cursor mode is also available through **Settings → Joystick mouse**.
- Open **Controller Tester** to check input.
- The revised in-device quick start guide covers the RG34XX SP controls, storage, memory settings and root access.

The RetroArch fix reserves the built-in controller by name to avoid selecting another Android input device with overlapping identifiers. External controllers and individual emulator/core mappings may still need configuration.

The YouTube TV volume companion needs its accessibility service enabled. It handles physical volume keys while that app is in the foreground and adjusts Android's media volume.

## Known limitations and reporting

- Experimental firmware; compatibility and long-term stability vary by hardware revision.
- Video testing verified 720p AVC playback, including the existing allocator fix. Some high-bitrate content failed testing; not all codecs, players or streaming apps are verified.
- Heavy memory-pressure testing, other RAM variants and updater installation/recovery validation remain outstanding.
- The upcoming combined release still needs final build integration and boot testing.
- Charging cutoff and thermal protection have not been independently validated on this Android port.

Please [report issues](https://github.com/icameronrb/RG34XXSP-AnberDroid/issues) with your build version, panel/RAM revision, steps to reproduce, and relevant logs when available.

## Experimental firmware

This is unofficial firmware, provided as-is without warranty. Back up your data and keep a working fallback card. Flashing and root-level changes can cause data loss or an unbootable installation.

This project is not endorsed by Anbernic or the upstream projects credited below.

## Credits and sources

This port depends on substantial work by other developers. Credit for their projects remains with their authors; listing a project here does not imply its maintainers developed or endorsed this port.

- **[Andr36oid](https://github.com/andr36oid)** — the R36S Android 11 base and handheld features. Thanks to **itskenny0, turtleletortue, sonic011gamer, notime2d8**, and all contributors. See the [release repository](https://github.com/andr36oid/releases) and [common device components](https://github.com/andr36oid/android_device_gameconsole_common).
- **Andr36oid joystick mouse contributors** — the adapted cursor service is based on [joyMouse at commit 0c77af628427f60dd40f6f136f45af851aac7b26](https://github.com/andr36oid/android_device_gameconsole_common/tree/0c77af628427f60dd40f6f136f45af851aac7b26/joyMouse).
- **[well83](https://github.com/well83)** — [T95 H616 Android 12 b25-final](https://github.com/well83/t95-h616-android12/releases/tag/b25-final), used as an Allwinner Android donor during the port's development. The resulting release runs Android 11.
- **[Anbernic](https://anbernic.com/)** — RG34XX SP stock firmware, kernel and hardware support used for this device adaptation; stock firmware reference: RG34XXSP v1.0.6.
- **[Daijishō](https://github.com/TapiocaFox/Daijishou)** — the launcher and its developers, including **TapiocaFox, Post-Mortem, Jetup13, official-wizard**, and the wider contributor community. Its public repository provides assets and project information, not the full application source.
- **[Android Open Source Project](https://source.android.com/), [LineageOS](https://lineageos.org/), [Linux](https://kernel.org/)** and their contributors — foundational software and tooling.
- **Allwinner, Arm and Realtek** — platform, graphics and wireless components used by the underlying firmware.
- **[Allwinner-Homlet H6 BSP Linux 4.9](https://github.com/Allwinner-Homlet/H6-BSP4.9-linux)** — a kernel/platform research reference.
- **[LPF970915/H700Android](https://github.com/LPF970915/H700Android)** — related H700 Android research consulted during investigation. Its image is not the base of this release.
- **[icameronrb](https://github.com/icameronrb)** — project direction and hands-on flashing, testing and feedback on the physical handheld.
- **OpenAI Codex** — assistance with port adaptations, diagnostics, Controller Tester, regression checks and image packaging.

Third-party components retain their own licenses and ownership. These links identify upstream projects and research references; this repository does not claim to contain a complete source tree or reproducible build system for every bundled component.

Legal Disclaimer & Artwork Attribution

AnberDroid is an independent, unofficial community project and is not affiliated with, endorsed by, or sponsored by Google or Anbernic.

Android is a trademark of Google LLC.

The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the Creative Commons 3.0 Attribution License.

https://creativecommons.org/licenses/by/3.0/


## Legacy v43 SHA-256

These checksums apply only to the published v43 complete image, not to the upcoming AnberDroid build.

Compressed file: `RG34XXSP-Andr36oid-Android11-v43-complete.img.gz`

```text
67681fd18292427b829063b1fcc93f3c4b8fbe6948eed65a69ea6e9f30979e31
```

Uncompressed `.img`:

```text
756609773bb05e1672de69d8c44c4ef75c2b54225e090c248b43fb702e10d2a8
```

## Screenshots

These screenshots are from the AnberDroid development handheld.

### Android settings

![AnberDroid settings home](assets/screenshots/settings-home.png)

### Quick start guide

![AnberDroid quick start guide](assets/screenshots/quick-start-guide.png)

### Boot animation choices

![Boot animation choices in AnberDroid settings](assets/screenshots/boot-animation-choices.png)

The boot animation selector currently has a known issue: choosing another style does not yet change the animation. A fix is in progress.

### Startup logo styles

This overview shows representative frames from the six included startup animations. The boot animation selector currently has a known issue: choosing another style does not yet change the animation. A fix is in progress.

![AnberDroid startup logo styles: Racing, Pulse, Orbit, Circuit, Pixel Wave, and Breathing Logo](assets/screenshots/boot-style-overview.png)
