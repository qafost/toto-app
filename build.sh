#!/bin/bash
# بناء أحد تطبيقي توتو من المصدر. بدون Gradle: aapt2 + javac + d8 + apksigner.
#
# الاستخدام:
#   ./build.sh her   dist/toto-1.6.apk   12 1.6
#   ./build.sh admin dist/admin-1.6.apk  12 1.6
#
# متغيرات بيئة اختيارية:
#   ANDROID_SDK   مسار Android SDK (الافتراضي ~/Android/Sdk)
#   BUILD_TOOLS   مسار build-tools (الافتراضي $ANDROID_SDK/build-tools/34.0.0)
#   ANDROID_JAR   مسار android.jar (الافتراضي $ANDROID_SDK/platforms/android-34/android.jar)
#   JAVA_HOME     مسار JDK 17
#   TOTO_KEYSTORE مسار ملف التوقيع، و TOTO_KS_PASS / TOTO_KEY_PASS كلمتا المرور
set -e
APP=$1; OUT=${2:-$APP/app.apk}; VCODE=${3:-1}; VNAME=${4:-1.0}
ROOT=$(cd "$(dirname "$0")" && pwd)
SDK=${ANDROID_SDK:-${ANDROID_HOME:-$HOME/Android/Sdk}}
BT=${BUILD_TOOLS:-$SDK/build-tools/34.0.0}
PLAT=${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}
COMMON=${COMMON:-$ROOT/common}
[ -n "$JAVA_HOME" ] && export PATH=$JAVA_HOME/bin:$PATH
mkdir -p "$(dirname "$OUT")"
B=$APP/build
rm -rf $B; mkdir -p $B/gen $B/classes $B/dex
$BT/aapt2 compile --dir $APP/res -o $B/res.zip
$BT/aapt2 link -o $B/base.apk -I $PLAT --manifest $APP/AndroidManifest.xml -R $B/res.zip --java $B/gen \
  --min-sdk-version 24 --target-sdk-version 34 --version-code $VCODE --version-name "$VNAME" --auto-add-overlay
javac -encoding UTF-8 -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath $PLAT -d $B/classes \
  $(find $COMMON $APP/src $B/gen -name '*.java')
$BT/d8 --lib $PLAT --min-api 24 --output $B/dex $(find $B/classes -name '*.class')
cp $B/base.apk $B/u.apk
python3 - "$B/u.apk" "$B/dex/classes.dex" <<'ZPY'
import sys, zipfile, shutil
apk, dex = sys.argv[1], sys.argv[2]
tmp = apk + '.tmp'
shutil.copyfile(apk, tmp)
with zipfile.ZipFile(tmp, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
shutil.move(tmp, apk)
ZPY
if [ -d $APP/assets ]; then python3 - "$B/u.apk" "$APP/assets" <<'ZPY'
import sys, zipfile, shutil, os
apk, adir = sys.argv[1], sys.argv[2]
tmp = apk + '.tmp'
shutil.copyfile(apk, tmp)
with zipfile.ZipFile(tmp, 'a', zipfile.ZIP_DEFLATED) as z:
    for root, dirs, files in os.walk(adir):
        for f in files:
            full = os.path.join(root, f)
            z.write(full, os.path.relpath(full, os.path.dirname(adir)))
shutil.move(tmp, apk)
ZPY
fi
$BT/zipalign -f 4 $B/u.apk $B/a.apk
KS=${TOTO_KEYSTORE:-$HOME/.toto-signing/keystore.jks}
[ -f "$HOME/.toto-signing/env" ] && . "$HOME/.toto-signing/env"
$BT/apksigner sign --ks "$KS" --ks-pass env:TOTO_KS_PASS --key-pass env:TOTO_KEY_PASS --out "$OUT" $B/a.apk
$BT/apksigner verify --print-certs "$OUT" | head -2
ls -l "$OUT"
