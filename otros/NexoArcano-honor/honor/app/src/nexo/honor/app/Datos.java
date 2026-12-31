package nexo.honor.app;

import java.util.*;
import nexo.color.Paleta;
import nexo.micelio.*;

/** La colonia en números y palabras: solo textos aprobados. No conoce la pantalla ni Android, así se prueba en el PC. */
final class Datos {
    static final String CLASE = "Maestro Fúngico";
    static final String[] HONGOS = {"Risueño", "Del revés", "Eco", "Gigante", "Manso", "Farol"},
        EFECTO = {"Se ríen y se atacan entre ellos", "Caminan hacia atrás", "Golpean copias tuyas que no existen", "Te ven enorme y huyen", "Olvidan por qué peleaban", "Alumbra las cuevas"},
        GIRO = {"Se contagia a otro cercano", "Lo aparta unos pasos al terminar", "Deja una copia falsa", "Llega más lejos y dura menos", "Dura más y llega menos", "Deja una luz sobre él"},
        PARTES = {"Cabeza", "Torso", "Brazos", "Piernas"}, PINTAS = {"Cuerpo", "Sombrero", "Motas"}, PIGMENTOS = {"Amarillo", "Azul", "Rojo", "Morado", "Verde", "Naranja", "Turquesa", "Tinta", "Hueso"};
    static final int CURIOSO = 0, MIEDOSO = 1, MANDON = 2, GLOTON = 3, PEGOTE = 4, REZONGON = 5, VALIENTE = 6, TRANQUILO = 7;
    static final String[][] CARACTER = {{"Curioso", "Trae cosas que encuentra", "Se va detrás de todo"}, {"Miedoso", "Avisa antes que nadie", "A veces avisa por nada"}, {"Mandón", "Los demás pegan al mismo tiempo que él", "Discute con otro mandón"}, {"Glotón", "Si comió, cura más", "Se come parte de lo que cosecha"}, {"Pegote", "Cuida la espalda del jugador", "No se queda solo en casa"}, {"Rezongón", "Aguanta más golpes", "Parte un momento después"}, {"Valiente", "Se pone adelante", "No sabe retirarse"}, {"Tranquilo", "Calma a los otros y a los animales", "Pega poco"}};
    static final int VIVOS = 3, GUARIDA = 20, MEZCLAS = 30, LARGO = 14;

