#!/bin/bash
# bash armar.sh   (Git Bash, en la raíz del proyecto). Compila y deja el JAR que se juega en build/versiones.
# Todo JAR que se instale sale de aquí: cambia los nombres reservados y mete adentro el enlace y el mando. No publica nada.
cd "$(dirname "$0")" || exit 1
V=$(grep '^mod_version=' gradle.properties | cut -d= -f2 | tr -d '\r'); PY=$(command -v python3 || command -v python) || { echo "FALLA: falta Python"; exit 1; }
[ -r tools/nombres/nombres.txt ] || { echo "FALLA: falta tools/nombres/nombres.txt"; exit 1; }
bash ./gradlew --no-daemon build ${PRUEBAS:+} ${PRUEBAS:--x test} -PsinMuestrario > build-armar.log 2>&1 || { tail -15 build-armar.log; echo "FALLA: no compiló"; exit 1; }
mkdir -p build/versiones; J=build/libs/codecinis-$V.jar; O=build/versiones/oculto.jar; S=build/versiones/codecinis-$V.jar
"$PY" -I tools/nombres/oculta.py $J $O tools/nombres/nombres.txt build/versiones/cuadro.txt || exit 1
"$PY" -I tools/nombres/anida.py $O $S libs/nuestros/nexoarcano-enlace-*.jar libs/nuestros/arcanecontroller-*.jar || exit 1
echo "LISTO: $S $(sha256sum $S | cut -d' ' -f1)"
