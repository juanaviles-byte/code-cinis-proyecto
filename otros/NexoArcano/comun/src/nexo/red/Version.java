package nexo.red;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Una versión de la app que el PC ofrece: su número, su tamaño, su huella, para qué edición es y qué trae. */
public final class Version {
    public static final int TOPE = 80 << 20, TROZO = 1 << 16; private static final int LETRAS = 600;
    public final int codigo, largo, edicion; public final byte[] huella; public final String nombre, novedades;

    public Version(int codigo, int largo, byte[] huella, int edicion, String nombre, String novedades) { this.codigo = codigo; this.largo = largo; this.huella = huella; this.edicion = edicion; this.nombre = nombre; this.novedades = novedades; }

    /** Con «v» nula dice que no hay ninguna. */
    public static Mensaje mensaje(Version v) {
        if (v == null) return Mensaje.conId(Tipos.VERSION_NUEVA, 0, new byte[0]);
        byte[] n = v.nombre.getBytes(StandardCharsets.UTF_8), q = v.novedades.getBytes(StandardCharsets.UTF_8);
        return Mensaje.conId(Tipos.VERSION_NUEVA, v.codigo, ByteBuffer.allocate(38 + n.length + q.length).putInt(v.largo).put(v.huella).put((byte) v.edicion).put((byte) n.length).put(n).put(q).array());
    }
    /** Nulo si no hay versión o si el mensaje no tiene sentido. */
    public static Version leer(Mensaje m) {
        if (m.tipo != Tipos.VERSION_NUEVA || m.datos.length < 43) return null;
        ByteBuffer b = ByteBuffer.wrap(m.datos); int codigo = b.getInt(), largo = b.getInt(); byte[] h = new byte[32]; b.get(h); int edicion = b.get(), n = b.get();
        if (n < 1 || n > b.remaining() || b.remaining() - n > LETRAS) return null;
        byte[] nom = new byte[n]; b.get(nom); byte[] q = new byte[b.remaining()]; b.get(q);
        Version v = new Version(codigo, largo, h, edicion, new String(nom, StandardCharsets.UTF_8), new String(q, StandardCharsets.UTF_8)); return v.sana() ? v : null;
    }
    boolean sana() { return codigo > 0 && largo > 0 && largo <= TOPE && huella.length == 32 && edicion > 0 && edicion < 10 && nombre.matches("[0-9A-Za-z.-]{1,20}") && novedades.getBytes(StandardCharsets.UTF_8).length <= LETRAS; }
    boolean misma(Version o) { return o != null && codigo == o.codigo && largo == o.largo && edicion == o.edicion && Arrays.equals(huella, o.huella); }
}
