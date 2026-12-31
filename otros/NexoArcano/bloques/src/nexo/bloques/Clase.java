package nexo.bloques;

import java.util.*;
import nexo.ficha.Ficha;

/** Todo lo que cambia con la clase: texturas, bloques, lugar, luz, marco y objetos. Sale de un archivo; agregar una clase es agregar un archivo. */
final class Clase {
    /** Lo que comparte con el libro. */ final Ficha ficha; final String id, /** Lo que dice la portada. */ nombre;
    String borde = "", gesto = "", boton = ""; final List<String> frases = new ArrayList<>(); int acento = 0xffffffff, panel = 0xffc6c6c6, piedra = 0xff505050, rango = 1, fila = 5, filaLlena = 3;
    float[] cielo = {.6f, .7f, .9f}, niebla = {.1f, .1f, .1f}; float cerca = 9, lejos = 26, fuerza = 1.5f, brillo = .5f; int cieloLuz = 3; /** Cuánto cambia el lugar con la hora: 0 es una sala cerrada y 1, al aire libre. */ float abierto; /** Afuera siempre hay tormenta. */ boolean tormenta; float[] brasa = {0, 0, 0}, ancha = {6, 3, 9, 0, 0, 60}, alta = {6, 3, 9, 0, 0, 75};
    final Pintor pintor = new Pintor(); Rincon rincon; final Map<String, Rincon.Bloque> bloques = new LinkedHashMap<>();

