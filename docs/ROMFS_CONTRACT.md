# DMROMFS 容器格式与启动契约

> 从原移植包逆向所得，用于自研启动器对接。仅作文档记录。

## 一、DMROMFS 容器

```
偏移 0x00   "DMROMFS1"            魔数
偏移 0x18   u64 LE                条目数（本例 149）
偏移 0x20   卷名（"scimitar"）
文件尾部    目录表（文件名列表）
```

判断一个文件是不是镜像：读前 8 字节等于 `DMROMFS1`。
**不要只靠扩展名判断**——用户可能改名。

## 二、启动参数文件

```
文件：/data/user/0/<pkg>/files/black-flag-launch-<lang>.bin
内容：/launcher:off /gamesoundlanguage:<语音> /gamemenulanguage:<菜单> /gamerewardsPurchased:0
      （ASCII 结尾补一个 \0）
```

宿主日志会打印：

```
oe::TryPopLaunchParameter: 84 bytes from .../black-flag-launch-zh-CN.bin
```

## 三、语言代码

菜单：`zh-CN` `en` `ru` `ja` `ko` `fr` `de`（阿拉伯语资源存在但 Switch 平台层不认）
语音：`en` `rus` `jap` `fre` `ger`（无中文、韩语配音）

游戏把语言记在存档的 `ASSASSINSCREED3OPTIONS` 里，
**切换语言后必须删掉它**，否则启动参数被忽略。

## 四、自检失败（红屏）的三种原因

```
[RED] no game in .../code            → 缺 code/main.patched.bin
[RED] no Java side in the app        → 缺触控层类（BlackFlagTouch）
[RED] no translated shader           → 缺 spv/ 着色器
```

## 五、性能相关环境变量

| 变量 | 取值 | 作用 |
|---|---|---|
| `DM_FPS_TARGET` | 0/30/60/120 | 帧率上限 |
| `DM_RENDER_SCALE` | 0.5–1.0 | 渲染分辨率 |
| `DM_THERMAL_CAP` | 0/1 | 过热降帧开关 |
| `DM_VK_UPSCALER_SQUARE` | 0/1 | 升采样替换 |
| `DM_PRESENT_HZ` | Hz | 呈现刷新率 |
