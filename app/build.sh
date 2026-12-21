#!/bin/bash
# Gera o APK só com o SDK do Android (platforms;android-34 e build-tools;36.0.0).
set -e
# senha da chave: defina KS_PASS para distribuir; o padrão serve só para testes locais
KS_PASS="${KS_PASS:-tecladopad}"
cd "$(dirname "$0")"
: "${ANDROID_HOME:?defina ANDROID_HOME com a pasta do SDK do Android}"
BT=$ANDROID_HOME/build-tools/36.0.0; JAR=$ANDROID_HOME/platforms/android-34/android.jar
rm -rf build; mkdir -p build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -I $JAR --manifest AndroidManifest.xml -o build/base.apk build/res.zip
javac -nowarn --release 11 -cp $JAR -d build/classes $(find src -name '*.java')
$BT/d8 --release --min-api 28 --lib $JAR --output build/dex $(find build/classes -name '*.class')
(cd build/dex && jar uf ../base.apk classes.dex)
$BT/zipalign -f 4 build/base.apk build/aligned.apk
[ -f chave.jks ] || keytool -genkeypair -keystore chave.jks -storepass "$KS_PASS" -keypass "$KS_PASS" -alias app \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=TecladoPad"
$BT/apksigner sign --ks chave.jks --ks-pass pass:"$KS_PASS" --v2-signing-enabled true --out TecladoPad.apk build/aligned.apk
$BT/apksigner verify --verbose TecladoPad.apk | head -4
ls -l TecladoPad.apk