    Clase(Ficha ficha, String modelos, String dibujos, String... textos) {
        this.ficha = ficha; id = ficha.id; nombre = ficha.saludo; frases.add(ficha.frase); for (int e = 0; e < 3; e++) { String[] p = {"textura", "brasa_" + Ficha.ESTADOS[e], "brasa", "", "", "", "", ""}; for (int i = 0; i < 5; i++) p[3 + i] = String.format("%06x", ficha.brasa[e][i]); pintor.textura(p); }
        Map<String, Rincon.Modelo> mod = new HashMap<>(); Rincon.Modelo m = null; for (String l : modelos.split("\r?\n")) { l = l.trim(); if (l.isEmpty() || l.startsWith("#")) continue; String[] p = l.split("\\s+"); if (p[0].equals("modelo")) mod.put(p[1], m = new Rincon.Modelo()); else m.cajas.add(Rincon.caja(p)); }
        leer(dibujos, mod); for (String t : textos) leer(t, mod); if (rincon != null) { rincon.telon = abierto >= .6f; rincon.alumbrar(cieloLuz); rincon.hornear(); }
    }
    private void leer(String texto, Map<String, Rincon.Modelo> mod) {
        String[] l = texto.split("\r?\n"); for (int i = 0; i < l.length; ) { String r = l[i].trim(); if (r.isEmpty() || r.startsWith("#")) { i++; continue; } if (r.startsWith("sprite ")) { i = pintor.sprite(l, i); continue; } try { renglon(r, mod); } catch (RuntimeException e) { throw new IllegalArgumentException("renglón " + (i + 1) + " de la clase: " + r, e); } i++; }
    }
    private void renglon(String r, Map<String, Rincon.Modelo> mod) {
        String[] p = r.split("\\s+"); String v = r.substring(p[0].length()).trim();
        switch (p[0]) {
            case "gesto": gesto = v.split("\\s*\\|\\s*")[0]; boton = v.split("\\s*\\|\\s*")[1]; break;
            case "acento": acento = Pintor.hex(v); break; case "panel": panel = Pintor.hex(v); break; case "boton": piedra = Pintor.hex(v); break; case "rango": rango = n(v); break; case "fila": fila = n(p[1]); filaLlena = n(p[2]); break; case "borde": borde = v; break;
            case "textura": pintor.textura(p); break;
            case "bloque": { Rincon.Bloque b = new Rincon.Bloque(); b.nombre = p[1]; b.modelo = mod.get(p[2]); if (b.modelo == null) throw new IllegalArgumentException("falta el modelo " + p[2]); for (int k = 3; k < p.length; k++) { if (p[k].equals("tapa")) b.tapa = true; else if (p[k].equals("claro")) b.claro = true; else if (p[k].equals("vitral")) b.vitral = true; else { String[] q = p[k].split("="); if (q[0].equals("luz")) b.luz = n(q[1]); else if (q[0].equals("giro")) b.giro = n(q[1]); else b.telas.put(q[0], q[1]); } } b.modelo = Rincon.girado(b.modelo, b.giro); if (b.telas.containsKey("b")) b.telas.putIfAbsent("c", b.telas.get("b")); bloques.put(p[1], b); break; }
            case "medida": rincon = new Rincon(n(p[1]), n(p[2]), n(p[3]), pintor); break; case "llena": case "borra": { int k = p[0].equals("llena") ? 2 : 1; Rincon.Bloque b = k == 2 ? bloque(p[1]) : null; for (int y = n(p[k + 1]); y <= n(p[k + 4]); y++) for (int z = n(p[k + 2]); z <= n(p[k + 5]); z++) for (int x = n(p[k]); x <= n(p[k + 3]); x++) rincon.pon(x, y, z, b); break; }
            case "pon": rincon.pon(n(p[2]), n(p[3]), n(p[4]), bloque(p[1])); break; case "salpica": { Rincon.Bloque a = bloque(p[1]), b = bloque(p[2]); for (int i = 0; i < rincon.casa.length; i++) if (rincon.casa[i] == a && Pintor.az(i, 7, p[2].length()) < f(p[3])) rincon.casa[i] = b; break; }
            case "pieza": pieza(p, mod.get(p[1])); break;
            case "cielo": color(p[1], cielo); cieloLuz = n(p[2]); break; case "abierto": abierto = f(v); break; case "tormenta": tormenta = true; break; case "niebla": color(p[1], niebla); cerca = f(p[2]); lejos = f(p[3]); break; case "luz": fuerza = f(p[1]); brillo = f(p[2]); break; case "brasa": brasa = tres(p, 1, 3); break; case "camara": if (p[1].equals("ancha")) ancha = tres(p, 2, 6); else alta = tres(p, 2, 6); break;
            case "suelta": { Rincon.Emisor e = new Rincon.Emisor(); e.que = p[1]; float[] q = tres(p, 2, 6); e.x = q[0]; e.y = q[1]; e.z = q[2]; e.ax = q[3]; e.ay = q[4]; e.az = q[5]; e.cada = n(p[8].split("=")[1]); int de = 9; if (p[de].startsWith("si=")) e.cuando = p[de++].substring(3); e.colores = new int[p.length - de]; for (int k = de; k < p.length; k++) e.colores[k - de] = Pintor.hex(p[k]); rincon.emisores.add(e); break; }
            default: throw new IllegalArgumentException("no conozco «" + p[0] + "»");
        }
    }
    /** pieza MODELO x y z [luz=] [TELA=]: un modelo más grande que un bloque, cortado en las casillas que ocupa. Donde ya hay algo, no pone nada. */
    private void pieza(String[] p, Rincon.Modelo g) {
        if (g == null) throw new IllegalArgumentException("falta el modelo " + p[1]); int x0 = n(p[2]), y0 = n(p[3]), z0 = n(p[4]), luz = 0; boolean vitral = false; Map<String, String> telas = new HashMap<>(); for (int k = 5; k < p.length; k++) { String[] q = p[k].split("="); if (q[0].equals("luz")) luz = n(q[1]); else if (q[0].equals("vitral")) vitral = true; else telas.put(q[0], q[1]); } Map<String, Rincon.Bloque> casas = new TreeMap<>();
        for (Rincon.Caja c : g.cajas) for (int y = (int) Math.floor(c.m[1] / 16); y * 16 < c.m[4]; y++) for (int z = (int) Math.floor(c.m[2] / 16); z * 16 < c.m[5]; z++) for (int x = (int) Math.floor(c.m[0] / 16); x * 16 < c.m[3]; x++) {
            int[] o = {x * 16, y * 16, z * 16}; Rincon.Caja d = new Rincon.Caja(); d.brilla = c.brilla; d.t = c.t.clone(); d.m = new float[6]; int[] menos = {4, 0, 2}, mas = {5, 1, 3}; for (int k = 0; k < 3; k++) { float a = c.m[k] - o[k], b = c.m[k + 3] - o[k]; if (a < 0) { a = 0; d.t[menos[k]] = null; } if (b > 16) { b = 16; d.t[mas[k]] = null; } d.m[k] = a; d.m[k + 3] = b; }
            String clave = x + " " + y + " " + z; Rincon.Bloque b = casas.get(clave); if (b == null) { b = new Rincon.Bloque(); b.nombre = p[1]; b.modelo = new Rincon.Modelo(); b.luz = luz; b.vitral = vitral; b.telas.putAll(telas); if (!rincon.dentro(x0 + x, y0 + y, z0 + z) || rincon.en(x0 + x, y0 + y, z0 + z) != null) continue; casas.put(clave, b); } b.modelo.cajas.add(d); }
        for (Map.Entry<String, Rincon.Bloque> e : casas.entrySet()) { String[] q = e.getKey().split(" "); rincon.pon(x0 + n(q[0]), y0 + n(q[1]), z0 + n(q[2]), e.getValue()); }
    }
    Rincon.Bloque bloque(String n) { Rincon.Bloque b = bloques.get(n); if (b == null) throw new IllegalArgumentException("falta el bloque " + n); return b; }
    private static float[] tres(String[] p, int de, int n) { float[] r = new float[n]; for (int i = 0; i < n; i++) r[i] = f(p[de + i]); return r; }
    private static void color(String s, float[] r) { int c = Pintor.hex(s); for (int i = 0; i < 3; i++) r[i] = (c >> 16 - 8 * i & 255) / 255f; }
    private static int n(String s) { return Integer.parseInt(s); } private static float f(String s) { return Float.parseFloat(s); }
}
