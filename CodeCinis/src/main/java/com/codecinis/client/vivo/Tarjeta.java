package com.codecinis.client.vivo;

import com.codecinis.core.vivo.Hojas;
import com.mojang.blaze3d.platform.GlStateManager;
import java.nio.*;
import java.util.*;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryUtil;

/**
 * Lo unico que habla con la tarjeta: dos programas y tres montones de cuadrados. Cada trozo de mundo se manda una vez, cuando cambia; por
 * cuadro solo viajan los numeros de {@link #V}. De Minecraft solo usa el GlStateManager que manda
 * los textos: les pone el cero final que LWJGL no pone, y sin el que el controlador de AMD cierra el juego (MC-223021).
 */
public final class Tarjeta {
    public static final int MOTAS = 0, CUERPOS = 1, SUELOS = 2, PLANTAS = 3; static final int PLANA = 32, NUMEROS = 90;
    /** Lo que cambia en cada cuadro. El orden esta en {@code comun.glsl}. */ public final FloatBuffer V = MemoryUtil.memAllocFloat(NUMEROS * 4);
    /** Un trozo de mundo ya en la tarjeta. */ public static final class Trozo { final int[][] planas = {{}, {}, {}, {}}; final int[] cuantos = new int[4]; /** Su centro, desde la base. */ public float x, y, z; public boolean seVe = true; public int cuadros(int q) { return cuantos[q]; } }
    private final class Monton {
        int vao, vbo; final int caben; final BitSet usadas = new BitSet(); private ByteBuffer paso = MemoryUtil.memAlloc(PLANA * Hojas.CUADRO);
        Monton(int cuadros) {
            caben = cuadros / PLANA; vao = GL30C.glGenVertexArrays(); vbo = GL15C.glGenBuffers(); GL30C.glBindVertexArray(vao); GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, vbo); GL15C.glBufferData(GL15C.GL_ARRAY_BUFFER, (long) caben * PLANA * Hojas.CUADRO, GL15C.GL_DYNAMIC_DRAW); GL15C.glBindBuffer(GL15C.GL_ELEMENT_ARRAY_BUFFER, orden);
            for (int i = 0; i < 4; i++) GL20C.glEnableVertexAttribArray(i); GL20C.glVertexAttribPointer(0, 3, GL11C.GL_FLOAT, false, Hojas.BYTES, 0); GL20C.glVertexAttribPointer(1, 4, GL11C.GL_UNSIGNED_BYTE, true, Hojas.BYTES, 12); GL30C.glVertexAttribIPointer(2, 4, GL11C.GL_UNSIGNED_SHORT, Hojas.BYTES, 16); GL30C.glVertexAttribIPointer(3, 4, GL11C.GL_UNSIGNED_BYTE, Hojas.BYTES, 24); GL30C.glBindVertexArray(0);
        }
        int[] pone(int[] viejas, Hojas h) {
            for (int p : viejas) usadas.clear(p); int n = h == null ? 0 : (h.cuadros() + PLANA - 1) / PLANA, van = 0; int[] son = new int[n]; if (n == 0) return son; ByteBuffer b = h.lee(); GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, vbo);
            for (int q = 0; van < n && (q = usadas.nextClearBit(q)) < caben; q++) { usadas.set(q); son[van] = q; int de = van * PLANA * Hojas.CUADRO, cuanto = Math.min(PLANA * Hojas.CUADRO, b.limit() - de); GL15C.glBufferSubData(GL15C.GL_ARRAY_BUFFER, (long) q * PLANA * Hojas.CUADRO, b.slice(de, cuanto)); van++; } return van == n ? son : Arrays.copyOf(son, van);
        }
        void suelta() { GL30C.glDeleteVertexArrays(vao); GL15C.glDeleteBuffers(vbo); MemoryUtil.memFree(paso); }
    }
    private final int orden, motas, cuerpos, uMotas, uCuerpos, uSuelo; private final Monton[] montones = new Monton[4]; public int pintados, ordenes; /** Solo para medir el procesador: da todas las ordenes menos la de pintar. */ public static boolean seco;
    private IntBuffer cuenta = MemoryUtil.memAllocInt(1024), parte = MemoryUtil.memAllocInt(1024); private PointerBuffer cero = MemoryUtil.memCallocPointer(1024);

    /** @param lee da el texto de un archivo de {@code shaders/vivo} */
    public Tarjeta(java.util.function.Function<String, String> lee, int cabenMotas, int cabenCuerpos, int cabenSuelos, int cabenPlantas) {
        String comun = "#version 150\n" + lee.apply("comun.glsl"); motas = arma(comun, lee.apply("mota.vsh"), lee.apply("mota.fsh")); cuerpos = arma(comun, lee.apply("cuerpo.vsh"), lee.apply("cuerpo.fsh")); uMotas = GL20C.glGetUniformLocation(motas, "V"); uCuerpos = GL20C.glGetUniformLocation(cuerpos, "V"); uSuelo = GL20C.glGetUniformLocation(cuerpos, "Suelo");
        orden = GL15C.glGenBuffers(); GL30C.glBindVertexArray(0); IntBuffer i = MemoryUtil.memAllocInt(PLANA * 6); for (int q = 0; q < PLANA; q++) i.put(q * 4).put(q * 4 + 1).put(q * 4 + 2).put(q * 4).put(q * 4 + 2).put(q * 4 + 3); i.flip(); GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, orden); GL15C.glBufferData(GL15C.GL_ARRAY_BUFFER, i, GL15C.GL_STATIC_DRAW); MemoryUtil.memFree(i);
        montones[MOTAS] = new Monton(cabenMotas); montones[CUERPOS] = new Monton(cabenCuerpos); montones[SUELOS] = new Monton(cabenSuelos); montones[PLANTAS] = new Monton(Math.max(PLANA, cabenPlantas)); GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, 0);
    }
    private static int pieza(int tipo, String s) { int i = GL20C.glCreateShader(tipo); GlStateManager.glShaderSource(i, List.of(s)); GL20C.glCompileShader(i); if (GL20C.glGetShaderi(i, GL20C.GL_COMPILE_STATUS) == 0) { String q = GL20C.glGetShaderInfoLog(i); GL20C.glDeleteShader(i); throw new IllegalStateException(q); } return i; }
    private static int arma(String comun, String v, String f) {
        int a = pieza(GL20C.GL_VERTEX_SHADER, comun + v), b = pieza(GL20C.GL_FRAGMENT_SHADER, "#version 150\n" + f), p = GL20C.glCreateProgram(); GL20C.glAttachShader(p, a); GL20C.glAttachShader(p, b); String[] q = {"Sitio", "Tinta", "Dato", "Mas"}; for (int i = 0; i < 4; i++) GL20C.glBindAttribLocation(p, i, q[i]); GL30C.glBindFragDataLocation(p, 0, "sale"); GL20C.glLinkProgram(p); GL20C.glDeleteShader(a); GL20C.glDeleteShader(b);
        if (GL20C.glGetProgrami(p, GL20C.GL_LINK_STATUS) == 0) { String e = GL20C.glGetProgramInfoLog(p); GL20C.glDeleteProgram(p); throw new IllegalStateException(e); } GL20C.glUseProgram(p); int c = GL20C.glGetUniformLocation(p, "Claro"), l = GL20C.glGetUniformLocation(p, "Lamina"); if (c >= 0) GL20C.glUniform1i(c, 0); if (l >= 0) GL20C.glUniform1i(l, 1); GL20C.glUseProgram(0); return p;
    }
    public void suelta() { for (Monton m : montones) m.suelta(); GL15C.glDeleteBuffers(orden); GL20C.glDeleteProgram(motas); GL20C.glDeleteProgram(cuerpos); MemoryUtil.memFree(V); MemoryUtil.memFree(cuenta); MemoryUtil.memFree(parte); MemoryUtil.memFree(cero); }

    /** Cambia lo que ese trozo tiene en la tarjeta. Nulo: nada. Lo que no cabe no se pinta. */
    public void manda(Trozo t, int cual, Hojas h) { t.planas[cual] = montones[cual].pone(t.planas[cual], h); t.cuantos[cual] = h == null ? 0 : Math.min(h.cuadros(), t.planas[cual].length * PLANA); }
    public int llenas(int cual) { return montones[cual].usadas.cardinality() * 100 / montones[cual].caben; }

    /** Pinta un monton entero con una sola orden. Los numeros de {@link #V} ya tienen que estar puestos. {@code Claro} va en la unidad 0 y la lamina en la 1. */
    public void pinta(int cual, Collection<Trozo> son) {
        cuenta.clear(); parte.clear(); int n = 0, cu = 0;
        for (Trozo t : son) { if (!t.seVe || t.cuantos[cual] == 0) continue; int queda = t.cuantos[cual]; for (int p : t.planas[cual]) { if (n == cuenta.capacity()) crece(); int k = Math.min(PLANA, queda); cuenta.put(n, k * 6); parte.put(n, p * PLANA * 4); queda -= k; cu += k; n++; } }
        pintados += cu; if (n == 0) return; ordenes++; cuenta.limit(n); parte.limit(n); cero.clear().limit(n); GL20C.glUseProgram(cual == MOTAS ? motas : cuerpos); GL20C.glUniform4fv(cual == MOTAS ? uMotas : uCuerpos, V); if (cual != MOTAS) GL20C.glUniform1f(uSuelo, cual == SUELOS ? 1 : cual == PLANTAS ? 2 : 0);
        GL30C.glBindVertexArray(montones[cual].vao); if (!seco) GL32C.glMultiDrawElementsBaseVertex(GL11C.GL_TRIANGLES, cuenta, GL11C.GL_UNSIGNED_INT, cero, parte);
    }
    private void crece() { int c = cuenta.capacity() * 2; cuenta.limit(cuenta.capacity()); parte.limit(parte.capacity()); cuenta = MemoryUtil.memRealloc(cuenta, c); parte = MemoryUtil.memRealloc(parte, c); MemoryUtil.memFree(cero); cero = MemoryUtil.memCallocPointer(c); cuenta.clear(); parte.clear(); }
}
