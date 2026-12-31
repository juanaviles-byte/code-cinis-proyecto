package com.codecinis.client.libro;

import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Una pieza que se mueve: tiene un pivote, cajas, movimientos propios y piezas hijas que la siguen. */
final class Bone {
    final String name;
    final List<Bone> children = new ArrayList<>();
    final List<Box> boxes = new ArrayList<>();
    final List<Track> tracks = new ArrayList<>();
    /** Pivote y giro de reposo, en el espacio de la pieza madre. */
    float px;
    float py;
    float pz;
    float rx;
    float ry;
    float rz;

    /** Si cuelga: hacia dónde apunta en reposo. El esqueleto la deja caer hacia el suelo, con un vaivén. Nulo si no cuelga. */
    float[] hang;
    float swing;

    /** Lo que el esqueleto común le suma en cada cuadro. */
    float dx;
    float dy;
    float dz;
    float drx;
    float dry;
    float drz;
    float sx = 1;
    float sy = 1;
    float sz = 1;
    float glowAdd;
    float alphaMul = 1;
    /** Un giro libre que se aplica después de los demás; nulo si no hay. */
    Quaternionf extra;
    /** Para no crear un giro nuevo en cada cuadro. */
    final Quaternionf own = new Quaternionf();
    final float[] acc = new float[Track.SIZE];

    /** Calculado al dibujar. */
    final Matrix4f matrix = new Matrix4f();
    final Matrix3f normal = new Matrix3f();
    float glow;
    float alpha;
    boolean visible;

    Bone(String name) {
        this.name = name;
    }

    Bone at(float x, float y, float z) {
        px = x;
        py = y;
        pz = z;
        return this;
    }

    Bone turned(float x, float y, float z) {
        rx = x;
        ry = y;
        rz = z;
        return this;
    }

    void size(float all) {
        sx = sy = sz = all;
    }

    Bone child(Bone bone) {
        children.add(bone);
        return bone;
    }

    void resetDynamic() {
        dx = dy = dz = drx = dry = drz = glowAdd = 0;
        sx = sy = sz = alphaMul = 1;
        extra = null;
        for (Bone child : children) {
            child.resetDynamic();
        }
    }
}
