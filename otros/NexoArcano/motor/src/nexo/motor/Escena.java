package nexo.motor;

import java.util.ArrayList;
import java.util.List;

/**
 * El libro vivo. La pantalla es la página: el vidrio coincide con el papel y la magia sale hacia quien mira.
 * No sabe quién lo dibuja: los dos motores leen la misma lista de piezas y luces.
 */
public final class Escena {
    /** Acabados: opaco con textura, página escrita y vidrio. */
    public static final int OPACO = 0, PAGINA = 1, VIDRIO = 2;
    public static final int NADA = 0, FAROL = 1, TINTERO = 2, BRUJULA = 3, MOCHILA = 4, PALANCA = 5, LIBRO = 6, VETA = 7, BROCHE = 8, CINTA = 20, BOTON = 40;

    public static final class Pieza { public int turno;
        public final String nombre; public final Malla malla; public final int acabado; public int textura; public float metal, aspereza; public final float relieve;
        public float[] matriz = Mate.identidad(); public boolean visible = true, sombra = true, viva; public float brillo = 1; public Pagina pagina; /** -1 si es página izquierda, 1 si es derecha. */ public int lado = 1; /** Color propio de la clase y cuánto manda. */ public final float[] tinte = new float[4];
        Pieza(String n, Malla m, int acabado, int textura, float metal, float aspereza, float relieve) { nombre = n; malla = m; this.acabado = acabado; this.textura = textura; this.metal = metal; this.aspereza = aspereza; this.relieve = relieve; }
    }
    public static final class Luz { public float x, y, z, r, g, b, fuerza; Luz(float x, float y, float z, int c, float f) { this.x = x; this.y = y; this.z = z; color(c); fuerza = f; } void color(int c) { r = q(c >> 16); g = q(c >> 8); b = q(c); } static float q(int c) { return (float) Math.pow((c & 255) / 255.0, 2.2); } }

    public final List<Pieza> piezas = new ArrayList<>();
    /** 0 farol · 1 a 3 veta · 4 llama o signo. Potencia en candelas, un cuadrito = un metro. */
    public final Luz[] luces = {new Luz(-26, 5, -8, 0xffb05a, 0), new Luz(0, 2.4f, -6.5f, 0xff7a24, 0), new Luz(0, 2.4f, 0, 0xff7a24, 0), new Luz(0, 2.4f, 6.5f, 0xff7a24, 0), new Luz(-8.6f, 7, 0, 0xff8a30, 0)};
    public final float[] solDir = Mate.unitario(.50f, -1, .30f), solColor = {1, .93f, .84f}, ambiente = {.27f, .235f, .21f}, ambienteAbajo = {.10f, .06f, .04f};
    private static final float SOL = 3.7f; public float sol = SOL;

    static final float G = 2.0f, C = .6f, L = 15.2f, W = 2 * G + C, MEDIO = W / 2, PISO = C + .22f;
    /** Altura del vidrio: lo que está más arriba sobresale de la pantalla; lo de abajo se ve hundido. */
    static final float PLANO = PISO + 2.45f, PISO_MARCO = PISO + .2f, OJO = 47;
    private static final int HOJAS = 4, TRAMOS = 20;
    private final Fuente fuente;
    /** Largo de la página, de arriba abajo: se ajusta a la pantalla. */
    private float fondo = 21.7f;
    public final Magia magia;
    public Pagina izq = new Pagina(), der = new Pagina(), frente = new Pagina(), dorso = new Pagina();

    private final Malla bloqueD = new Malla(), bloqueI = new Malla(), cimaD = new Malla(), cimaI = new Malla(), sueltas = new Malla(), hojaF = new Malla(), hojaR = new Malla(), cintas = new Malla(), correa = new Malla();
    private final Malla letreros = new Malla(); private Pieza pLetreros;
    private final Malla orilla = new Malla(), esquinas = new Malla(); private Pieza pOrilla, pEsquinas;
    private Pieza pTapaD, pTapaI, pCantosD, pCantosI, pParches, pPuntadas, pHebilla, pLomo, pGrieta, pBloqueD, pBloqueI, pCimaD, pCimaI, pSueltas, pHojaF, pHojaR, pCintas, pCorrea, pFarolLlama, pAguja, pMango, pMagia;
    private final float[] hx = new float[TRAMOS + 1], hy = new float[TRAMOS + 1], angD = new float[TRAMOS];
    private float paso; private boolean vez;

    // estado que cambia
    public float apertura() { return apertura; } float hora; private float apertura, aperturaBloque = -1, meta; private float hojaP = -1, hojaV, hojaMeta; private boolean hojaEnDedo, haciaAtras;
    public float inclinaX, inclinaY; private float inX, inY;
    public boolean dibujando; private float brasaSuave = .75f;
    /** Brasa del personaje, de 0 a 1: llega del juego. */
    public float brasa = .75f;
    /** Mala senda: la brasa se ensucia con el material propio de su pilar. */
    public boolean malaSenda; private float malaSuave;
    /** Aliento sobre la veta: el soplo o el dedo encima. Solo aviva la vista. */
    public float soplo; float tocaX, tocaZ; private float sopla; private boolean tocando, sobreVeta;
    private float lanzar, palancaHacia, palancaAng, farolTono = 1, agujaV, agujaA; private int hojaN;
    public boolean palancaArriba; public int chispas = 70;

    /** Orden de dibujo, de lo más cercano al ojo a lo más hondo. */
    private void turnos() { for (Pieza p : piezas) p.turno = 5; for (Pieza p : obras) p.turno = 1; pBotones.turno = 1; pTextos.turno = 0; pMagia.turno = 0; polvo.p.turno = 0; pLetreros.turno = 1; pHojaF.turno = pHojaR.turno = 1; pCimaD.turno = pCimaI.turno = 2; pHilos[0].turno = pHilos[1].turno = pNudos.turno = pPliegue.turno = 2; pBloqueD.turno = pBloqueI.turno = 4; pCintas.turno = 6; pOrilla.turno = pEsquinas.turno = 7; for (Pieza p : pMarco) if (p != null) p.turno = 6; pFondo[0].turno = pFondo[1].turno = 8; }

    /** Solo en el PC: suma los libros que todavía no tienen su tapa y sus seis objetos. La app nunca los muestra. */
    public static boolean PENDIENTES;
    public Escena(Fuente fuente, int candidatos, Recursos rec) throws java.io.IOException {
        this.fuente = fuente; magia = new Magia(candidatos); List<String> van = rec.libros(); if (PENDIENTES) van.addAll(nexo.ficha.Ficha.lista(rec.texto("aspectos/pendientes.txt"))); for (String id : van) try (java.io.InputStream a = rec.abrir("aspectos/" + id + ".txt")) { libros.put(id, Aspecto.leer(a, rec.ficha(id))); }
        viste = vestia = libros.values().iterator().next(); construir(); polvo = new Polvo(this, rec, libros.keySet()); polvo.p = viva("materia viva", polvo.malla, OPACO, Texturas.LISO, 1, 0); polvo.p.sombra = false; dinamicas(rec); turnos(); alVestir(); actualizar(0);
    }

    private Pieza pon(String n, Malla m, int acabado, int tex, float metal, float asp, float rel) { m.listo(); Pieza p = new Pieza(n, m, acabado, tex, metal, asp, rel); piezas.add(p); return p; }
    private Pieza viva(String n, Malla m, int acabado, int tex, float asp, float rel) { Pieza p = pon(n, m, acabado, tex, 0, asp, rel); p.viva = true; return p; }

    private void construir() {
        Malla m; for (int s = 0; s < 2; s++) { Objetos.cuero(m = new Malla(), PISO_MARCO, s * 2 - 1); pFondo[s] = pon("cuero " + s, m, OPACO, Texturas.CUERO, 0, 1, 1); pFondo[s].sombra = false; } pOrilla = pon("orilla", orilla, OPACO, Texturas.CUERO, 0, .95f, 1); pEsquinas = pon("esquinas", esquinas, OPACO, Texturas.METAL, 1, 1, 1);
        for (int i : OBJETOS) objeto(i); marcos();

        int cuero = Malla.rgb(0x6a2a24), borgona = Malla.rgb(0x7a2b38), marron = Malla.rgb(0x8a4f2a), carbon = Malla.rgb(0x45434a), cobre = Malla.rgb(0xd9805a), costilla = Malla.rgb(0x7d4627);
        Malla t = new Malla().caja(8.1f, -C / 2, 0, 16.3f, C, TAPA, .18f, 1 / 13f, cuero); pTapaD = pon("tapa derecha", t, OPACO, Texturas.CUERO, 0, 1, 1);
        t = new Malla().caja(-8.1f, -C / 2, 0, 16.3f, C, TAPA, .18f, 1 / 13f, cuero); pTapaI = pon("tapa izquierda", t, OPACO, Texturas.CUERO, 0, 1, 1);
        for (int s = -1; s <= 1; s += 2) {
            t = new Malla();
            for (int k = -1; k <= 1; k += 2) { t.caja(s * 14.95f, -C / 2, k * 10.25f, 3.6f, C + .34f, 1.15f, .13f, .12f, cobre).caja(s * 15.95f, -C / 2, k * 9.15f, 1.15f, C + .34f, 3.4f, .13f, .12f, cobre); }
            Pieza p = pon(s > 0 ? "cantoneras derechas" : "cantoneras izquierdas", t, OPACO, Texturas.METAL, 1, 1.05f, 1); if (s > 0) pCantosD = p; else pCantosI = p;
        }
        // tapa de afuera, como el libro 2 de la lámina 0. La distancia se mide desde el lomo.
        t = new Malla(); float fuera = -C - .06f;
        parche(t, .6f, 8.0f, -10.2f, -2.6f, marron); parche(t, 8.1f, 15.8f, -10.2f, -4.0f, carbon); parche(t, 8.1f, 15.8f, -3.9f, 10.2f, borgona); parche(t, .6f, 8.0f, -2.5f, 3.6f, carbon); parche(t, .6f, 8.0f, 3.7f, 10.2f, marron);
        pParches = pon("parches", t, OPACO, Texturas.CUERO, 0, 1, 1);
        t = new Malla(); int hilo = Malla.rgb(0xff8a1f, .55f);
        for (int i = 0; i < 8; i++) { t.caja(-8.05f, fuera - .1f, -9 + i * 2.6f, .62f, .16f, .95f, .07f, .1f, hilo); if (i < 5) { t.caja(-1.6f - i * 1.4f, fuera - .1f, -2.55f, .85f, .16f, .55f, .07f, .1f, hilo).caja(-1.6f - i * 1.4f, fuera - .1f, 3.65f, .85f, .16f, .55f, .07f, .1f, hilo).caja(-9.1f - i * 1.45f, fuera - .1f, -3.95f, .85f, .16f, .55f, .07f, .1f, hilo); } }
        pPuntadas = pon("puntadas", t, OPACO, Texturas.TELA, 0, 1, 1);
        t = new Malla(); for (int s = -1; s <= 1; s += 2) t.caja(-12.6f + s * 1.35f, -C - .28f, 0, .6f, .5f, 3.6f, .12f, .12f, cobre).caja(-12.6f, -C - .28f, s * 1.5f, 3.2f, .5f, .6f, .12f, .12f, cobre);
        pHebilla = pon("hebilla", t, OPACO, Texturas.METAL, 1, 1, 1);
        // lomo: el eje x va de la bisagra trasera a la delantera; hacia afuera es -y
        t = new Malla().caja(W / 2, 0, 0, W + .3f, C, TAPA, .18f, 1 / 13f, Malla.rgb(0x57221e)); for (int i = 0; i < 5; i++) t.caja(W / 2, -C * .52f, -8.6f + i * 4.3f, W + .7f, .62f, 1.7f, .2f, 1 / 13f, costilla);
        pLomo = pon("lomo", t, OPACO, Texturas.CUERO, 0, 1, 1);
        pGrieta = pon("grieta del lomo", grietaLomo, OPACO, Texturas.LISO, 0, 1, 0);

        pBloqueD = viva("hojas derechas", bloqueD, OPACO, Texturas.CANTO, 1, 1); pBloqueI = viva("hojas izquierdas", bloqueI, OPACO, Texturas.CANTO, 1, 1);
        pCimaD = viva("página derecha", cimaD, PAGINA, Texturas.PERGAMINO, 1, .6f); pCimaD.pagina = der; pCimaI = viva("página izquierda", cimaI, PAGINA, Texturas.PERGAMINO, 1, .6f); pCimaI.pagina = izq; pCimaI.lado = -1;
        pSueltas = viva("hojas sueltas", sueltas, OPACO, Texturas.PERGAMINO, 1, .6f);
        pHojaF = viva("hoja, cara", hojaF, PAGINA, Texturas.PERGAMINO, 1, .6f); pHojaR = viva("hoja, dorso", hojaR, PAGINA, Texturas.PERGAMINO, 1, .6f); pHojaR.lado = -1;
        pCintas = viva("cintas", cintas, OPACO, Texturas.TELA, 1, 1); pCorrea = viva("correa", correa, OPACO, Texturas.CUERO, 1, 1);
        for (int i = 0; i < 2; i++) pHilos[i] = viva("costura " + i, costura.hilos[i], OPACO, Texturas.TELA, 1, 1); pNudos = viva("nudos de la costura", costura.nudos, OPACO, Texturas.LISO, .8f, 0); pNudos.sombra = false; pPliegue = viva("pliegue", costura.pliegue, OPACO, Texturas.LISO, 4, 0); pPliegue.sombra = false;
        for (int i = 0; i < 4; i++) pGrupo[i] = pon("pieza " + i, grupo[i], OPACO, Texturas.BLOQUE, 0, 1, 1); pTapaClase = pon("tapa de la clase", tapaClase, OPACO, Texturas.CUERO, 0, 1, 1); pTapaMetal = pon("metal de la tapa", tapaMetal, OPACO, Texturas.METAL, .8f, 1.05f, 1); pMarca = pon("mi marca", mallaMarca, OPACO, Texturas.METAL, .35f, 1, .5f); pHojitas = viva("hojas del lomo", hojitas, OPACO, Texturas.LISO, 1, 0); pHojitas.sombra = false;
        pBotones = viva("botones", placas, OPACO, Texturas.METAL, 1, .6f); pTextos = viva("textos de botones", textos, OPACO, Texturas.LISO, 1, 0); pTextos.sombra = false;
        pLetreros = viva("nombres", letreros, OPACO, Texturas.LISO, 1, 0); pLetreros.sombra = false;
        pMagia = viva("magia", magia.malla, OPACO, Texturas.LISO, 1, 0); pMagia.sombra = false;
    }
    private static void parche(Malla m, float d0, float d1, float z0, float z1, int c) { m.caja(-(d0 + d1) / 2, -C - .02f, (z0 + z1) / 2, d1 - d0, .2f, z1 - z0, .1f, 1 / 13f, c); }

