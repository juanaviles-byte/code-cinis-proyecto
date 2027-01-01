package com.codecinis.camino;

import com.codecinis.core.*;
import com.codecinis.core.camino.*;
import com.codecinis.memoria.Memoria;
import com.codecinis.mind.Mente;
import com.google.gson.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Los caminos que el libro no ofrece. También sirven a quien ya tiene clase. El primer paso se cuenta sin decir nada; cuando se
 * completa, el libro da una señal y el camino queda en el Cuaderno, sin nombre. Seguirlo o no lo decide el jugador.
 */
final class Callados {
    static final Map<Integer, Camino> TODOS = new TreeMap<>();
    /** Lo que cada jugador tiene pendiente, para no calcular marcas que nadie pide. */
    private static final Map<UUID, Set<String>> PIDE = new HashMap<>();
    private static final int LEJOS = 8;
    /** No se hallan todavía: en la prueba, el trazo de su gesto se quedó atascado y no se sabe por qué. Se vacía al confirmarlo. */
    private static final Set<Integer> EN_ESPERA = Set.of();

    private Callados() { }

    static void lee(JsonObject j, Gson g) { for (String k : j.keySet()) { Camino c = g.fromJson(j.get(k), Camino.class); TODOS.put(c.clase, c); } }
    static boolean es(int n) { return TODOS.containsKey(n); }
    static void cierra() { PIDE.clear(); }
    static void olvida(ServerPlayer p) { PIDE.remove(p.getUUID()); }

