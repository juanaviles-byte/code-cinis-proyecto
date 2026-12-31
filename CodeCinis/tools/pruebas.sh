#!/bin/bash
# bash tools/pruebas.sh [OPCIONES DE GRADLE]   Las pruebas sin juego. Deja la salida completa en pruebas.log, que es la que pide publica.sh.
# Termina en error si alguna falla, tambien las de tools/publicar/conocidas.txt: publica.sh es quien decide si eran conocidas.
cd "$(dirname "$0")/.." || exit 1; . tools/entorno.sh
bash ./gradlew --no-daemon test "$@" > pruebas.log 2>&1; R=$?
grep -aE '[0-9]+ tests completed|^BUILD ' pruebas.log || tail -15 pruebas.log
exit $R
