package com.codecinis.core.vivo;

import java.nio.*;

/**
 * Una lista de cuadrados para la tarjeta, de 28 bytes por esquina: sitio, tinta, cuatro numeros grandes y cuatro chicos. Lo usan tres
 * programas y cada uno les da su sentido; esta explicado en {@code shaders/vivo}.
 */
public final class Hojas {
    public static final int BYTES = 28, CUADRO = BYTES * 4; private ByteBuffer b = ByteBuffer.allocateDirect(CUADRO * 64).order(ByteOrder.nativeOrder());
    /** Cuantos cuadrados caben antes de dejar de anotar. */ public int tope = Integer.MAX_VALUE;
    public void vacia() { b.clear(); }
    public int cuadros() { return b.position() / CUADRO; }
    public boolean llena() { return cuadros() >= tope; }
    /** Lista para leer. No se puede seguir escribiendo hasta vaciarla. */ public ByteBuffer lee() { ByteBuffer q = b.duplicate().order(ByteOrder.nativeOrder()); q.flip(); return q; }
    public void punta(float x, float y, float z, int argb, int d0, int d1, int d2, int d3, int m0, int m1, int m2, int m3) {
        if (b.remaining() < BYTES) { ByteBuffer n = ByteBuffer.allocateDirect(b.capacity() * 2).order(ByteOrder.nativeOrder()); b.flip(); n.put(b); b = n; }
        b.putFloat(x).putFloat(y).putFloat(z).put((byte) (argb >> 16)).put((byte) (argb >> 8)).put((byte) argb).put((byte) (argb >>> 24)).putShort((short) d0).putShort((short) d1).putShort((short) d2).putShort((short) d3).put((byte) m0).put((byte) m1).put((byte) m2).put((byte) m3);
    }

    // ------------------------------------------------------------------ una mota: las cuatro esquinas dicen lo mismo y la tarjeta la abre
    /**
     * @param modo como se mueve  @param regla de quien es  @param hermano 0 sola; 1 a 15, parte de la misma gota o del mismo anillo
     * @param vida en decimas de segundo  @param lado en 128 avos de bloque  @param cae en octavos de bloque  @param anda en dieciseisavos
     * @param luz bloque y cielo, 4 bits cada una  @param oye a que señales contesta  @param solo solo nace si pasa una
     */
    public void mota(float x, float y, float z, int argb, int semilla, int modo, int regla, int hermano, int vida, int lado, int cae, int anda, int luz, int oye, boolean solo, int rumbo) {
        int a = modo & 31 | (regla & 127) << 5 | (hermano & 15) << 12, c = tapa(vida) | tapa(lado) << 8, d = tapa(cae) | tapa(anda) << 8; for (int i = 0; i < 4; i++) punta(x, y, z, argb, semilla & 0xFFFF, a, c, d, luz, oye, solo ? 1 : 0, rumbo);
    }
    private static int tapa(int v) { return Math.max(0, Math.min(255, v)); }
}
