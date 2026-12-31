#!/bin/bash
# Varias tandas de capturas. Compila una vez, se detiene si falla, y corre dos a la par solo si sobra memoria. Uso: vistas.sh "ancho x alto carpeta momentos" ...
cd "$(dirname "$0")/.."; libre() { awk '/MemFree/{print int($2/1000)}' /proc/meminfo; }; mkdir -p capturas/tmp
# Un turno a la vez entre todas las copias de trabajo. Un turno de más de cinco minutos se da por abandonado.
TURNO="$(git rev-parse --git-common-dir)/turno-vistas"; until mkdir "$TURNO" 2>/dev/null; do [ -n "$(find "$TURNO" -maxdepth 0 -mmin +5 2>/dev/null)" ] && rmdir "$TURNO" 2>/dev/null; sleep 1; done; trap 'rmdir "$TURNO" 2>/dev/null' EXIT
SOLO_COMPILA=1 herramientas/vista.sh || exit 1
una() { local p=$1; shift; rm -f "$1"/*.png; { PANTALLA=$p SOLO_DIBUJA=1 herramientas/vista.sh "$@"; echo "salida $?"; } > "$1.log" 2>&1; }
for t in "$@"; do read -r -a a <<< "$t"; while [ "$(jobs -rp | wc -l)" -ge 2 ] || { [ "$(jobs -rp | wc -l)" -ge 1 ] && [ "$(libre)" -lt 1500 ]; }; do sleep .3; done; una "${a[@]}" & T="$T ${a[1]}"; sleep 1; done; wait
for d in $T; do grep -H "salida [1-9]\|Exception\|error de" $d.log && MAL=1; done; [ -z "$MAL" ]