    private final float[][] lugares = new float[9][3]; private final List<List<Pieza>> partes = new ArrayList<>(); private final List<float[]> propias = new ArrayList<>(); private final float[][] bases = new float[9][];
    { for (int i = 0; i < 9; i++) partes.add(new ArrayList<>()); }
    private void objeto(int cual) {
        int desde = piezas.size(); Malla a = new Malla(), b = new Malla(), c = new Malla();
        switch (cual) {
            case FAROL: Objetos.farolHierro(a); pon("farol", a, OPACO, Texturas.METAL, .85f, 1.35f, 1); Objetos.farolLlama(b); pFarolLlama = pon("llama del farol", b, OPACO, Texturas.LISO, 0, 1, 0); pFarolLlama.sombra = false; Objetos.farolVidrio(c); pon("vidrio del farol", c, VIDRIO, Texturas.LISO, 0, .12f, 0).sombra = false; break;
            case TINTERO: Objetos.tinteroTinta(a); pon("tinta", a, OPACO, Texturas.LISO, 0, .55f, 0); Objetos.pluma(b); pon("pluma", b, OPACO, Texturas.TELA, 0, 1, .3f); piezas.get(piezas.size() - 1).matriz = Mate.cadena(Mate.mover(0, 2.2f, 0), Mate.escalar(.76f, .76f, .76f)); Objetos.tinteroVidrio(c); pon("tintero", c, VIDRIO, Texturas.LISO, 0, .1f, 0); break;
            case BRUJULA: Objetos.brujula(a); pon("brújula", a, OPACO, Texturas.METAL, 1, 1, 1); Objetos.brujulaEsfera(b); pon("esfera", b, OPACO, Texturas.LISO, 0, 1, 0); Objetos.brujulaAguja(c); pAguja = pon("aguja", c, OPACO, Texturas.METAL, .3f, 1, 0); break;
            case MOCHILA: Objetos.mochila(a); pon("mochila", a, OPACO, Texturas.CUERO, 0, 1, 1.2f); Objetos.mochilaMetal(b); pon("hebilla de la mochila", b, OPACO, Texturas.METAL, 1, 1, 1); break;
            case BROCHE: Objetos.brocheCuero(a); pon("correa del broche", a, OPACO, Texturas.CUERO, 0, 1, 1); Objetos.broche(b); pon("broche", b, OPACO, Texturas.METAL, 1, 1, 1); break;
            default: Objetos.palancaBase(a); pon("base de la palanca", a, OPACO, Texturas.MADERA, 0, .9f, 1); Objetos.palancaMetal(b); pon("palanca", b, OPACO, Texturas.METAL, .9f, 1.1f, 1); Objetos.palancaMango(c); pMango = pon("mango", c, OPACO, Texturas.MADERA, .1f, .8f, .6f);
        }
        for (int i = desde; i < piezas.size(); i++) { partes.get(cual).add(piezas.get(i)); suelta.put(piezas.get(i), piezas.get(i).matriz); }
        comunes[cual] = partes.get(cual).size(); for (int k = 0; k < Formas.MATERIALES.length; k++) { boolean usa = false; for (Aspecto q : libros.values()) for (Formas.Forma f : q.objetos.getOrDefault(NOMBRE[cual], java.util.Collections.emptyList())) usa |= Formas.cual(f.material) == k; if (!usa) continue; Pieza p = propia[cual][k] = Formas.pieza(NOMBRE[cual], k); piezas.add(p); partes.get(cual).add(p); suelta.put(p, Mate.identidad()); }
    }
    /** Cómo se llama cada objeto en el archivo de una clase. */
    private static final String[] NOMBRE = {"", "farol", "tintero", "brujula", "mochila", "palanca", "", "", "broche"};
    private final int[] comunes = new int[9]; private final Pieza[][] propia = new Pieza[9][Formas.MATERIALES.length]; private final Aspecto[] puesto = new Aspecto[9];
    /** Le da al objeto la forma de una clase. Si la clase no lo describe, queda el del libro inicial. */
    private void formar(int o, Aspecto a) {
        if (puesto[o] == a) return; puesto[o] = a; List<Formas.Forma> l = a.objetos.get(NOMBRE[o]); for (int i = 0; i < comunes[o]; i++) partes.get(o).get(i).visible = l == null;
        for (Pieza p : propia[o]) if (p != null) p.malla.vaciar(); if (l != null) for (Formas.Forma f : l) Formas.poner(propia[o][Formas.cual(f.material)].malla, f, Mate.identidad()); for (Pieza p : propia[o]) if (p != null) p.malla.listo();
        if (o == FAROL) luces[0].color(a.farol);
    }

    // ---------- la tapa abierta: lo que asoma alrededor de las páginas ----------
    private final Pieza[] pMarco = new Pieza[Formas.MATERIALES.length]; private Aspecto marcoDe; private float mitad = 1;
    private void marcos() { for (Aspecto q : libros.values()) for (Formas.Forma f : q.marco) { int k = Formas.cual(f.material); if (pMarco[k] == null) piezas.add(pMarco[k] = Formas.pieza("tapa abierta", k)); } }
    /** Coloca los adornos: a lo largo del borde, en las esquinas, en el costado libre (acostada) y entre los objetos (parada). */
    private void armarMarco(Aspecto a) {
        marcoDe = a; for (Pieza p : pMarco) if (p != null) p.malla.vaciar(); float f = hondo(PISO_MARCO), x = hwFin * f - .02f, z0 = 19 - (hhFin + 19) * f, z1 = 19 + (hhFin - 19) * f, y = PISO_MARCO, col = (x + L + MEDIO + .25f) / 2;
        for (Formas.Forma q : a.marco) { Malla m = pMarco[Formas.cual(q.material)].malla; switch (q.donde) {
            case "borde": for (int l = 0; l < 4; l++) { boolean h = l < 2; int s = l % 2 == 0 ? -1 : 1; float largo = h ? 2 * x : z1 - z0; int n = Math.max(1, Math.round(largo / q.paso)); for (int i = 0; i < n; i++) { float t = ((i + .5f) / n - .5f) * largo; if (toca(q, h ? t : s) && !(q.lado == '^' && (l == 1 || !parado && !h && t > -1.5f))) Formas.poner(m, q, h ? marco(1, 0, 0, -s, t, y, s < 0 ? z0 : z1 + .36f) : marco(0, 1, -s, 0, s * (x + (parado ? 0 : .2f)), y, (z0 + z1) / 2 + t)); } } break;
            case "esquina": case "alta": for (int s = -1; s <= 1; s += 2) for (int j = -1; j <= (q.donde.equals("alta") ? -1 : 1); j += 2) if (toca(q, s)) Formas.poner(m, q, marco(-s, 0, 0, -j, s * x, y, j < 0 ? z0 : z1)); break;
            case "columna": if (!parado) for (int s = -1; s <= 1; s += 2) if (toca(q, s)) Formas.poner(m, q, marco(s, 0, 0, 1, s * col, y, z0)); break;
            case "entre": if (parado) for (int i = 0; i < 7; i++) Formas.poner(m, q, marco(i % 2 == 0 ? 1 : -1, 0, 0, 1, (i - 3) * (2 * hwFin - 1.1f) / 6, y, lugares[FAROL][1] - 2.75f)); break;
            default: throw new IllegalArgumentException(q.donde); } }
        for (Pieza p : pMarco) if (p != null) p.malla.listo(); int t = a.cubierta.equals("corteza") ? Texturas.MADERA : a.cubierta.equals("hierro") ? Texturas.METAL : Texturas.CUERO; for (Pieza p : new Pieza[] {pFondo[0], pFondo[1], pOrilla}) { p.textura = t; p.metal = 0; p.aspereza = t == Texturas.METAL ? 3 : p == pOrilla ? .95f : 1; }
    }
    private static boolean toca(Formas.Forma q, float x) { return q.lado == '*' || q.lado == '^' || (q.lado == 'i') == (x < 0); }
    /** Base plana: hacia dónde van el largo (ax, az) y el ancho (bx, bz) de la forma. */
    private static float[] marco(float ax, float az, float bx, float bz, float x, float y, float z) { return new float[] {ax, 0, az, 0, 0, 1, 0, 0, bx, 0, bz, 0, x, y, z, 1}; }
    /** Al cambiar de libro, los adornos se hunden en la tapa y brotan los nuevos; los objetos giran de a uno y se vuelven otros. */
    private void vestirMarco() {
        Aspecto a = cambia >= .5f ? viste : vestia; if (marcoDe != a) armarMarco(a); float s = cambia >= 1 ? 1 : Mate.paso(.04f, .40f, Math.abs(cambia - .5f)); mitad = 1 - s;
        for (int k = 0; k < pMarco.length; k++) if (pMarco[k] != null) { Pieza p = pMarco[k]; p.visible = apertura > .8f && s > .03f; p.matriz = Mate.por(pOrilla.matriz, Mate.cadena(Mate.mover(0, PISO_MARCO, 0), Mate.escalar(1, Math.max(.03f, s), 1), Mate.mover(0, -PISO_MARCO, 0))); if (k == 3) p.brillo = (.75f + .2f * Mate.vaiven(hora * .9f)) * (.45f + .55f * brasaSuave) + lanzar; }
        for (int s2 = 0; s2 < 2; s2++) cubrir(pFondo[s2], s2 == 0 ? vestia.cubreI : vestia.cubreD, s2 == 0 ? viste.cubreI : viste.cubreD); cubrir(pOrilla, vestia.cuero, viste.cuero);
    }
    /** El cuero se oscurece como quemado justo cuando cambia de material. */
    private void cubrir(Pieza p, int a, int b) { int c = cambia >= .5f ? b : a; float k = 1 - .9f * mitad; Aspecto.lineal(c == SIN ? 0x4e2a19 : c, p.tinte); for (int i = 0; i < 3; i++) p.tinte[i] *= k * k; p.tinte[3] = c == SIN ? mitad : Math.max(.94f, mitad); }
    private final float[] crece = new float[9];
    private void turnarse() { for (int i = 0; i < 6; i++) { int o = OBJETOS[i]; float p = cambia >= 1 ? 1 : Mate.topar((cambia - .06f - i * .09f) / .42f, 0, 1); formar(o, p >= .5f ? viste : vestia); float s = Math.abs(1 - 2 * p); crece[o] = s >= 1 ? 1 : Math.max(.02f, Mate.paso(0, 1, s) + .22f * (p > .5f ? (float) Math.sin(s * Math.PI) : 0)); rota[o] = s >= 1 ? 0 : 360 * p; } }
    private final float[] rota = new float[9];
    private final java.util.Map<Pieza, float[]> suelta = new java.util.IdentityHashMap<>();
    /** De izquierda a derecha cuando la pantalla está parada; acostada, tres a cada costado. */
    private static final int[] OBJETOS = {FAROL, BRUJULA, TINTERO, MOCHILA, PALANCA, BROCHE};
    /** Centro del objeto (alto y corrimiento), tamaño e inclinación propia. */
    private static final float[][] FICHA = {{}, {7.0f, 0, .186f, 0}, {5.2f, 1.0f, .225f, 0}, {.6f, -.35f, .245f, 42}, {3.6f, -1.0f, .172f, 0}, {2.0f, 0, .228f, 28}, {}, {}, {.4f, 0, .245f, 42}};
    /** Ficha de los objetos propios de una clase: todos caben en la misma caja, de 9 de ancho y 12 de alto. */
    private static final float[] DE_FRENTE = {5.4f, 0, .208f, 0};
    private static final float TAPA = 21.2f, CENTRO = 8.18f, FILO = .30f, MIRADA = -58;
    /** Acostada, de arriba abajo por cada costado: más grandes que el margen, descansan sobre el canto de las hojas. */
    private static final float[] SITIO = {.15f, 4.50f, 8.85f}; private float alza() { return parado ? 0 : 1.95f; }
    private void colocar() {
        float x = (L + MEDIO + .42f + hwFin * hondo(PISO_MARCO + 1) - FILO) / 2, fila = (fondo / 2 + 2.35f + czFin + hhFin - FILO - 1.35f) / 2;
        for (int i = 0; i < 6; i++) { float[] q = lugares[OBJETOS[i]]; q[2] = parado ? 1.04f : 1.26f; if (parado) { q[0] = (i - 2.5f) * (2 * hwFin - 1.1f) / 6; q[1] = fila; } else { x = Math.min(x, hwFin - FILO - 1.46f); q[0] = i < 3 ? -x : x; q[1] = czFin + SITIO[i % 3]; } }
    }
    /** Todos se ven desde el mismo ángulo: cada uno se vuelve hacia el ojo y se inclina igual que los demás. */
    private void ponerObjetos() {
        for (int o : OBJETOS) {
            float[] q = lugares[o], f = puesto[o].objetos.containsKey(NOMBRE[o]) ? puesto[o].fichas.getOrDefault(NOMBRE[o], DE_FRENTE) : FICHA[o]; float k = f[2] * q[2], x = q[0] + (parado ? cx : 0), y = PISO_MARCO + 1.0f * q[2] + alza(); float dx = cx - x, dy = PLANO + OJO - y, dz = cz + 19 - q[1];
            float ladea = (float) -Math.toDegrees(Math.atan2(dx, dy)), cabecea = (float) Math.toDegrees(Math.atan2(dz, Math.hypot(dx, dy)));
            float[] m = Mate.cadena(Mate.mover(x, y, q[1]), Mate.girar(2, ladea), Mate.girar(0, cabecea), Mate.girar(0, MIRADA + f[3]), Mate.girar(1, rota[o]), Mate.escalar(k * crece[o], k * crece[o], k * crece[o]), Mate.mover(f[1], -f[0], 0));
            bases[o] = m; for (Pieza p : partes.get(o)) p.matriz = Mate.por(m, suelta.get(p));
        }
        luces[0].x = lugares[FAROL][0] + (parado ? cx : 0); luces[0].z = lugares[FAROL][1]; luces[0].y = PISO_MARCO + 3f + alza();
    }
    /** La tapa es solo un filo: donde termina el libro termina la pantalla. */
    private void orilla() {
        orilla.vaciar(); esquinas.vaciar(); float g = FILO, y = PISO_MARCO + .30f, f = hondo(y), x = hwFin * f, z0 = 19 - (hhFin + 19) * f, z1 = 19 + (hhFin - 19) * f; int c = Malla.rgb(0x482818), uso = Malla.rgb(0xa35a38), co = Malla.rgb(0xd9805a);
        for (int l = 0; l < 4; l++) { // cuatro tiras lisas: el canto brillante por el uso, la cara de arriba y nada más
            boolean h = l < 2; int s = l % 2 == 0 ? -1 : 1; float largo = h ? 2 * x + 4 : z1 - z0 + 4, borde = h ? (s < 0 ? z0 : z1) : s * x, medio = h ? 0 : (z0 + z1) / 2; int n = Math.round(largo / 1.6f);
            for (int k = 0; k < 2; k++) { final int kk = k; orilla.tela(n, k == 0 ? 3 : 1, (u, w, p) -> { // el canto baja redondeado hasta la tapa
                float v = (h ? (s > 0) : (s < 0)) ? w : 1 - w, t = medio + (u - .5f) * largo, d, yy; if (kk == 0) { double q = v * Math.PI / 2; d = -g + g * .75f * (float) (1 - Math.cos(q)); yy = PISO_MARCO + .30f * (float) Math.sin(q); } else { d = -g * .25f + v * 2.2f; yy = y; }
                p[h ? 0 : 2] = t; p[h ? 2 : 0] = borde + s * d; p[1] = yy; }, largo / 13, k == 0 ? .04f : .17f, false, k == 0 ? uso : c); }
        }
        for (int s = -1; s <= 1; s += 2) for (int j = -1; j <= 1; j += 2) { float zz = j < 0 ? z0 : z1; esquinas.caja(s * (x - .5f), y, zz + j * (.1f - g / 2), 1.2f, .14f, g + .22f, .05f, .12f, co).caja(s * (x - g / 2 + .1f), y, zz - j * .5f, g + .22f, .14f, 1.2f, .05f, .12f, co); }
        orilla.listo(); esquinas.listo();
    }
    /** Cuánto más ancho se ve el mundo a esa altura que en el vidrio. */
    private static float hondo(float y) { return (OJO + PLANO - y) / OJO; }

