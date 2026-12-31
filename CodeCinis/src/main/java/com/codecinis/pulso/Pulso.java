package com.codecinis.pulso;

import com.codecinis.core.partes.Partes;
import com.codecinis.core.pulso.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.Fights;
import com.codecinis.maestro.Maestro;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * Lo de cada jugador con el Libro del Pulso: si lo encontro, si lo lleva, y cuantos corazones tiene prestados. Primero se guarda y
 * despues se nota: el modificador de vida es pasajero y se vuelve a poner al entrar, al volver y al cambiar de mundo.
 */
public final class Pulso {
    public static final String QUE = "pulso"; public static final ResourceLocation PAGINA = ResourceLocation.fromNamespaceAndPath("codecinis", "kravhul");
    private static final UUID APARTA = UUID.fromString("7d1b0c52-6e0f-4b7a-9a41-2c9d5e80f3aa");
    /** Lo que vive mientras se juega. Lo que no se puede perder esta en {@link #guarda}. */
    static final class V {
        boolean tiene, lleva, oye; int gesto, aparte, usos, notas, lugares, seguidos, practica, corre; long ultimo = -9999, dijo = -9999; String aqui = "";
        final Gestos.Une une = new Gestos.Une(); int hashTazas; long limite = -9999;
    }
    private static final Map<UUID, V> DE = new HashMap<>();
    private Pulso() { }

