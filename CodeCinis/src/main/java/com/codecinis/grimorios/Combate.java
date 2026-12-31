package com.codecinis.grimorios;

import com.codecinis.CodeCinis;
import com.codecinis.book.BookSync;
import com.codecinis.core.*;
import com.codecinis.core.grimorios.*;
import com.codecinis.core.grimorios.Golpe.Forma;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.Fights;
import com.codecinis.sonido.Sonidos;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * El duelo de grimorios: en el mundo, en tiempo real y con lo que cada uno ya hace. Aqui no se inventa un segundo combate: los golpes y
 * conjuros de siempre llegan como llegan, y en vez de quitar vida quitan Aguante de duelo. Al terminar, cada persona queda con la vida,
 * la Brasa y los efectos que tenia. No toca ningun bloque, y sin un duelo en curso no hace nada.
 */
public final class Combate {
    public static final ResourceKey<DamageType> DANO = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "duelo"));
    static final String QUE = "portador"; private static final int CRUCE = 30;
    static final Map<UUID, Duelo> EN = new HashMap<>(); private static final List<Duelo> TODOS = new ArrayList<>();
    private Combate() { }

    /** Lo que alguien tenia al empezar, para devolverselo. */
    private record Tenia(float vida, float extra, int brasa, int deuda, long vence, List<MobEffectInstance> efectos, int fuego, int aire, ItemStack[] pieza, int[] gasto) { }
    static final class Quien {
        final UUID id; final int lado, rango, clase, magias; final boolean persona; LivingEntity ser; float aguante, max; boolean cayo; @Nullable final Cabeza c; @Nullable Tenia tenia;
        final Fuerza.Cuenta cuenta = new Fuerza.Cuenta(), aire = new Fuerza.Cuenta(); int fuera, visto = -1; @Nullable ItemStack[] pieza; int[] uso; float curado; String materia = ""; long lanzo = -999;
        // Lo que esta pasando en un portador.
        @Nullable Golpe g; int falta, repite, golpes, cambia, giro = 1, plazo; Vec3 a = Vec3.ZERO; @Nullable Quien contra; Vec3 ultimo = Vec3.ZERO;
        float escudo, debe; int guarda, oculto, debil, fuerza, lento, sujeta; @Nullable Estado marca; int marcaDura; @Nullable UUID marcaDe;
        Quien(LivingEntity s, int lado, int rango, int clase, int magias, float max, @Nullable Cabeza c) { ser = s; id = s.getUUID(); this.lado = lado; this.rango = rango; this.clase = clase; this.magias = magias; this.c = c; persona = c == null; aguante = this.max = max; }
    }
    /** Los mismos seis de siempre, para que el companero complete lo que uno deja. */ private enum Estado { QUEBRADO, SENALADO, IMPREGNADO, SUJETO, DISTRAIDO }
    private record Tarde(int cuando, Runnable que) { }
    static final class Duelo {
        final ServerLevel l; final Vec3 c; final List<Quien> q = new ArrayList<>(); final List<Tarde> tarde = new ArrayList<>(); final Set<UUID> miran = new HashSet<>(); int t, fase; int gana = -1; String por = "";
        Duelo(ServerLevel l, Vec3 c) { this.l = l; this.c = c; }
        List<Quien> contra(int lado) { List<Quien> r = new ArrayList<>(); for (Quien x : q) if (x.lado != lado && !x.cayo) r.add(x); return r; }
        @Nullable Quien de(UUID u) { for (Quien x : q) if (x.id.equals(u)) return x; return null; }
        boolean personas() { for (Quien x : q) if (!x.persona) return false; return true; }
        int cuantos(int lado) { int n = 0; for (Quien x : q) if (x.lado == lado) n++; return n; }
    }

    public static boolean jugando(UUID u) { return !EN.isEmpty() && EN.containsKey(u); }
    static CodeCinisPlayerData datos(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElse(null); }
    static int magias(ServerPlayer p) { CodeCinisPlayerData d = datos(p); int n = 0; if (d != null && d.archetype() >= 0) for (Pillar x : Pillar.values()) if (d.hasPillar(x)) n |= x.bit(); return n; }
    static int rango(ServerPlayer p) { CodeCinisPlayerData d = datos(p); return d == null ? 0 : d.tier(); }
    /** Lo que otro puede saber de la clase de alguien: las que van por numero no se dicen. */
    private static int visible(int clase) { return clase >= 0 && clase < 25 || clase == 43 || clase == 45 ? clase : -1; }

    /** Quien responde por ese ser: el mismo, o el dueno de lo que alguien puso a pelear. */
    @Nullable private static UUID dueno(@Nullable Entity e) { return e == null ? null : EN.containsKey(e.getUUID()) ? e.getUUID() : e instanceof OwnableEntity o ? o.getOwnerUUID() : e instanceof net.minecraft.world.entity.projectile.Projectile t && t.getOwner() != null ? t.getOwner().getUUID() : e.getUUID(); }

    /**
     * Si {@code q} es rival de {@code de} en un duelo. Nulo: el duelo no tiene nada que decir y vale lo de siempre. Lo preguntan los
     * conjuros y las clases para saber a quien pueden herir.
     */
    @Nullable public static Boolean rival(@Nullable Entity q, @Nullable Entity de) {
        if (EN.isEmpty()) return q instanceof Portador ? Boolean.FALSE : null; if (q == null || de == null) return null; Duelo d = EN.get(dueno(de)), o = EN.get(q.getUUID()); if (d == null) return o != null || q instanceof Portador ? Boolean.FALSE : null;
        if (d != o) return Boolean.FALSE; Quien a = d.de(dueno(de)), b = d.de(q.getUUID()); return a != null && b != null && a.lado != b.lado && !b.cayo && !a.cayo && d.fase == 1;
    }
    /** Alguien lanzo un conjuro de su libro: por un momento, esa materia esta en el aire y puede cruzarse con lo que le lancen. */
    public static void lanzo(ServerPlayer p, @Nullable ResourceLocation efecto) {
        if (EN.isEmpty() || efecto == null) return; Duelo d = EN.get(p.getUUID()); if (d == null) return; Quien q = d.de(p.getUUID()); q.lanzo = d.t;
        q.materia = switch (efecto.getPath()) { case "chispa", "candil", "aliento_de_brasa" -> "brasa"; case "rocio" -> "agua"; case "raiz" -> "madera"; case "vaho" -> "vaho"; case "brote", "llamado" -> "espora"; default -> q.magias == 0 ? "brasa" : Magia.primera(q.magias).materia; };
    }

    // ------------------------------------------------------------------ empezar

    /** Por que no se puede ahora, o nulo. */
    @Nullable static String falta(ServerPlayer p) { return !p.isAlive() || p.isSpectator() ? "no" : jugando(p.getUUID()) || com.codecinis.mas.Duelistas.jugando(p.getUUID()) ? "ocupado" : Fights.inFight(p) ? "pelea" : p.isPassenger() || p.isFallFlying() || p.isInWater() ? "suelo" : null; }
    private static Quien persona(ServerPlayer p, int lado) { CodeCinisPlayerData d = datos(p); int r = rango(p); return new Quien(p, lado, r, d == null ? -1 : d.archetype(), magias(p), Fuerza.aguanteDeJugador(r), null); }
    private static Quien portador(Portador p, int lado, boolean par) { int m = Portador.magias(p.clase()); return new Quien(p, lado, p.nivel(), p.clase(), m, Fuerza.aguanteDePortador(p.nivel(), par), new Cabeza(p.clase(), m, p.nivel(), par)); }
    /** @param unos y {@code otros}: personas y portadores de cada lado, de uno a dos */
    static boolean empieza(ServerLevel l, List<? extends LivingEntity> unos, List<? extends LivingEntity> otros) {
        Vec3 c = Vec3.ZERO; int n = 0; for (List<? extends LivingEntity> x : List.of(unos, otros)) for (LivingEntity s : x) { if (jugando(s.getUUID()) || s.level() != l) return false; c = c.add(s.position()); n++; }
        c = c.scale(1.0 / n); c = new Vec3(c.x, unos.get(0).getY(), c.z); Duelo d = new Duelo(l, c); boolean par = unos.size() == 1 && otros.size() == 2;
        for (LivingEntity s : unos) d.q.add(s instanceof ServerPlayer p ? persona(p, 0) : portador((Portador) s, 0, false)); for (LivingEntity s : otros) d.q.add(s instanceof ServerPlayer p ? persona(p, 1) : portador((Portador) s, 1, par));
        for (Quien q : d.q) { EN.put(q.id, d); if (q.ser instanceof ServerPlayer p) { q.tenia = guarda(p); p.stopRiding(); } else if (q.ser instanceof Portador p) { p.hace(Portador.SALUDA); p.getNavigation().stop(); } } TODOS.add(d);
        for (ServerPlayer p : l.players()) if (p.position().distanceToSqr(c) < 64 * 64) { d.miran.add(p.getUUID()); Hilo.a(p, QUE, campo(d, p)); } barras(d, true);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.4F, .7F); l.playSound(null, c.x, c.y, c.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, .7F, 1.3F); return true;
    }
    private static CompoundTag t(String que) { CompoundTag t = new CompoundTag(); t.putString("que", que); return t; }
    private static CompoundTag campo(Duelo d, ServerPlayer p) {
        CompoundTag t = t("campo"); t.putDouble("x", d.c.x); t.putDouble("y", d.c.y); t.putDouble("z", d.c.z); Quien yo = d.de(p.getUUID()); t.putInt("lado", yo == null ? -1 : yo.lado); int[] ser = new int[d.q.size()], lado = new int[ser.length], clase = new int[ser.length]; CompoundTag n = new CompoundTag();
        for (int i = 0; i < ser.length; i++) { Quien q = d.q.get(i); ser[i] = q.ser.getId(); lado[i] = q.lado; clase[i] = q == yo || !q.persona ? q.clase : visible(q.clase); n.putString("" + i, q.persona ? ((ServerPlayer) q.ser).getGameProfile().getName() : ""); } t.putIntArray("ser", ser); t.putIntArray("lados", lado); t.putIntArray("clase", clase); t.put("nombre", n); return t;
    }
    private static void a(Duelo d, CompoundTag t) { for (UUID u : d.miran) { ServerPlayer p = d.l.getServer().getPlayerList().getPlayer(u); if (p != null) Hilo.a(p, QUE, t); } }
    private static void barras(Duelo d, boolean ya) { int[] v = new int[d.q.size()]; boolean cambia = ya; for (int i = 0; i < v.length; i++) { Quien q = d.q.get(i); v[i] = q.cayo ? 0 : Math.max(1, Math.round(q.aguante / q.max * 200)); int w = v[i] + (q.escudo > 0 ? 1000 : 0) + (q.guarda > 0 ? 2000 : 0); if (w != q.visto) { cambia = true; q.visto = w; } v[i] = w; } if (!cambia) return; CompoundTag t = t("barras"); t.putIntArray("v", v); a(d, t); }

    private static Tenia guarda(ServerPlayer p) {
        CodeCinisPlayerData d = datos(p); long ahora = p.level().getGameTime(); List<MobEffectInstance> e = new ArrayList<>(); for (MobEffectInstance i : p.getActiveEffects()) e.add(new MobEffectInstance(i)); ItemStack[] s = new ItemStack[5]; int[] g = new int[5]; int i = 0; for (EquipmentSlot q : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) { s[i] = p.getItemBySlot(q); g[i] = s[i].getDamageValue(); i++; }
        return new Tenia(p.getHealth(), p.getAbsorptionAmount(), d == null ? 0 : d.emberAt(ahora), d == null ? 0 : d.debt(), d == null ? 0 : d.debtExpiry(), e, Math.max(0, p.getRemainingFireTicks()), p.getAirSupply(), s, g);
    }
    /** Queda como estaba. La armadura y el escudo tampoco se gastan. */
    private static void devuelve(ServerPlayer p, Quien q) {
        repone(q); p.setForcedPose(null); Tenia a = q.tenia; if (a == null || !p.isAlive()) return; q.tenia = null; p.removeAllEffects(); for (MobEffectInstance e : a.efectos) p.addEffect(new MobEffectInstance(e)); p.setAbsorptionAmount(a.extra); p.setHealth(Math.min(p.getMaxHealth(), a.vida)); p.setRemainingFireTicks(a.fuego); p.setAirSupply(a.aire); p.resetFallDistance();
        for (int i = 0; i < 5; i++) if (!a.pieza[i].isEmpty() && a.pieza[i].isDamageableItem() && a.pieza[i].getDamageValue() > a.gasto[i]) a.pieza[i].setDamageValue(a.gasto[i]); CodeCinisPlayerData d = datos(p); if (d != null) { d.setEmber(a.brasa, p.level().getGameTime()); d.setDebt(a.deuda, a.vence); BookSync.send(p); }
    }

    // ------------------------------------------------------------------ cada tick, solo si hay duelo

    @SubscribeEvent public static void pasa(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TODOS.isEmpty()) return; for (Duelo d : List.copyOf(TODOS)) try { tick(e.getServer(), d); } catch (RuntimeException x) { com.mojang.logging.LogUtils.getLogger().error("Code Cinis: un duelo se corto por una falla", x); cierra(d, "falla"); }
    }
    private static void tick(MinecraftServer s, Duelo d) {
        for (Quien q : d.q) repone(q); d.t++; if (d.fase == 0) { if (d.t >= Fuerza.ENTRA) { d.fase = 1; d.t = 0; for (Quien q : d.q) if (q.ser instanceof Portador p) p.hace(Portador.NADA); d.l.playSound(null, d.c.x, d.c.y, d.c.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 1.2F); } }
        for (Quien q : d.q) {
            if (q.persona) { ServerPlayer p = s.getPlayerList().getPlayer(q.id); if (p == null) { cierra(d, "sefue"); return; } q.ser = p; if (p.level() != d.l) { cierra(d, "lejos"); return; } if (!borde(d, q, p)) return; } else if (q.ser.isRemoved() || !q.ser.isAlive()) { cierra(d, "sefue"); return; }
        }
        if (d.fase == 0) return; for (Tarde x : List.copyOf(d.tarde)) if (d.t >= x.cuando) { d.tarde.remove(x); x.que.run(); if (d.fase != 1) return; }
        for (Quien q : d.q) { if (q.marcaDura > 0 && --q.marcaDura == 0) q.marca = null; if (q.guarda > 0) q.guarda--; if (q.debil > 0) q.debil--; if (q.lento > 0) q.lento--; if (q.sujeta > 0) q.sujeta--; if (q.fuerza > 0 && --q.fuerza == 0 && q.debe > 0) { paga(d, q, q.debe); q.debe = 0; } if (!q.persona && !q.cayo) { mueve(d, q, (Portador) q.ser); if (d.fase != 1) return; } }
        if (d.t % 3 == 0) barras(d, false); if (d.t >= Fuerza.DURA) { float a = suma(d, 0), b = suma(d, 1); gana(d, Math.abs(a - b) < .04F ? -1 : a > b ? 0 : 1, "tiempo"); }
    }
    private static float suma(Duelo d, int lado) { float a = 0; int n = 0; for (Quien q : d.q) if (q.lado == lado) { n++; a += q.cayo ? 0 : q.aguante / q.max; } return a / Math.max(1, n); }
    /** Afuera del circulo hay diez segundos para volver. Falso: el duelo se cerro. */
    private static boolean borde(Duelo d, Quien q, ServerPlayer p) {
        double x = p.getX() - d.c.x, z = p.getZ() - d.c.z; if (x * x + z * z <= (Fuerza.RADIO + .5) * (Fuerza.RADIO + .5) && Math.abs(p.getY() - d.c.y) < 14) { q.fuera = 0; return true; }
        if (++q.fuera >= Fuerza.AFUERA) { cierra(d, "lejos"); return false; } if (q.fuera % 20 == 1) p.displayClientMessage(Component.translatable("codecinis.portador.vuelve", (Fuerza.AFUERA - q.fuera) / 20 + 1), true); return true;
    }

    // ------------------------------------------------------------------ como pelea un portador

    private static DamageSource fuente(Duelo d, LivingEntity de) { return new DamageSource(d.l.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DANO), de); }
    private static void mueve(Duelo d, Quien q, Portador p) {
        dentro(d, p); q.c.pasa(); if (q.oculto > 0 && --q.oculto == 0) aparece(d, q, p); if (p.hace() == Portador.GUARDA && q.guarda <= 0) p.hace(Portador.NADA);
        if (q.contra == null || q.contra.cayo || --q.cambia <= 0) { elige(d, q); q.cambia = 100 + p.getRandom().nextInt(100); } Quien o = q.contra; if (o == null) return;
        // Vaho lo tapa como a cualquier enemigo: si no lo ve, apunta donde lo vio por ultima vez.
        if (d.t % 10 == 0 && p.getTarget() != o.ser) p.setTarget(o.ser); boolean ve = p.getTarget() == o.ser; if (ve || d.t % 60 == 0) q.ultimo = o.ser.position(); Vec3 a = q.ultimo; double lejos = Math.hypot(a.x - p.getX(), a.z - p.getZ()); p.getLookControl().setLookAt(a.x, a.y + 1.4, a.z, 40, 40);
        if (q.g != null) { if (q.g.forma() == Forma.MARCA) anda(d, q, p, a, lejos, .55); else p.getNavigation().stop(); if (--q.falta <= 0) cae(d, q, p); return; }
        if (q.c.lista() && q.oculto <= 0) { boolean mal = false; for (Quien x : d.q) if (x != q && x.lado == q.lado && !x.cayo && x.aguante < x.max * .5F) mal = true; Golpe g = q.c.elige(lejos, q.aguante / q.max, mal, random(p)); if (g != null) { anuncia(d, q, p, g, a, q.c.aviso(g)); q.repite = Math.max(1, (int) g.ef("repite")); return; } }
        if (q.sujeta > 0) { p.getNavigation().stop(); return; } anda(d, q, p, a, lejos, q.lento > 0 ? .5 : .82);
    }
    /** Un portador no cruza el borde, aunque lo empujen: si no, quien lo sigue sale detras y el duelo se cierra solo. */
    private static void dentro(Duelo d, Portador p) {
        double x = p.getX() - d.c.x, z = p.getZ() - d.c.z, h = Math.hypot(x, z); if (h <= 12) return; Vec3 v = p.getDeltaMovement(); double sale = (v.x * x + v.z * z) / h; p.setDeltaMovement(v.x - x / h * (Math.max(0, sale) + .06), v.y, v.z - z / h * (Math.max(0, sale) + .06));
        if (h > 13.2) { double k = 12.6 / h, tx = d.c.x + x * k, tz = d.c.z + z * k; if (Encuentros.cabe(d.l, tx, p.getY(), tz)) p.setPos(tx, p.getY(), tz); else if (h > 16 && Encuentros.cabe(d.l, d.c.x, d.c.y, d.c.z)) p.teleportTo(d.c.x, d.c.y, d.c.z); }
    }
    private static Random random(Portador p) { return new Random(p.getRandom().nextLong()); }
    private static void elige(Duelo d, Quien q) { Quien m = null; double cuanto = 1e9; for (Quien x : d.contra(q.lado)) { double n = x.ser.distanceTo(q.ser); for (Quien y : d.q) if (y != q && y.lado == q.lado && !y.cayo && y.contra == x) n += 7; if (x == q.contra) n += 2; if (n < cuanto) { cuanto = n; m = x; } } q.contra = m; }
    /** Se acerca, se aleja o da la vuelta, segun lo que le acomoda a su clase. */
    private static void anda(Duelo d, Quien q, Portador p, Vec3 a, double lejos, double rapidez) {
        if (d.t % 6 != 0) return; if (Math.hypot(p.getX() - d.c.x, p.getZ() - d.c.z) > 11.5) { p.ve(d.c, rapidez); return; } float gusta = Portadores.TODOS.get(p.clase()).cerca(); if (p.getRandom().nextInt(9) == 0) q.giro = -q.giro; double x = a.x - p.getX(), z = a.z - p.getZ(), n = Math.max(.1, lejos); x /= n; z /= n; double va = lejos > gusta + 1 ? 1 : lejos < gusta - 1.5 ? -1 : 0, lado = va == 0 ? 3 : 1.2;
        double tx = p.getX() + x * va * 4 - z * q.giro * lado, tz = p.getZ() + z * va * 4 + x * q.giro * lado, h = Math.hypot(tx - d.c.x, tz - d.c.z); if (h > 12) { tx = d.c.x + (tx - d.c.x) * 11.5 / h; tz = d.c.z + (tz - d.c.z) * 11.5 / h; if (va <= 0) q.giro = -q.giro; } p.ve(new Vec3(tx, lejos < 6 ? a.y : p.getY(), tz), rapidez);
    }
    private static void anuncia(Duelo d, Quien q, Portador p, Golpe g, Vec3 a, int dura) {
        q.g = g; q.falta = dura; q.a = a; q.golpes = 0; p.hace(Portador.CONJURA); if (g.forma() != Forma.MARCA) p.getNavigation().stop(); CompoundTag t = t("anuncia"); t.putInt("ser", p.getId()); t.putString("golpe", g.clave()); t.putInt("dura", dura); t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); t.putDouble("ax", a.x); t.putDouble("ay", a.y); t.putDouble("az", a.z); a(d, t);
        d.l.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 1, .8F); d.l.playSound(null, p.blockPosition(), carga(magia(g, q)), SoundSource.HOSTILE, .8F, g.propio() ? 1.5F : 1);
    }
    private static Magia magia(Golpe g, Quien q) { return g.clave().startsWith("clase.") ? Magia.primera(q.magias) : Magia.valueOf(g.clave().substring(0, g.clave().indexOf('.')).toUpperCase(Locale.ROOT)); }
    private static SoundEvent carga(Magia m) { return switch (m) { case ALQUIMIA -> SoundEvents.BREWING_STAND_BREW; case VIGILIA -> SoundEvents.AMETHYST_BLOCK_CHIME; case SOMBRAS -> SoundEvents.SOUL_ESCAPE; case CORRUPCION -> SoundEvents.LAVA_AMBIENT; case VIRTUD -> SoundEvents.NOTE_BLOCK_BELL.value(); case OFICIO -> SoundEvents.AZALEA_LEAVES_PLACE; case TEMPLE -> SoundEvents.ARMOR_EQUIP_IRON; }; }
    private static SoundEvent golpe(Magia m) { return switch (m) { case ALQUIMIA -> SoundEvents.SPLASH_POTION_BREAK; case VIGILIA -> SoundEvents.AMETHYST_CLUSTER_BREAK; case SOMBRAS -> SoundEvents.PLAYER_ATTACK_SWEEP; case CORRUPCION -> SoundEvents.FIRE_EXTINGUISH; case VIRTUD -> SoundEvents.TRIDENT_HIT_GROUND; case OFICIO -> SoundEvents.ROOTED_DIRT_BREAK; case TEMPLE -> SoundEvents.ANVIL_LAND; }; }
    private static void corta(Duelo d, Quien q, int descansa) { q.g = null; q.c.espera(descansa); if (q.ser instanceof Portador p && !q.cayo) p.hace(Portador.NADA); CompoundTag t = t("corta"); t.putInt("ser", q.ser.getId()); a(d, t); }

    /** Cae lo que venia anunciado. */
    private static void cae(Duelo d, Quien q, Portador p) {
        Golpe g = q.g; Magia m = magia(g, q); float f = Fuerza.dano(p.nivel(), q.c.dePareja) * Portadores.TODOS.get(p.clase()).peso() * (q.fuerza > 0 ? 1.3F : 1) * (q.debil > 0 ? .7F : 1); double ox = p.getX(), oz = p.getZ();
        if (g.forma() == Forma.PASO) { Encuentros.pixeles(d.l, p.position().add(0, 1, 0), 16, p.clase()); if (Encuentros.cabe(d.l, q.a.x, q.a.y, q.a.z)) p.teleportTo(q.a.x, q.a.y, q.a.z); } p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); d.l.playSound(null, q.a.x, q.a.y, q.a.z, golpe(m), SoundSource.HOSTILE, 1, g.dano() > 14 ? .7F : 1);
        CompoundTag t = t("golpea"); t.putInt("ser", p.getId()); a(d, t); boolean dio = false;
        if (!g.propio()) for (Quien v : d.contra(q.lado)) {
            double x = v.ser.getX(), z = v.ser.getZ(); if (!g.toca(ox, oz, q.a.x, q.a.z, x, z, v.ser.getBbWidth() / 2) || Math.abs(v.ser.getY() - (g.forma() == Forma.CIRCULO || g.forma() == Forma.PASO ? q.a.y : p.getY())) > 3.5) continue; if ((g.forma() == Forma.LINEA || g.forma() == Forma.ABANICO) && !p.hasLineOfSight(v.ser)) continue;
            float n = g.dano() * f; if (g.tiene("lejos")) n *= (float) Math.min(1.35, .75 + Math.hypot(x - ox, z - oz) / 28); String[] cruce = v.persona && d.t - v.lanzo <= CRUCE ? Portadores.cruce(v.materia, m.materia) : null; if (cruce != null) n *= cruza(d, q, v, p, cruce, n);
            dio = true; hiere(d, q, v, n); if (d.fase != 1) return; if (cruce != null) continue; efectos(d, q, v, p, g, f);
        }
        if (g.propio()) propio(d, q, p, g); else { if (g.tiene("debe")) paga(d, q, g.ef("debe")); if (g.tiene("guarda")) { q.guarda = (int) g.ef("guarda"); } if (g.tiene("escudo")) q.escudo = Math.max(q.escudo, g.ef("escudo")); if (dio && g.tiene("cura")) sana(d, q, g.ef("cura")); }
        if (d.fase != 1) return; if (--q.repite > 0) { anuncia(d, q, p, g, q.a, 12); return; } q.g = null; p.hace(q.guarda > 0 ? Portador.GUARDA : Portador.NADA);
    }
    private static void hiere(Duelo d, Quien de, Quien v, float n) { if (d.fase != 1 || v.cayo) return; v.ser.invulnerableTime = 0; v.ser.hurt(fuente(d, de.ser), n); }
    private static void efectos(Duelo d, Quien q, Quien v, Portador p, Golpe g, float f) {
        String formula = g.tiene("formula") ? new String[] {"lento", "debil", "quema"}[p.getRandom().nextInt(3)] : ""; int lento = (int) Math.max(g.ef("lento"), formula.equals("lento") ? 50 : 0), sujeta = (int) g.ef("sujeta"), debil = (int) Math.max(g.ef("debil"), formula.equals("debil") ? 60 : 0); float quema = Math.max(g.ef("quema"), formula.equals("quema") ? 6 : 0);
        if (lento > 0 || sujeta > 0) { if (v.persona) v.ser.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.max(lento, sujeta), sujeta > 0 ? 6 : 1, false, false)); else { v.lento = Math.max(v.lento, lento); v.sujeta = Math.max(v.sujeta, sujeta); } } v.debil = Math.max(v.debil, debil);
        if (quema > 0) for (int i = 1; i <= 3; i++) d.tarde.add(new Tarde(d.t + i * 20, () -> { if (!v.cayo) hiere(d, q, v, quema * f / 3); })); if (g.tiene("bebe")) sana(d, q, g.dano() * f * g.ef("bebe") * .5F); if (g.tiene("empuja")) { v.ser.knockback(g.ef("empuja"), p.getX() - v.ser.getX(), p.getZ() - v.ser.getZ()); v.ser.hurtMarked = true; }
        Estado e = g.tiene("quiebra") ? Estado.QUEBRADO : g.tiene("senala") ? Estado.SENALADO : g.tiene("impregna") ? Estado.IMPREGNADO : sujeta > 0 ? Estado.SUJETO : g.tiene("distrae") ? Estado.DISTRAIDO : null; if (e != null && d.cuantos(q.lado) > 1) { v.marca = e; v.marcaDura = 100; v.marcaDe = q.id; Sonidos.suena(v.ser, "estado." + e.name().toLowerCase(Locale.ROOT)); }
    }
    private static void propio(Duelo d, Quien q, Portador p, Golpe g) {
        if (g.tiene("cura")) sana(d, q, g.ef("cura")); if (g.tiene("escudo")) q.escudo = Math.max(q.escudo, g.ef("escudo")); if (g.tiene("guarda")) q.guarda = (int) g.ef("guarda"); if (g.tiene("fuerza")) { q.fuerza = (int) g.ef("fuerza"); q.debe = g.ef("debe"); }
        if (g.tiene("oculto")) { q.oculto = (int) g.ef("oculto"); Encuentros.pixeles(d.l, p.position().add(0, 1, 0), 40, p.clase()); p.setInvisible(true); if (g.tiene("aleja") && q.contra != null) { Vec3 v = p.position().subtract(q.contra.ser.position()).multiply(1, 0, 1).normalize(); p.setDeltaMovement(v.x * .9, .25, v.z * .9); } } Sonidos.suena(p, "conjuro.rocio");
    }
    /** Vuelve por la espalda, si cabe. */
    private static void aparece(Duelo d, Quien q, Portador p) { if (q.contra != null) { Vec3 v = q.contra.ser.position().subtract(Vec3.directionFromRotation(0, q.contra.ser.getYRot()).scale(3)); if (Math.hypot(v.x - d.c.x, v.z - d.c.z) < 12 && Encuentros.cabe(d.l, v.x, v.y, v.z)) p.teleportTo(v.x, v.y, v.z); } p.setInvisible(false); Encuentros.pixeles(d.l, p.position().add(0, 1, 0), 30, p.clase()); d.l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, .8F, .7F); q.c.espera(16); }
    /** El que este peor de su lado. */
    private static void sana(Duelo d, Quien q, float n) { Quien m = q; for (Quien x : d.q) if (x.lado == q.lado && !x.cayo && x.aguante / x.max < m.aguante / m.max - .1F) m = x; m.aguante = Math.min(m.max, m.aguante + n); if (m.ser.level() instanceof ServerLevel l) Encuentros.pixeles(l, m.ser.position().add(0, .6, 0), 14, 0x8FD05A, 0xE8FFC8); }
    /** Lo que cuesta un gesto. Nunca lo deja en cero. */
    private static void paga(Duelo d, Quien q, float n) { q.aguante = Math.max(1, q.aguante - n); }
    /** Dos conjuros se encuentran. Devuelve cuanto del golpe pasa. */
    private static float cruza(Duelo d, Quien q, Quien v, Portador p, String[] c, float n) {
        v.lanzo = -999; String sale = c[0]; float pasa = Portadores.pasa(sale); switch (sale) {
            case "ambar", "barro" -> { q.c.espera(50); q.lento = 60; } case "destello" -> { p.knockback(1, v.ser.getX() - p.getX(), v.ser.getZ() - p.getZ()); quita(d, q, v, 5); } case "fuego" -> quita(d, q, v, 7); case "rescoldo" -> d.tarde.add(new Tarde(d.t + 50, () -> { if (!v.cayo) hiere(d, q, v, n * .25F); })); case "costra" -> v.escudo = Math.max(v.escudo, 6); case "brote", "hongo", "nube" -> v.aguante = Math.min(v.max, v.aguante + 5); default -> { } }
        CompoundTag t = t("cruce"); t.putString("sale", sale); t.putString("ve", c[1]); t.putDouble("x", v.ser.getX()); t.putDouble("y", v.ser.getY() + 1); t.putDouble("z", v.ser.getZ()); a(d, t); Sonidos.suena(v.ser, "estado.completa"); return pasa;
    }

    // ------------------------------------------------------------------ lo que cuesta un golpe

    /** Le quita aguante. {@code n} ya viene en aguante. */
    private static void quita(Duelo d, Quien v, @Nullable Quien a, float n) {
        if (v.cayo || d.fase != 1 || n <= 0) return; if (a != null) {
            if (a.persona && a.debil > 0) n *= .7F; if (a.persona && a.fuerza > 0) n *= 1.3F;
            // Uno abre y el otro completa: nadie completa lo que abrio el mismo.
            if (v.marca != null && !a.id.equals(v.marcaDe)) { n *= v.marca == Estado.DISTRAIDO && v.ser.getViewVector(1).dot(a.ser.position().subtract(v.ser.position()).normalize()) < 0 ? 1.5F : 1.35F; v.marca = null; Sonidos.suena(v.ser, "estado.completa"); Encuentros.pixeles(d.l, v.ser.position().add(0, 1.2, 0), 18, 0xFFF0C0, 0xFFB040); }
        }
        if (v.guarda > 0) n *= .35F; if (v.oculto > 0) n *= .5F; if (v.escudo > 0) { float q = Math.min(v.escudo, n); v.escudo -= q; n -= q; } v.aguante -= n; v.golpes++;
        if (v.g != null && v.g.propio() && n > 2 && v.falta > 2) corta(d, v, 26); else if (v.g != null && v.g.forma() == Forma.MARCA && v.golpes >= 3) corta(d, v, 20); if (v.aguante <= 0) rodillas(d, v);
    }
    private static void rodillas(Duelo d, Quien v) {
        v.aguante = 0; v.cayo = true; v.oculto = 0; v.g = null; CompoundTag t = t("cae"); t.putInt("ser", v.ser.getId()); a(d, t); v.ser.setInvisible(false); d.l.playSound(null, v.ser.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1, .6F); d.l.playSound(null, v.ser.blockPosition(), SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1, .6F);
        if (v.ser instanceof ServerPlayer p) { p.setForcedPose(Pose.CROUCHING); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 9, false, false)); } else if (v.ser instanceof Portador p) { p.hace(Portador.RODILLAS); p.getNavigation().stop(); p.setTarget(null); }
        barras(d, true); if (d.contra(1 - v.lado).isEmpty()) gana(d, 1 - v.lado, "aguante");
    }

    // ------------------------------------------------------------------ terminar

    private static void gana(Duelo d, int lado, String por) { d.gana = lado; d.por = por; fin(d); }
    /** Se corto: nadie gana ni pierde nada. */
    static void cierra(Duelo d, String por) { d.gana = -2; d.por = por; fin(d); }
    private static void fin(Duelo d) {
        if (d.fase == 2) return; d.fase = 2; d.tarde.clear(); TODOS.remove(d); MinecraftServer s = d.l.getServer(); CompoundTag t = t("fin"); t.putInt("gana", d.gana); t.putString("por", d.por); a(d, t);
        for (Quien q : d.q) { EN.remove(q.id, d); if (q.persona) { ServerPlayer p = s.getPlayerList().getPlayer(q.id); if (p == null && q.ser instanceof ServerPlayer v) p = v; if (p != null) devuelve(p, q); } else if (q.ser instanceof Portador p) { p.setInvisible(false); p.setTarget(null); p.getNavigation().stop(); if (!q.cayo) p.hace(Portador.NADA); } }
        d.l.playSound(null, d.c.x, d.c.y, d.c.z, SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1.2F, .8F); Encuentros.termina(d);
    }
    static void cierra(MinecraftServer s, UUID u, String por) { Duelo d = EN.get(u); if (d != null) cierra(d, por); }

    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { cierra(e.getEntity().getServer(), e.getEntity().getUUID(), "sefue"); }
    @SubscribeEvent public static void alCambiar(PlayerEvent.PlayerChangedDimensionEvent e) { cierra(e.getEntity().getServer(), e.getEntity().getUUID(), "lejos"); }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void alMorir(LivingDeathEvent e) { if (!EN.isEmpty() && !e.getEntity().level().isClientSide) cierra(e.getEntity().getServer(), e.getEntity().getUUID(), "muere"); }
    @SubscribeEvent public static void alParar(ServerStoppingEvent e) { for (Duelo d : List.copyOf(TODOS)) cierra(d, "sefue"); EN.clear(); TODOS.clear(); }

    // ------------------------------------------------------------------ los golpes del juego, convertidos

    /** Los de afuera no hieren ni reciben, y los de un mismo lado tampoco entre ellos. */
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void alAtacar(LivingAttackEvent e) {
        if (EN.isEmpty() || e.getEntity().level().isClientSide || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return; UUID a = dueno(e.getSource().getEntity()); Duelo v = EN.get(dueno(e.getEntity())), de = a == null ? null : EN.get(a); if (v == null && de == null) return;
        if (a == null) { if (v.fase != 1 || EN.get(e.getEntity().getUUID()) != v) e.setCanceled(true); return; } if (v != de || v.fase != 1) { e.setCanceled(true); return; } Quien q = v.de(e.getEntity().getUUID()), o = v.de(a); if (q == null || o == null || q.lado == o.lado || o.cayo || q.cayo) e.setCanceled(true);
    }
    /**
     * El juego gasta la armadura antes de avisar del dano, y una casi rota se perderia. Por ese golpe queda como nueva, y al terminar el
     * golpe vuelve al gasto que tenia. Es la misma pieza todo el tiempo: no hay copias que se puedan duplicar.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void antesDeHerir(LivingHurtEvent e) {
        if (EN.isEmpty() || e.getAmount() <= 0 || !(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return; Duelo d = EN.get(p.getUUID()); if (d == null) return; Quien q = d.de(p.getUUID()); repone(q); q.pieza = new ItemStack[4]; q.uso = new int[4]; int i = 0;
        for (ItemStack s : p.getArmorSlots()) { q.pieza[i] = s; if (s.isDamageableItem()) { q.uso[i] = s.getDamageValue(); s.setDamageValue(0); } i++; }
    }
    private static void repone(Quien q) { if (q.pieza == null) return; for (int i = 0; i < 4; i++) if (!q.pieza[i].isEmpty() && q.pieza[i].isDamageableItem()) q.pieza[i].setDamageValue(q.uso[i]); q.pieza = null; }
    /** El escudo de la mano frena, pero no deja a nadie intocable. */
    @SubscribeEvent public static void alParar(ShieldBlockEvent e) { if (!EN.isEmpty() && jugando(e.getEntity().getUUID())) { e.setBlockedDamage(e.getOriginalBlockedDamage() * .6F); e.setShieldTakesDamage(false); } }
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false) public static void alHerir(LivingDamageEvent e) {
        if (EN.isEmpty() || e.getEntity().level().isClientSide || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return; Duelo d = EN.get(e.getEntity().getUUID()); if (d == null) return; Quien v = d.de(e.getEntity().getUUID()); repone(v); UUID u = dueno(e.getSource().getEntity()); Quien a = u == null ? null : d.de(u); float n = e.getAmount(); e.setAmount(0);
        if (e.getSource().is(DANO)) n *= Fuerza.armadura(v.ser.getArmorValue()); else if (a == null) n = v.aire.gasta(Fuerza.mide(n) * .5F, d.t); else n = v.cuenta.gasta(Fuerza.mide(n), d.t) * Fuerza.mano(a.rango); quita(d, v, a, n);
    }
    /** La vida queda quieta. Lo que cura, cura aguante: hasta un cuarto en todo el duelo. */
    @SubscribeEvent public static void alSanar(LivingHealEvent e) { if (EN.isEmpty() || e.getEntity().level().isClientSide) return; Duelo d = EN.get(e.getEntity().getUUID()); if (d == null) return; Quien q = d.de(e.getEntity().getUUID()); if (d.fase == 1 && q.persona && !q.cayo) { float n = Math.min(e.getAmount(), q.max * .25F - q.curado); if (n > 0) { q.curado += n; q.aguante = Math.min(q.max, q.aguante + n); } } e.setCanceled(true); }
    @SubscribeEvent public static void alApuntar(LivingChangeTargetEvent e) { if (EN.isEmpty() || e.getNewTarget() == null || e.getEntity().level().isClientSide) return; Duelo v = EN.get(dueno(e.getNewTarget())), a = EN.get(dueno(e.getEntity())); if (v != a) e.setCanceled(true); }
    static void cada(Duelo d, Consumer<Quien> f) { d.q.forEach(f); }
}
