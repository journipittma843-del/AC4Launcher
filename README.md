# AC4 Black Flag Android Launcher

《刺客信条 IV：黑旗》Android 原生移植的**第三方启动器**。

Assassin's Creed IV: Black Flag — a community launcher for the Android port of the
Nintendo Switch build (nx2native / DroidPlay host).

> 这是一个「启动器 + 运行时装配」工具，**不含任何游戏数据**。

[English](README.en.md) · [Русский](README.ru.md)
> This repo contains **no game assets**. You must own the game and dump your own copy.

---

## 它做什么

- 七语言界面（中 / 英 / 俄 / 日 / 韩 / 法 / 德）
- 相机镜像检测（识别 `DMROMFS1` 魔数，支持手动选择文件，兼容 SAF）
- 运行文件自检与一键导入（从原移植包 APK 解出 `code/ spv/ driver/`）
- 启动前自动快照存档，支持选择备份恢复
- 性能开关：帧率上限、渲染缩放、热保护、升采样、LSFG 插帧层注入
- 游戏内帧率悬浮窗（需「显示在其他应用上层」权限）

## 环境契约（逆向所得，供参考）

启动器通过三条环境变量驱动宿主：

| 变量 | 值 | 说明 |
|---|---|---|
| `DM_ROMFS` | `fd:<fd>:<offset>:<size>` | 直接传文件描述符，不是路径 |
| `DM_VK_DRIVER` | 指向 `libvulkan_freedreno.so` 的**文件路径** | 自定义 Vulkan 驱动 |
| `DM_SPV_DIR` | 着色器目录 | 缺失会导致所有绘制被丢弃 |
| `DM_LAUNCH_PARAM` | 启动参数文件路径 | 内含 `/gamemenulanguage:` 等 |

游戏数据目录：

```
/sdcard/Android/data/com.dsh.ac4/files/games/010044700DEB0000/
├── code/main.patched.bin
├── code/sdk.patched.bin
├── spv/                     （约 8.8 万个 .spv）
└── driver/libvulkan_freedreno.so
```

详见 [docs/ROMFS_CONTRACT.md](docs/ROMFS_CONTRACT.md)。

## 构建

```bash
export ANDROID_HOME=/path/to/android-sdk
bash build.sh
```

依赖：`aapt2`、`javac`（JDK 8+）、`d8`、`apksigner`。

**引擎库不随仓库分发**（`libdmhost_*.so`、`libadrenotools.so` 等属于移植方的产物），
请自行放入 `libs/` 目录。

## 安装

```bash
apksigner sign --key your.pk8 --cert your.pem --out AC4.apk build/unsigned.apk
adb install -r AC4.apk
```

## 免责声明

本项目仅用于**个人自持设备**的启动与检测，不包含游戏本体、不提供下载、
不绕过任何版权保护。Assassin's Creed® 及相关商标归 Ubisoft Entertainment 所有。

## 许可

本仓库代码采用 MIT 许可；游戏资源、引擎二进制不在许可范围内。
