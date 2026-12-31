#!/bin/bash
# bash publica.sh JAR NOTAS PRUEBAS [CARPETA]
#   JAR      el de build/libs (el que se juega, no el de desarrollo), con su versión en mods.toml: 7.3
#   NOTAS    texto de una a tres líneas, sin clases ocultas ni secretos
#   PRUEBAS  la salida de runGameTestServer; tiene que decir que pasaron todas
#   CARPETA  donde queda lista (publicado/). Usa siempre la misma: de ahí saca la anterior para hacer el parche
# Revisa, firma, arma el índice y el ZIP de instalar. NO SUBE NADA.
# Variables: CODECINIS_LLAVE (llave privada, por defecto ~/.codecinis/llave-privada.pem) · CODECINIS_CARGADOR (el JAR instalado en los PC)
#            RESERVADAS (archivo con palabras que las notas no pueden decir, una por línea) · DATOS (sube en 1 si cambia lo que se guarda en los mundos)
[ $# -ge 3 ] || { sed -n '2,10p' "$0" | cut -c3-; exit 2; }
A=$(cd "$(dirname "$0")" && pwd); unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; J=${JAVA_HOME:+$JAVA_HOME/bin/}; E=$A; [ -d "$A/entrega" ] && E=$A/entrega
L=${CODECINIS_LLAVE:-$HOME/.codecinis/llave-privada.pem}; S=${4:-$PWD/publicado}
[ -r "$L" ] || { echo "NO SE PUBLICA: no está la llave privada en $L. Se genera una sola vez con llave-nueva.sh"; exit 1; }
D=$(cd "$(dirname "$L")" && pwd); git -C "$D" rev-parse --is-inside-work-tree >/dev/null 2>&1 && { echo "NO SE PUBLICA: la llave privada está dentro de un proyecto de git ($D). Sácala de ahí."; exit 1; }
case "$D/" in "$(mkdir -p "$S" && cd "$S" && pwd)"/*) echo "NO SE PUBLICA: la llave privada está dentro de la carpeta que se va a subir."; exit 1;; esac
# En Windows el registro de las pruebas sale en CP1252 y el publicador lee UTF-8: se le pasa una copia convertida, y el original no se toca.
R=$3; if [ -r "$3" ] && ! iconv -f UTF-8 -t UTF-8 "$3" > /dev/null 2>&1; then R=$(mktemp) || exit 1; trap 'rm -f "$R"' EXIT; iconv -f CP1252 -t UTF-8 -c "$3" > "$R" || { echo "NO SE PUBLICA: no pude leer $3"; exit 1; }; fi
"${J}java" -Xmx500m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$E/codecinis-publicar.jar" com.codecinis.publicar.Publica "$1" "$2" "$R" "${CODECINIS_CARGADOR:-$E/codecinis-cargador.jar}" "$L" "$S" "${RESERVADAS:-}" || exit 1
# La firma cubre cada byte del índice: que git no le cambie los saltos de línea al subirlo desde Windows.
printf '* -text\n' > "$S/.gitattributes"
