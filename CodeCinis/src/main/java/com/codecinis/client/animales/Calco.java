package com.codecinis.client.animales;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Recibe un cuerpo en vez de dibujarlo: se queda con sus caras, de a cuatro puntas. */
final class Calco implements VertexConsumer {
    /** x, y, z, u, v, nx, ny, nz por punta. */ float[] d = new float[8 * 256]; int n;
    void limpia() { n = 0; } int caras() { return n / 4; }
    @Override public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int o, int l, float nx, float ny, float nz) { if ((n + 1) * 8 > d.length) d = java.util.Arrays.copyOf(d, d.length * 2); int i = n++ * 8; d[i] = x; d[i + 1] = y; d[i + 2] = z; d[i + 3] = u; d[i + 4] = v; d[i + 5] = nx; d[i + 6] = ny; d[i + 7] = nz; }
    // De a pedazos no llega nunca un cuerpo; si llegara, no se usa.
    @Override public VertexConsumer vertex(double x, double y, double z) { return this; } @Override public VertexConsumer color(int r, int g, int b, int a) { return this; } @Override public VertexConsumer uv(float u, float v) { return this; } @Override public VertexConsumer overlayCoords(int u, int v) { return this; } @Override public VertexConsumer uv2(int u, int v) { return this; } @Override public VertexConsumer normal(float x, float y, float z) { return this; } @Override public void endVertex() { } @Override public void defaultColor(int r, int g, int b, int a) { } @Override public void unsetDefaultColor() { }
}