    // ---------- pliegos: qué hay en cada par de páginas ----------
    /** Pliegos en orden. Las cintas saltan a ellos; pasando hojas se recorren todos. */
    public static final int PORTADA = 0, HOY = 1, TRAZO = 2, PROYECTAR = 3, OFICIO = 4, JURAMENTO = 5, MARCA = 6, ARBOL = 7, MISIONES = 8, CRONICA = 9, ULTIMO = 9, /** Las páginas del juego. No se llega pasando hojas: se abre y se cierra. */ CUADERNO = 10;
    private static final String[][] TEXTOS = {null,
        {"Hoy", "Llueve sobre el techo y el pozo está lleno.", "Ejemplo: aquí verás tu mundo de verdad."},
        {"Mi trazo", "Elige un conjuro y quema tu signo en el papel.", "Si te gusta, grábalo. Si no, vuélvelo ceniza."},
        {"Altar de brasa", "Gíralo con un dedo y acércalo con dos.", "Empújalo hacia arriba y saldrá a tu mundo."},
        null, {"Juramento", "Te comprometes a volver a encender cada brasa que apagues.", "Si lo rompes, la tuya se ensucia hasta que lo repares.", "Nadie te obliga. Lee antes de firmar."},
        {"Mi marca", "Dibuja un emblema que sea solo tuyo.", "Si lo grabas, quedará en la tapa del libro."}, {"Lo que despierta", "Cada brasa encendida es algo que ya sabes hacer.", "Las demás esperan. No dicen cuántas son."},
        {"Huellas", "Alguien pasó por aquí antes que tú.", "Sigue la luz: camina hacia donde debes ir."}, {"Crónica", "Cruzaste el paso de las torres caídas.", "Nadie recuerda quién las levantó. Tu libro, sí."}, null};
    private String[] textos(int n) { return n == PORTADA ? vestia.portada : n == OFICIO ? vestia.pagina : TEXTOS[n]; }
    private void escribir(Pagina p, int n) { p.limpiar(); String[] t = textos(n); if (t == null || t.length == 0) return; p.titulo(fuente, t[0]); for (int i = 1; i < t.length; i++) p.parrafo(fuente, t[i]); if (n == CRONICA && (cronicaParada = parado)) p.ruinas(302); }
    private boolean cronicaParada; private void escribirIzq(Pagina p, int n) { p.limpiar(); if (n == CRONICA) p.ruinas(); else if (n == JURAMENTO) p.parrafo(fuente, JURO); }
    static final String JURO = "Juro volver a encender cada brasa que apague."; void jurar() { izq.limpiar(); izq.parrafo(fuente, JURO); izq.escrito = 1; }
    private int dentro(int n) { return hojaN == CUADERNO ? vuelveA : Math.floorMod(n, ULTIMO + 1); }
    /** Abre un pliego pasando una sola hoja, venga de donde venga. */
    public void saltar(int n) { if (n <= ULTIMO) pasarA(n); }
    /** Lo que muestran las páginas del juego, o nada. */ private volatile nexo.nuevo.Escenario cuaderno; private int vuelveA; private boolean entro; nexo.nuevo.Escenario cuaderno() { return cuaderno; }
    /** Abre las páginas del juego en su propio pliego; con nada, vuelve al pliego de antes. */ public void cuaderno(nexo.nuevo.Escenario s) { cuaderno = s; entro = false; if (s != null && !abierto()) abrir(true); }
    private void llevarCuaderno() {
        nexo.nuevo.Escenario s = cuaderno; if (s == null) { if (hojaN == CUADERNO) pasarA(vuelveA); return; }
        if (hojaN != CUADERNO) { if (entro) { cuaderno = null; entro = false; s.listo = false; s.fuera = true; return; } if (listo()) { vuelveA = hojaN; pasarA(CUADERNO); } return; }
        entro = true; boolean si = listo() && presencia > .5f; if (si) { float[] v = s.hojas, h = new float[8]; for (int i = 0; i < 2; i++) { int l = parado ? (int) foco : i * 2 - 1; float x0 = 9, y0 = 9, x1 = -9, y1 = -9; for (int k = 0; k < 4; k++) { float[] a = enPapel(l, k % 2 == 0 ? 20 : Pagina.ANCHO - 20, k < 2 ? 18 : Pagina.ALTO - 18, aspectoYa); if (k == 0) { x0 = x1 = a[0]; y0 = y1 = a[1]; } else { x0 = Math.min(x0, a[0]); x1 = Math.max(x1, a[0]); y0 = Math.min(y0, a[1]); y1 = Math.max(y1, a[1]); } } h[i * 4] = x0; h[i * 4 + 1] = y0; h[i * 4 + 2] = x1 - x0; h[i * 4 + 3] = y1 - y0; } float d = 9; if (v != null) { d = 0; for (int i = 0; i < 8; i++) d = Math.max(d, Math.abs(v[i] - h[i])); } if (d > .0012f) s.hojas = h; } s.listo = si;
    }
    private void pasarA(int n) {
        if (n == hojaN || n < 0 || !listo()) return; if (din != null) din.salir(); boolean atras = n < hojaN; agarre = fondo * .28f; tomarHoja(atras, n); hojaEnDedo = false; hojaMeta = atras ? 0 : 1; hojaV = atras ? -1.6f : 1.6f; if (parado) foco = 1;
    }
    /** Cinta tocada: 0 Hoy · 1 Páginas · 2 Árbol · 3 Misiones · 4 Crónica. En Páginas, cada toque avanza a la siguiente. */
    public void cinta(int i) { saltar(i == 0 ? hojaN == HOY ? PORTADA : HOY : i == 1 ? hojaN >= TRAZO && hojaN < MARCA ? hojaN + 1 : TRAZO : i + 5); }
    /** El tintero abre Mi trazo. */
    public void tintero() { if (hojaN != TRAZO) saltar(TRAZO); else if (trazo.dibujando()) trazo.boton(0); }
    public int pliego() { return hojaN; }

    // ---------- lo que vive en las páginas ----------
    /** Lo que el libro pide al juego y lo que guarda. El juego contesta con «respuesta». */
    public interface Avisos { void pedir(String clave, byte[] datos); void guardar(String nombre, byte[] datos); }
    public Avisos avisos = new Avisos() { public void pedir(String c, byte[] d) { respuesta(true, ""); } public void guardar(String n, byte[] d) {} };
    private final List<Pieza> obras = new ArrayList<>(); private Dinamica[] dins; private Dinamica din; private Trazo trazo, marca; private Firma firma; /** Dónde quedó la última línea entre luz y sombra. */ float juicio = .5f; private Siembra siembra; private float presencia; private final java.util.Map<String, Dinamica> oficios = new java.util.HashMap<>();
    /** Zona libre de la página: centro, de arriba, hasta abajo, ancho. */
    final float[] hueco = {-8.75f, -10, 10, 14.6f};
    private Recursos recursos; /** Los artefactos propios de cada clase se arman recién cuando su libro se viste: la app abre antes y pesa menos. */
    private Dinamica oficio(Aspecto a) { String g = a.gesto, clave = g.equals("escudo") ? g + " " + a.id : g;
        Dinamica d = oficios.get(clave); if (d != null) return d; try { switch (g) {
            case "plazo": d = new RelojBase(this, recursos); break; case "forjar": d = new HerreriaBase(this, recursos); break; case "incrustar": d = new MascaraBase(this, recursos); break; case "voto": d = new VelaBase(this, recursos); break; case "escudo": d = new EscudoBase(this, recursos, a.id); break; case "umbral": d = new UmbralBase(this, recursos); break; case "cinturon": d = new CinturonBase(this, recursos); break; case "forja": d = new ForjaBase(this, recursos); break; case "corte": d = new CorteBase(this, recursos); break; case "sello": d = new PlanoBase(this, recursos); break; case "par": d = new RuedaBase(this, recursos); break; case "guardias": d = new GuardiasBase(this, recursos); break; case "urna": d = new UrnaBase(this, recursos); break; case "estrellas": d = new CartaBase(this, recursos); break; case "constructo": d = new ArmazonBase(this, recursos); break; case "pruebas": d = new PruebasBase(this, recursos); break; case "pulso": d = new HojaBase(this, recursos); break; case "tiro": d = new TiroBase(this, recursos); break; case "incienso": d = new InciensoBase(this, recursos); break; case "rastro": d = new RastroBase(this, recursos); break; case "pendon": d = new PendonBase(this, recursos); break; case "frontera": d = new FronteraBase(this, recursos); break; case "niebla": d = new NieblaBase(this, recursos); break;
            default: return null; } } catch (java.io.IOException x) { throw new java.io.UncheckedIOException(x); }
        oficios.put(clave, d); turnos(); return d;
    }
    private void dinamicas(Recursos rec) throws java.io.IOException { recursos = rec; trazo = new Trazo(this, false); marca = new Trazo(this, true); siembra = new Siembra(this); oficios.put("sembrar", siembra); oficios.put("verter", new Mezcla(this)); oficios.put("linea", new Linea(this)); oficios.put("eslabones", new Cadena(this)); dins = new Dinamica[] {null, new Paisaje(this, Paisaje.HOY), trazo, new Ritual(this), null, firma = new Firma(this), marca, new Paisaje(this, Paisaje.ARBOL), new Paisaje(this, Paisaje.ISLA), null, new Cuerpos(this)}; for (Dinamica d : dins) if (d instanceof Paisaje) ((Paisaje) d).preparar(viste); for (Pieza p : obras) p.visible = false; }
    Pieza obra(String n, Malla m) { Pieza p = viva(n, m, OPACO, Texturas.BLOQUE, 1, 1); obras.add(p); return p; } Pieza hierro(String n, Malla m) { Pieza p = pon(n, m, OPACO, Texturas.METAL, .75f, 1.1f, 1); obras.add(p); return p; }
    private void activar() { Dinamica va = hojaN == OFICIO ? oficio(vestia) : dins[hojaN]; if (din != null && din != va) din.salir(); din = va; presencia = 0; botones(); if (din != null) din.entrar(); }
    /** El último dibujo que se pidió grabar, y dónde: si la respuesta llega con la hoja ya pasada, igual se guarda. */ private Dinamica pidio; private String pideNombre; private byte[] pideSigno;
    void pedir(String c, byte[] d) { pidio = din; pideNombre = c.equals("juramento") ? "firma" : c.equals("marca") || c.startsWith("trazo:") ? c.replace(':', '-') : null; pideSigno = pideNombre == null ? null : d.clone(); avisos.pedir(c, d); } void guardar(String n, byte[] d) { avisos.guardar(n, d); }
    public void respuesta(boolean si, String razon) {
        Dinamica p = pidio; String n = pideNombre; pidio = null; pideNombre = null; if (n != null && p != null && (din != p || !p.aguarda())) { if (si) { recordar(n, pideSigno); guardar(n, pideSigno); } return; }
        if (din != null) { din.respuesta(si, razon); if (din instanceof Obra) ((Obra) din).saltos.contesta(si); }
    }
    /** Signos ya guardados en el aparato. */
    public void recordar(String nombre, byte[] d) { if (d.length != Pagina.LADO * Pagina.LADO) return; trazo.recordar(nombre, d); marca.recordar(nombre, d); if (nombre.equals("firma")) firma.recordar(d); if (nombre.equals("marca")) { marcaCalor = 0; estampar(d); } }
    public void olvidar() { trazo.olvidar(); marca.olvidar(); firma.recordar(null); estampar(null); } float[] guia(int i) { return din == null ? null : din.guia(i); }
    public void dosDedos(float abre, float gira) { if (din != null && presencia > .9f) din.dos(abre, gira); }
    void destello() { lanzar = 1; }
    /** Frontera entre luz y sombra: normal (x, z), distancia y fuerza de 0 a 1. Del lado positivo todo queda en sombra. */
    final float[] linea = new float[4]; float lineaViva = 1; void ponerLinea(float x, float z, float grados, int lado, float fuerza) { double a = Math.toRadians(grados); linea[0] = lado * (float) Math.cos(a); linea[1] = lado * (float) Math.sin(a); linea[2] = linea[0] * x + linea[1] * z; linea[3] = fuerza; }
    private float temblor; void golpe() { temblor = 1; lanzar = 1; } /** Con la tablet en las piernas, inclinarla no hace nada. */ public boolean apoyada; float inclinada() { return inX; } void llamarBrasa() { llama = 1; } private float llama;
    private final float[] obraLuz = new float[4]; void alumbrar(float x, float y, float z, float f) { obraLuz[0] = x; obraLuz[1] = y; obraLuz[2] = z; obraLuz[3] = f; }
    boolean enHueco() { return Math.abs(tocaX - hueco[0]) < hueco[3] / 2 + .2f && tocaZ > hueco[1] - .4f && tocaZ < hueco[2] + .4f && Math.abs(tocaX) < 14.3f; }
    float aspecto() { return aspectoYa; } float[] camara(float[] m) { return Mate.por(Mate.por(proyeccion(aspectoYa), vista()), m); }
    boolean sobreBrasa() { return Math.abs(tocaX) < 1.5f && Math.abs(tocaZ) < fondo / 2; }
    /** Recta que va del ojo al dedo: dos puntos. */
    float[] rayo(float x, float y, float asp) { float[] inv = Mate.inversa(Mate.por(proyeccion(asp), vista())), r = new float[6]; for (int k = 0; k < 2; k++) { float[] a = Mate.aplicar(inv, x * 2 - 1, 1 - y * 2, k * 2 - 1, 1); for (int i = 0; i < 3; i++) r[k * 3 + i] = a[i] / a[3]; } return r; }
    private void medirHueco() {
        float b = fondo / 2; hueco[0] = parado ? focoSuave * 8.75f : -8.75f; hueco[3] = 13.6f; Pagina p = foco > 0 ? der : izq; hueco[1] = parado && p.finTexto > 0 ? (p.finTexto - .5f) * fondo + .4f : -b + 1.1f; hueco[2] = b - 1.0f - (letras.length > 0 || din != null && din.reserva() ? 2.7f : 0);
    }

    // ---------- botones dentro del libro ----------
    private final Malla placas = new Malla(), textos = new Malla(); private Pieza pBotones, pTextos; private String[] letras = {}; private boolean cambianBotones; private int hundido = -1; private static final float ALTO_BOTON = PISO + 2.95f, K_BOTON = .066f;
    void botones(String... t) { letras = t; cambianBotones = true; hundido = -1; }
    private boolean botonesListos() { return letras.length > 0 && presencia > .8f && hojaP < 0 && cambia >= 1; }
    private float anchoBoton(int i) { return Math.max(4.4f, fuente.ancho(letras[i], 1) * K_BOTON + 1.5f); }
    private float xBoton(int i) { return hueco[0] + (i - (letras.length - 1) / 2f) * 7.2f; } private float zBoton() { return fondo / 2 - 2.05f; }
    /** Dónde está un botón, para el guion de pruebas. */
    public float[] lugarBoton(int i) { return new float[] {xBoton(i), ALTO_BOTON, zBoton()}; } int cuantosBotones() { return botonesListos() ? letras.length : 0; }
    private void armarBotones() {
        cambianBotones = false; placas.vaciar(); textos.vaciar(); int cobre = Malla.rgb(0xd9805a), cuero = Malla.rgb(0x3a1f14);
        for (int i = 0; i < letras.length; i++) { float x = xBoton(i) - hueco[0], a = anchoBoton(i), y = i == hundido ? -.16f : 0; placas.caja(x, y, 0, a, .30f, 1.9f, .08f, .12f, cobre); placas.caja(x, y + .10f, 0, a - .42f, .22f, 1.48f, .04f, .12f, cuero); letrero(textos, letras[i], x, y + .24f, -.02f, K_BOTON, Malla.rgb(i == hundido ? ENCENDIDO : CREMA, .42f), 0x160a05); }
        placas.listo(); textos.listo();
    }

