#!/bin/bash
# Compila la materia sola, sin nada más del proyecto, y corre sus comprobaciones. También lee los materiales de cada clase.
cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; mkdir -p salida/materia
[ "$(awk '/MemFree/{print $2}' /proc/meminfo)" -gt 900000 ] || { echo "Menos de 900 MB libres: no compilo."; exit 3; }
"$J/javac" -J-Xmx150m -encoding UTF-8 --release 11 -Xlint:-options -d salida/materia comun/src/nexo/materia/*.java pruebas/src/nexo/pruebas/PruebaMateria.java && "$J/java" -Xmx120m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp salida/materia nexo.pruebas.PruebaMateria motor/recursos/materia