    /** Si ya le corresponde: hay caminos que salen de una clase que se tuvo, o de haberse entendido con lo que lleva. */
    private static boolean puede(ServerPlayer p, Camino c) {
        if (EN_ESPERA.contains(c.clase) || !Activas.es(c.clase) || !com.codecinis.core.Edicion.ofrece(c.clase)) return false;
        int suya = Caminos.clase(p); if (suya == c.clase || c.clase == com.codecinis.maestro.Maestro.NUMERO && !com.codecinis.maestro.Maestro.encendida()) return false;
        for (Camino.Antes a : c.antes) {
            if (a.clase.equals("mascara")) { if (com.codecinis.mascara.Mascara.paso(p) < com.codecinis.mascara.Mascara.PAR) return false; }
            // «Cualquiera» y «otra» ya lo exige lo que hay que vivir: dos cambios.
            else if (Character.isDigit(a.clase.charAt(0)) && rango(p, Integer.parseInt(a.clase)) < a.rango) return false;
        }
        return true;
    }
    /** El rango más alto que tuvo en esa clase, o -1 si nunca la tuvo. */
    static int rango(ServerPlayer p, int n) { int r = CodeCinisColecciones.get(p.server).of(p.getUUID()).rank(n); return Caminos.clase(p) == n ? Math.max(r, p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0)) : r; }

    static boolean espera(ServerPlayer p) { return !TODOS.isEmpty(); }
    /** Si alguna marca cara de calcular le sirve de algo ahora. */
    static boolean quiere(ServerPlayer p, String marca) { return PIDE.computeIfAbsent(p.getUUID(), u -> junta(p)).contains(marca); }
    private static Set<String> junta(ServerPlayer p) {
        Set<String> s = new HashSet<>(); Caminos.Suyo y = Caminos.de(p);
        for (Camino c : TODOS.values()) if (!y.hallazgos.hallados().contains(c.clase) && puede(p, c)) { s.addAll(c.vivencia.cuando); if (c.vivencia.distinto != null) s.add(c.vivencia.distinto); s.add(c.vivencia.hecho); }
        if (y.va != null && es(y.va.camino.clase) && y.va.paso() == Recorrido.Paso.PRIMER_ACTO) for (Condicion d : new Condicion[] {y.va.camino.primerActo, y.va.camino.otra}) { s.addAll(d.cuando); s.add(d.hecho); }
        return s;
    }

    /** Un hecho para los primeros pasos. Nada se dice hasta que uno se completa. */
    static void pasa(ServerPlayer p, Caminos.Suyo s, String hecho, Set<String> marcas, String... cuales) {
        if (!quiere(p, hecho)) return; int antes = s.hallazgos.sello();
        List<Camino> l = s.hallazgos.pasa(TODOS.values(), c -> puede(p, c) && (s.va == null || s.va.camino != c), hecho, marcas, Memoria.dia(p.server), cuales);
        if (s.hallazgos.cambio(antes)) s.sucio = true; if (l.isEmpty()) return;
        PIDE.remove(p.getUUID()); Caminos.guarda(p, s);
        for (Camino c : l) Mente.anotar(p, c.senal);
        Caminos.suena(p, SoundEvents.BOOK_PAGE_TURN, 1, .5F); Memoria.confirma(p, "senal_del_libro", null, "", List.of()); Caminos.cuenta(p);
    }

    /** Decide seguir uno que ya encontró. Empieza en el gesto. */
    static void sigue(ServerPlayer p, Caminos.Suyo s, int n) {
        Camino c = TODOS.get(n); if (c == null || s.va != null && Caminos.anda(p, s) || !s.hallazgos.hallados().contains(n) || Caminos.clase(p) == n) return;
        s.va = Hallazgos.desdeElGesto(c); s.ofrece = new int[0]; s.gesto = null; s.taller = null; s.sucio = true; PIDE.remove(p.getUUID()); Caminos.di(p, "toma"); Caminos.suena(p, SoundEvents.BOOK_PAGE_TURN, 1, .8F);
    }
    static void deja(ServerPlayer p, Camino c) { PIDE.remove(p.getUUID()); if (c.deja != null) Mente.anotar(p, c.deja); }
    static void gesto(ServerPlayer p, Caminos.Suyo s) { PIDE.remove(p.getUUID()); Camino c = s.va.camino; if (!c.cuenta.isEmpty()) Mente.anotar(p, c.cuenta.get(0)); if (c.clase == com.codecinis.maestro.Maestro.NUMERO) llega(p, s.taller); }

    /** Se cumplió: cambia de clase de verdad. Si no se pudiera, el camino queda donde estaba. */
    static void entrega(ServerPlayer p, Caminos.Suyo s, Camino c, boolean otra) {
        Recorrido va = s.va; s.va = null; s.rastro = -1; s.ofrece = new int[0]; s.sucio = true; PIDE.remove(p.getUUID());
        if (!com.codecinis.soberano.ClaseDePrueba.deVerdad(p, c.clase)) { s.va = va; Caminos.guarda(p, s); org.slf4j.LoggerFactory.getLogger("Code Cinis").error("Code Cinis: no se pudo terminar un camino"); return; }
        Caminos.guarda(p, s); if (!otra && c.cuenta.size() > 1) Mente.anotar(p, c.cuenta.get(1)); Mente.anotar(p, otra ? c.otraDice : c.cumple);
        p.displayClientMessage(Component.translatable("codecinis.caminos.cumple.callado").withStyle(net.minecraft.ChatFormatting.GOLD), false);
        if (c.recibe != null) p.displayClientMessage(Component.literal("«" + c.recibe + "»").withStyle(net.minecraft.ChatFormatting.ITALIC), false);
        Caminos.suena(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .7F, 1); com.codecinis.manos.Manos.da(p); Memoria.confirma(p, "camino_recorrido", null, "", List.of()); Caminos.cuenta(p);
    }

    /** Lo que ve su libro: lo hallado, y las hojas del que sigue. El juego del jugador no sabe nada de los que no encontró. */
    static void cuenta(ServerPlayer p, Caminos.Suyo s, CompoundTag t) {
        ListTag l = new ListTag(); for (int n : s.hallazgos.hallados()) { Camino c = TODOS.get(n); if (c == null || n == Caminos.clase(p) || s.va != null && s.va.camino == c) continue; CompoundTag x = new CompoundTag(); x.putInt("n", n); x.putString("senal", c.senal); l.add(x); }
        if (!l.isEmpty()) t.put("hallados", l);
        if (s.va != null && es(s.va.camino.clase)) { Camino c = s.va.camino; CompoundTag x = new CompoundTag(); x.putString("senal", c.senal); x.putString("acto", c.acto); x.putString("otra", c.otraManera); if (s.va.paso() == Recorrido.Paso.PRIMER_ACTO && !c.cuenta.isEmpty()) x.putString("dice", c.cuenta.get(0)); t.put("hoja", x); }
    }

    // ------------------------------------------------------------------ el pequeño

    /** Llega uno chico, herido, y se queda cerca. Es un animal como cualquiera: si el camino se deja, se queda igual. */
    private static void llega(ServerPlayer p, BlockPos b) {
        if (b == null) b = p.blockPosition(); MushroomCow q = EntityType.MOOSHROOM.create(p.serverLevel()); if (q == null) return;
        for (int i = 0; i < 24; i++) { BlockPos x = b.offset(p.getRandom().nextInt(9) - 4, p.getRandom().nextInt(3) - 1, p.getRandom().nextInt(9) - 4); BlockState abajo = p.level().getBlockState(x.below()); if (!p.level().getBlockState(x).getCollisionShape(p.level(), x).isEmpty() || !abajo.isFaceSturdy(p.level(), x.below(), net.minecraft.core.Direction.UP)) continue; b = x; break; }
        q.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, p.getRandom().nextFloat() * 360, 0); q.setAge(-24000); q.setHealth(q.getMaxHealth() * .6F); q.setPersistenceRequired(); q.getPersistentData().putUUID("cc_pequeno", p.getUUID()); p.serverLevel().addFreshEntity(q);
        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.MYCELIUM, q.getX(), q.getY() + .4, q.getZ(), 14, .4, .3, .4, 0); Caminos.suena(p, SoundEvents.FUNGUS_PLACE, 1, .8F);
    }
    /** Una vez por segundo, solo mientras ese camino está en su último paso. */
    static void pequeno(ServerPlayer p, Caminos.Suyo s, int quieto, boolean junto) {
        if (s.va == null || s.va.camino.clase != com.codecinis.maestro.Maestro.NUMERO || s.va.paso() != Recorrido.Paso.PRIMER_ACTO) return;
        List<MushroomCow> l = p.level().getEntitiesOfClass(MushroomCow.class, p.getBoundingBox().inflate(32), x -> x.isAlive() && x.getPersistentData().hasUUID("cc_pequeno") && x.getPersistentData().getUUID("cc_pequeno").equals(p.getUUID()));
        if (l.isEmpty()) { if (quieto >= 6 && junto && p.serverLevel().isNight()) llega(p, null); return; }
        MushroomCow q = l.get(0); if (q.distanceToSqr(p) > 9) q.getNavigation().moveTo(p, 1.3); BlockPos cama = p.getRespawnPosition();
        if (cama != null && p.getRespawnDimension() == p.level().dimension() && cama.distSqr(p.blockPosition()) <= LEJOS * LEJOS && cama.distSqr(q.blockPosition()) <= LEJOS * LEJOS) Caminos.pasa(p, "CAMINA", new HashSet<>(Set.of("esbirro_te_sigue_a_casa")));
    }
}