    // ---------- el libro se viste de otra clase ----------
    private final java.util.Map<String, Aspecto> libros = new java.util.LinkedHashMap<>(); /** Lo que lleva puesto y lo que llevaba: iguales, salvo mientras cambia. */ public Aspecto viste, vestia; private float cambia = 1; private String espera;
    final float[] grieta = {1, .34f, .05f}; private final Malla[] grupo = {new Malla(), new Malla(), new Malla(), new Malla()}; private final Pieza[] pGrupo = new Pieza[4]; private final Malla tapaClase = new Malla(), hojitas = new Malla(); private Pieza pTapaClase, pTapaMetal, pMarca, pHojitas; private final Pieza[] pFondo = new Pieza[2]; private final Malla tapaMetal = new Malla(), mallaMarca = new Malla(); private byte[] miMarca; private float marcaCalor;
    /** Cuánto se alarga la tapa para cubrir las hojas: parada, la página es más larga. */
    private float largoTapa() { return Math.max(1, (fondo + .7f) / TAPA); }
    /** Lo plano se estira con la tapa; la pieza grande conserva su forma. */
    /** La grieta que se ve por el lomo cerrado, del color de la brasa de cada libro. */
    private final Malla grietaLomo = new Malla(); private void encenderLomo() { grietaLomo.vaciar(); for (int i = 0; i < 4; i++) for (int k = 0; k < 6; k++) grietaLomo.caja(W / 2 + (Mate.azar(i, k, 81) - .5f) * 1.5f, -C * .5f, -6.4f + i * 4.3f + (k - 2.5f) * .42f, .35f + .5f * Mate.azar(i, k, 82), .14f, .38f, .05f, .1f, Malla.rgb(viste.viva.lava, .5f + .5f * Mate.azar(i, k, 83))); grietaLomo.listo(); }
    private void armarTapa() { tapaNueva = true; encenderLomo(); tapaClase.vaciar(); tapaMetal.vaciar(); float k = largoTapa(); for (Aspecto.Caja q : viste.tapa) { float s = q.y + q.ay / 2 < .5f ? k : 1; (q.material.equals("metal") ? tapaMetal : tapaClase).caja(-q.x, -C - q.y, q.z * s, q.ax, q.ay, q.az * s, .08f, .1f, Malla.rgb(q.color, q.luz)); } tapaClase.listo(); tapaMetal.listo(); estampar(miMarca); }
    /** El emblema queda grabado en una placa de la tapa: donde diga el archivo de la clase, lejos de su pieza grande. */
    void estampar(byte[] s) { miMarca = s; mallaMarca.vaciar(); if (s != null) { float[] q = viste.marca; float l = q[3], c = l / Pagina.LADO; mallaMarca.caja(-q[0], -C - q[1], q[2], l + .9f, .14f, l + .9f, .06f, .1f, Malla.rgb(0x2b1d17)); for (int s4 = 0; s4 < 4; s4++) mallaMarca.caja(-q[0] + (s4 % 2 * 2 - 1) * (l / 2 + .22f), -C - q[1] - .10f, q[2] + (s4 / 2 * 2 - 1) * (l / 2 + .22f), .34f, .12f, .34f, .04f, .1f, Malla.rgb(0xd9a05a));
        for (int j = 0; j < Pagina.LADO; j++) for (int i = 0; i < Pagina.LADO; i++) if ((s[j * Pagina.LADO + i] & 255) > 90) { int k = i; while (k < Pagina.LADO && (s[j * Pagina.LADO + k] & 255) > 90) k++; mallaMarca.caja(-(q[0] - l / 2 + (i + k) / 2f * c), -C - q[1] - .11f, q[2] - l / 2 + (j + .5f) * c, (k - i) * c, .13f, c * 1.02f, .02f, .1f, Malla.rgb(0xffa238, 1)); i = k; } } mallaMarca.listo(); }
    /** Cierra el libro para que se vea cómo se graba, y lo vuelve a abrir en la misma página. */
    void mostrarTapa() { marcaCalor = 2; abrirEn(4.2f); }
    public Aspecto libro(String id) { return dar(Aspecto.completo(id)); }
    /** Un libro prestado se lee recién cuando hace falta, y no entra en la lista. */ private Aspecto prestado; private Aspecto dar(String id) { Aspecto a = libros.get(id); if (a != null || !Prestada.es(id)) return a; if (prestado == null || !prestado.id.equals(id)) try (java.io.InputStream e = recursos.abrir("aspectos/" + id + ".txt")) { prestado = Aspecto.leer(e, recursos.ficha(id)); } catch (java.io.IOException x) { return null; } return prestado; }
    public java.util.Collection<Aspecto> clases() { return libros.values(); }
    public void vestir(String id) { id = Aspecto.completo(id); Aspecto a = dar(id); if (a == null) return; espera = id; if (a != viste) for (Dinamica d : dins) if (d instanceof Paisaje) ((Paisaje) d).preparar(a); }
    /** Al abrir la app el libro ya viene vestido. */
    public void vestirYa(String id) { Aspecto a = dar(Aspecto.completo(id)); if (a == null || a == viste) return; for (Dinamica d : dins) if (d instanceof Paisaje) ((Paisaje) d).preparar(a); viste = a; alVestir(); }
    /** Lo que no debe perderse cuando el libro se duerme o juega una prueba: clase, página y el signo que aún no se graba. */
    public void dejar(nexo.ficha.Estado s) { s.clase = espera != null ? espera : viste.id; int va = hojaP >= 0 && !hojaEnDedo && hojaMeta > .5f != haciaAtras ? hojaVa : hojaN; s.en(nexo.ficha.Estado.LUGARES[va == CUADERNO ? vuelveA : va]); s.abierto = abierto() || cerradoPor > 0; s.juicio = juicio; s.sinSigno(); if (din instanceof Trazo) ((Trazo) din).dejar(s); }
    /** Vuelve a ese lugar de una vez, sin pasar hojas ni vestirse a la vista. */
    public void tomar(nexo.ficha.Estado s) {
        cancelar(); if (hojaP >= 0) terminarHoja(); if (din != null) din.salir(); din = null; Aspecto a = dar(Aspecto.completo(s.clase)); espera = null; if (a != null && a != viste) { for (Dinamica d : dins) if (d instanceof Paisaje) ((Paisaje) d).preparar(a); viste = a; }
        hojaN = s.pliego(); entro = false; juicio = s.juicio; foco = 1; abrir(s.abierto); apertura = meta; cerrada = !s.abierto; estrena = 9; alVestir(); if (s.clave != null && din instanceof Trazo) ((Trazo) din).tomar(s);
    }
    /** Suelta el dedo sin que cuente: Android tomó el gesto, giró la tablet o entró un segundo dedo. */
    /** Bajo el dedo hay algo que se arrastra: ahí no se vuelve la hoja. */ public boolean seArrastra(float x, float y, float a) { return din != null && presencia > .8f && din.encima(x, y, a); }
    public void cancelar() { hundido = -1; cambianBotones = true; if (enDin) din.corta(); duda = false; if (hojaEnDedo) { hojaEnDedo = false; hojaMeta = haciaAtras ? 1 : 0; } dedoArriba(); }
    // ---------- materia viva ----------
    Polvo polvo; private float estrena = 9, resta; private boolean cerrada = true;
    /** La ventana de granos sobre la zona libre de la página, o nada mientras el barrido la usa. */
    Polvo ventana(String s) { if (barre()) return null; float x = hueco[0], z = fondo / 2 - 1; if (z - hueco[1] < 4) return null; polvo.acostar(vestia.id, s, x - 6.7f, x + 6.7f, Math.max(hueco[1], -fondo / 2 + 1), z, magia.papel + .3f, .25f);
        boolean hay = letras.length > 0 && presencia > .3f; if (polvo.nueva || apoyo != (hay ? letras : null)) { for (int k = polvo.nueva ? 1 : 0; k < 2; k++) if (repisa != null || k == 1) for (int i = 0; i < (k == 0 ? repisa.length : hay ? letras.length : 0); i++) { float a = k == 0 ? repisa[i] : anchoBoton(i) / 2 + .1f, c = k == 0 ? repisaX[i] : xBoton(i) - hueco[0]; float[] p = polvo.donde(hueco[0] + c - a, ALTO_BOTON, zBoton() - 1), q = polvo.donde(hueco[0] + c + a, ALTO_BOTON, zBoton() + .95f); for (int y = Math.round(p[1]); y <= Math.round(q[1]); y++) for (int w = Math.round(p[0]); w <= Math.round(q[0]); w++) polvo.m.poner(w, y, k == 0 ? Polvo.NADA : Polvo.PARED); }
            polvo.nueva = false; apoyo = hay ? letras : null; repisa = new float[hay ? letras.length : 0]; repisaX = new float[repisa.length]; for (int i = 0; i < repisa.length; i++) { repisa[i] = anchoBoton(i) / 2 + .1f; repisaX[i] = xBoton(i) - hueco[0]; } } return polvo; }
    /** Los botones a la vista son repisas: lo que cae se posa sobre ellos y nunca los tapa. */ private String[] apoyo; private float[] repisa, repisaX;
    /** La misma ventana, de pie dentro de una maqueta. */
    Polvo ventana(String s, float[] mat, float x0, float y0, float z, int an, int al, float c) { if (barre()) return null; polvo.parar(vestia.id, s, mat, x0, y0, z, an, al, c); return polvo; }
    boolean es(String s) { return polvo.es(s); }
    private boolean barre() { return cambia < 1 || apertura < 1 || estrena < 1 || polvo.es("barrido") && polvo.granos > 0 || polvo.es("tapa") && polvo.granos > 0; }
    /** El barrido: el borde encendido que recorre las páginas al vestirse de otra clase y al abrir, y el polvo que suelta la tapa al moverse. */
    private void barrer(float dt) {
        if (apertura < 1) { // la tapa se mueve: su canto suelta granos, y al cerrarse sopla los que quedaban dentro
            boolean anda = apertura > .02f || !cerrada; if (!anda && !polvo.es("tapa")) return; polvo.acostar(vestia.id, "tapa", -17.4f, 17.4f, -fondo / 2 - 2, fondo / 2 + 4, PLANO + 1.4f, .29f); estrena = 0; resta = Math.min(40, resta + dt * (meta > .5f ? 620 : 1100));
            if (apertura > .05f && apertura < .97f) for (; resta >= 1; resta--) { float[] a = Mate.aplicar(pTapaI.matriz, -15.9f, 0, (polvo.suerte() - .5f) * 20, 1); polvo.soltar(polvo.suerte() < .45f ? "barrido_vivo" : "barrido_resto", a[0], a[1], a[2], 1, .5f); }
            if (apertura <= 0 && !cerrada) { cerrada = true; for (int i = 0; i < 520; i++) { float s = polvo.suerte() * 3, x = s < 1 ? s * 2 - 1 : s < 2 ? 1 : -1, z = s < 1 ? 1 : (s % 1) * 2 - 1; float[] a = Mate.aplicar(pTapaD.matriz, 8.1f + x * 8.3f, 0, z * 10.7f, 1); polvo.soltar(polvo.suerte() < .3f ? "barrido_vivo" : "barrido_resto", a[0], a[1], a[2], 1, .9f); } } return;
        }
        cerrada = false; float o = cambia < 1 ? onda() : estrena < 1 ? estrena * 1.2f - .1f : 2; if (cambia >= 1) estrena += dt / .95f; if (o > 1.02f) return; float an = L + MEDIO; if (cambia >= 1) polvo.acostar(vestia.id, "tapa", -17.4f, 17.4f, -fondo / 2 - 2, fondo / 2 + 4, PLANO + 1.4f, .29f); else if (parado) polvo.acostar(viste.id, "barrido", cx - 8.3f, cx + 8.3f, -fondo / 2 + .3f, fondo / 2 - .3f, magia.papel + .3f, .25f); else polvo.acostar(viste.id, "barrido", -an, an, -fondo / 2 + .3f, fondo / 2 - .3f, magia.papel + .3f, .25f);
        resta = Math.min(120, resta + dt * (cambia < 1 ? 2300 : 1100)); for (; resta >= 1; resta--) { int l = parado ? (int) foco : polvo.en(2) * 2 - 1; float u = o + (polvo.suerte() - .5f) * .07f; if (u < .02f || u > .985f) continue; polvo.soltar("barrido_vivo", l * u * an, magia.papel, (polvo.suerte() - .5f) * (fondo - 1), 1, .1f); }
    }
    float onda() { return cambia >= 1 ? -1 : cambia * 1.35f - .1f; }
    private void alVestir() {
        cambia = 1; vestia = viste; polvo.precargar(viste.id); Pagina.marco = Pagina.marco(viste.signos); for (Pagina p : new Pagina[] {frente, dorso}) p.limpiar(); escribir(der, hojaN); escribirIzq(izq, hojaN); der.escrito = izq.escrito = 0; activar(); armarPieza();
        armarTapa(); for (Luz l : new Luz[] {luces[1], luces[2], luces[3]}) l.color(viste.viva.lava); magia.chispaA = viste.chispaA; magia.chispaB = viste.chispaB;
    }
    /** La pieza grande del libro abierto: nace en el lomo y deja libres las páginas. */
    private void armarPieza() { float k = fondo / 21.75f; for (Malla m : grupo) m.vaciar(); for (Aspecto.Caja q : vestia.pieza) { boolean lomo = q.grupo == 0; grupo[q.grupo].caja(q.x, q.y + (lomo ? altoPagina(q.x) : 0), lomo ? q.z * k - fondo / 2 : q.z, q.ax, q.ay, lomo ? q.az * k : q.az, .05f, .125f, Malla.rgb(q.color, q.luz)); } for (Malla m : grupo) m.listo(); for (int i = 1; i < 4; i++) cabe[i] = caber(i); }
    /** Cuánto puede medir una parte de la pieza grande, meciéndose, sin rozar el texto ni salirse de la pantalla. */
    private final float[] cabe = {1, 1, 1, 1}; public float[] cabe() { return cabe; } private static final float AIRE = .22f;
    private float caber(int i) {
        Malla m = grupo[i]; if (m.nv == 0 || aspectoYa == 0) return 1; Aspecto.Grupo g = vestia.grupos[i]; float x0 = (L + MEDIO) * (Pagina.MARGEN - 2) / Pagina.ANCHO - AIRE, z0 = ((Pagina.MARGEN - 2f) / Pagina.ALTO - .5f) * fondo - AIRE, papel = PISO + G * 1.15f, ojoY = PLANO + OJO, arriba = czFin - hhFin; float[] e0 = parado ? new float[] {-CENTRO, CENTRO} : new float[] {0};
        for (float s = 1; s > .3f; s -= .04f) { boolean bien = true; for (int v = 0; v < 3 && bien; v++) { float[] mat = grupoEn(i, g, s * 1.1f, (v - 1) * g.mece * 1.5f, 1); for (int k = 0; k < m.nv && bien; k++) { float[] p = Mate.aplicar(mat, m.v[k * Malla.NUMEROS], m.v[k * Malla.NUMEROS + 1], m.v[k * Malla.NUMEROS + 2], 1); for (float ex : e0) { float f = (ojoY - papel) / (ojoY - p[1]), ff = OJO / (ojoY - p[1]), x = ex + (p[0] - ex) * f, z = czFin + 19 + (p[2] - czFin - 19) * f, zz = czFin + 19 + (p[2] - czFin - 19) * ff; if (zz < arriba + .05f || z > z0 && Math.abs(x) > x0) { bien = false; break; } } } } if (bien) return s; }
        return .3f;
    }
    private float[] grupoEn(int i, Aspecto.Grupo g, float s, float v, float pie) { return Mate.cadena(Mate.mover(g.x, PISO + py(0, 1) + g.y + (pie - 1) * .8f, g.z - fondo / 2), Mate.girar(2, v), Mate.girar(0, v * .5f), Mate.escalar(s, s, s)); }
    private void vestirse(float dt) {
        if (espera != null && cambia >= 1 && hojaP < 0 && (din == null || !din.ocupada())) { Aspecto a = dar(espera); espera = null; if (a != null && a != viste) { viste = a; oficio(a); cambia = 0; botones(); polvo.precargar(a.id); } }
        if (cambia < 1) { cambia = Math.min(1, cambia + dt / 1.7f); if (cambia >= 1) alVestir(); }
        float c = Mate.paso(0, 1, cambia); tenir(c, vestia.cuero, viste.cuero, pTapaD, pTapaI, pLomo); vestirMarco(); turnarse(); tenir(c, vestia.metal, viste.metal, pEsquinas, pCantosD, pCantosI, pHebilla); tenir(c, vestia.canto, viste.canto, pBloqueD, pBloqueI);
        float pie = cambia < 1 ? 1 - Mate.paso(0, .5f, cambia) : creceP; if (cambia >= 1) creceP = Math.min(1, creceP + dt / .9f); else creceP = 0; float[] base = Mate.mover(0, PISO + py(0, 1), 0);
        for (int i = 0; i < 4; i++) { Pieza p = pGrupo[i]; Aspecto.Grupo g = vestia.grupos[i]; p.sombra = g.sombra; p.visible = grupo[i].nt > 0 && apertura > .9f && pie > .02f; if (!p.visible) continue; if (i == 0) { p.matriz = Mate.cadena(base, Mate.mover(0, (pie - 1) * 1.3f, 0), Mate.escalar(1, pie, 1)); continue; }
            float s = pie * cabe[i] * (1 + .10f * lanzar), v = g.mece * (Mate.vaiven(hora * .9f + i * 2) + inX * 1.6f + lanzar * 1.2f); p.matriz = grupoEn(i, g, s, Mate.topar(v, -1.5f * g.mece, 1.5f * g.mece), pie); }
        pTapaClase.visible = apertura < .995f && !vestia.tapa.isEmpty(); if (!vestia.tapa.isEmpty()) pParches.visible = pPuntadas.visible = false; pTapaMetal.visible = pTapaClase.visible; pHebilla.visible &= vestia.hebilla; pTapaClase.matriz = pTapaMetal.matriz = pMarca.matriz = pHebilla.matriz; encajarTapa();
        if (marcaCalor > 1) { if (apertura <= 0) marcaCalor -= dt * 1.6f; if (marcaCalor <= 1) lanzar = 1; } else marcaCalor *= (float) Math.exp(-dt * .75f); pMarca.visible = miMarca != null && apertura < .995f && marcaCalor <= 1; pMarca.brillo = .10f + 1.5f * marcaCalor;
        Aspecto.lineal(Aspecto.mezcla(vestia.viva.grieta, viste.viva.grieta, c), grieta); float ap = Mate.paso(.8f, 1, 1 - brasaSuave); for (int i = 0; i < 3; i++) grieta[i] *= 1 - .6f * ap;
    }
    private float creceP;
    private static final int SIN = 0xffffff;
    private static void tenir(float c, int a, int b, Pieza... ps) { float m = Mate.mezcla(a == SIN ? 0 : .84f, b == SIN ? 0 : .84f, c); int q = a == SIN ? b : b == SIN ? a : Aspecto.mezcla(a, b, c); for (Pieza p : ps) { Aspecto.lineal(q, p.tinte); p.tinte[3] = m; } }

