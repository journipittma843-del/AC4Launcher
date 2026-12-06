# AC4 Black Flag — лаунчер для Android

Community-лаунчер для Android-порта **Assassin's Creed IV: Black Flag**
(сборка для Nintendo Switch, запуск через хост в стиле nx2native).

[English](README.en.md) · [中文](README.md)

> В репозитории **нет игровых ресурсов и нет бинарников движка**.
> Нужна собственная копия игры и собственный дамп.

## Возможности

- Интерфейс на 7 языках: 中文 / English / Русский / 日本語 / 한국어 / Français / Deutsch
- Поиск образа по сигнатуре `DMROMFS1` (имя файла не важно) + ручной выбор через SAF
- Самопроверка файлов и **импорт в один тап** каталогов `code/ spv/ driver/` из APK порта
- Автоснапшоты сохранений (хранятся 8) с восстановлением
- Настройки производительности: лимит FPS, масштаб рендера, тепловой лимит, апскейлер, хук слоя LSFG
- Оверлей FPS в игре (нужно разрешение «Поверх других приложений»)

## Раскладка файлов

```
/sdcard/Android/data/com.dsh.ac4/files/games/010044700DEB0000/
├── code/main.patched.bin
├── code/sdk.patched.bin
├── spv/                      (~88 тыс. .spv)
└── driver/libvulkan_freedreno.so
```

## Контракт окружения (получен реверсом)

| Переменная | Значение | Примечание |
|---|---|---|
| `DM_ROMFS` | `fd:<fd>:<offset>:<size>` | файловый дескриптор, не путь |
| `DM_VK_DRIVER` | путь к `libvulkan_freedreno.so` | именно **файл**, не каталог |
| `DM_SPV_DIR` | каталог шейдеров | без него все отрисовки отбрасываются |
| `DM_LAUNCH_PARAM` | файл параметров запуска | содержит `/gamemenulanguage:` |

Подробнее: [docs/ROMFS_CONTRACT.md](docs/ROMFS_CONTRACT.md).

## Сборка

```bash
export ANDROID_HOME=/path/to/android-sdk
bash build.sh
```

Нужны `aapt2`, `javac`, `d8`, `apksigner`. Библиотеки движка
(`libdmhost_*.so`, `libadrenotools.so`, …) не распространяются — положите их в `libs/`.

## Дисклеймер

Только для личного использования на собственных устройствах. Игровой контент
не входит в репозиторий и не скачивается. Assassin's Creed® и связанные знаки
принадлежат Ubisoft Entertainment.

Код — MIT.
