package com.codecinis.aprende;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Donde queda cada estacion. El camino va de una en una; el claustro las tiene todas alrededor de su patio. */
enum Lugar {
    CAMINO {
        @Override Vec3 centro(BlockPos o, int i, int de) { return new Vec3(o.getX() + 18 + i * PASO + .5, o.getY(), o.getZ() + curva(i) + .5); }
        @Override float yaw(int i, int de) { return 180; }
        @Override Vec3 llegada(BlockPos o) { return new Vec3(o.getX() - 6.5, o.getY(), o.getZ() + curva(0) + 2.5); }
        @Override float miraAlLlegar() { return -90; }
        @Override double llega() { return 4.5; }
        @Override void levanta(ServerLevel l, BlockPos o, java.util.List<Leccion> son, int clase) { new Camino(l, o, son.size(), clase == 42).arma(); }
        @Override void enciende(ServerLevel l, BlockPos o, int i, int de) { Camino.enciende(l, o, i); }
    },
    CLAUSTRO {
        @Override Vec3 centro(BlockPos o, int i, int de) { double a = angulo(i, de); return new Vec3(o.getX() + .5 - Math.sin(a) * RADIO, o.getY(), o.getZ() + .5 + Math.cos(a) * RADIO); }
        @Override float yaw(int i, int de) { return (float) Mth.wrapDegrees(Math.toDegrees(angulo(i, de))); }
        @Override Vec3 llegada(BlockPos o) { return new Vec3(o.getX() + .5, o.getY(), o.getZ() + 6.5); }
        @Override float miraAlLlegar() { return 180; }
        @Override double llega() { return 5; }
        @Override void levanta(ServerLevel l, BlockPos o, java.util.List<Leccion> son, int clase) { new Claustro(l, o, son, clase == 3).arma(); }
        @Override void enciende(ServerLevel l, BlockPos o, int i, int de) { Claustro.enciende(l, o, i, de); }
    };
    static final int PASO = 27; static final double RADIO = 34;
    /** El camino serpentea: no se ve la segunda estacion desde la primera. */
    static int curva(int i) { return i % 4 == 1 ? 9 : i % 4 == 3 ? -7 : 0; }
    /** La primera puerta queda al frente al llegar, y siguen como las horas. */
    static double angulo(int i, int de) { return Math.PI + i * Mth.TWO_PI / de; }
    abstract Vec3 centro(BlockPos o, int i, int de); abstract float yaw(int i, int de); abstract Vec3 llegada(BlockPos o); abstract float miraAlLlegar(); abstract double llega();
    abstract void levanta(ServerLevel l, BlockPos o, java.util.List<Leccion> son, int clase); abstract void enciende(ServerLevel l, BlockPos o, int i, int de);
}