    // ---------- perfil de las páginas ----------
    /** Borde superior de las hojas, de la costura (u = 0) al canto (u = 1). a = 0 cerrado, 1 abierto. */
    private static float px(float u, float a) { return Mate.mezcla(-MEDIO * a, L, u); }
    private static float py(float u, float a) { float s = (float) Math.exp(-u * 8.5f), arco = G * (1.22f * (1 - s) * (1 - .24f * u * u)) + .35f * s; return Mate.mezcla(G, arco, a); }
    private float respira() { return .035f + .035f * Mate.vaiven(hora * .9f); }

    private void hojas(Malla m, int s, float a) {
        if (m.nt > 0) m.mover(); else m.vaciar();
        final int K = 6, n = 16; final float b = fondo / 2;
        for (int k = 0; k < K; k++) {
            final float f0 = (float) k / K, f1 = (k + 1f) / K, ent = .06f + .34f * Mate.azar(k, s + 5, 95), lar = .30f * Mate.azar(k, s + 7, 96) + (1 - f1) * .5f * a - .12f; final int cc = Malla.rgb(k % 2 == 0 ? 0xf0dcb0 : 0xe2c998); final int kk = k;
            for (int z = -1; z <= 1; z += 2) { final int zz = z; m.tela(n, 1, (u, w, p) -> { float q = s > 0 ? u : 1 - u; q = (float) Math.pow(q, 1.7); float h = zz > 0 ? 1 - w : w; p[0] = s * (px(q, a) + lar * q); p[1] = py(q, a) * Mate.mezcla(f0, f1, h); p[2] = zz * (b - ent); }, 2, (f1 - f0) * .6f, false, cc); }
            m.tela(1, 1, (u, w, p) -> { float h = s > 0 ? w : 1 - w; p[0] = s * (L + lar); p[1] = py(1, a) * Mate.mezcla(f0, f1, h); p[2] = (u * 2 - 1) * (b - ent); }, 2.4f, (f1 - f0) * .6f, false, cc);
            m.tela(n, 1, (u, w, p) -> { float q = s > 0 ? u : 1 - u; q = (float) Math.pow(q, 1.7); p[0] = s * (px(q, a) + lar * q); p[1] = py(q, a) * f1; p[2] = (w * 2 - 1) * (b - ent); }, 1, .3f, false, kk == K - 1 ? Malla.rgb(0xf0dcb0) : cc);
        }
        m.listo();
    }
    private void cima(Malla m, int s, float a) {
        if (m.nt > 0) m.mover(); else m.vaciar(); final float r = respira();
        m.tela(26, 20, (u, w, p) -> { float q = s > 0 ? u : 1 - u, z = w * 2 - 1; q = (float) Math.pow(q, 1.5);
            float esquina = Mate.paso(.72f, 1, q) * Mate.paso(.6f, 1, Math.abs(z)) * a; // las puntas se levantan, gastadas
            p[0] = s * (px(q, a) - .10f * q - esquina * .15f); p[1] = py(q, a) + .035f + r * (float) Math.sin(Math.PI * Math.min(1, q * 1.1f)) * a + esquina * (.42f + .16f * Mate.vaiven(hora * .7f + s * 2 + z)); p[2] = z * (fondo / 2 - .12f); }, 1, 1, false, -1 & 0xffffff);
        m.listo(); // la coordenada de textura sigue el largo real de la hoja
        for (int i = 0; i < m.nv; i++) { int q = i * Malla.NUMEROS; float x = m.v[q] * s, u = (x + MEDIO * a) / (L + MEDIO * a); m.v[q + 7] = s > 0 ? Mate.topar(u, .003f, .997f) : Mate.topar(1 - u, .003f, .997f); m.v[q + 8] = Mate.topar(m.v[q + 8], .003f, .997f); m.color[i] = papelViejo(u, m.v[q + 2], s, a); }
    }

    /** Tono tibio del papel: más oscuro junto al lomo, con la orilla gastada. Lo comparten la página quieta y la hoja que pasa, para que no cambie de color al tomarla. */
    private static int papelViejo(float u, float z, int s, float a) {
        float quema = a * (1 - Mate.paso(.035f, .085f, u + (Mate.azar(Math.round(z * 1.6f), s, 98) - .5f) * .045f)); int g = Math.round(255 * Mate.mezcla(1, .42f + .58f * Mate.paso(0, .17f, u), a)); g = Math.round(g * (1 - .34f * quema));
        return g | Math.round(g * (.96f - .2f * quema)) << 8 | Math.round(g * (.9f - .35f * quema)) << 16;
    }

    /** Altura justo sobre la página quieta, con su respiración y sus puntas levantadas: la hoja que pasa nunca la atraviesa. */
    private float encima(float x, float z, float a) {
        float q = Mate.topar(Math.abs(x + MEDIO) / (L + MEDIO), 0, 1), esquina = Mate.paso(.68f, 1, q) * Mate.paso(.55f, 1, Math.abs(z)) * a;
        return py(q, a) + .10f + respira() * (float) Math.sin(Math.PI * Math.min(1, q * 1.1f)) * a + esquina * .60f;
    }

    // ---------- hoja que se dobla ----------
    private void prepararHoja(float a) {
        float x = px(0, a), y = py(0, a); paso = 0; float[] xs = new float[TRAMOS + 1], ys = new float[TRAMOS + 1];
        for (int i = 0; i <= TRAMOS; i++) { float u = (float) i / TRAMOS; xs[i] = px(u, a) - .1f * u; ys[i] = py(u, a); }
        for (int i = 0; i < TRAMOS; i++) angD[i] = (float) Math.atan2(ys[i + 1] - ys[i], xs[i + 1] - xs[i]);
        float largo = 0; for (int i = 0; i < TRAMOS; i++) largo += Math.hypot(xs[i + 1] - xs[i], ys[i + 1] - ys[i]); paso = largo / TRAMOS; hx[0] = x; hy[0] = y;
    }
    /** Arma la hoja a medio pasar: la punta manda y la costura la sigue. */
    private void doblar(float p, float x0, float y0, float adelanto) {
        hx[0] = x0; hy[0] = y0;
        for (int i = 0; i < TRAMOS; i++) {
            float s = (i + .5f) / TRAMOS, q = Mate.topar(p * (1 + adelanto) - adelanto * (1 - s), 0, 1); q = q * q * (3 - 2 * q);
            float a = Mate.mezcla(angD[i], (float) Math.PI - angD[i], q); hx[i + 1] = hx[i] + (float) Math.cos(a) * paso; hy[i + 1] = hy[i] + (float) Math.sin(a) * paso;
        }
    }
    private static final int FILAS = 12; private final float[][] fx = new float[FILAS + 1][TRAMOS + 1], fy = new float[FILAS + 1][TRAMOS + 1]; private float agarre;
    /** La hoja se tuerce suave: la parte que tomó el dedo va adelante y las puntas la siguen. */
    private void torcer(float p, float a) {
        float atraso = .20f * (float) Math.sin(Math.PI * p) * (haciaAtras ? 1 : -1);
        for (int k = 0; k <= FILAS; k++) { float d = (((float) k / FILAS - .5f) * fondo - agarre) / fondo; doblar(Mate.topar(p + atraso * d * d, 0, 1), px(0, a), py(0, a) + .05f, hojaEnDedo ? .55f : .25f); System.arraycopy(hx, 0, fx[k], 0, TRAMOS + 1); System.arraycopy(hy, 0, fy[k], 0, TRAMOS + 1); }
    }
    private void enHoja(float s, float w, float[] p) { float f = Mate.topar(s, 0, 1) * TRAMOS, g = Mate.topar(w, 0, 1) * FILAS; int i = Math.min(TRAMOS - 1, (int) f), k = Math.min(FILAS - 1, (int) g); f -= i; g -= k; p[0] = Mate.mezcla(Mate.mezcla(fx[k][i], fx[k][i + 1], f), Mate.mezcla(fx[k + 1][i], fx[k + 1][i + 1], f), g); p[1] = Mate.mezcla(Mate.mezcla(fy[k][i], fy[k][i + 1], f), Mate.mezcla(fy[k + 1][i], fy[k + 1][i + 1], f), g); }
    private void enHoja(float s, float[] p) { float f = Mate.topar(s, 0, 1) * TRAMOS; int i = Math.min(TRAMOS - 1, (int) f); f -= i; p[0] = Mate.mezcla(hx[i], hx[i + 1], f); p[1] = Mate.mezcla(hy[i], hy[i + 1], f); }

    // ---------- lo que se puede hacer ----------
    public void abrir(boolean si) { meta = si ? 1 : 0; cerradoPor = 0; if (!si) hojaMeta = 0; }
    /** Muestra la tapa un momento y después abre solo. */
    public void abrirEn(float segundos) { abrir(false); cerradoPor = segundos; } private float cerradoPor; boolean enTapa() { return cerradoPor > 0 || apertura < 1; }
    public boolean abierto() { return meta > .5f; }
    public boolean listo() { return apertura >= 1 && hojaP < 0 && cambia >= 1; }
    public void despertar() { lanzar = 1; }
    /** Penumbra que piden las sombras: más ancha con una hoja en el aire. */
    public float penumbra() { return hojaP >= 0 ? 1 + 4.5f * (float) Math.sin(Math.PI * Mate.topar(hojaP, 0, 1)) : 1; }
    /** De noche baja la luz de todo el libro, sin perder contraste entre papel y tinta. */
    public boolean noche; private float nocheSuave; public float claro = 1;
    public float largoPagina() { return fondo; }
    /** Qué parte de la pantalla ocupan las páginas a la vista, de 0 a 1. Se mide proyectando su contorno. */
    public float cubre(float asp) {
        float suma = 0; int[] lados = parado ? new int[] {(int) foco} : new int[] {-1, 1};
        for (int l : lados) { float[] ant = null; for (int i = 0; i <= 40; i++) { float u = i / 40f, y = PISO + py(u, 1), x = l * u * (L + MEDIO); float[] a = enPantalla(x, y, -fondo / 2 + .12f, asp), b = enPantalla(x, y, fondo / 2 - .12f, asp); if (ant != null) suma += Math.abs((Mate.topar(b[0], 0, 1) - Mate.topar(ant[0], 0, 1)) * (Mate.topar(b[1], 0, 1) - Mate.topar(a[1], 0, 1))); ant = b; } }
        return suma;
    }
    /** Resumen de lo que no debe perderse al girar la pantalla. */
    public String huella() { return hojaN + " " + abierto() + " " + dibujando + " " + izq.haySigno() + " " + viste.id + " " + (din == null ? "" : din.huella()); }

    /** Punto de la mesa bajo el dedo, a cierta altura. */
    private float[] enMesa(float x, float y, float altura, float aspecto) {
        float[] inv = Mate.inversa(Mate.por(proyeccion(aspecto), vista()));
        float[] a = Mate.aplicar(inv, x * 2 - 1, 1 - y * 2, -1, 1), b = Mate.aplicar(inv, x * 2 - 1, 1 - y * 2, 1, 1); for (int i = 0; i < 3; i++) { a[i] /= a[3]; b[i] /= b[3]; }
        float k = (altura - a[1]) / (b[1] - a[1]); return new float[] {a[0] + (b[0] - a[0]) * k, a[2] + (b[2] - a[2]) * k};
    }
    /** Dónde cae en la pantalla (0 a 1) un punto de la escena. */
    public float[] enPantalla(float x, float y, float z, float aspecto) { float[] c = Mate.aplicar(Mate.por(proyeccion(aspecto), vista()), x, y, z, 1); return new float[] {c[0] / c[3] * .5f + .5f, .5f - c[1] / c[3] * .5f}; }
    // ---------- encuadre ----------
    private float cx, cz, hw = 21, hh = 12.7f, aspectoYa, foco = 1, focoSuave = 1, hwFin = 21, hhFin = 12.7f, czFin = 1.8f; public boolean parado;
    /** Elige el tamaño de la página según la forma de la pantalla. Acostada muestra dos páginas; parada, una. */
    private void encuadrar(float asp) {
        if (Math.abs(asp - aspectoYa) < 1e-3f) return; aspectoYa = asp; parado = asp < 1;
        if (parado) { hwFin = 9.5f; hhFin = hwFin / asp; fondo = Mate.topar(2 * hhFin * .805f, 21, 27.5f); czFin = hhFin - fondo / 2 - FILO - .12f; }
        else { hhFin = 11.75f; hwFin = hhFin * asp; if (hwFin < 19.55f) { hwFin = 19.55f; hhFin = hwFin / asp; } fondo = Math.min(2 * hhFin - 1.75f, 24); czFin = hhFin - fondo / 2 - FILO - .12f; }
        aperturaBloque = -1; coserLomo(); armarPieza(); if (viste != null) armarTapa();
        orilla(); colocar(); marcoDe = null; medir(0); cambianNombres = cambianBotones = true;
    }
    private void medir(float dt) {
        focoSuave += (foco - focoSuave) * (1 - (float) Math.exp(-dt * 7)); float z = Mate.paso(.06f, .86f, apertura), a = Mate.paso(.2f, .95f, apertura), hwC = Math.max(Math.max(10.9f, 14.5f * aspectoYa), tapaHw += (quiereHw - tapaHw) * Math.min(1, dt * 6)); tapaCx += (quiereCx - tapaCx) * Math.min(1, dt * 6); ladea = 1 - z;
        hw = Mate.mezcla(hwC, hwFin, z); hh = hw / Math.max(.2f, aspectoYa); cz = Mate.mezcla(parado ? -.2f : -1.1f, czFin, z); cx = (parado ? focoSuave * CENTRO * a : 0) + tapaCx * (1 - z); float hondo = Math.max(1, hh / 18); if (parado && pFondo[0] != null && hondo != pFondo[0].matriz[10]) pFondo[0].matriz = pFondo[1].matriz = Mate.escalar(1, 1, hondo); // el cuero llega hasta el borde aunque el libro se aleje
    }
    private float tapaCx, tapaHw, quiereCx, quiereHw; private boolean tapaNueva;
    /** Con el libro cerrado, nada de la tapa queda fuera de la pantalla: si una pieza sobresale, el libro se corre un poco, y si aun así no cabe, se aleja. */
    private void encajarTapa() {
        if (!tapaNueva || apertura > .001f || pTapaClase.matriz == null) return; tapaNueva = false; float c = 0, h = 0, ancho = Math.max(10.9f, 14.5f * aspectoYa); for (int v = 0; v < 4; v++) { float ox = c - 17, a = 1e9f, b = -1e9f; for (Pieza p : new Pieza[] {pTapaClase, pTapaMetal}) for (int k = 0; k < p.malla.nv; k++) { float[] q = Mate.aplicar(p.matriz, p.malla.v[k * Malla.NUMEROS], p.malla.v[k * Malla.NUMEROS + 1], p.malla.v[k * Malla.NUMEROS + 2], 1); float x = ox + (q[0] - ox) * OJO / (PLANO + OJO - q[1]); a = Math.min(a, x); b = Math.max(b, x); }
            if (b < a) { c = h = 0; break; } h = (b - a) / 2 + .7f; c = h > ancho ? (a + b) / 2 : Math.min(0, a - .7f + ancho) + Math.max(0, b + .7f - ancho); } quiereCx = c; quiereHw = h; if (hora < 1) { tapaCx = c; tapaHw = h; }
    }
    /** El ojo está frente al vidrio, un poco abajo, como al sostener la tablet. Al inclinarla, se mueve. */
    float ojoX() { return cx + inX * 9 - ladea * 17; } /** Con la tapa cerrada se mira un poco desde el lomo, para que se vea. */ private float ladea;
    float ojoZ() { return cz + 19 + inY * 7; }
    public float[] ojo() { return new float[] {ojoX(), PLANO + OJO, ojoZ()}; }
    public float[] vista() { return Mate.mirar(ojoX(), PLANO + OJO, ojoZ(), ojoX(), 0, ojoZ(), 0, 0, -1); }
    /** Perspectiva descentrada: el papel queda exacto sobre el vidrio y solo el volumen cambia con el punto de vista. */
    public float[] proyeccion(float asp) {
        encuadrar(asp); float n = 6, f = 90, k = n / OJO, l = (cx - hw - ojoX()) * k, r = (cx + hw - ojoX()) * k, b = (ojoZ() - cz - hh) * k, t = (ojoZ() - cz + hh) * k; float[] m = new float[16];
        m[0] = 2 * n / (r - l); m[5] = 2 * n / (t - b); m[8] = (r + l) / (r - l); m[9] = (t + b) / (t - b); m[10] = -(f + n) / (f - n); m[11] = -1; m[14] = -2 * f * n / (f - n); return m;
    }
    public float centroX() { return cx; } public float centroZ() { return cz; }
    // ---------- nombres ----------
    private static final float[] ALTOS = {2.36f, 1.88f, 2.20f};
    private final String[] nombres = {"Hoy", "Páginas", "Árbol", "Misiones", "Crónica", "Ajustes", "Guía", "Misión", "Dibujar", "Accesos", "PC", "Apoyar"}; private final int[] tonos = new int[12]; private boolean cambianNombres = true;
    { java.util.Arrays.fill(tonos, CREMA); }
    public static final int CREMA = 0xfff3dc, ENCENDIDO = 0xffb066, UNIDO = 0xb8eaa0;
    /** Los nombres son parte del libro: letra pixelada en relieve, con su sombra, pegada a la cinta o al objeto. */
    public void nombrar(int i, String t, int tono) { if (nombres[i].equals(t) && tonos[i] == tono) return; nombres[i] = t; tonos[i] = tono; cambianNombres = true; }
    public boolean conNombres = true;
    private void escribirNombres() {
        cambianNombres = false; letreros.vaciar();
        for (int i = 0; i < 12; i++) {
            float k = parado ? .040f : .043f, x, y, z; boolean cinta = i < 6;
            if (cinta) { x = dondeCinta(i, 0); y = PISO + .82f; z = fondo / 2 + (parado ? .55f : .40f); } else { float[] l = lugares[OBJETOS[i - 6]]; x = dondeNombre(i); y = PISO_MARCO + 1.3f + alza(); z = l[1] + (parado ? 1.88f : ALTOS[i % 3]); }
            letrero(letreros, nombres[i], x, y, z, k, Malla.rgb(tonos[i], .30f), 0x1a0d07);
        }
        letreros.listo();
    }
    /** Bajo su objeto, sin llegar al borde de la tapa. */
    private float dondeNombre(int i) { float x = lugares[OBJETOS[i - 6]][0]; if (parado) return x; float tope = hwFin * hondo(PISO_MARCO + 1.3f + alza()) - .50f - fuente.ancho(nombres[i], 1) * .043f / 2; return Mate.topar(x, -tope, tope); }
    /** Una palabra centrada: cada fila de cuadritos seguidos es una sola pieza; debajo, el mismo dibujo un cuadrito más grande y oscuro. */
    private void letrero(Malla m, String t, float cx, float cy, float cz, float k, int tono, int borde) {
        int n = fuente.ancho(t, 1) + 2, f = Fuente.FILAS + 2; boolean[][] a = new boolean[f][n], b = new boolean[f][n]; int x = 1;
        for (int i = 0; i < t.length(); i++) { Fuente.Letra l = fuente.letra(t.charAt(i)); for (int r = 0; r < Fuente.FILAS; r++) for (int c = 0; c < 16 && x + c < n; c++) if ((l.filas[r] >> c & 1) != 0) a[r + 1][x + c] = true; x += l.avance; }
        for (int r = 0; r < f; r++) for (int c = 0; c < n; c++) for (int j = -1; j <= 1 && !b[r][c]; j++) for (int i = -1; i <= 1; i++) if (r + j >= 0 && r + j < f && c + i >= 0 && c + i < n && a[r + j][c + i]) b[r][c] = true;
        for (int capa = 0; capa < 2; capa++) for (int r = 0; r < f; r++) for (int c = 0; c < n; c++) { boolean[] q = capa == 0 ? b[r] : a[r]; if (!q[c]) continue; int d = c; while (d < n && q[d]) d++;
            float x0 = cx + (c - n / 2f) * k, x1 = cx + (d - n / 2f) * k, z0 = cz + (r - f / 2f) * k, z1 = z0 + k * 1.02f, y = cy + capa * .05f; int col = capa == 0 ? Malla.rgb(borde) : tono, p = m.punto(x0, y, z0, 0, 1, 0, 1, 0, 0, 0, 0, col);
            m.punto(x1, y, z0, 0, 1, 0, 1, 0, 0, .02f, 0, col); m.punto(x1, y, z1, 0, 1, 0, 1, 0, 0, .02f, .02f, col); m.punto(x0, y, z1, 0, 1, 0, 1, 0, 0, 0, .02f, col); m.cuadro(p, p + 1, p + 2, p + 3); c = d - 1; }
    }
    private float dondeCinta(int i, float c) { return parado ? c + (i - 2.5f) * 3.02f : DONDE[i]; }
    private float anchoCinta() { return parado ? 2.2f : 2.75f; }
    /** Página que se ve cuando la pantalla está parada: -1 izquierda, 1 derecha. */
    public void mirarPagina(int lado) { foco = lado; }

