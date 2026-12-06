#!/usr/bin/env bash
# 需要：aapt2、javac(JDK8+)、d8、apksigner
# 引擎库（libdmhost 等）不随仓库分发，请自行放到 libs/ 目录
set -e
AJ=${ANDROID_JAR:-$ANDROID_HOME/platforms/android-34/android.jar}
D8=${D8:-d8}
mkdir -p build/classes
aapt2 compile --dir res -o build/res.flata
aapt2 link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml \
    --java build/gen build/res.flata
javac --release 8 -classpath "$AJ" -encoding UTF-8 -d build/classes \
    src/com/dsh/ac4/*.java build/gen/com/dsh/ac4/R.java
$D8 --release --min-api 26 --lib "$AJ" --output build build/classes/com/dsh/ac4/*.class
python3 - build/base.apk build/classes.dex build/unsigned.apk <<'PY'
import sys, zipfile
base, dex, out = sys.argv[1:4]
zo = zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED, compresslevel=6)
with zipfile.ZipFile(base) as zx:
    for it in zx.infolist():
        zo.writestr(it, zx.read(it.filename))
zo.write(dex, 'classes.dex')
zo.close()
PY
echo "unsigned: build/unsigned.apk （用 apksigner 签名后安装）"
