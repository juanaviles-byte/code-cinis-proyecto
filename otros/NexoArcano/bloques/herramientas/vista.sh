#!/bin/bash
# Compila Bloques y dibuja en el PC. Uso: vista.sh carpeta clase=gran_alquimista foto=inicio ...   PANTALLA=1200x2000 la pone parada. SOLO_DIBUJA=1 no compila.
cd "$(dirname "$0")/../.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; L=C:/Users/PC/AppData/Roaming/.minecraft/libraries/org/lwjgl; S=bloques/salida/pc; CP=$S; mkdir -p $S
for m in lwjgl lwjgl-glfw lwjgl-opengl; do CP="$CP;$L/$m/3.3.1/$m-3.3.1.jar;$L/$m/3.3.1/$m-3.3.1-natives-windows.jar"; done
bloques/herramientas/memoria.sh || exit 3
# Lo que ya existía se compila una sola vez; después, solo Bloques y solo si cambió.
if [ -z "$SOLO_DIBUJA" ]; then
  [ -f $S/.base ] && [ -z "$(find comun/src motor/src vista/src -name '*.java' -newer $S/.base -print -quit)" ] || { "$J/javac" -J-Xmx220m -encoding UTF-8 --release 11 -Xlint:-options -cp "$CP" -d $S $(find comun/src motor/src vista/src -name '*.java') && touch $S/.base || exit 1; }
  [ -f $S/.bloques ] && [ -z "$(find bloques/src bloques/vista -name '*.java' -newer $S/.bloques -print -quit)" ] || { "$J/javac" -J-Xmx160m -J-XX:TieredStopAtLevel=1 -encoding UTF-8 --release 11 -Xlint:-options -cp "$CP" -d $S $(find bloques/src bloques/vista -name '*.java') && touch $S/.bloques || exit 1; }
fi
[ -z "$SOLO_COMPILA" ] || exit 0
"$J/java" -Xmx300m -Dpantalla=${PANTALLA:-2000x1200} -Djava.awt.headless=true -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$CP" nexo.vista.VistaBloques "$@"