    /** Página bajo el dedo: {lado (-1 o 1), u, w}, o nulo si está fuera. */
    float[] enPagina(float x, float y, float aspecto) {
        float alt = PISO + G; float[] p = null;
        for (int i = 0; i < 4; i++) { p = enMesa(x, y, alt, aspecto); float u = Mate.topar(Math.abs(p[0]) / (L + MEDIO), 0, 1); alt = PISO + py(u, 1); }
        float u = Math.abs(p[0]) / (L + MEDIO), w = p[1] / (fondo - .24f) + .5f; if (u > 1 || w < 0 || w > 1) return null;
        return new float[] {p[0] < 0 ? -1 : 1, p[0] < 0 ? 1 - u : u, w, p[0]};
    }
    /** Los dedos parten del borde de la pantalla, no del papel: ahí también se toma la hoja, salvo sobre un objeto. */
    private float[] desdeFuera(float x, float y, float aspecto) { if (dibujando || queHay(x, y, aspecto) != NADA) return null; float[] m = enMesa(x, y, PISO + G, aspecto); if (Math.abs(m[0]) <= L + MEDIO || Math.abs(m[1]) > fondo / 2) return null; return new float[] {m[0] < 0 ? -1 : 1, m[0] < 0 ? 0 : 1, m[1] / fondo + .5f, m[0]}; }
    public int queHay(float x, float y, float aspecto) {
        if (botonesListos()) { float[] b = enMesa(x, y, ALTO_BOTON, aspecto); for (int i = 0; i < letras.length; i++) if (Math.abs(b[0] - xBoton(i)) < anchoBoton(i) / 2 + .35f && Math.abs(b[1] - zBoton()) < 1.35f) return BOTON + i; }
        float[] p = enMesa(x, y, PISO_MARCO + .8f + alza(), aspecto); float a = p[0], b = p[1];
        for (int o : OBJETOS) { float[] q = lugares[o]; if (apertura > .8f && Math.abs(a - q[0] - (parado ? cx : 0)) < (parado ? 1.5f : 1.45f) && Math.abs(b - q[1] - .3f) < (parado ? 2.6f : 2.05f)) return o; }
        p = enMesa(x, y, PISO_MARCO + .8f, aspecto); a = p[0]; b = p[1];
        if (b > fondo / 2 - .8f && b < fondo / 2 + 2.6f) for (int i = 0; i < 6; i++) if (Math.abs(a - dondeCinta(i, cx)) < anchoCinta() / 2 + .1f) return CINTA + i;
        p = enMesa(x, y, PISO + 1, aspecto); a = p[0]; b = p[1]; if (apertura > .9f && Math.abs(a) < 1.35f && Math.abs(b) < fondo / 2) return VETA; if (Math.abs(a) < L + MEDIO + .3f && Math.abs(b) < fondo / 2 + .3f) return LIBRO; return NADA;
    }

    // Con una sola página a la vista, deslizar de lado pasa la hoja completa desde casi cualquier parte. Primero se espera a saber qué quiere el dedo.
    private static final float DUDA = .7f, BASTA = 3, MARGEN_DEDO = .22f; private boolean duda, dudaDin; private float x0, y0, asp0;
    private boolean paradoAbajo(float x, float y, float asp, int que) {
        if (hojaP >= 0 && !hojaEnDedo && Math.abs(hojaMeta - hojaP) < (hojaMeta > .5f ? .3f : .08f)) terminarHoja(); // la anterior ya casi llegó: no hay que esperarla
        if (hojaP >= 0) return true;
        dudaDin = din != null && presencia > .8f; boolean borde = x < MARGEN_DEDO || x > 1 - MARGEN_DEDO;
        if (dudaDin && (que == VETA || din.suyo() || din.deLado() && !borde) && din.abajo(x, y, asp)) { enDin = true; return true; }
        sobreVeta = que == VETA; duda = true; x0 = x; y0 = y; asp0 = asp; return true;
    }
    private float corrido(float x) { return (x - x0) * 2 * hwFin; }
    private void decidir(float x, float y, float asp) {
        float dx = corrido(x), dy = (y - y0) * 2 * hhFin; if (Math.hypot(dx, dy) < DUDA) return; duda = false; boolean atras = dx > 0; if (!parado) { if (atras && dx > Math.abs(dy)) { mover(x0, y0, asp0); agarre = tocaZ; tomarHoja(true, dentro(hojaN - 1)); hojaEnDedo = true; } else if (din != null) { mover(x0, y0, asp0); enDin = din.abajo(x0, y0, asp0); } mover(x, y, asp); return; } int va = hojaN + (atras ? -1 : 1);
        if (Math.abs(dx) > Math.abs(dy)) { if (!vuelta && (va < 0 || va > ULTIMO)) return; sobreVeta = false; foco = 1; mover(x0, y0, asp0); agarre = tocaZ; tomarHoja(atras, dentro(va)); hojaEnDedo = true; if (atras) hojaP = hojaMeta = .7f; }
        else if (dudaDin && din != null) { mover(x0, y0, asp0); enDin = din.abajo(x0, y0, asp0); }
        mover(x, y, asp);
    }

    /** Devuelve verdadero si el libro se quedó con el gesto. */
    public boolean dedoAbajo(float x, float y, float aspecto) {
        tocando = true; mover(x, y, aspecto); duda = false; sobreVeta = false; enDin = false; int que = queHay(x, y, aspecto); if (cambia < 1) return true;
        if (que >= BOTON) { hundido = que - BOTON; cambianBotones = true; return true; } if (que != NADA && que != LIBRO && que != VETA) return false;
        if (parado && apertura >= .95f && !dibujando && (din == null || !din.ocupada())) return paradoAbajo(x, y, aspecto, que);
        if (hojaP >= 0 && !hojaEnDedo && Math.abs(hojaMeta - hojaP) < .15f) terminarHoja(); // la anterior ya casi llegó
        dudaDin = din != null && presencia > .8f && hojaP < 0; if (dudaDin && !dibujando && !din.ocupada() && !din.suyo() && !din.encima(x, y, aspecto) && que == LIBRO && hojaN > 0) { float[] q = enPagina(x, y, aspecto); if (q != null && q[0] < 0 && q[1] < .34f) { duda = true; x0 = x; y0 = y; asp0 = aspecto; return true; } } // acostado también: desde el borde se vuelve la hoja, aunque la página tenga una dinámica
        if (dudaDin && din.abajo(x, y, aspecto)) { enDin = true; return true; }
        sobreVeta = que == VETA; if (sobreVeta) return true;
        if (apertura < .95f || din != null && din.ocupada()) return false; float[] p = enPagina(x, y, aspecto); if (p == null) p = desdeFuera(x, y, aspecto); if (p == null) return false;
        boolean borde = p[0] > 0 ? p[1] > .62f : p[1] < .38f, atras = p[0] < 0; int va = hojaN + (atras ? -1 : 1);
        if (borde && hojaP < 0 && (vuelta || va >= 0 && va <= ULTIMO)) { agarre = tocaZ; tomarHoja(atras, dentro(va)); hojaEnDedo = true; return true; }
        return false;
    }
    private boolean enDin; private int hojaVa; /** Al medir, después del último pliego vuelve el primero. */ public boolean vuelta;
    private void tomarHoja(boolean atras, int destino) {
        haciaAtras = atras; hojaVa = destino;
        if (!atras) { cambiar(frente, der); der = libre(); escribir(der, destino); der.escrito = 1; escribirIzq(dorso, destino); dorso.escrito = 1; hojaP = 0; }
        else { cambiar(dorso, izq); izq = libre(); escribirIzq(izq, destino); izq.escrito = 1; escribir(frente, destino); frente.escrito = 1; hojaP = 1; }
        asignar(); hojaMeta = hojaP; hojaV = 0;
    }
    // Las cuatro páginas rotan de papel en papel: nunca se crea memoria nueva al hojear.
    private Pagina sobra;
    private void cambiar(Pagina destino, Pagina origen) { if (destino == frente) { sobra = frente; frente = origen; } else { sobra = dorso; dorso = origen; } }
    private Pagina libre() { Pagina p = sobra; sobra = null; return p; }
    private void asignar() { pCimaD.pagina = der; pCimaI.pagina = izq; pHojaF.pagina = frente; pHojaR.pagina = dorso; }

    public void dedoMueve(float x, float y, float aspecto) {
        mover(x, y, aspecto); if (duda) decidir(x, y, aspecto);
        if (enDin) { din.mueve(x, y, aspecto); if (din instanceof Obra) ((Obra) din).saltos.roza(x, y, aspecto); }
        else if (hojaEnDedo) hojaMeta = Mate.topar(parado ? (haciaAtras ? .66f : 0) - corrido(x) * 1.5f / (2 * (L + MEDIO)) : .5f - tocaX / (2 * (L + MEDIO)), 0, 1); ultimoX = x;
    }
    private float ultimoX;
    public void dedoArriba() {
        tocando = false; sobreVeta = false; if (duda) { duda = false; if (dudaDin && din != null) { mover(x0, y0, asp0); if (din.abajo(x0, y0, asp0)) { if (din instanceof Obra) { ((Obra) din).saltos.roza(x0, y0, asp0); ((Obra) din).saltos.suelta(); } din.arriba(); } } } if (enDin) { enDin = false; din.arriba(); if (din instanceof Obra) ((Obra) din).saltos.suelta(); } if (hundido >= 0) { int b = hundido; hundido = -1; cambianBotones = true; if (din != null && botonesListos() && Math.abs(tocaX - xBoton(b)) < anchoBoton(b) / 2 + 1 && Math.abs(tocaZ - zBoton()) < 2.4f) din.boton(b); }
        if (hojaEnDedo && parado) { hojaEnDedo = false; float s = haciaAtras ? 1 : -1; hojaMeta = corrido(ultimoX) * s - hojaV * s * 2 > BASTA == haciaAtras ? 0 : 1; }
        if (hojaEnDedo) { hojaEnDedo = false; float impulso = hojaP + hojaV * .16f; hojaMeta = impulso > (haciaAtras ? .68f : .32f) ? 1 : 0; }
    }
    private void mover(float x, float y, float aspecto) { float[] p = enMesa(x, y, PLANO, aspecto); tocaX = p[0]; tocaZ = p[1]; }
    public boolean tocaVeta() { return sobreVeta; }

