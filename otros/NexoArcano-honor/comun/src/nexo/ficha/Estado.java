package nexo.ficha;

/** Lo que no se pierde al pasar de una vista a la otra ni al terminar una prueba. La vista que se duerme lo deja y la que despierta lo toma: es uno solo, el mismo que va y viene. */
public final class Estado {
    /** Las páginas que existen en las dos vistas, en el orden de los pliegos del libro. «oficio» es el artefacto de la clase. */
    public static final String[] LUGARES = {"portada", "hoy", "trazo", "altar", "oficio", "juramento", "marca", "arbol", "misiones", "cronica"};
    public String clase = "inicial", lugar = LUGARES[0]; /** Una pantalla que solo existe en Bloques, para volver a ella si en el libro no se cambió de página. */ public String detalle; /** El libro estaba abierto. */ public boolean abierto = true;
    /** Un signo dibujado que todavía no se graba: su nombre interno y sus puntos. */ public String clave; public byte[] signo; /** Dónde quedó la línea entre luz y sombra. */ public float juicio = .5f;
    /** Cambia de página; si de verdad cambió, lo propio de Bloques ya no vale. */ public void en(String l) { if (!l.equals(lugar)) detalle = null; lugar = l; }
    /** El número del pliego del libro. */ public int pliego() { for (int i = 0; i < LUGARES.length; i++) if (LUGARES[i].equals(lugar)) return i; return 0; }
    public void sinSigno() { clave = null; signo = null; } public void conSigno(String c, byte[] d) { clave = c; signo = d == null ? null : d.clone(); if (d == null) clave = null; }
}
