package com.codecinis.memoria;

import com.codecinis.core.memoria.*;
import com.codecinis.lugares.Lugares;
import java.util.*;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.AbstractVillager;
import org.jetbrains.annotations.Nullable;

/**
 * La puerta de la memoria del mundo. Los demas sistemas solo usan esta clase. Todo ocurre en el servidor.
 * Un hecho pasa una vez; cada quien conoce una parte; el libro muestra lo que su dueno puede saber.
 */
public final class Memoria {
    /** Lo que uno siente por otro. */
    public enum Faceta { CONFIANZA, TEMOR, RESPETO, DEUDA, AUTONOMIA }
    /** Para {@link #tipo}: no se resume; pasa una vez por mundo; solo lo sabe quien lo hizo; promesa abierta. */
    public static final int HITO = Hecho.HITO, UNICO = Hecho.UNICO, INTIMO = Hecho.INTIMO, PENDIENTE = Hecho.PENDIENTE;
    private static final int VE_A = 16, TESTIGOS = 8;
    private Memoria() { }
    static Cronica de(MinecraftServer s) { return Guardado.de(s).c; }

    /** El dia de juego, el mismo para todo el mod. No retrocede si alguien cambia la hora. */
    public static int dia(MinecraftServer s) { return de(s).dia((int) (s.overworld().getDayTime() / 24000)); }

    // ------------------------------------------------------------------ que es cada cosa

    /** @param junta como se agrupan sus paginas: 0 todas en una, 1 una por lugar, 2 una por dato. @param vecinos faceta y cuanto, de a pares, para el vecino que lo vea */
    private record Tipo(int marcas, int junta, int... vecinos) { }
    private static final Tipo COMUN = new Tipo(0, 2); private static final Map<String, Tipo> TIPOS = new HashMap<>(Map.ofEntries(
        Map.entry("aldeano_golpeado", new Tipo(0, 1, 0, -10, 1, 6)), Map.entry("aldeano_muerto", new Tipo(HITO, 1, 0, -40, 1, 25)), Map.entry("aldeano_ayudado", new Tipo(0, 1, 0, 10)), Map.entry("aldeano_curado", new Tipo(HITO, 1, 0, 20, 2, 10)), Map.entry("encargo_hecho", new Tipo(0, 2, 0, 6, 2, 3)), Map.entry("pueblo_conocido", new Tipo(HITO | UNICO, 2)),
        Map.entry("lugar_cambia", new Tipo(0, 1)), Map.entry("lugar_obra", new Tipo(HITO, 1)), Map.entry("duelo_ganado", new Tipo(0, 0)), Map.entry("duelo_perdido", new Tipo(0, 0)), Map.entry("duelo_entre", new Tipo(0, 2)), Map.entry("fama_nace", new Tipo(INTIMO, 0)), Map.entry("fama_vuelve", new Tipo(INTIMO, 0)), Map.entry("fama_otra_vez", new Tipo(INTIMO, 0)), Map.entry("fama_vencido", new Tipo(INTIMO | HITO, 0)), Map.entry("fama_olvida", new Tipo(INTIMO, 0)),
        Map.entry("red_paso", new Tipo(INTIMO | HITO | UNICO, 0)), Map.entry("mascara_paso", new Tipo(INTIMO | HITO | UNICO, 0)),
        // De otros sistemas. Lo que es de una sola clase o esta escondido no lo ve nadie mas.
        Map.entry("duelo_empatado", new Tipo(0, 0)), Map.entry("portador_conocido", new Tipo(HITO, 2)), Map.entry("conto_una_pregunta", new Tipo(0, 2)), Map.entry("salvado_con_el_pulso", new Tipo(0, 1)), Map.entry("altar_puesto", new Tipo(HITO, 1)), Map.entry("camino_recorrido", new Tipo(INTIMO | HITO, 2)), Map.entry("senal_del_libro", new Tipo(INTIMO, 0)), Map.entry("encuentra_el_pulso", new Tipo(INTIMO | HITO, 2)), Map.entry("lugar_del_pulso", new Tipo(INTIMO, 1)), Map.entry("aprende_a_escuchar", new Tipo(INTIMO | HITO, 0)), Map.entry("peto_aprende", new Tipo(INTIMO, 2)), Map.entry("pista_del_lugar", new Tipo(INTIMO | HITO, 0))));
    /**
     * Para otros sistemas: que clase de hecho es ese. Sin esto vale, se resume y lo saben los que miran. El libro lo cuenta con el texto
     * {@code codecinis.cronica.t.TIPO} (al que lo hizo), {@code .o.TIPO} (al que lo vio o se lo contaron) y {@code .s.TIPO} (al que le
     * paso). Datos: %1$s el dato, %2$s con quien, %3$s quien lo hizo. Un dato que empieza con @ es la clave de otro texto. Sin texto no se muestra.
     */
    public static void tipo(String tipo, int marcas) { TIPOS.put(tipo, new Tipo(marcas, 2)); }