    static V de(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> { V v = new V(); CompoundTag t = Hilo.lee(p, QUE); v.tiene = t.getBoolean("tiene"); v.lleva = v.tiene && t.getBoolean("lleva"); v.oye = t.getBoolean("oye"); v.gesto = t.getInt("gesto"); v.aparte = t.getInt("aparte"); v.usos = t.getInt("usos"); v.notas = t.getInt("notas"); v.lugares = t.getInt("lugares"); return v; }); }
    static void guarda(ServerPlayer p) { V v = de(p); CompoundTag t = Hilo.lee(p, QUE); t.putInt("v", 1); t.putBoolean("tiene", v.tiene); t.putBoolean("lleva", v.lleva); t.putBoolean("oye", v.oye); t.putInt("gesto", v.gesto); t.putInt("aparte", v.aparte); t.putInt("usos", v.usos); t.putInt("notas", v.notas); t.putInt("lugares", v.lugares); Hilo.guarda(p, QUE, t); }

    /** Si ya encontro a Kravhul, si lo lleva abierto en vez del suyo, y si puede ver lo que todavia es secreto. */
    public static boolean tiene(ServerPlayer p) { return de(p).tiene; }
    public static boolean lleva(ServerPlayer p) { return de(p).lleva; }
    public static boolean conoce(ServerPlayer p, ResourceLocation pagina) { return PAGINA.equals(pagina) && tiene(p); }
    /** De uno a cinco: con el uso suma hilos. */
    static int etapa(V v) { return v.usos < 25 ? 1 : v.usos < 80 ? 2 : v.usos < 200 ? 3 : v.usos < 400 ? 4 : 5; }

    // ------------------------------------------------------------------ corazones

    /** Pone en la vida lo que esta anotado. Si la vida entera cambio por otra causa, nunca deja menos de seis corazones. */
    static void aplica(ServerPlayer p) {
        AttributeInstance a = p.getAttribute(Attributes.MAX_HEALTH); if (a == null) return; a.removeModifier(APARTA); int n = Fondo.aplica((float) a.getValue(), de(p).aparte + Cuencos.presta(p));
        if (n > 0) a.addTransientModifier(new AttributeModifier(APARTA, "codecinis pulso", -n, AttributeModifier.Operation.ADDITION)); if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
    /** Como esta todo, en una linea. Para las pruebas. */
    public static String estado(ServerPlayer p) { V v = de(p); return "lleva " + v.lleva + " gesto " + Gesto.de(v.gesto).id + " aparte " + v.aparte + " cuenco " + Cuencos.presta(p) + " vida " + p.getHealth() + "/" + p.getMaxHealth() + " usos " + v.usos + " oye " + v.oye + " seguidos " + v.seguidos + " lugares " + v.lugares + " notas " + v.notas + " unido " + (v.une.unido == null ? v.une.punto : v.une.unido.getType().toShortString()) + " tazas " + Cuencos.suyos(p); }
    static boolean alcanza(ServerPlayer p, int cuesta) { return Fondo.alcanza(p.getMaxHealth(), cuesta); }
    static void aparta(ServerPlayer p, int n) { V v = de(p); v.aparte += n; guarda(p); aplica(p); }
    /** Vuelven vacios y se llenan de a poco: prestar no puede servir para curarse. */
    static void vuelven(ServerPlayer p, int n) { V v = de(p); if (v.aparte == 0) return; v.aparte = Math.max(0, v.aparte - n); guarda(p); aplica(p); cuenta(p); suena(p, SoundEvents.WOOL_PLACE, .5F, 1.4F); }

    // ------------------------------------------------------------------ encontrarlo y cambiar de libro

    static void encuentra(ServerPlayer p) {
        V v = de(p); if (v.tiene) { dice(p, "contento.1"); return; } v.tiene = true; guarda(p); com.codecinis.book.BookSync.send(p);
        lleva(p, true); suena(p, SoundEvents.BOOK_PAGE_TURN, 1, .6F); suena(p, SoundEvents.WARDEN_HEARTBEAT, .8F, 1); v.dijo = -9999; dice(p, "contento.1"); Memoria.confirma(p, "encuentra_el_pulso", null, "");
    }
    static void lleva(ServerPlayer p, boolean si) {
        V v = de(p); if (!v.tiene || v.lleva == si) return; v.lleva = si; guarda(p); cuenta(p); suena(p, SoundEvents.BOOK_PAGE_TURN, 1, si ? .7F : 1.1F);
        if (si) { if (p.level().getGameTime() - v.dijo > 1200) dice(p, v.aparte > 0 ? "preocupado.1" : "contento.1"); } else { CompoundTag t = new CompoundTag(); t.putString("c", "codecinis.pulso.cinis." + (1 + p.getRandom().nextInt(5))); Hilo.a(p, "pulso_dice", t); }
    }

    // ------------------------------------------------------------------ lo que se cuenta y lo que se oye

    static void cuenta(ServerPlayer p) {
        V v = de(p); CompoundTag t = new CompoundTag(); t.putBoolean("tiene", v.tiene); if (v.tiene) { t.putBoolean("lleva", v.lleva); t.putBoolean("oye", v.oye); t.putInt("gesto", v.gesto); t.putInt("aparte", v.aparte); t.putInt("cuenco", Cuencos.presta(p)); t.putInt("vraal", com.codecinis.mas.Costura.prestados(p)); t.putInt("etapa", etapa(v)); t.putInt("notas", v.notas); t.putInt("lugares", v.lugares); t.putInt("usos", v.usos); t.put("tazas", Cuencos.suyos(p)); } Hilo.a(p, QUE, t);
    }
    /** El cuerpo cosido pidio o devolvio corazones: tambien se ven. */ public static void cambia(ServerPlayer p) { if (tiene(p)) cuenta(p); }
    static void di(ServerPlayer p, String clave, Object... con) { p.displayClientMessage(Component.translatable("codecinis.pulso." + clave, con), true); }
    static void suena(ServerPlayer p, SoundEvent e, float v, float t) { p.level().playSound(null, p.blockPosition(), e, SoundSource.PLAYERS, v, t); }
    /** Kravhul habla. Solo con sus palabras, y nunca seguido. En una pelea calla. */
    static void dice(ServerPlayer p, String cual) {
        V v = de(p); long h = p.level().getGameTime(); if (!v.lleva || h - v.dijo < 900 && h >= v.dijo || Fights.recent(p)) return; v.dijo = h; CompoundTag t = new CompoundTag(); t.putString("c", "codecinis.pulso.dice." + cual); Hilo.a(p, "pulso_dice", t);
    }

    static void conecta() {
        Hilo.atiende(QUE, (p, t) -> {
            V v = de(p); if (!v.tiene) { cuenta(p); return; }
            switch (t.getString("hace")) {
                case "lanza" -> { if (v.lleva) Gestos.lanza(p, v, Gesto.de(t.getInt("gesto")), t.getLong("hora")); }
                case "gesto" -> { v.gesto = Math.floorMod(t.getInt("gesto"), Gesto.CUANTOS); guarda(p); }
                case "lleva" -> lleva(p, t.getBoolean("si"));
                case "suelta" -> { Cuencos.suelta(p, t.getLong("cuenco"), t.getInt("lazo")); cuenta(p); }
                case "busca" -> { Sitios.busca(p); }
                case "nombra" -> { com.codecinis.mas.Costura.nombra(p, t.getInt("n")); if (p.getRandom().nextBoolean()) dice(p, p.getRandom().nextBoolean() ? "idea.3" : "idea.4"); }
                default -> cuenta(p);
            }
        });
    }

    // ------------------------------------------------------------------ una vez por segundo, por jugador

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 7 || p.isSpectator() || !p.isAlive()) return;
        Cuencos.pasa(p); V v = de(p); if (!v.tiene) { Sitios.pista(p); return; } long h = p.level().getGameTime(); if (v.ultimo > h) v.ultimo = h;
        Gestos.pasa(p, v, h);
        if (v.aparte > 0 && h - v.ultimo >= Fondo.CALMA && !Fights.recent(p) && !Fights.inFight(p)) vuelven(p, v.aparte);
        if (v.lleva) { if (p.isSprinting()) v.corre++; else { if (v.corre > 25) dice(p, "preocupado.5"); v.corre = 0; } }
        if (p.tickCount % 40 == 7) Sitios.mira(p, v);
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) { DE.remove(p.getUUID()); Cuencos.alDia(p); aplica(p); cuenta(p); } }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { Gestos.olvida(p); DE.remove(p.getUUID()); } }
    /** Al volver, la pelea se acabo: los de los hechizos regresan. Los del Cuenco siguen alla hasta el amanecer. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void alVolver(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) { V v = de(p); v.une.suelta(); if (!e.isEndConquered()) v.aparte = 0; guarda(p); aplica(p); cuenta(p); } }
    @SubscribeEvent(priority = EventPriority.LOW) public static void alCambiar(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) { de(p).une.suelta(); aplica(p); cuenta(p); } }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { DE.clear(); Gestos.SUJETOS.clear(); }
    @SubscribeEvent public static void alComer(LivingEntityUseItemEvent.Finish e) { if (e.getEntity() instanceof ServerPlayer p && e.getItem().isEdible()) { if (com.codecinis.mas.Costura.tiene(p) && p.getRandom().nextInt(3) == 0) dice(p, "contento.4"); } }

    // ------------------------------------------------------------------ la costura

    /** Saco una parte con las tijeras. */
    public static void corto(ServerPlayer p, String id) {
        if (!tiene(p)) return; Partes.Parte x = Partes.de(id); if (x == null) return; if (x.criatura().equals("zombie")) dice(p, "contento.5"); else if (id.equals("drowned_brazo")) dice(p, "idea.2"); else if (x.lugar().equals("cabeza")) dice(p, "idea.1"); else if (p.getRandom().nextInt(3) == 0) dice(p, "preocupado.3");
    }
    /** Doce nombres para un Vraal. Se ofrecen tres. */
    public static final String[] NOMBRES = {"Grumhold", "Vorgh", "Othkar", "Hrokkar", "Bramulf", "Druggan", "Morvahl", "Ghastrig", "Ulfgrun", "Kroldir", "Snorgrim", "Thulgar"};
    /** Lo que aguanta un cuerpo cosido con latidos: liviano, mediano o enorme. Lo de cada clase no cambia. */
    public static float vida(String[] r) { float v = Partes.vida(r); return v <= 18 ? 14 : v < 30 ? 20 : 40; }
    public static void ofrece(ServerPlayer p) { List<Integer> l = new ArrayList<>(); for (int i = 0; i < NOMBRES.length; i++) l.add(i); Collections.shuffle(l, new Random(p.getRandom().nextLong())); CompoundTag t = new CompoundTag(); t.putIntArray("n", l.subList(0, 3)); Hilo.a(p, "pulso_nombres", t); }

    // ------------------------------------------------------------------ mirar

    /** A quien apunta, con algo de margen: un televisor y un stick no son un raton. */
    @Nullable static <T extends Entity> T apunta(ServerPlayer p, Class<T> c, double lejos, java.util.function.Predicate<T> vale) {
        Vec3 ojo = p.getEyePosition(), mira = p.getLookAngle(); T m = null; double mejor = .955;
        for (T q : p.level().getEntitiesOfClass(c, p.getBoundingBox().expandTowards(mira.scale(lejos)).inflate(3), x -> x != p && x.isAlive() && vale.test(x))) {
            Vec3 a = q.getBoundingBox().getCenter().subtract(ojo); double d = a.length(); if (d > lejos + 1) continue; double cos = a.dot(mira) / Math.max(.01, d), ancho = Math.atan2(q.getBbWidth() * .6 + .3, d); if (Math.acos(Mth.clamp(cos, -1, 1)) < ancho) cos = 1 + (1 - d / 100) * .1; if (cos > mejor && ve(p, q)) { mejor = cos; m = q; }
        } return m;
    }
    static boolean ve(Entity a, Entity b) { return a.level().clip(new ClipContext(a.getEyePosition(), b.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, a)).getType() == HitResult.Type.MISS; }
    static boolean suyo(Entity q, Player p) { return q instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()); }
    static boolean jefe(LivingEntity q) { return q.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES) || q.getMaxHealth() >= 150; }
    static boolean enemigo(Entity q, ServerPlayer p) { return Maestro.enemigo(q, p); }
}
