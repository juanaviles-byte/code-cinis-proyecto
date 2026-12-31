#!/bin/bash
# Una sola tarea pesada a la vez entre todas las copias de trabajo. Uso: turno.sh comando... Espera su turno (hasta 9 minutos) y suelta al terminar.
[ -z "$BLOQUES_TURNO" ] || { "$@"; exit $?; } # quien llama ya tiene el turno
T="${LOCALAPPDATA:-/tmp}"; T="$(cygpath -u "$T" 2>/dev/null || echo /tmp)/Temp/bloques-turno"; n=0
until mkdir "$T" 2>/dev/null; do
  [ -z "$(find "$T" -maxdepth 0 -mmin +12 2>/dev/null)" ] || { rm -f "$T/quien"; rmdir "$T" 2>/dev/null; continue; } # quedó de una tarea que se cortó
  n=$((n+1)); [ $n -lt 270 ] || { echo "Nueve minutos sin turno: lo tiene $(cat "$T/quien" 2>/dev/null)."; exit 4; }; sleep 2; done
export BLOQUES_TURNO=1; echo "$PWD: $*" > "$T/quien"; trap 'rm -f "$T/quien"; rmdir "$T" 2>/dev/null' EXIT INT TERM
"$@"
