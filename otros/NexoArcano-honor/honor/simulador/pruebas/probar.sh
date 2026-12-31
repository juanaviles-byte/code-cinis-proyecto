#!/bin/bash
# El vínculo de verdad entre los dos lados, en este PC. Medio minuto.
cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; O=salida/pruebas; mkdir -p $O; "$J/javac" -J-Xmx200m -encoding UTF-8 -nowarn -sourcepath ../../comun/src -d $O ../clase/Paleta.java src/nexo/honor/sim/Juego.java ../app/src/nexo/honor/app/Datos.java pruebas/PruebaVinculo.java && timeout 55 "$J/java" -Xmx80m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp $O nexo.honor.app.PruebaVinculo
