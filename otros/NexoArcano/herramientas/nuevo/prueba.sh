#!/bin/bash
# prueba.sh: cada choque de «Materia» tiene que dar lo que dice la tabla
cd "$(dirname "$0")/../.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; O=capturas/tmp/n66/pm; mkdir -p $O; "$J/javac" -J-Xmx200m -encoding UTF-8 -Xlint:none -d $O comun/src/nexo/nuevo/*.java comun/src/nexo/materia/*.java comun/pruebas/nexo/nuevo/*.java && "$J/java" -Xmx250m -Dstdout.encoding=UTF-8 -cp $O nexo.nuevo.PruebaMateria && "$J/java" -Xmx100m -Dstdout.encoding=UTF-8 -cp $O nexo.nuevo.PruebaClases
