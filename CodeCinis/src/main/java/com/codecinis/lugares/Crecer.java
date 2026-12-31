package com.codecinis.lugares;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La puerta del motor que hace crecer de a un bloque, para quien quiera levantar algo propio. No crece nada por si misma: entrega la
 * lista a {@link Obras}, que es la unica que pone bloques, y pregunta a {@link Suelo} y a {@link Lugares} que es de alguien.
 */
public final class Crecer {
    private Crecer() { }
    /** Aire, o algo que se pisa sin romper: pasto alto, nieve fina. Nunca agua. */
    public static boolean libre(ServerLevel l, BlockPos b) { return Obras.libre(l, b); }
    public static boolean terreno(BlockState s) { return Suelo.terreno(s); }
    public static boolean natural(BlockState s) { return Suelo.natural(s); }
    /** La altura del suelo del mundo en esa columna, sin contar plantas. */
    public static int alto(Level l, int x, int z) { return Suelo.alto(l, x, z); }
    /** Si cae dentro de lo que alguien puso, con su margen. */
    public static boolean puesto(ServerLevel l, BlockPos b) { return Lugares.de(l.getServer()).puesto(l, b); }
    /** Desde ahora esa caja cuenta como puesta por alguien: nada crece encima ni pegado. */
    public static void anota(ServerLevel l, BlockPos a, BlockPos b) { Lugares.de(l.getServer()).anota(l, a, b); }
    /** Empieza a crecer con ese nombre: un bloque cada seis pasos, en orden, solo en el aire y con alguien cerca. */
    public static void levanta(String clave, ServerLevel l, List<BlockPos> donde, List<BlockState> que) { List<Obras.Pieza> p = new ArrayList<>(donde.size()); for (int i = 0; i < donde.size(); i++) p.add(new Obras.Pieza(donde.get(i), que.get(i))); Obras.levanta(clave, l, p, true); }
    public static boolean creciendo(String clave) { return Obras.creciendo(clave); }
    /** Cuantos bloques le faltan a ese nombre. */
    public static int quedan(String clave) { return Obras.quedan(clave); }
    /** Deja de crecer. Lo ya puesto se queda. */
    public static void deja(String clave) { Obras.deja(clave); }
}