    /** Un esbirro. Los colores valen -1 mientras lleve los de su hongo. */
    static final class Esbirro {
        int hongo, acompana = -1, caracter, vida = 100, cuerpo = -1, sombrero = -1, motas = -1; boolean vivo = true; String nombre = ""; final int[] partes = {-1, -1, -1, -1};
        /** Cuánto creció, las lecciones que lleva para la etapa siguiente, su rama y su don, o -1. */ int etapa = Ramas.ADULTO, lecciones, rama = -1, don = -1; /** Su maceta, o -1 si anda con él. */ int maceta = -1; /** El último día que aprendió en el teléfono. */ long leccion = -1; /** Si ya se lo vio tomar su tamaño. */ boolean talla;
        /** Lo que salió a hacer: el tipo de «Encargo» o -1. «sale» es falso mientras solo está anotado. */ int encargo = -1; boolean sale; float falta; /** Lo que trajo y todavía no se ha visto: tipo, cuántas, cómo llega y extra. */ int[] trajo;
        boolean afuera() { return encargo >= 0 && sale; }
        /** Lo nuevo va en otro renglón, así la versión de antes lo ignora. */
        String mas() { return etapa + ";" + lecciones + ";" + rama + ";" + don + ";" + maceta + ";" + leccion + ";" + (talla ? 1 : 0) + ";" + encargo + ";" + (sale ? 1 : 0) + ";" + Math.round(falta * 100) + (trajo == null ? "" : ";" + trajo[0] + ";" + trajo[1] + ";" + trajo[2] + ";" + trajo[3]); }
        void mas(String t) { try { String[] p = t.split(";"); int a = rango(p[0], 0, 3), b = rango(p[1], 0, 9), c = rango(p[2], -1, 3), d = rango(p[3], -1, Vivero.DON.length - 1), m = rango(p[4], -1, GUARIDA - 1), g = rango(p[7], -1, 5), f = rango(p[9], 0, 999999); long l = Long.parseLong(p[5]); int[] r = p.length < 14 ? null : new int[] {rango(p[10], 0, 5), rango(p[11], 0, 99), rango(p[12], 0, 2), rango(p[13], 0, 3)}; etapa = a; lecciones = b; rama = c; don = d; maceta = m; leccion = l; talla = p[6].equals("1"); encargo = g; sale = g >= 0 && p[8].equals("1"); falta = f / 100f; trajo = r; } catch (RuntimeException x) { /* renglón dañado: queda como estaba */ } }
        int colorSombrero() { return sombrero >= 0 ? sombrero : acompana >= 0 ? Paleta.deHongos(hongo, acompana) : Paleta.pigmento(hongo); }
        int colorMotas() { return motas >= 0 ? motas : sombrero >= 0 ? Paleta.motas(sombrero) : Paleta.motas(Paleta.pigmento(acompana >= 0 ? acompana : hongo)); }
        /** Las esporas y el brillo llevan siempre el color del hongo que manda, se pinte como se pinte. */
        int espora() { return Paleta.pigmento(hongo); }
        String visible() { return nombre.isEmpty() ? HONGOS[hongo] : nombre; }
        String texto() { return hongo + ";" + acompana + ";" + caracter + ";" + vida + ";" + cuerpo + ";" + sombrero + ";" + motas + ";" + (vivo ? 1 : 0) + ";" + partes[0] + ";" + partes[1] + ";" + partes[2] + ";" + partes[3] + ";" + limpio(nombre); }
        static Esbirro de(String t) { try { String[] p = t.split(";", 13); Esbirro e = new Esbirro(); e.hongo = rango(p[0], 0, 5); e.acompana = rango(p[1], -1, 5); e.caracter = rango(p[2], 0, 7); e.vida = rango(p[3], 0, 100); e.cuerpo = rango(p[4], -1, 0xffffff); e.sombrero = rango(p[5], -1, 0xffffff); e.motas = rango(p[6], -1, 0xffffff); e.vivo = p[7].equals("1"); for (int i = 0; i < 4; i++) e.partes[i] = rango(p[8 + i], -1, 5); e.nombre = limpio(p[12]); return e; } catch (RuntimeException x) { return null; } }
    }
    /** Lo que se sembró y todavía no es nadie. «falta» son minutos de juego con agua; «agua», los que dura el riego. */
    static final class Siembra { int maceta, hongo, acompana = -1, caracter, don = -1; float falta = Vivero.BROTA, agua = RIEGO; /** La lleva el juego. */ boolean suya; final int[] partes = {-1, -1, -1, -1}; boolean seca() { return agua <= 0; }
        String texto() { return maceta + ";" + hongo + ";" + acompana + ";" + caracter + ";" + don + ";" + Math.round(falta * 100) + ";" + Math.round(agua * 100) + ";" + (suya ? 1 : 0) + ";" + partes[0] + ";" + partes[1] + ";" + partes[2] + ";" + partes[3]; }
        static Siembra de(String t) { try { String[] p = t.split(";"); Siembra s = new Siembra(); s.maceta = rango(p[0], 0, GUARIDA - 1); s.hongo = rango(p[1], 0, 5); s.acompana = rango(p[2], -1, 5); s.caracter = rango(p[3], 0, 7); s.don = rango(p[4], -1, Vivero.DON.length - 1); s.falta = rango(p[5], 0, 100 * Vivero.BROTA) / 100f; s.agua = rango(p[6], 0, 100 * RIEGO) / 100f; s.suya = p[7].equals("1"); for (int i = 0; i < 4; i++) s.partes[i] = rango(p[8 + i], -1, 5); return s; } catch (RuntimeException x) { return null; } } }
    static final int RIEGO = 10; final List<Siembra> siembras = new ArrayList<>(); /** Lo que hay en el vivero, como lo cuenta el juego; y las siembras seguidas sin encantado. */ int cosas, macetas, sinDon;
    int etapa() { return Vivero.etapa(cosas); }
    /** Nunca menos de los que ya ocupa: nadie se queda sin lugar. */
    int lugares() { int n = Vivero.lugares(cosas, macetas); for (Esbirro e : todos) if (!e.vivo) n = Math.max(n, e.maceta + 1); for (Siembra s : siembras) n = Math.max(n, s.maceta + 1); return Math.min(GUARIDA, n); }
    Object en(int maceta) { for (Esbirro e : todos) if (!e.vivo && e.maceta == maceta) return e; for (Siembra s : siembras) if (s.maceta == maceta) return s; return null; }
    /** La primera maceta vacía, o -1. */ int libre() { int n = lugares(); for (int i = 0; i < n; i++) if (en(i) == null) return i; return -1; }
    /** Que cada uno que descansa tenga su maceta, y ninguna tenga dos. */
    void acomoda() { Set<Integer> usa = new HashSet<>(); for (Esbirro e : todos) { if (e.vivo) { e.maceta = -1; continue; } if (e.maceta >= 0 && !usa.add(e.maceta)) e.maceta = -1; } for (Iterator<Siembra> i = siembras.iterator(); i.hasNext(); ) if (!usa.add(i.next().maceta)) i.remove(); int k = 0; for (Esbirro e : todos) if (!e.vivo && e.maceta < 0) { while (usa.contains(k)) k++; e.maceta = k; usa.add(k); } }
    /** Pasan los minutos en las siembras que no lleva el juego. Desde el Invernadero se riegan solas. */
    boolean crecen(float minutos) { boolean si = false; for (Siembra s : siembras) { if (s.suya) continue; boolean sola = etapa() >= Vivero.INVERNADERO; s.falta = Vivero.crece(s.falta, sola ? minutos : Math.min(minutos, s.agua), true, false); s.agua = Math.max(0, s.agua - minutos); si |= s.falta <= 0; } return si; }
    Siembra siembra(int maceta, int hongo, int acompana, int[] partes, int caracter, int semilla) { Siembra s = new Siembra(); s.maceta = maceta; s.hongo = hongo; s.acompana = acompana == hongo ? -1 : acompana; s.caracter = caracter; if (partes != null) System.arraycopy(partes, 0, s.partes, 0, 4); s.don = Vivero.encantado(etapa(), sinDon, semilla); sinDon = s.don < 0 ? sinDon + 1 : 0; siembras.add(s); return s; }
    /** Brotó: ya es alguien, y se queda en su maceta hasta que él lo lleve. */
    Esbirro brota(Siembra s) { siembras.remove(s); int[] n = Vivero.nace(etapa()); Esbirro e = new Esbirro(); e.hongo = s.hongo; e.acompana = s.acompana; e.caracter = s.caracter; System.arraycopy(s.partes, 0, e.partes, 0, 4); e.vivo = false; e.maceta = s.maceta; e.etapa = n[0]; e.lecciones = n[1]; e.don = s.don; e.talla = true; todos.add(e); return e; }

