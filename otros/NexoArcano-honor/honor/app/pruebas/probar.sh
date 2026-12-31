#!/bin/bash
# Pruebas sin teléfono. Tardan segundos.
cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; O=salida/pruebas; mkdir -p $O; S=src/nexo/honor/app
"$J/javac" -J-Xmx200m -encoding UTF-8 -nowarn -sourcepath ../../comun/src -d $O $S/{Datos,Vida,Rutas,Granos,Ritmo,Cuidado}.java ../clase/Paleta.java pruebas/Prueba.java pruebas/PruebaCuidado.java pruebas/PruebaVivero.java && "$J/java" -Xmx100m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp $O nexo.honor.app.Prueba && "$J/java" -Xmx100m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp $O nexo.honor.app.PruebaCuidado && "$J/java" -Xmx100m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp $O nexo.honor.app.PruebaVivero
