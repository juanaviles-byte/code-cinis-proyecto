#!/bin/bash
# Solo comprueba que el código de Android compile: no arma ni firma nada.
set -e; cd "$(dirname "$0")/.."; S=C:/Users/PC/herramientas-android/sdk; P=$S/platforms/android-37.0/android.jar; O=salida/prueba-app; mkdir -p $O/gen $O/clases
$S/build-tools/36.0.0/aapt2.exe compile --dir app/res -o $O/r.zip; $S/build-tools/36.0.0/aapt2.exe link -o $O/b.apk -I $P --manifest app/AndroidManifest.xml --java $O/gen --min-sdk-version 30 --target-sdk-version 34 --version-code 1 --version-name 0 $O/r.zip
"/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin/javac" -J-Xmx300m -encoding UTF-8 --release 11 -Xlint:-options -cp "$P" -d $O/clases $(find comun/src motor/src app/src bloques/src bloques/app/src $O/gen -name '*.java') && echo "la app compila"