    /** Un hongo mezclado: manda, acompaña y el nombre que se le puso. */
    static final class Mezcla { int manda, acompana; String nombre = ""; Mezcla(int m, int a, String n) { manda = m; acompana = a; nombre = limpio(n); } String texto() { return manda + ";" + acompana + ";" + nombre; } static Mezcla de(String t) { try { String[] p = t.split(";", 3); Mezcla m = new Mezcla(rango(p[0], 0, 5), rango(p[1], 0, 5), p[2]); return m.manda == m.acompana ? null : m; } catch (RuntimeException e) { return null; } } int color() { return Paleta.deHongos(manda, acompana); } int motas() { return Paleta.motas(Paleta.pigmento(acompana)); } }
    static int rango(String t, int a, int b) { int v = Integer.parseInt(t); if (v < a || v > b) throw new IllegalArgumentException(t); return v; }
    /** Un nombre corto: sin saltos ni separadores, y solo con letras que las dos vistas saben dibujar. */
    static String limpio(String t) { StringBuilder s = new StringBuilder(); for (char c : t.trim().toCharArray()) if (s.length() < LARGO && se(c)) s.append(c); return s.toString().trim(); }
    static boolean se(char c) { return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || " .-!?áéíóúüñÁÉÍÓÚÑ¡¿".indexOf(c) >= 0; }

