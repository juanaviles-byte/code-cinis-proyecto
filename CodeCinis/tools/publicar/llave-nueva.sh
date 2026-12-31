#!/bin/bash
# bash llave-nueva.sh [ARCHIVO]   una sola vez en la vida del mod. La corre su dueño, en su PC.
# Deja la privada en ~/.codecinis/llave-privada.pem y muestra SOLO la pública. No pisa una que ya exista.
# Guarda una copia de la privada en un lugar tuyo (no en el proyecto, ni en GitHub, ni en un chat). Si se pierde o se filtra: llave nueva y reinstalar el cargador en los dos PC.
A=$(cd "$(dirname "$0")" && pwd); unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; J=${JAVA_HOME:+$JAVA_HOME/bin/}; E=$A; [ -d "$A/entrega" ] && E=$A/entrega
P=$("${J}java" -Dfile.encoding=UTF-8 -cp "$E/codecinis-publicar.jar" com.codecinis.publicar.Llaves "${1:-$HOME/.codecinis/llave-privada.pem}") || exit 1
echo "Llave pública (esta sí se puede mostrar), para arma.sh:"; echo "$P"
