#!/bin/bash
# bash tools/libs.sh [CARPETA mods]   Copia desde el juego instalado los cuatro mods ajenos que hacen falta para compilar. No van en Git: son de sus autores.
cd "$(dirname "$0")/.." || exit 1; M=${1:-$(cygpath -u "$APPDATA" 2>/dev/null)/.minecraft/versions/CodeCinisPrueba/mods}; mkdir -p libs
c() { cp "$M/$1" "libs/$2" && echo "bien: $2" || exit 1; }
c curios-forge-5.14.1+1.20.1.jar curios-forge-5.14.1.jar; c gravestone-forge-1.20.1-1.0.35.jar gravestone-forge-1.20.1-1.0.35.jar
c jei-1.20.1-forge-15.75.0.244.jar jei-1.20.1-forge-15.75.0.244.jar; c Jade-1.20.1-Forge-11.13.3.jar jade-1.20.1-forge-11.13.3.jar