    // ---------- cada cuadro ----------
    public void actualizar(float dt) {
        dt = Math.min(dt, .05f); hora += dt;
        if (cerradoPor > 0 && apertura <= 0 && (cerradoPor -= dt) <= 0) abrir(true); apertura = meta > apertura ? Math.min(meta, apertura + dt / .62f) : Math.max(meta, apertura - dt / .42f);
        float suave = 1 - (float) Math.exp(-dt * 5); inX += (inclinaX - inX) * suave; inY += (inclinaY - inY) * suave;
        sopla += (Mate.topar(Math.max(soplo, sobreVeta ? .85f : 0), 0, 1) - sopla) * (1 - (float) Math.exp(-dt * 4)); brasaSuave += (brasa - brasaSuave) * (1 - (float) Math.exp(-dt * 1.6f)); lanzar = Math.max(0, lanzar - dt * 1.4f); llama = Math.max(0, llama - dt * 2); malaSuave += ((malaSenda ? 1 : 0) - malaSuave) * (1 - (float) Math.exp(-dt * 1.8f));

        if (aspectoYa == 0) encuadrar(1.667f); medir(dt); temblor = Math.max(0, temblor - dt * 2.6f); if (temblor > 0) { cx += .16f * temblor * (float) Math.sin(hora * 71); cz += .22f * temblor * (float) Math.sin(hora * 83); } float corre = 1 - hondo(PISO_MARCO + .30f); float[] ajuste = Mate.cadena(Mate.mover(cx + (ojoX() - cx) * corre, 0, cz + (ojoZ() - cz - 19) * corre), Mate.escalar(hw / hwFin, 1, hw / hwFin)); pOrilla.matriz = pEsquinas.matriz = ajuste;
        nocheSuave += ((noche ? 1 : 0) - nocheSuave) * (1 - (float) Math.exp(-dt * 2.5f)); claro = 1 - .18f * nocheSuave; sol = SOL * claro;
        float t = apertura, a = Mate.paso(.30f, .92f, t), golpe = t > .84f ? (float) Math.sin((t - .84f) / .16f * Math.PI) * .9f : 0;
        float sigma = 90 + 90 * Mate.paso(.26f, .84f, t), rho = -180 * (1 - Mate.paso(.20f, .88f, t)) - golpe * 2.2f;
        float[] raiz = Mate.cadena(Mate.mover(Mate.mezcla(-8.2f, MEDIO, Mate.paso(.2f, .95f, t)), PISO, 0), Mate.girar(2, -inX * .25f));
        float[] lomo = Mate.cadena(raiz, Mate.mover(0, -C / 2, 0), Mate.girar(2, sigma)), izqM = Mate.cadena(lomo, Mate.mover(W, 0, 0), Mate.girar(2, -sigma + rho), Mate.mover(0, C / 2, 0));
        // «sigma» gira el lomo de estar parado a quedar plano; con 180° su cara de afuera quedaría arriba, por eso se voltea
        float[] largo = Mate.escalar(1, 1, largoTapa()); pLomo.matriz = pGrieta.matriz = Mate.cadena(lomo, Mate.escalar(1, -1, -1), largo);
        pTapaD.matriz = pCantosD.matriz = Mate.por(raiz, largo); pBloqueD.matriz = pCimaD.matriz = pCorrea.matriz = raiz; pTapaI.matriz = pCantosI.matriz = pParches.matriz = pPuntadas.matriz = Mate.por(izqM, largo); pHebilla.matriz = pBloqueI.matriz = pCimaI.matriz = izqM;
        if (Math.abs(a - aperturaBloque) > 1e-4f) { hojas(bloqueD, 1, a); hojas(bloqueI, -1, a); aperturaBloque = a; }
        boolean quieto = t >= .999f; vez = !vez; if (!quieto || vez) cima(cimaD, 1, a); if (!quieto || !vez) cima(cimaI, -1, a); prepararHoja(a); // abiertas respiran lento: basta recalcular una por cuadro

        llevarCuaderno(); if (hojaN == CRONICA && hojaP < 0 && cronicaParada != parado) { escribir(der, CRONICA); der.escrito = 1; }

        // hojas sueltas: siguen a la tapa con atraso, como un abanico
        boolean moviendo = t > .2f && t < .999f; pSueltas.visible = moviendo; pSueltas.matriz = raiz;
        if (moviendo) { if (sueltas.nt > 0) sueltas.mover(); else sueltas.vaciar(); for (int k = 0; k < HOJAS; k++) { float p = Mate.paso(.34f + k * .07f, .84f + k * .045f, t); doblar(p, px(0, a), py(0, a) + .02f * k, -.35f); final float ac = .1f + k * .12f; sueltas.tela(TRAMOS, 2, (u, w, q) -> { enHoja(u, q); q[2] = (w * 2 - 1) * (fondo / 2 - ac); }, 1, 1, true, Malla.rgb(0xf6e6c2)); } sueltas.listo(); }

        // hoja que se pasa con el dedo: resorte suave hacia donde va
        boolean pasa = hojaP >= 0; pHojaF.visible = pHojaR.visible = pasa && t > .95f; pHojaF.matriz = pHojaR.matriz = raiz;
        if (pasa) {
            float k = hojaEnDedo ? 420 : parado ? 150 : 95, roce = hojaEnDedo ? 34 : parado ? 21 : 15; for (int i = 0; i < 4; i++) { hojaV += ((hojaMeta - hojaP) * k - hojaV * roce) * dt / 4; hojaP = Mate.topar(hojaP + hojaV * dt / 4, 0, 1); }
            torcer(hojaP, a); if (hojaF.nt > 0) { hojaF.mover(); hojaR.mover(); } else { hojaF.vaciar(); hojaR.vaciar(); } float sube = .05f;
            hojaF.tela(TRAMOS, FILAS, (u, w, q) -> { enHoja(u, w, q); q[1] = Math.max(q[1] + sube, encima(q[0], w * 2 - 1, a)); q[2] = (w * 2 - 1) * (fondo / 2 - .15f); }, 1, 1, false, 0xffffff); hojaR.tela(TRAMOS, FILAS, (u, w, q) -> { enHoja(1 - u, w, q); q[1] = Math.max(q[1] + sube, encima(q[0], w * 2 - 1, a)); q[2] = (w * 2 - 1) * (fondo / 2 - .15f); }, 1, 1, false, 0xffffff);
            for (int l = 1; l >= -1; l -= 2) { Malla m = l > 0 ? hojaF : hojaR; for (int i = 0; i < m.nv; i++) { int q = i * Malla.NUMEROS; float u = m.v[q + 7]; m.color[i] = papelViejo(l > 0 ? u : 1 - u, m.v[q + 2], l, a); } }
            hojaF.listo(); hojaR.listo();
            if (!hojaEnDedo && (Math.abs(hojaMeta - hojaP) < .004f && Math.abs(hojaV) < .05f || parado && hojaMeta > .5f && hojaP > .95f)) terminarHoja(); // parada, el final de la hoja queda fuera de la vista
        }

        pTapaD.visible = pTapaI.visible = pCantosD.visible = pCantosI.visible = pParches.visible = pPuntadas.visible = pHebilla.visible = pCorrea.visible = pLomo.visible = pGrieta.visible = t < .995f;
        vestirse(dt); cintas(a); if (t < .995f) correa(t); brasas(dt, !quieto || vez);
        pCintas.matriz = raiz; float gx = px(0, a), gy = py(0, a); pPliegue.matriz = pNudos.matriz = pHilos[0].matriz = pHilos[1].matriz = Mate.cadena(raiz, Mate.mover(gx, gy + .12f, 0)); pPliegue.visible = pNudos.visible = pHilos[0].visible = pHilos[1].visible = a > .5f; pHojitas.matriz = pPliegue.matriz; pHojitas.visible = a > .5f && colorHoja != 0;
        izq.enfriar(dt); if (t > .9f) { der.escrito = Math.min(1, der.escrito + dt / 4.2f); izq.escrito = Math.min(1, izq.escrito + dt / 3); } else if (t < .05f && meta < .5f) der.escrito = 0;

        // magia
        float dedo = tocando && !enDin && !hojaEnDedo && (parado || tocaX < 0) ? 1 : 0; magia.inclinaX += (Mate.topar(inX * .8f + dedo * (tocaX - (parado ? focoSuave * CENTRO : -8.7f)) * .13f, -1.2f, 1.2f) - magia.inclinaX) * suave; magia.inclinaZ += (dedo * Mate.topar((tocaZ - 2) * .12f, -1, 1) - magia.inclinaZ) * suave;
        boolean pideVida = t > .97f && hojaP < 0 && cambia >= 1, portada = hojaN == PORTADA; presencia += ((pideVida ? 1 : 0) - presencia) * (1 - (float) Math.exp(-dt * (pideVida ? 3.4f : 8))); if (pideVida && presencia > .985f) presencia = 1;
        boolean pideLlama = pideVida && portada && vestia.llama; float quiere = pideLlama ? Mate.topar(.30f + .62f * brasaSuave + sopla * .2f + lanzar * .3f, 0, 1.12f) : 0; magia.llama += (quiere - magia.llama) * (1 - (float) Math.exp(-dt * (pideLlama ? 2.2f : 7)));
        medirHueco(); linea[3] = 0; lineaViva = 1; if (portada && vestia.gesto.equals("linea") && parado) ponerLinea(hueco[0], (hueco[1] + hueco[2]) / 2 + .8f + .5f * Mate.vaiven(hora * .22f), 74 + 4 * Mate.vaiven(hora * .17f), 1, presencia); else if (portada && vestia.gesto.equals("linea")) ponerLinea(-8.75f + 2.6f * Mate.vaiven(hora * .22f), 0, 14 + 5 * Mate.vaiven(hora * .17f), 1, presencia); if (t < .999f && vestia.gesto.equals("linea")) ponerLinea(Mate.mezcla(-6.4f, 6.4f, juicio), 0, 12, 1, 1 - Mate.paso(.1f, .5f, t)); obraLuz[3] = 0; float mx = parado ? focoSuave * 8.75f : -8.75f, papel = PISO + G * 1.15f, mz = fondo / 2 - 3.9f, alto = Math.max(3, mz - hueco[1] - .4f);
        magia.escala = Mate.topar(alto / 15, .62f, .98f); magia.ojoX = ojoX(); magia.ojoY = PLANO + OJO; magia.ojoZ = ojoZ(); magia.papel = papel; magia.escritos = 0; escrito(der, 1); escrito(izq, -1); if (pasa) { escrito(frente, 1); escrito(dorso, -1); }
        if (t <= .5f && din != null) din.oculta(); // con el libro cerrado, su artefacto queda adentro
        magia.empezar(); if (t > .5f) {
            if (portada && vestia.llama) { magia.llama(mx, papel, mz, hora, alto); magia.sueltos(mx, papel, mz, hora, alto); } else if (portada) { magia.dibujo(vestia.dibujo, mx, papel, mz + .6f, Math.min(alto, 15) * (parado ? 1 : 1.12f), 13.5f, hora, presencia); alumbrar(mx, papel + 5, mz - 2, 30 * presencia); }
            if (vestia.vuelo > 0) magia.flotar(hora, vestia.flota, vestia.vuelo, vestia.vueloA, vestia.vueloB, parado ? 8.5f : 16, fondo - 3, parado ? cx : 0, cambia < 1 ? 1 - Mate.paso(0, .5f, cambia) : creceP);
            magia.chispas(0, PISO + 1, hora, (int) (chispas * (.35f + .65f * brasaSuave) * (1 + sopla) * (1 - malaSuave)), sopla, fondo - 1.5f);
            if (din != null && presencia > .02f) din.actualizar(dt, presencia); else if (din != null) din.oculta(); }
        else if (miMarca != null && marcaCalor <= 1 && marcaCalor > .12f) for (int i = 0; i < 34; i++) { float f = (hora * .9f + Mate.azar(i, 1, 89)) % 1; int k = (int) (Mate.azar(i, (int) (hora * .9f + Mate.azar(i, 1, 89)), 90) * 1023.9f); if ((miMarca[k] & 255) <= 90) continue; float[] q = vestia.marca, o = Mate.aplicar(pHebilla.matriz, -(q[0] - q[3] / 2 + (k % 32 + .5f) * q[3] / 32), -C - q[1] - .2f - f * 5, q[2] - q[3] / 2 + (k / 32 + .5f) * q[3] / 32, 1); magia.cubo(o[0] + Mate.vaiven(hora * 2 + i) * f, o[1], o[2] - f * 1.5f, .26f * (1 - f) * marcaCalor, Magia.tono(.1f + f * .7f), 1 - f * .5f); }
        barrer(dt); if (hojaP >= 0 && !barre()) polvo.quitar(); polvo.actualizar(dt); magia.terminar(); if (cambianBotones) armarBotones(); pBotones.visible = pTextos.visible = letras.length > 0 && presencia > .3f && hojaP < 0; pBotones.matriz = pTextos.matriz = Mate.cadena(Mate.mover(hueco[0], ALTO_BOTON - (1 - presencia) * .8f, zBoton()), Mate.escalar(presencia, 1, presencia));

        // luces y objetos
        float par = 1 + .05f * Mate.vaiven(hora * 7.3f) + .03f * Mate.vaiven(hora * 17), late = 1 + .14f * Mate.vaiven(hora * 1.1f) + .05f * Mate.vaiven(hora * 9), vb = Mate.paso(.4f, 1, t) * (.25f + brasaSuave) * late * (1 + sopla * 1.5f + lanzar);
        luces[0].fuerza = 26 * par * farolTono * Mate.paso(.5f, 1, t); for (int i = 1; i <= 3; i++) luces[i].fuerza = 12 * vb * (1 + .2f * Mate.vaiven(hora * 2.3f + i * 2)); for (int i = 0; i < 4; i++) luces[i].fuerza *= .35f + .65f * claro; Luz ll = luces[4]; ll.fuerza = 62 * magia.llama * (1 + .10f * Mate.vaiven(hora * 6)); ll.x = mx + magia.inclinaX * 1.5f; ll.y = PISO + G + 4.2f; ll.z = mz - alto * .25f; if (obraLuz[3] > ll.fuerza) { ll.x = obraLuz[0]; ll.y = obraLuz[1]; ll.z = obraLuz[2]; ll.fuerza = obraLuz[3]; }
        if (cambianNombres) escribirNombres(); pLetreros.visible = conNombres && a > .985f; pLetreros.matriz = Mate.mover(parado ? cx : 0, 0, 0);
        ponerObjetos(); pFarolLlama.matriz = Mate.por(bases[FAROL], Mate.escalar(1, .96f + .05f * par, 1)); pFarolLlama.brillo = par * farolTono; pPuntadas.brillo = .25f + .55f * brasaSuave + .25f * Mate.vaiven(hora * .8f) + 2 * lanzar; pGrieta.brillo = Math.max(.1f, brasaSuave * late + sopla); pMagia.brillo = 1;
        agujaV += ((-agujaA + 22 * Mate.vaiven(hora * .5f) + inX * 30) * 9 - agujaV * 1.6f) * dt; agujaA += agujaV * dt; pAguja.matriz = Mate.por(bases[BRUJULA], Mate.girar(1, agujaA)); if (propia[BRUJULA][7] != null) propia[BRUJULA][7].matriz = pAguja.matriz; if (propia[FAROL][9] != null) propia[FAROL][9].brillo = pFarolLlama.brillo;
        palancaHacia = palancaArriba ? -58 : 62; palancaAng += (palancaHacia - palancaAng) * (1 - (float) Math.exp(-dt * 9)); pMango.matriz = Mate.cadena(bases[PALANCA], Mate.mover(0, 1.9f, 0), Mate.girar(0, 12 + (palancaAng + 58) * .417f)); float[] ej = puesto[PALANCA].eje; for (int k = 7; k < 9; k++) if (propia[PALANCA][k] != null) propia[PALANCA][k].matriz = Mate.cadena(bases[PALANCA], Mate.mover(ej[0], ej[1], ej[2]), Mate.girar((int) ej[3], palancaAng * ej[4]));
    }
    private void escrito(Pagina p, int lado) { boolean todo = hojaN == CUADERNO && hojaP < 0; if (p.finTexto <= 0 && !todo) return; float a = (L + MEDIO) * (Pagina.MARGEN - 5) / Pagina.ANCHO, b = L + MEDIO - a; float[] q = magia.textos[magia.escritos++]; q[0] = lado > 0 ? a : -b; q[2] = lado > 0 ? b : -a; q[1] = ((Pagina.MARGEN - 5f) / Pagina.ALTO - .5f) * fondo; q[3] = todo ? fondo / 2 : (p.finTexto - .5f) * fondo; }
    private void terminarHoja() {
        boolean adelante = hojaMeta > .5f; // al terminar, la hoja se vuelve página y su papel queda libre
        if (adelante) { Pagina p = izq; izq = dorso; dorso = p; } else { Pagina p = der; der = frente; frente = p; }
        hojaP = -1; hojaV = 0; asignar(); if (adelante != haciaAtras) { if (din != null) din.salir(); hojaN = hojaVa; activar(); }
    }

