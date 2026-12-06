# AC4 Black Flag Android Launcher

A community launcher for the Android port of **Assassin's Creed IV: Black Flag**
(the Nintendo Switch build, running on an nx2native-style host).

> This repository contains **no game assets and no engine binaries**.
> You must own the game and provide your own dump.

[中文说明](README.md) · [Русский](README.ru.md)

## Features

- UI in 7 languages: 中文 / English / Русский / 日本語 / 한국어 / Français / Deutsch
- Image detection by `DMROMFS1` magic (any filename), plus a manual picker via SAF
- Runtime self-check and **one-tap import** of `code/ spv/ driver/` from the port APK
- Automatic save snapshots (8 kept) with restore-from-backup
- Performance options: FPS cap, render scale, thermal cap, upscaler, LSFG layer hook
- In-game FPS overlay (requires "Display over other apps")

## Runtime layout

```
/sdcard/Android/data/com.dsh.ac4/files/games/010044700DEB0000/
├── code/main.patched.bin
├── code/sdk.patched.bin
├── spv/                      (~88k .spv files)
└── driver/libvulkan_freedreno.so
```

## Environment contract (reverse engineered)

| Variable | Value | Note |
|---|---|---|
| `DM_ROMFS` | `fd:<fd>:<offset>:<size>` | a file descriptor, not a path |
| `DM_VK_DRIVER` | path to `libvulkan_freedreno.so` | must be the **file**, not a dir |
| `DM_SPV_DIR` | shader directory | missing → all draws dropped |
| `DM_LAUNCH_PARAM` | launch-parameter file | carries `/gamemenulanguage:` |

See [docs/ROMFS_CONTRACT.md](docs/ROMFS_CONTRACT.md).

## Build

```bash
export ANDROID_HOME=/path/to/android-sdk
bash build.sh
```

Requires `aapt2`, `javac`, `d8`, `apksigner`. Engine libraries
(`libdmhost_*.so`, `libadrenotools.so`, …) are not distributed here; drop them
into `libs/` yourself.

## Disclaimer

For personal use on devices you own. No game content is included or downloaded.
Assassin's Creed® and related marks belong to Ubisoft Entertainment.

MIT licensed (code only).
