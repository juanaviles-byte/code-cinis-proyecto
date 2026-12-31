"""Copia la app base a una carpeta de armado y le cambia solo lo que esta edición necesita. El original no se toca."""
import sys, pathlib
raiz, sale, version = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), sys.argv[3]
def cambia(t, a, b):
    assert t.count(a) == 1, f"esperaba uno y hay {t.count(a)}: {a[:60]}"
    return t.replace(a, b)
for f in (raiz / "app/src/nexo/app").glob("*.java"):
    t = f.read_text(encoding="utf-8").replace("app.nexoarcano.R", "app.nexoarcano.honor.R")
    for a, b in (("de la tablet", "del teléfono"), ("a la tablet", "al teléfono"), ("la tablet", "el teléfono"), ("La tablet", "El teléfono")): t = t.replace(a, b)
    if f.name == "Instalador.java":
        for a in ("static long codigo(", "static String revisar(", "static void instalar("): t = cambia(t, "    " + a, "    public " + a)
        t = cambia(t, "    static volatile Oyente oyente;", "    public static volatile Oyente oyente;"); t = t.replace("    interface Oyente", "    public interface Oyente")
    if f.name == "Principal.java":
        t = cambia(t, "numero = new java.util.concurrent.atomic.AtomicInteger(1)", "numero = new java.util.concurrent.atomic.AtomicInteger((int) (System.currentTimeMillis() / 1000))")
        t = cambia(t, 'VERSION = "0.4.8"', f'VERSION = "{version}"')
        t = cambia(t, "if (t - pideSalir < 2500) moveTaskToBack(true);", "if (true) finish();")
        t = cambia(t, "if (enCubos) { recuerda(false); despierta(null); }", '''String va = getIntent().getStringExtra("lugar"); boolean aEstante = "estante".equals(va), teclas = "teclado".equals(va), en = va != null && !aEstante && !teclas; if (teclas) ui.postDelayed(() -> { if (!isDestroyed()) { mostrar(pPC); activarAzul(); } }, 1500); if (en) lugar.en(va);
        if (enCubos) { recuerda(false); despierta(en ? lugar : null); } else if (en) despierta(lugar); if (aEstante) for (int k = 1; k < 6; k++) ui.postDelayed(() -> { if (!isDestroyed() && !yaEstante) { if (enCubos) cubos.abrir("estante"); else abrirEstante(); yaEstante = estante != null && estante.abierto(); } }, k * 900);''')
        t = cambia(t, "    /** Por ahora la meta es 60 cuadros", "    private boolean yaEstante;\n    /** Por ahora la meta es 60 cuadros")
    d = sale / "nexo/app" / f.name; d.parent.mkdir(parents=True, exist_ok=True); d.write_text(t, encoding="utf-8", newline="\n")
