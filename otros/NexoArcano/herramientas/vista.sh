#!/bin/bash
# Dibuja la vista previa del libro. Uso: herramientas/vista.sh carpeta momento...
cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; L=C:/Users/PC/AppData/Roaming/.minecraft/libraries/org/lwjgl; CP=salida/pc
for m in lwjgl lwjgl-glfw lwjgl-opengl; do CP="$CP;$L/$m/3.3.1/$m-3.3.1.jar;$L/$m/3.3.1/$m-3.3.1-natives-windows.jar"; done
n=0; while [ "$(awk '/MemFree/{print $2}' /proc/meminfo)" -le 900000 ]; do n=$((n+1)); [ $n -lt 20 ] || { echo "Un minuto con menos de 900 MB libres: no compilo."; exit 3; }; sleep 3; done
[ -n "$SOLO_DIBUJA" ] || "$J/javac" -J-Xmx200m -encoding UTF-8 --release 11 -Xlint:-options -cp "$CP" -d salida/pc $(find comun/src motor/src vista/src -name '*.java') || exit 1
[ -z "$SOLO_COMPILA" ] || exit 0
timeout $([ -n "$CINE" ] && echo 240 || echo 90) "$J/java" -Xmx300m -Dpantalla=${PANTALLA:-2000x1200} -Djava.awt.headless=true -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$CP" nexo.vista.Vista "$@"
