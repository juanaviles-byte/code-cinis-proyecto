#!/bin/bash
# Saca de una copia todo lo que es solo de la tablet del autor. Uso: sin-autor.sh <copia de los recursos> <copia de las fuentes>. Falla si algo queda.
set -e; quita() { local n=0; until rm -rf "$@" 2>/dev/null; do n=$((n+1)); [ $n -lt 40 ] || { echo "No pude borrar: $*"; exit 1; }; sleep .25; done; } # Windows a veces retiene un archivo recién copiado
R=$1; F=$2; L=$R/aspectos/lista-autor.txt
for id in $(cat "$(dirname "$0")/../motor/recursos/aspectos/lista-autor.txt" | tr -d '\r'); do
  while read -r f; do quita "$f"; done < <(find "$R" -type f -name "*$id*"); sed -i "/^$id /d" $R/bloques/estante.txt; done
quita $L $R/comun/mascara.txt $R/bloques/dibujos-7.txt; sed -i '/^# ---- Solo del autor/,$d' $R/bloques/modelos.txt $R/bloques/recorrido.txt
quita $F/bloques/src/nexo/bloques/{Grupo6,MascaraBloques}.java $F/motor/src/nexo/motor/MascaraBase.java; quita $F/comun/src/nexo/rostro
sed -i '/case "incrustar"/d; s/, "incrustar"//' $F/motor/src/nexo/motor/Guion.java
sed -i 's/try { l.addAll(nexo.ficha.Ficha.lista(texto("aspectos\/lista-autor.txt"))); } catch (IOException sinAutor) { } //; /«lista-autor.txt»/d' $F/motor/src/nexo/motor/Recursos.java
sed -i 's/, new Grupo6()//' $F/bloques/src/nexo/bloques/Grupo.java; sed -i 's/ + "\\n" + rec.texto("dibujos-7.txt")//' $F/bloques/src/nexo/bloques/Interfaz.java; sed -i 's/case "incrustar": d = new MascaraBase(this, recursos); break; //' $F/motor/src/nexo/motor/Escena.java
# las páginas nuevas: ni las dos del autor, ni sus datos, ni sus nombres
N=$F/comun/src/nexo/nuevo; quita $R/comun/datos/autor $N/{Cara,PaginaFicha,PaginaMascara,PaginaCriaturas,PaginaMetal,PaginaTerminal}.java; sed -i '/^ *\/\/ ---- solo del autor/,/^ *\/\/ ---- fin/d' $N/Cuaderno.java; sed -i '/solo del autor \*\//d' $N/Datos.java
# Estas frases se colaron una vez en los textos de todas las ediciones: si vuelven, no se arma.
! grep -rniE '^criaturas\||cinco rostros|doce cuerpos|rostros para la m.{1,2}scara|criaturas y rostros|se transforma guarda' $R/comun/datos $F || { echo "Un texto del autor está en los datos de todas las ediciones."; exit 1; }
[ ! -f $R/comun/datos/mazos.txt ] || sed -i '/^[^|]*|[^|]*||/d' $R/comun/datos/mazos.txt
! grep -rliE '"(rostro|rostros|cuerpo|cuerpos|metal-[a-z]+|ficha-[a-z]+)"|PaginaFicha|PaginaMascara|PaginaCriaturas|PaginaMetal|PaginaTerminal|Página cerrada|clase-nueva|autor/terminal|datos/autor|nuevo\.Cara' $R $F || { echo "Quedó algo de las páginas del autor."; exit 1; }
# Un mineral público comparte palabra con una de ellas: sus renglones (tabla de minerales, nombres y color) se apartan antes de buscar.
publico='s/^azogue[|]Azogue[|]//I; s/"azogue", "verdacero"|"Azogue", "Verdacero"| azogue [0-9a-f]{6}//Ig'
for id in $(cat "$(dirname "$0")/../motor/recursos/aspectos/lista-autor.txt" | tr -d '\r'); do
  while read -r f; do sed -E "$publico" "$f" | grep -qi "${id%%_*} \|$id\|incrustar\|mascara\|lista-autor" && { echo "Quedó algo del autor en la copia: $f"; exit 1; }; done < <(grep -rli "${id%%_*} \|$id\|incrustar\|mascara\|lista-autor" $R $F); done; true
