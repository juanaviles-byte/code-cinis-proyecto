#!/bin/bash
# bash sella.sh DIRECCION LLAVE_PUBLICA [SALIDA.jar]   una sola vez: deja el cargador que se instala en los dos PC, con su dirección (https, termina en «/») y su llave pública.
[ $# -ge 2 ] || { sed -n 2p "$0" | cut -c3-; exit 2; }
A=$(cd "$(dirname "$0")" && pwd); unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; J=${JAVA_HOME:+$JAVA_HOME/bin/}; E=$A; [ -d "$A/entrega" ] && E=$A/entrega
"${J}java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$E/codecinis-publicar.jar" com.codecinis.publicar.Sella "$1" "$2" "$E/codecinis-cargador-sin-sellar.jar" "${3:-$PWD/codecinis-cargador.jar}"
