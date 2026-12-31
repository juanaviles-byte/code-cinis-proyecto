#!/bin/bash
# Mira las pantallas de verdad en el PC. Uso: visor.sh compila | visor.sh carpeta orden orden…
cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; O=salida/visor; S=src/nexo/honor/app
if [ "$1" = compila ]; then rm -rf $O; mkdir -p $O; exec "$J/javac" -J-Xmx220m -encoding UTF-8 -nowarn -sourcepath "../../comun/src;../../bloques/src" -d $O ../clase/Paleta.java $(find pruebas/visor -name '*.java') $S/{Lienzo,Pincel,Capas,Letras,Cuadritos,Esporas,Hojas,Ayudas,Bolsillo,Pantalla,Granos,Conexion,Rutas,Datos,Vida,Ritmo,Cuidado,Cuida,Juegos,Estantes,Cerca,Cambiar,Entrenar,Salidas,Llega}.java src/nexo/bloques/Puente.java; fi
[ "$(awk '/MemFree/{print $2}' /proc/meminfo)" -gt 1300000 ] || { echo "Poca memoria: $(awk '/MemFree/{print int($2/1024)}' /proc/meminfo) MB"; exit 3; }
D=$1; shift; "$J/java" -Xmx620m -Djava.awt.headless=true -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 -cp $O nexo.honor.app.Visor activos ../../motor/recursos/letra.txt "$D" "$@"
