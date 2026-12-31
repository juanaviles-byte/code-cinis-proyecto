package nexo.red;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class Mensaje {
    public final int tipo;
    public final byte[] datos;

    public Mensaje(int tipo, byte[] datos) { this.tipo = tipo; this.datos = datos; }

    public static Mensaje texto(int id, String t) { return conId(Tipos.TEXTO, id, t.getBytes(StandardCharsets.UTF_8)); }
    public static Mensaje signo(int id, byte[] cuadros) {
        if (cuadros.length != Tipos.LADO_SIGNO * Tipos.LADO_SIGNO) throw new IllegalArgumentException("el signo debe ser de 32×32");
        return conId(Tipos.SIGNO, id, cuadros);
    }
    /** Algo que hice en el libro y que el juego debe aprobar. */
    public static Mensaje pedido(int id, String clave, byte[] datos) { byte[] c = clave.getBytes(StandardCharsets.UTF_8); if (c.length > 120) throw new IllegalArgumentException("clave demasiado larga"); return conId(Tipos.PEDIDO, id, ByteBuffer.allocate(1 + c.length + datos.length).put((byte) c.length).put(c).put(datos).array()); }
    public static Mensaje respuesta(int id, boolean si, String razon) { byte[] c = razon.getBytes(StandardCharsets.UTF_8); return conId(Tipos.RESPUESTA_JUEGO, id, ByteBuffer.allocate(1 + c.length).put((byte) (si ? 1 : 0)).put(c).array()); }
    /** Un mensaje mal formado no debe botar nada: se reconoce aquí y se ignora. */
    public boolean sano() { return tipo == Tipos.PEDIDO ? datos.length >= 5 && datos[4] > 0 && datos.length >= 5 + datos[4] : tipo != Tipos.RESPUESTA_JUEGO || datos.length >= 5; }
    public String clave() { return new String(datos, 5, datos[4], StandardCharsets.UTF_8); }
    public byte[] datosPedido() { return java.util.Arrays.copyOfRange(datos, 5 + datos[4], datos.length); }
    public boolean si() { return datos[4] == 1; }
    public String razon() { return new String(datos, 5, datos.length - 5, StandardCharsets.UTF_8); }
    public static Mensaje acuse(int id) { return conId(Tipos.ACUSE, id, new byte[0]); }
    public static Mensaje conId(int tipo, int id, byte[] cuerpo) {
        return new Mensaje(tipo, ByteBuffer.allocate(4 + cuerpo.length).putInt(id).put(cuerpo).array());
    }
    public static Mensaje hora(int tipo, long marca) { return new Mensaje(tipo, ByteBuffer.allocate(8).putLong(marca).array()); }
    public static Mensaje letras(int tipo, String t) { return new Mensaje(tipo, t.getBytes(StandardCharsets.UTF_8)); }

    public int id() { return ByteBuffer.wrap(datos).getInt(); }
    public long marca() { return ByteBuffer.wrap(datos).getLong(); }
    public byte[] cuerpo() { return java.util.Arrays.copyOfRange(datos, 4, datos.length); }
    public String textoConId() { return new String(datos, 4, datos.length - 4, StandardCharsets.UTF_8); }
    public String letras() { return new String(datos, StandardCharsets.UTF_8); }
}
