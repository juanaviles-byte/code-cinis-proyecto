#!/bin/bash
# Espera más de 900 MB libres en dos lecturas y hace una tarea. Uso: herramientas/cola.sh orden...
cd "$(dirname "$0")/.."; n=0
while [ $n -lt 2 ]; do [ "$(awk '/MemFree/{print $2}' /proc/meminfo)" -gt 900000 ] && n=$((n+1)) || n=0; [ $n -lt 2 ] && sleep 3; done
"$@"
