#!/bin/bash
# Arma el juego de prueba con su propio Java adentro: en el PC de él no hay que instalar nada.
set -e; cd "$(dirname "$0")"; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot"; C=salida/clases; D=entrega/NexoFungicoPC; rm -rf $C; mkdir -p $C $D
"$J/bin/javac" -J-Xmx200m -encoding UTF-8 --release 17 -sourcepath ../../comun/src -d $C ../clase/Paleta.java src/nexo/honor/sim/Juego.java
"$J/bin/jar" -J-Xmx100m --create --file $D/Juego.jar --main-class nexo.honor.sim.Juego -C $C .
"$D/java/bin/java" --list-modules 2>/dev/null | grep -q jdk.crypto.ec || { rm -rf "$D/java"; "$J/bin/jlink" -J-Xmx300m --add-modules java.desktop,jdk.crypto.ec --strip-debug --no-header-files --no-man-pages --compress=2 --output $D/java; } # sin jdk.crypto.ec el saludo cifrado falla
printf '@echo off\r\nstart "" "%%~dp0java\\bin\\javaw.exe" -Xmx96m -jar "%%~dp0Juego.jar"\r\n' > "$D/Abrir juego de prueba.bat"
A=$(grep "^archivo=" ../app/entrega/actualizacion.properties | cut -d= -f2 | tr -d "\r"); rm -f $D/NexoFungico-*.apk; cp ../app/entrega/actualizacion.properties ../app/entrega/$A $D/; du -sh $D; ls $D