    // ---------- comprobación: nada roza un texto y todo se puede tocar ----------
    /** Dónde está cada renglón a la vista, en pantalla (0 a 1): x0, y0, x1, y1. */
    public List<float[]> renglones(float asp) {
        List<float[]> r = new ArrayList<>(); for (int l = -1; l <= 1; l += 2) { if (parado && foco != l) continue; Pagina p = l < 0 ? izq : der; for (int[] q : p.renglones) { float[] a = enPapel(l, q[0], q[1], asp), b = enPapel(l, q[2], q[3], asp), c = enPapel(l, q[0], q[3], asp), d = enPapel(l, q[2], q[1], asp); r.add(new float[] {Math.min(a[0], c[0]), Math.min(a[1], d[1]), Math.max(b[0], d[0]), Math.max(b[1], c[1]), l}); } } return r;
    }
    private float[] enPapel(int l, float px, float py, float asp) { float t = px / Pagina.ANCHO, u = l > 0 ? t : 1 - t; return enPantalla(l * (px(u, 1) + MEDIO), PISO + py(u, 1), (py / Pagina.ALTO - .5f) * fondo, asp); }
    /** ¿La línea entre luz y sombra pasa por este trozo de pantalla? */
    public boolean lineaEn(float x0, float y0, float x1, float y1, float asp) {
        if (linea[3] < .01f) return false; for (float t = -22; t <= 22; t += .1f) for (float s = -.75f; s <= .76f; s += .25f) { float d = linea[2] + s, x = linea[0] * d - linea[1] * t, z = linea[1] * d + linea[0] * t; float[] p = enPantalla(x, altoPagina(x), z, asp); if (p[0] > x0 && p[0] < x1 && p[1] > y0 && p[1] < y1) return true; } return false;
    }
    /** Adornos, cubos o maquetas que pisan un renglón o un nombre de la cinta. Vacío si todo está bien. */
    public List<String> roces(float asp, float aire) {
        List<String> mal = new ArrayList<>(); List<float[]> r = renglones(asp); List<Pieza> ver = new ArrayList<>(obras); ver.addAll(java.util.Arrays.asList(pGrupo)); ver.add(pHojitas); ver.add(pHilos[0]); ver.add(pHilos[1]); ver.add(pMagia); if (!barre()) ver.add(polvo.p); ver.add(pBotones); for (List<Pieza> q : partes) ver.addAll(q); for (Pieza p : pMarco) if (p != null) ver.add(p); float[] vp = Mate.por(proyeccion(asp), vista());
        for (Pieza p : ver) { if (!p.visible || p.malla.nt == 0) continue; float[] m = Mate.por(vp, p.matriz), v = p.malla.v; float[] xs = new float[p.malla.nv], ys = new float[p.malla.nv]; for (int i = 0; i < p.malla.nv; i++) { float[] c = Mate.aplicar(m, v[i * 9], v[i * 9 + 1], v[i * 9 + 2], 1); xs[i] = c[0] / c[3] * .5f + .5f; ys[i] = .5f - c[1] / c[3] * .5f; }
            int n = 0; String sitio = ""; for (float[] q : r) for (int t = 0; t < p.malla.nt; t++) { int a = p.malla.tri[t * 3], b = p.malla.tri[t * 3 + 1], c = p.malla.tri[t * 3 + 2]; if (toca(q, aire, asp, xs[a], ys[a], xs[b], ys[b], xs[c], ys[c])) { n++; sitio = String.format(" en %.3f,%.3f", xs[a], ys[a]); } } if (n > 0) mal.add(p.nombre + " (" + n + ")" + sitio); }
        nombresLibres(asp, vp, mal);
        return mal;
    }
    /** Ningún objeto ni adorno de la tapa pasa por encima o por debajo del nombre de un objeto o de una cinta. */
    private void nombresLibres(float asp, float[] vp, List<String> mal) {
        List<Pieza> ver = new ArrayList<>(); for (List<Pieza> q : partes) ver.addAll(q); for (Pieza p : pMarco) if (p != null) ver.add(p); float k = parado ? .040f : .043f; float[] mn = Mate.por(vp, pLetreros.matriz);
        for (int i = 0; i < 12; i++) { float[] l = i < 6 ? null : lugares[OBJETOS[i - 6]]; float x = l == null ? dondeCinta(i, 0) : dondeNombre(i), y = l == null ? PISO + .82f : PISO_MARCO + 1.3f + alza(), z = l == null ? fondo / 2 + (parado ? .55f : .40f) : l[1] + (parado ? 1.88f : ALTOS[(i - 6) % 3]), w = fuente.ancho(nombres[i], 1) * k / 2, h = (Fuente.FILAS - 4) * k / 2;
            float[] a = Mate.aplicar(mn, x - w, y, z - h, 1), b = Mate.aplicar(mn, x + w, y, z + h, 1), q = {a[0] / a[3] * .5f + .5f, .5f - a[1] / a[3] * .5f, b[0] / b[3] * .5f + .5f, .5f - b[1] / b[3] * .5f};
            for (Pieza p : ver) { if (!p.visible || p.malla.nt == 0) continue; float[] m = Mate.por(vp, p.matriz), v = p.malla.v; int n = 0; float[] xs = new float[p.malla.nv], ys = new float[p.malla.nv]; for (int j = 0; j < p.malla.nv; j++) { float[] c = Mate.aplicar(m, v[j * 9], v[j * 9 + 1], v[j * 9 + 2], 1); xs[j] = c[0] / c[3] * .5f + .5f; ys[j] = .5f - c[1] / c[3] * .5f; }
                for (int t = 0; t < p.malla.nt; t++) { int d = p.malla.tri[t * 3], e = p.malla.tri[t * 3 + 1], c = p.malla.tri[t * 3 + 2]; if (toca(q, 0, asp, xs[d], ys[d], xs[e], ys[e], xs[c], ys[c])) n++; } if (n > 0) mal.add("el nombre " + nombres[i] + " con " + p.nombre + " (" + n + ")"); } }
    }
    private static boolean toca(float[] q, float aire, float asp, float ax, float ay, float bx, float by, float cx, float cy) {
        float x0 = q[0] - aire / asp, y0 = q[1] - aire, x1 = q[2] + aire / asp, y1 = q[3] + aire; if (Math.max(ax, Math.max(bx, cx)) < x0 || Math.min(ax, Math.min(bx, cx)) > x1 || Math.max(ay, Math.max(by, cy)) < y0 || Math.min(ay, Math.min(by, cy)) > y1) return false;
        float[] px = {ax, bx, cx}, py = {ay, by, cy}; for (int i = 0; i < 3; i++) { int j = (i + 1) % 3, k = (i + 2) % 3; float nx = py[j] - py[i], ny = px[i] - px[j], d = nx * px[i] + ny * py[i], s = nx * px[k] + ny * py[k] - d; if (Math.abs(s) < 1e-9f) return false; boolean fuera = true; for (int e = 0; e < 4; e++) { float w = nx * ((e & 1) == 0 ? x0 : x1) + ny * ((e & 2) == 0 ? y0 : y1) - d; if (w * s > 0) fuera = false; } if (fuera) return false; } return true;
    }
    /** Nombre de cada zona que se puede tocar. */
    public String zona(int q) { return q >= BOTON ? "botón " + letras[q - BOTON] : q >= CINTA ? "cinta " + nombres[q - CINTA] : q == NADA || q == LIBRO || q == VETA ? "" : "objeto " + q; }

    /** Lo que descansa sobre la tapa: {x, z, medio ancho, medio fondo}. */
    public void apoyos(float[] a) {
        a[0] = 0; a[1] = 0; a[2] = L + MEDIO; a[3] = fondo / 2 - .1f;
        for (int o = 1; o < 6; o++) { float[] q = lugares[o]; a[o * 4] = q[0] + (parado ? cx : 0); a[o * 4 + 1] = q[1]; a[o * 4 + 2] = .45f * q[2]; a[o * 4 + 3] = .55f * q[2]; }
    }

    private static final int[] TINTES = {0xb3262b, 0x3f7f35, 0xd9a520, 0x2f52b8, 0x7b3fa3, 0x2399a3}; private static final float[] DONDE = {-14.2f, -9.6f, -5.0f, 5.0f, 9.6f, 14.2f};
    private static final int[] DE_CINTA = {-1, 0, 1, 1, 1, 1, 1, 2, 3, 4, -1}; private int cintaActiva() { return DE_CINTA[hojaN]; }
    private void cintas(float a) {
        final float ancho = anchoCinta();
        if (cintas.nt > 0) cintas.mover(); else cintas.vaciar();
        for (int i = 0; i < 6; i++) {
            final int k = i; final float x0 = Mate.mezcla(1.6f + i * 2.45f, dondeCinta(i, cx) - MEDIO, a), dedo = tocando ? Mate.topar(1.6f - Math.abs(tocaX - dondeCinta(k, cx)) * .7f, 0, 1) * Mate.paso(fondo / 2 - 2, fondo / 2 + .5f, tocaZ) : 0;
            cintas.tela(4, 9, (u, w, p) -> {
                float largo = (parado ? 2.75f : 1.62f) + .06f * Mate.azar(k, 3, 97) + (k == cintaActiva() ? parado ? .10f : .22f : 0), s = w * largo, punta = w > .7f ? (1 - Math.abs(u * 2 - 1)) * (parado ? .60f : .36f) * (w - .7f) / .3f : 0; s -= punta; // cola de golondrina
                float cae = Mate.paso(.5f, 1.3f, s), onda = (float) Math.sin(s * 1.5f - hora * 1.3f + k * 1.9f) * .07f * w;
                p[0] = x0 + (u - .5f) * Mate.mezcla(1.75f, ancho, a) + (float) Math.sin(hora * .8f + k * 2.1f + w * 2) * .05f * w * w; p[1] = Mate.mezcla(.5f, .42f, cae) + .06f * k * 0 + onda + dedo * w * 1.5f; p[2] = fondo / 2 - .75f + s; }, 1, 2.4f, true, Malla.rgb(TINTES[i], i == cintaActiva() ? .52f : .24f));
        }
        cintas.listo();
    }
    /** La correa sale de la hebilla, se tiende a un lado y queda con la punta levantada. */
    private void correa(float t) {
        if (correa.nt > 0) correa.mover(); else correa.vaciar(); final int n = 22; float[] x = new float[n + 1], y = new float[n + 1]; float d = .43f; x[0] = 15.7f; y[0] = -C - .02f;
        for (int i = 0; i < n; i++) {
            float s = i * d, cerrada = s < .7f ? 0 : s < 1.1f + 2 * G + 2 * C ? 90 : 180, abierta = s < 3.2f ? 0 : (s - 3.2f) * 15 + 3 * Mate.vaiven(hora * .8f), q = Mate.paso(.0f, .30f, t * 1.25f - (1 - (float) i / n) * .10f);
            double g = Math.toRadians(Mate.mezcla(cerrada, abierta, q)); x[i + 1] = x[i] + (float) Math.cos(g) * d; y[i + 1] = Math.max(-C + .1f, y[i] + (float) Math.sin(g) * d);
        }
        for (int c = 0; c < 2; c++) { final int cc = c; final float gr = c == 0 ? .14f : -.14f; // dos caras con grosor
            correa.tela(n, 2, (u, w, p) -> { float f = u * n; int i = Math.min(n - 1, (int) f); f -= i; float dx = x[i + 1] - x[i], dy = y[i + 1] - y[i], l = (float) Math.hypot(dx, dy) + 1e-6f, an = 1.25f * (float) Math.sqrt(Math.max(.02f, 1 - Math.pow(Math.max(0, u - .86f) / .14f, 2))), ww = cc == 0 ? w : 1 - w; p[0] = Mate.mezcla(x[i], x[i + 1], f) - dy / l * gr; p[1] = Mate.mezcla(y[i], y[i + 1], f) + dx / l * gr; p[2] = (ww * 2 - 1) * an; }, 2, .5f, false, Malla.rgb(0x7a3f22)); }
        correa.listo();
    }
    // ---------- costura viva ----------
    /** La unión de las hojas. Desde afuera: «saca», «pon», «cose» y «deja». */ public final Costura costura = new Costura(); private final Pieza[] pHilos = new Pieza[2]; private Pieza pNudos, pPliegue; private float costuraX;
    /** La veta se afina en las puntas. */
    private float punta(float z) { float s = Math.min(1, Math.abs(z) / (fondo / 2 - .3f)); return (float) Math.sqrt(Math.max(0, 1 - s * s * s * s)); }
    private void coserLomo() { Aspecto a = cambia < .5f || viste == null ? vestia : viste; costura.arma(fondo, a == null || a.ficha == null ? new String[0] : a.ficha.pilares); for (int i = 0; i < 2; i++) { pHilos[i].textura = costura.textura(i); pHilos[i].metal = costura.metal(i); pHilos[i].aspereza = costura.aspereza(i); } }
    /** Altura de la página cerca del lomo, medida desde la costura. */
    static float altoPagina(float x) { return py(Math.abs(x) / (L + MEDIO), 1) - py(0, 1); }
    private int colorHoja; private float luzHoja;
    private int tres(int v, int a, int m, float q) { return Aspecto.mezcla(Aspecto.mezcla(a, v, q), m, malaSuave); }
    private int clases(int campo) { float c = Mate.paso(0, 1, cambia); Aspecto a = vestia, b = viste; return a == b ? campo(a, campo) : Aspecto.mezcla(campo(a, campo), campo(b, campo), c); }
    private float vive; private int campo(Aspecto a, int k) { Aspecto.Brasa v = a.viva, p = a.apagada, m = a.mala; return k == 0 ? tres(v.roca, p.roca, m.roca, vive) : k == 1 ? tres(v.borde, p.borde, m.borde, vive) : k == 2 ? tres(v.lava, p.lava, m.lava, vive) : k == 3 ? tres(v.vivo, p.vivo, m.vivo, vive) : a.ficha.pilares.length > 1 ? tres(v.grieta, p.grieta, m.grieta, vive) : tres(v.lava, p.lava, m.lava, vive); }
    /** La costura en su estado: viva, casi apagada con una puntada encendida, o con el hilo estropeado de la mala senda. */
    private void brasas(float dt, boolean toca) {
        vive = Mate.paso(.10f, .30f, brasaSuave + sopla * .25f); float x = costuraX; costuraX = tocaX; if (tocando && sobreVeta && Math.abs(tocaX) < 6) costura.cose(x, tocaX, tocaZ); coserLomo(); costura.paso(dt, hojaP, malaSuave, tocando && !hojaEnDedo, tocaX, tocaZ); if (!toca) return;
        float pie = cambia < 1 ? Math.abs(1 - 2 * Mate.paso(.1f, .9f, cambia)) : 1; costura.pinta(Math.min(1, brasaSuave + lanzar * .3f), sopla, hora, 0x2b211c, clases(2), clases(4), clases(3), clases(1), Mate.mezcla(1, .35f, malaSuave), pie);
        colorHoja = malaSuave > .5f ? vestia.mala.hoja : vestia.viva.hoja; luzHoja = malaSuave > .5f ? 0 : .72f * vive; if (colorHoja != 0) hojear(cambia < 1 ? 1 - Mate.paso(0, .4f, cambia) : creceP);
    }
    /** Hojas entre las puntadas: luminosas en la brasa viva de Naturaleza, secas y grandes en su mala senda. */
    private void hojear(float pie) {
        if (hojitas.nt > 0) hojitas.mover(); else hojitas.vaciar(); float medio = fondo / 2 - 1; boolean seca = malaSuave > .5f;
        for (int i = 0; i < 34; i++) { float z = ((i + .5f) / 34 * 2 - 1) * medio, x = (Mate.azar(i, 1, 99) - .5f) * 2.1f * punta(z), g = Mate.azar(i, 2, 99) * 6.28f + .12f * Mate.vaiven(hora * .8f + i), l = (seca ? 1.05f : .50f + .28f * Mate.azar(i, 3, 99)) * pie + .01f, an = l * (seca ? .36f : .30f), co = (float) Math.cos(g), se = (float) Math.sin(g), y = altoPagina(x) + (seca ? .26f : .20f); int c = Malla.rgb(Aspecto.mezcla(colorHoja, 0x3a2a14, seca ? .5f * Mate.azar(i, 4, 99) : .25f * Mate.azar(i, 4, 99)), luzHoja * (.7f + .3f * Mate.vaiven(hora * 1.5f + i * 1.7f)));
            int a = hojitas.punto(x - co * l, y, z - se * l, 0, 1, 0, 1, 0, 0, 0, 0, c), b = hojitas.punto(x - se * an, y + .16f, z + co * an, 0, 1, 0, 1, 0, 0, .1f, 0, c), d = hojitas.punto(x + co * l, y + .05f, z + se * l, 0, 1, 0, 1, 0, 0, .1f, .1f, c), e = hojitas.punto(x + se * an, y + .16f, z - co * an, 0, 1, 0, 1, 0, 0, 0, .1f, c); hojitas.cuadro(a, b, d, e); }
        hojitas.listo();
    }
}