    // ------------------------------------------------------------------ lo que pasa

    /** Pasa algo y queda anotado. Los testigos se buscan alrededor en ese instante. @param tipo en minusculas, como "duelo_ganado"  @return su numero, o 0 si no se anoto */
    public static long confirma(ServerPlayer quien, String tipo, @Nullable Entity sujeto, String dato) { return confirma(quien, tipo, sujeto, dato, (TIPOS.getOrDefault(tipo, COMUN).marcas & INTIMO) != 0 ? List.of() : testigos(quien, quien)); }
    /** Lo mismo, con los testigos ya elegidos. */
    public static long confirma(ServerPlayer quien, String tipo, @Nullable Entity sujeto, String dato, List<? extends Entity> testigos) { return confirma(quien, tipo, sujeto, dato, testigos, Lugares.clave(quien.level(), quien.blockPosition())); }
    static long confirma(ServerPlayer quien, String tipo, @Nullable Entity sujeto, String dato, List<? extends Entity> testigos, String zona) {
        Cronica c = de(quien.server); int hoy = dia(quien.server); Tipo t = TIPOS.getOrDefault(tipo, COMUN); boolean intimo = (t.marcas & INTIMO) != 0; llama(c, quien); List<Entity> ven = new ArrayList<>(); if (!intimo) { if (sujeto != null && sujeto != quien && sujeto instanceof LivingEntity) ven.add(sujeto); for (Entity e : testigos) if (e != quien && !ven.contains(e)) ven.add(e); } if (sujeto != null) llama(c, sujeto); for (Entity e : ven) llama(c, e);
        long n = c.confirma(hoy, tipo, quien.getUUID(), sujeto == null ? List.of() : List.of(sujeto.getUUID()), zona, dato == null ? "" : dato, 0, t.marcas, ven.stream().map(Entity::getUUID).toList()); if (n == 0) return 0; com.codecinis.logros.Logros.hecho(quien, tipo); com.codecinis.mundo.Mundo.hecho(quien, tipo);
        for (Entity e : ven) if (e instanceof AbstractVillager) for (int i = 0; i + 1 < t.vecinos.length; i += 2) c.siente(e.getUUID(), quien.getUUID(), t.vecinos[i], t.vecinos[i + 1], n, hoy);
        Hecho h = c.hecho(n); anota(c, quien.getUUID(), h, "t", null, hoy); for (Entity e : ven) if (e instanceof ServerPlayer p) anota(c, p.getUUID(), h, p == sujeto ? "s" : "o", null, hoy); return n;
    }
    /** Al libro de ese jugador, con lo que a el le toca saber. {@code de}: el que se lo conto. */
    static Pagina anota(Cronica c, UUID u, Hecho h, String quien, @Nullable UUID de, int hoy) {
        Tipo t = TIPOS.getOrDefault(h.tipo, COMUN); String asunto = (h.tipo.contains("_") ? h.tipo.substring(0, h.tipo.indexOf('_')) : h.tipo) + (t.junta == 0 ? "" : t.junta == 1 ? "|" + h.zona : "|" + h.dato); String clave = clave(h, quien);
        return c.nota(u, asunto, h.zona, new Pagina.Nota(hoy, clave, List.of(h.dato, h.sujetos.isEmpty() ? "" : c.nombre(h.sujetos.get(0)), quien.equals("t") ? "" : c.nombre(h.quien)), de), h.n);
    }
    /** Un duelo contra alguien se cuenta con su nombre; sin nadie, fue contra el libro. */
    static String clave(Hecho h, String quien) { return "codecinis.cronica." + quien + "." + h.tipo + (h.tipo.endsWith("_paso") ? "." + h.dato : Set.of("duelo_ganado", "duelo_perdido").contains(h.tipo) && !h.sujetos.isEmpty() ? ".con" : ""); }
    /** Quien puede haberlo visto: gente de aldea despierta y otros jugadores, cerca y sin nada en medio. */
    static List<Entity> testigos(LivingEntity x, @Nullable Entity menos) { List<Entity> l = new ArrayList<>(x.level().getEntitiesOfClass(LivingEntity.class, x.getBoundingBox().inflate(VE_A, 8, VE_A), q -> q != x && q != menos && q.isAlive() && !q.isSleeping() && (q instanceof AbstractVillager || q instanceof ServerPlayer p && !p.isSpectator()) && q.hasLineOfSight(x))); l.sort(Comparator.comparingDouble(q -> q.distanceToSqr(x))); return l.size() > TESTIGOS ? l.subList(0, TESTIGOS) : l; }
    /** Su nombre, para decirlo aunque ya no este. Con @ es un texto del juego. */
    static void llama(Cronica c, Entity e) { Component n = e.getName(); c.llama(e.getUUID(), n.getContents() instanceof TranslatableContents t ? "@" + t.getKey() : n.getString()); }

