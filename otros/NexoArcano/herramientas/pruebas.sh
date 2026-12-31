#!/bin/bash
# Las pruebas de siempre, por partes. Ninguna parte pasa de cinco minutos. Uso: pruebas.sh gestos | reglas | paginas [de] [cuántos]
cd "$(dirname "$0")/.."; J="/c/Program Files/Microsoft/jdk-17.0.21.103-hotspot/bin"; T=capturas/tmp; mkdir -p $T; I=$SECONDS; A=2000x1200; P=1200x2000; MAL=0
mira() { for d in "$@"; do grep -H "FALTA\|Exception\|error de\|salida [1-9]" $T/$d.log && MAL=1; grep -q "salida 0" $T/$d.log || { echo "$d no terminó"; MAL=1; }; done; }
case $1 in
gestos) # cada libro juega su gesto: el juego acepta, el juego lo rechaza por tres motivos, y Android corta el dedo
    herramientas/vistas.sh "$A $T/g1 recorrido" "$P $T/g2 recorrido"; mira g1 g2; for n in lugar materiales mala; do NO=$n herramientas/vistas.sh "$A $T/g3$n recorrido" "$P $T/g4$n recorrido"; mira g3$n g4$n; done
    CORTA=1 herramientas/vistas.sh "$A $T/g5 recorrido" "$P $T/g6 recorrido"; mira g5 g6; grep -h "minutos" $T/g[12].log ;;
paginas) # contraste y roces en los diez pliegos, de día y de noche, en las dos posiciones
    L=$(tail -n +${2:-1} motor/recursos/aspectos/lista.txt | head -${3:-7}); D=; for l in $L; do D="$D todo=$l denoche=$l"; done; herramientas/vistas.sh "$A $T/p1 $D" "$P $T/p2 $D"; mira p1 p2; echo $L ;;
reglas) # materia, enlace, actualización, simulador y estante: no dibujan el libro
    O=salida/reglas; mkdir -p $O; "$J/javac" -J-Xmx200m -encoding UTF-8 --release 17 -d $O $(find comun/src motor/src simulador/src pruebas/src -name '*.java') || exit 1; SOLO_COMPILA=1 herramientas/vista.sh || exit 1
    una() { local n=$1; shift; timeout 60 "$J/java" -Xmx250m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 "$@" > $T/$n.log 2>&1; echo "salida $?" >> $T/$n.log; }
    una materia -cp $O nexo.pruebas.PruebaMateria & una red -cp $O nexo.pruebas.PruebaRed & wait; una actualiza -cp $O nexo.pruebas.PruebaActualizacion & una mundo -cp $O nexo.sim.VerMundo & wait
    una fichas -cp $O nexo.pruebas.PruebaFichas; una estA -cp salida/pc nexo.vista.VerEstante 2000 1200 80 $T/e & una estP -cp salida/pc nexo.vista.VerEstante 1200 2000 80 $T/e & wait; una estT -cp salida/pc nexo.vista.VerEstante 1080 2340 157 $T/e; mira materia red actualiza mundo fichas estA estP estT ;;
*) echo "gestos, paginas o reglas"; exit 2 ;; esac
echo "$1: $([ $MAL = 0 ] && echo sin faltas || echo CON FALTAS), $((SECONDS - I)) segundos"; exit $MAL
