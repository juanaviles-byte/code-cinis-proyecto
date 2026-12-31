#!/bin/bash
# Arma el simulador para abrir con doble clic: entregas/Simulador. AUTOR=1 lo prepara para la tablet del autor.
set -e; cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; O=salida/sim-$$; F=$O-fuente; mkdir -p $O $F entregas; # carpeta nueva en cada armado: Windows a veces retiene los archivos de la anterior
 X=$(for id in $(tr -d '\r' < motor/recursos/aspectos/lista-autor.txt); do echo "--exclude=$id.txt"; done) # el simulador nunca nombra esa clase: no se copia, en vez de copiarla y borrarla
tar c --exclude=MascaraBase.java --exclude=rostro comun/src motor/src bloques/src simulador/src pruebas/src | tar x -C $F
mkdir -p $O/aspectos $O/comun; cp motor/recursos/aspectos/lista.txt $O/aspectos/; tar c $X -C comun/recursos fichas | tar x -C $O/comun
sed -i 's/case "incrustar": d = new MascaraBase(this, recursos); break; //' $F/motor/src/nexo/motor/Escena.java; [ "$AUTOR" = 1 ] || sed -i '/case "incrustar"/d; s/, "incrustar"//' $F/simulador/src/nexo/sim/Simulador.java $F/motor/src/nexo/motor/Guion.java
"$J/javac" -J-Xmx200m -encoding UTF-8 --release 17 -d $O $(find $F/comun $F/motor $F/simulador $F/pruebas -name '*.java')
"$J/jar" -J-Xmx100m --create --file entregas/Simulador.jar --main-class nexo.sim.Simulador -C $O nexo/red -C $O nexo/sim -C $O nexo/motor -C $O nexo/materia -C $O nexo/ficha -C $O nexo/herreria -C $O aspectos -C $O comun
printf '@echo off\r\nstart "" "C:\\Program Files\\Microsoft\\jdk-17.0.21.103-hotspot\\bin\\javaw.exe" -Xmx96m -jar "%%~dp0Simulador.jar"\r\n' > "entregas/Abrir simulador.bat"; ls -l entregas
rm -rf "$O" "$F" 2>/dev/null || true
