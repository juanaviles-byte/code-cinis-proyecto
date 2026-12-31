#!/bin/bash
# bash tools/publicar/estrena.sh JAR PRUEBAS.log   (Git Bash, en el PC del autor). Una sola vez: llave nueva, cargador nuevo y la primera version firmada.
#   JAR          el que esta en el juego: codecinis-15.0.jar
#   PRUEBAS.log  pruebas.log, el que deja «bash tools/pruebas.sh»
# NO SUBE NADA. Deja todo en build/publicado. La llave privada queda solo en ~/.codecinis y nunca se muestra.
cd "$(dirname "$0")/../.." || exit 1; T=tools/publicar; S=${SALIDA:-build/publicado}; DIR=${DIRECCION:-https://raw.githubusercontent.com/juanaviles-byte/code-cinis/main/versiones/}
[ -r "$1" ] && [ -r "$2" ] || { sed -n 2,5p "$0" | cut -c3-; exit 2; }
L=${CODECINIS_LLAVE:-$HOME/.codecinis/llave-privada.pem}
if [ ! -r "$T/llave-publica.txt" ]; then
  [ -e "$L" ] && { echo "ALTO: ya hay una llave en $L, y no esta tools/publicar/llave-publica.txt. Preguntale al autor."; exit 1; }
  bash $T/llave-nueva.sh "$L" > build/llave.txt || exit 1; tail -1 build/llave.txt | tr -d '\r\n' > $T/llave-publica.txt; rm -f build/llave.txt; echo "Llave nueva lista."
fi
[ -r $T/codecinis-cargador.jar ] || bash $T/sella.sh "$DIR" "$(cat $T/llave-publica.txt)" "$PWD/$T/codecinis-cargador.jar" || exit 1
CODECINIS_LLAVE=$L CONOCIDAS=$T/conocidas.txt DATOS=2 CODECINIS_CARGADOR=$PWD/$T/codecinis-cargador.jar bash $T/publica.sh "$1" $T/notas.txt "$2" "$S" || exit 1
echo "LISTO: $S. Dile al autor que guarde una copia de su carpeta .codecinis en un pendrive."