    // ------------------------------------------------------------------ lo que se sabe y se siente

    /** Uno se lo cuenta a otro. Falso si el que cuenta no lo sabe. */
    public static boolean cuenta(Entity de, Entity a, long hecho) { MinecraftServer s = de.getServer(); if (s == null) return false; Cronica c = de(s); int hoy = dia(s); llama(c, de); llama(c, a); boolean ya = c.sabe(a.getUUID(), hecho) != null; if (!c.cuenta(de.getUUID(), a.getUUID(), hecho, hoy)) return false; if (!ya && a instanceof ServerPlayer p) anota(c, p.getUUID(), c.hecho(hecho), c.hecho(hecho).sujetos.contains(p.getUUID()) ? "s" : "o", de.getUUID(), hoy); return true; }
    /** Cuantas veces sabe {@code quien} que ese jugador hizo eso. */
    public static int sabe(Entity quien, ServerPlayer de, String tipo) { return de(de.server).sabe(quien.getUUID(), de.getUUID(), tipo); }
    /** Lo mismo, de alguien que quiza no este cargado. */ public static int lazo(UUID de, ServerPlayer hacia, Faceta f) { return de(hacia.server).lazo(de, hacia.getUUID(), f.ordinal()); }
    /** De -100 a 100. */
    public static int lazo(Entity de, ServerPlayer hacia, Faceta f) { return de(hacia.server).lazo(de.getUUID(), hacia.getUUID(), f.ordinal()); }
    /** Un mismo hecho mueve cada faceta una vez. Con {@code causa} 0 no hay quien lo cuide: usalo solo si ya lo cuidas tu. */
    public static void cambia(Entity de, ServerPlayer hacia, Faceta f, int cuanto, long causa) { Cronica c = de(hacia.server); llama(c, de); c.siente(de.getUUID(), hacia.getUUID(), f.ordinal(), cuanto, causa, dia(hacia.server)); }
    /** Lo mismo, de alguien que quiza no este. */ public static void cambia(UUID de, ServerPlayer hacia, Faceta f, int cuanto) { de(hacia.server).siente(de, hacia.getUUID(), f.ordinal(), cuanto, 0, dia(hacia.server)); }
    /** Verdadero una sola vez por regla, hecho y persona, aunque se cierre el juego en medio. Preguntalo antes de dar algo. */
    public static boolean unaVez(ServerPlayer p, String regla, long hecho) { return de(p.server).efecto(regla, hecho, p.getUUID()); }

    /** Dos vecinos conversaron. */ public static void charlan(net.minecraft.world.entity.npc.Villager a, net.minecraft.world.entity.npc.Villager b) { Vecinos.charlan(a, b); }
    /** Para probar, en una linea: cuanto hay, cuanto pesa y como va la puerta mas cercana. */
    public static String estado(ServerPlayer p) { Cronica c = de(p.server); return "hechos " + c.hechos().size() + " saberes " + c.cuantosSaberes() + " lazos " + c.cuantosLazos() + " paginas " + c.lector(p.getUUID()).paginas.size() + " pesa " + Cronica.pesa(c.guarda()) + " apagada " + c.apagada + " ; " + Vecinos.estado(p); }
    /** Cuantas paginas tiene su Cronica. */ public static int paginas(ServerPlayer p) { return de(p.server).lector(p.getUUID()).paginas.size(); }
    /** La rueda de siempre con ese vecino, pedida desde otra. */ public static void conversa(ServerPlayer p, net.minecraft.world.entity.npc.Villager v) { Vecinos.conversa(p, v.getId()); }
    /** Quien mas vivio cuenta algo que paso en este lugar y que ese jugador no sabe. Falso si no hay nada que contar. */
    public static boolean relata(ServerPlayer p, net.minecraft.world.entity.npc.Villager v) { return Vecinos.relata(p, v); }
    @Nullable public static UUID vecino(ServerPlayer p, String rol) { return Vecinos.quien(p, rol); }

    // ------------------------------------------------------------------ lo que ya existia

    /** Lo que el libro anoto hoy. Se guarda para que siga ahi si se sale y se vuelve a entrar. */
    public static List<String> hoy(ServerPlayer p) { return de(p.server).hoy(p.getUUID(), dia(p.server)); }
    public static void hoy(ServerPlayer p, List<String> son) { de(p.server).hoy(p.getUUID(), dia(p.server), son); }
    /** Lo llama el Hilo cada vez que guarda algo de un jugador: los sistemas que ya estaban no saben que existe la memoria. */
    public static void guardo(ServerPlayer p, String que, net.minecraft.nbt.CompoundTag antes, net.minecraft.nbt.CompoundTag ahora) { Cruces.guardo(p, que, antes, ahora); }
}