    /** Dos que comen juntos se hacen amigos, si pasa en días distintos. No se borra por jugar poco. Van por su lugar en la lista, que nunca cambia. */
    static final int DIAS = 3; static final class Lazo { final int a, b; int dias; long ultimo; Lazo(int a, int b) { this.a = Math.min(a, b); this.b = Math.max(a, b); } String texto() { return a + ";" + b + ";" + dias + ";" + ultimo; } static Lazo de(String t) { try { String[] p = t.split(";"); int tope = VIVOS + GUARIDA - 1; Lazo z = new Lazo(rango(p[0], 0, tope), rango(p[1], 0, tope)); z.dias = rango(p[2], 0, DIAS); z.ultimo = Long.parseLong(p[3]); return z.a == z.b ? null : z; } catch (RuntimeException e) { return null; } } }
    final List<Lazo> lazos = new ArrayList<>(); private Lazo lazo(Esbirro x, Esbirro y) { int a = todos.indexOf(x), b = todos.indexOf(y); for (Lazo z : lazos) if (z.a == Math.min(a, b) && z.b == Math.max(a, b)) return z; return null; }
    boolean amigos(Esbirro x, Esbirro y) { Lazo z = lazo(x, y); return z != null && z.dias >= DIAS; }
    List<Esbirro> amigosDe(Esbirro x) { List<Esbirro> r = new ArrayList<>(); for (Esbirro y : todos) if (y != x && amigos(x, y)) r.add(y); return r; }
    /** Comieron juntos hoy. Verdadero solo cuando recién se hacen amigos. Dos mandones compiten: no se cubren. */
    boolean comieron(Esbirro x, Esbirro y, long dia) { if (x == y || !todos.contains(x) || !todos.contains(y) || x.caracter == MANDON && y.caracter == MANDON) return false; Lazo z = lazo(x, y); if (z == null) lazos.add(z = new Lazo(todos.indexOf(x), todos.indexOf(y))); if (z.dias >= DIAS || z.dias > 0 && z.ultimo == dia) return false; z.ultimo = dia; return ++z.dias == DIAS; }

    final List<Esbirro> todos = new ArrayList<>(); final List<Mezcla> mezclas = new ArrayList<>();
    List<Esbirro> vivos() { List<Esbirro> r = new ArrayList<>(); for (Esbirro e : todos) if (e.vivo && r.size() < VIVOS) r.add(e); return r; }
    List<Esbirro> guardados() { List<Esbirro> r = new ArrayList<>(todos); r.removeAll(vivos()); return r; }
    /** Los que están aquí ahora: los de encargo no. */ List<Esbirro> conmigo() { List<Esbirro> r = vivos(); r.removeIf(Esbirro::afuera); return r; }
    /** Alto de cada etapa, comparado con el Anciano. */ static final float[] ALTO = {.3f, .5f, .7f, 1};
    boolean cabe() { return vivos().size() < VIVOS; } boolean lleno() { return libre() < 0; } int afuera() { int n = 0; for (Esbirro e : todos) if (e.encargo >= 0) n++; return n; }
    /** Soltar a un esbirro no lo mata: vuelve al vivero. */
    boolean alVivero(Esbirro e) { int k = libre(); return e.vivo && k >= 0 && alVivero(e, k); }
    boolean alVivero(Esbirro e, int maceta) { if (!e.vivo || e.encargo >= 0 || maceta < 0 || en(maceta) != null) return false; e.vivo = false; e.maceta = maceta; return true; }
    boolean trae(Esbirro e) { if (e.vivo || !cabe()) return false; e.vivo = true; e.maceta = -1; return true; }
    /** Sale de los tres aunque no quede maceta vacía: se le hace lugar. */ void saca(Esbirro e) { e.vivo = false; e.maceta = libre(); acomoda(); }
    /** Cambian de lugar: el de la maceta sale y el otro se queda en ella. */
    boolean cambia(Esbirro sale, Esbirro entra) { if (!sale.vivo || entra.vivo || sale.encargo >= 0) return false; int k = entra.maceta, a = todos.indexOf(sale); sale.vivo = false; sale.maceta = k; entra.vivo = true; entra.maceta = -1; return a >= 0; }
    /** Tres vivos como máximo: si no cabe, el nuevo espera en el vivero. */
    Esbirro nace(int[] partes, int acompana, int caracter) { Esbirro e = new Esbirro(); e.hongo = partes[0]; e.acompana = acompana == e.hongo ? -1 : acompana; e.caracter = caracter; System.arraycopy(partes, 0, e.partes, 0, 4); e.vivo = cabe(); if (!e.vivo) e.maceta = Math.max(0, libre()); todos.add(e); return e; }
    /** Con qué carácter puede nacer. En práctica solo valen las condiciones que el teléfono sabe por sí mismo; las demás las pone el juego. */
    static int[] calzan(boolean noche, int vivos, boolean quieto, boolean pelea) { int[] r = new int[4]; int n = 0; if (vivos == 2) r[n++] = MANDON; if (pelea) r[n++] = VALIENTE; if (noche) r[n++] = MIEDOSO; if (quieto) r[n++] = PEGOTE; if (n == 0) r[n++] = CURIOSO; return Arrays.copyOf(r, Math.min(2, n)); }
    /** Lo que falta para injertar, en orden, o vacío. */
    static List<String> faltan(int[] partes) { List<String> r = new ArrayList<>(); for (int i = 0; i < 4; i++) if (partes[i] < 0) r.add(PARTES[i]); return r; }
    /** Pedido «injertar»: nueve bytes. Las partes del cuerpo las pone el juego, por eso van en cero; después, los cuatro hongos. */
    static byte[] injertar(int[] partes) { byte[] d = new byte[9]; for (int i = 0; i < 4; i++) d[5 + i] = (byte) partes[i]; return d; }
    /** Pedido «sembrar_esbirro»: maceta, el que manda y el que acompaña, o 255 si va solo. */
    static byte[] sembrar(int maceta, int hongo, int acompana) { return new byte[] {(byte) maceta, (byte) hongo, (byte) (acompana < 0 ? 255 : acompana)}; }
    /** Propuesta: un hongo mezclado cabe en un byte; después, su nombre. */
    static byte[] mezclar(int manda, int acompana, String nombre) { byte[] n = nombre.getBytes(java.nio.charset.StandardCharsets.UTF_8), d = new byte[1 + n.length]; d[0] = (byte) (manda * 6 + acompana); System.arraycopy(n, 0, d, 1, n.length); return d; }
    /** Propuesta: qué se pinta y sus gotas, cuatro bits por pigmento; el noveno va solo en el último byte. */
    static byte[] pintar(int esbirro, int pinta, int[] gotas) { byte[] d = new byte[7]; d[0] = (byte) esbirro; d[1] = (byte) pinta; d[6] = (byte) gotas[8]; int v = 0; for (int i = 0; i < 8; i++) { v = v << 4 | gotas[i] & 15; } for (int i = 0; i < 4; i++) d[2 + i] = (byte) (v >> (24 - 8 * i)); return d; }

