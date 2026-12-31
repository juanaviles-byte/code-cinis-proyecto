package com.codecinis.client.vestuario;

import com.codecinis.core.vestuario.*;

/** Lo que lleva puesto un ser en este juego. {@link #suyas}: las ocho señales de quien lo viste, de 0 a 1; se suavizan solas. */
public final class Vestido {
    public final Armado armado;
    public final float[] suyas = new float[8];
    /** Multiplica el color de todo, menos de lo que tiene luz propia. 1 es el de siempre. */
    public float tono = 1;
    final Senales s = new Senales();
    /** Hacia dónde va cada señal, cómo estaba y cómo está. En el orden de {@link #pon}. */
    final float[] va = new float[21], antes = new float[21], ahora = new float[21];
    int suelo = 0xffb0a890, mirada, parado; boolean cabe, nuevo = true; double x, z;

    public Vestido(Armado armado, int desfase) { this.armado = armado; s.desfase = desfase & 1023; mirada = desfase & 63; }

    /** Si le toca dibujarse: está cerca y entra en el tope común. Se renueva cada cinco ticks. */
    public boolean cabe() { return cabe; }

    void avanza() { System.arraycopy(suyas, 0, va, 13, 8); for (int i = 0; i < va.length; i++) { antes[i] = nuevo ? va[i] : ahora[i]; ahora[i] = nuevo ? va[i] : ahora[i] + (va[i] - ahora[i]) * .16F; if (Math.abs(va[i] - ahora[i]) < .004F) ahora[i] = va[i]; } nuevo = false; }
    private float v(int i, float p) { return antes[i] + (ahora[i] - antes[i]) * p; }
    Senales pon(float p) {
        s.quieto = v(0, p); s.noche = v(1, p); s.lluvia = v(2, p); s.viento = v(3, p); s.agua = v(4, p); s.fuego = v(5, p); s.techo = v(6, p); s.cerca = v(7, p); s.nino = v(8, p); s.animal = v(9, p); s.companero = v(10, p); s.sol = v(11, p); s.duele = v(12, p);
        for (int i = 0; i < 8; i++) s.suyas[i] = v(13 + i, p); return s;
    }
}
