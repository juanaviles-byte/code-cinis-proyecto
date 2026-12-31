#!/bin/bash
# Compila solo lo propio de esta edición: segundos y poca memoria.
cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; P=C:/Users/PC/herramientas-android/sdk/platforms/android-37.0/android.jar; mkdir -p salida/revisa salida/base; python adapta.py ../.. salida/base "$(grep -o 'VERSION = "[^"]*' src/nexo/honor/app/Micelio.java | cut -d'"' -f2)" || exit 1
"$J/javac" -J-Xmx220m -encoding UTF-8 --release 11 -Xlint:-options -cp "$P" -sourcepath "../../comun/src;../../bloques/src" -d salida/revisa ../clase/Paleta.java src/nexo/honor/app/*.java src/nexo/bloques/Puente.java salida/base/nexo/app/Instalador.java 2>&1 | grep -A2 "error" | cut -c1-260 | head -60