    /** Quien parte de cero tiene un solo honguito, al azar y recién brotado. */
    static Datos nueva(long azar) { Datos d = new Datos(); int[] q = Vivero.primero(azar, 1, HONGOS.length, CARACTER.length); Esbirro e = d.nace(new int[] {q[0], q[0], q[0], q[0]}, -1, q[1]); e.etapa = Ramas.BROTE; e.talla = true; return d; }
    /** Para mirar y probar: los tres de la lámina, ya crecidos. */
    static Datos muestra() { Datos d = new Datos(); int[][] q = {{0, CURIOSO}, {4, TRANQUILO}, {3, GLOTON}}; for (int[] i : q) d.nace(new int[] {i[0], i[0], i[0], i[0]}, -1, i[1]); return d; }
    String texto() { StringBuilder s = new StringBuilder(); s.append("v ").append(cosas + ";" + macetas + ";" + sinDon).append('\n'); for (Esbirro e : todos) s.append("e ").append(e.texto()).append("\nx ").append(e.mas()).append('\n'); for (Siembra q : siembras) s.append("s ").append(q.texto()).append('\n'); for (Mezcla m : mezclas) s.append("m ").append(m.texto()).append('\n'); for (Lazo z : lazos) s.append("a ").append(z.texto()).append('\n'); return s.toString(); }
    static Datos de(String t) { Datos d = new Datos(); Esbirro ya = null; for (String l : t.split("\n")) { if (l.startsWith("x ")) { if (ya != null) ya.mas(l.substring(2)); ya = null; } else if (l.startsWith("s ")) { Siembra s = Siembra.de(l.substring(2)); if (s != null && d.siembras.size() < GUARIDA) d.siembras.add(s); } else if (l.startsWith("v ")) try { String[] p = l.substring(2).split(";"); int a = rango(p[0], 0, 255), b = rango(p[1], 0, 99), c = rango(p[2], 0, 99); d.cosas = a; d.macetas = b; d.sinDon = c; } catch (RuntimeException e) { /* renglón dañado: se ignora */ } else if (l.startsWith("e ")) { Esbirro e = Esbirro.de(l.substring(2)); ya = e; if (e != null && d.todos.size() < VIVOS + GUARIDA) { if (e.vivo && !d.cabe()) e.vivo = false; d.todos.add(e); } } else if (l.startsWith("m ")) { Mezcla m = Mezcla.de(l.substring(2)); if (m != null && d.mezclas.size() < MEZCLAS) d.mezclas.add(m); } else if (l.startsWith("a ")) { Lazo z = Lazo.de(l.substring(2)); if (z != null && z.b < d.todos.size() && d.lazo(d.todos.get(z.a), d.todos.get(z.b)) == null) d.lazos.add(z); } } d.acomoda(); return d; }
}
