"""Arma el libro del Maestro Fúngico para la app base, a partir del libro inicial y con los colores de su pliego. Escribe solo en la carpeta de activos de esta edición."""
import sys, re, colorsys, pathlib
raiz, act = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]); ID = "maestro_fungico"
lee = lambda p: (raiz / p).read_text(encoding="utf-8"); 
def pon(p, t): q = act / p; q.parent.mkdir(parents=True, exist_ok=True); q.write_text(t, encoding="utf-8", newline="\n")
def tuerce(m):
    x = m.group(0); r, g, b = (int(x[i:i + 2], 16) / 255 for i in (0, 2, 4)); h, s, v = colorsys.rgb_to_hsv(r, g, b)
    if s < .28 or not (h < .15 or h > .9): return x
    if h > .9 or h < .035 or s > .62 and v > .4: h, s = .489, min(.78, s * .95)   # rojos y naranjas: turquesa
    else: h, s = .09, s * .55                                                     # maderas: corteza
    return "%02x%02x%02x" % tuple(round(c * 255) for c in colorsys.hsv_to_rgb(h, s, v))
hexa = re.compile(r"(?<![0-9a-zA-Z.])[0-9a-f]{6}(?![0-9a-zA-Z])")
brasa = "brasa viva 0f2224 2a1c3a 2cb9b2 7ce3db dffcf8\nbrasa apagada 45423f 5d5a57 3a3735 4c4845 605b57\nbrasa mala 1c1408 3a2a12 5a3c12 b87a1c ffc860\n"
pon(f"comun/fichas/{ID}.txt", f"id {ID}\nnombre Maestro Fúngico\npilares oficio\nfrase Oficio\nartefacto Cama de siembra\n" + brasa)
pon(f"comun/materia/{ID}.txt", "material barrido_vivo fuego color=dffcf8,7ce3db,2cb9b2,14605c vida=20 muere=barrido_resto:.35\nmaterial barrido_resto polvo color=7a48b0,14807f,7ce3db,4a4034 densidad=6 resbala=.5\nreaccion barrido_resto vacio -> vacio vacio .035\n")
a = [l for l in lee("motor/recursos/aspectos/inicial.txt").splitlines() if not re.match(r"(signos|vivo|papel|tinta|brasa|chispas|flota|ayuda|pagina|cuero|canto|metal) ", l)]
cabeza = "signos ramas\npapel dccfa8 dccfa8\ntinta 3a3020 3a3020\ncuero 4a4034\nmetal 8a7a62\ncanto cebb8f\nbrasa viva roca=0f2224 calor=1\nbrasa apagada roca=6a675c calor=0.06\nbrasa mala roca=3a2a12 calor=0.1\nchispas 7ce3db b98ae6\nflota esporas 12 7ce3db b98ae6\npagina Une cuatro hongos en la Cama de siembra.\n"
pon(f"aspectos/{ID}.txt", cabeza + hexa.sub(tuerce, "\n".join(l for l in a if not l.startswith("#"))) + "\n")
b = lee("bloques/recursos/clases/inicial.txt").splitlines()
b = [l for l in b if not re.match(r"(acento|panel|boton|cielo|niebla|# El libro) ?", l)]
pon(f"bloques/clases/{ID}.txt", "acento 7ce3db\npanel cebb8f\nboton 1c5e5b\n" + hexa.sub(tuerce, "\n".join(b)) + "\ncielo 6c8a86 3\nniebla 0c1413 10 28\n")
lista = act / "aspectos/lista.txt"; t = lista.read_text(encoding="utf-8").rstrip("\n"); lista.write_text(ID + "\n" + t + "\n", encoding="utf-8", newline="\n")
