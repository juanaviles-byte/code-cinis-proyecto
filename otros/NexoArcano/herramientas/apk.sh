#!/bin/bash
# Compila y firma el APK, un paso a la vez y con memoria limitada. Uso: apk.sh general|tablet VERSIÓN NÚMERO "Qué trae, en una frase."
# general (1): la de todos. Sin los libros de «lista-autor.txt»: no queda ni rastro de ellos, tampoco en el código. tablet (2): los lleva; es solo para la tablet del autor.
# Cada una publica solo en su archivo, «entregas/actualizacion-1.properties» o «-2», y cuenta sus números aparte. OFERTA=no arma sin publicar.
set -e; cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; S=C:/Users/PC/herramientas-android/sdk; B=$S/build-tools/36.0.0; P=$S/platforms/android-37.0/android.jar; O=salida/apk-$$; F="$HOME/.nexoarcano/firma"
memoria() { local n=0; while [ "$(awk '/MemFree/{print $2}' /proc/meminfo)" -le 900000 ]; do n=$((n+1)); [ $n -lt 150 ] || { echo "Diez minutos con menos de 900 MB libres: me detengo antes de $1."; exit 3; }; sleep 4; done; echo "· $1"; }
case "$1" in general) EDICION=1; AUTOR=0; FIN= ;; tablet) EDICION=2; AUTOR=1; FIN=-tablet ;; *) echo 'Falta la edición: apk.sh general|tablet VERSIÓN NÚMERO "Qué trae."'; exit 2 ;; esac; shift
VER=${1:?falta versión}; NUM=${2:?falta número}; APK=NexoArcano-$VER$FIN.apk; FICHA=actualizacion-$EDICION.properties; grep -q "VERSION = \"$VER\"" app/src/nexo/app/Principal.java || { echo "Principal.java no dice $VER."; exit 1; }; mkdir -p $O/gen $O/recursos $O/clases $O/dex $O/activos $O/paquete entregas
rm -rf $O/activos/*; cp -r motor/recursos/* $O/activos/; mkdir -p $O/activos/comun; cp -r comun/recursos/fichas comun/recursos/materia $O/activos/comun/; for f in $(cat motor/recursos/aspectos/pendientes.txt); do rm -f $O/activos/aspectos/$f.txt $O/activos/comun/fichas/$f.txt $O/activos/comun/materia/$f.txt; done; mkdir -p $O/activos/bloques; tar c -C bloques/recursos . | tar x -C $O/activos/bloques; cp comun/recursos/mascara.txt $O/activos/comun/ 2>/dev/null || true; [ ! -d comun/recursos/datos ] || cp -r comun/recursos/datos $O/activos/comun/
mkdir -p $O/fuente; tar c comun/src motor/src app/src bloques/src bloques/app/src | tar x -C $O/fuente; [ "$AUTOR" = 1 ] || herramientas/sin-autor.sh $O/activos $O/fuente
$B/aapt2.exe compile --dir app/res -o $O/recursos.zip
sed "s/android:name=\"edicion\" android:value=\"0\"/android:name=\"edicion\" android:value=\"$EDICION\"/" app/AndroidManifest.xml > $O/AndroidManifest.xml
$B/aapt2.exe link -o $O/base.apk -I $P --manifest $O/AndroidManifest.xml --java $O/gen --min-sdk-version 30 --target-sdk-version 34 --version-code $NUM --version-name $VER $O/recursos.zip
memoria "compilar la app"; rm -rf $O/clases/*; "$J/javac" -J-Xmx300m -encoding UTF-8 --release 11 -Xlint:-options -cp "$P" -d $O/clases $(find $O/fuente $O/gen -name '*.java')
"$J/jar" -J-Xmx100m cf $O/app.jar -C $O/clases .
memoria "convertir para Android"; "$J/java" -Xmx512m -cp $B/lib/d8.jar com.android.tools.r8.D8 --release --min-api 30 --lib $P --output $O/dex $O/app.jar
rm -rf $O/paquete/* $O/activos/materiales; [ ! -f $O/dex/classes2.dex ] || { echo "La app ya no cabe en un solo archivo de código."; exit 1; }; cp $O/dex/classes.dex $O/paquete/; cp $O/base.apk $O/sin.apk
cp -r $O/activos $O/paquete/assets # aapt2 en Windows los guarda con la barra al revés y Android no los encuentra: entran con jar
(cd $O/paquete && "$J/jar" -J-Xmx100m uf0M ../sin.apk $(find . -type f | sed 's|^\./||')); "$J/jar" tf $O/sin.apk > $O/lista.txt; ! grep -q "\\\\" $O/lista.txt && grep -qx assets/sombreadores/pieza.vert $O/lista.txt && grep -qx assets/bloques/sombreadores/bloque.vert $O/lista.txt && grep -qx assets/comun/materia/comun.txt $O/lista.txt && [ "$(grep -c "^assets/comun/fichas/" $O/lista.txt)" = "$(cat motor/recursos/aspectos/lista.txt $([ "$AUTOR" != 1 ] || echo motor/recursos/aspectos/lista-autor.txt) | grep -c .)" ] || { echo "Faltan archivos del libro dentro del APK."; exit 1; }
$B/zipalign.exe -f -P 16 4 $O/sin.apk $O/listo.apk
"$J/java" -Xmx300m -jar $B/lib/apksigner.jar sign --ks "$(cygpath -m "$F/nexo-arcano.p12")" --ks-type PKCS12 --ks-key-alias nexo --ks-pass "file:$(cygpath -m "$F/clave.txt")" --out entregas/$APK $O/listo.apk; rm -f entregas/*.idsig
"$J/java" -Xmx200m -jar $B/lib/apksigner.jar verify --verbose entregas/$APK | head -4
# lo que dice el archivo ya firmado, no lo que se pidió
$B/aapt2.exe dump xmltree --file AndroidManifest.xml entregas/$APK | grep -A1 '"edicion"' | grep -qE "value\(0x01010024\)=$EDICION\b" || { echo "El APK no dice que es de la edición $EDICION."; exit 1; }
[ "$OFERTA" != no ] || { ls -l entregas/$APK; rm -rf "$O" 2>/dev/null || true; exit 0; } # OFERTA=no: se instala por USB y la oferta del PC queda como estaba
# lo que el PC le ofrece a esa edición, y a ninguna otra
{ echo "edicion=$EDICION"; echo "codigo=$NUM"; echo "nombre=$VER"; echo "archivo=$APK"; echo "huella=$(sha256sum entregas/$APK | cut -c1-64)"; echo "novedades=${3:-}"; } > entregas/actualizacion.nueva; mv entregas/actualizacion.nueva entregas/$FICHA; ls -l entregas/$APK entregas/$FICHA
# la general llega a los PC dentro de Code Cinis; la de la tablet, solo a este: el juego la busca aquí. Primero el APK, al final la ficha
[ $EDICION != 2 ] || { C="$HOME/.nexoarcano/entrega"; mkdir -p "$C"; cp entregas/$APK "$C/llega-2.tmp"; mv "$C/llega-2.tmp" "$C/$APK"; cp entregas/$FICHA "$C/llega-2.tmp"; mv "$C/llega-2.tmp" "$C/$FICHA"; echo "Lista también en $C"; }
# Carpeta nueva en cada armado: Windows a veces retiene los archivos de la anterior y no deja borrarla.
rm -rf "$O" 2>/dev/null || true
