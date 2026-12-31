package com.codecinis.viva.clases;

import com.codecinis.core.partes.Partes;
import com.codecinis.core.viva.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.mas.*;
import com.codecinis.viva.*;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/** La base comun de las clases cerradas: lo que comparten sus manos. Cada una dice lo suyo en su archivo. */
public abstract class Cerrada extends ClaseViva {
    static final int G_GOLPE = 1, G_ANILLO = 2, G_ALTO = 3, G_YO = 4; static final int CORTA = 0, LARGA = 1, OTRA = 2, SOLA = 3, MIA = 4;
    /** Lo de paso de quien la lleva. */
    static class S { float junta; int n, quieto, racha; double x, z; long hasta; boolean puesto; final List<UUID> suyos = new ArrayList<>(); final List<Vec3> lugares = new ArrayList<>(); final Map<UUID, Long> cuentas = new LinkedHashMap<>(); @Nullable Levantado cuerpo; @Nullable LivingEntity uno, dos; }
    final int color, fuerte;

    Cerrada(int numero, String nombre, int color, int fuerte) { super(numero, nombre); this.color = color; this.fuerte = fuerte; }
    @Override protected Reglas comoEs() { return new Reglas().si(Hecho.GOLPEA, -4, 1, 4).si(Hecho.RECIBE, 6, 2, 5).si(Hecho.DUERME, -100, 0, 1).pide(18).crece(1, Hecho.VENCE, 10).crece(2, Hecho.VENCE, 60).crece(2, Hecho.LANZA, 20).crece(3, Hecho.VENCE, 160).crece(3, Hecho.LANZA, 60).crece(4, Hecho.VENCE, 400).crece(4, Hecho.LANZA, 150); }
    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.QUEBRADO, Estado.SUJETO); }
    @Override public void entra(Portador j) { S s = new S(); s.x = j.p.getX(); s.z = j.p.getZ(); j.suyo = s; }
    @Override public void sale(Portador j) { recoge(j); j.suyo = null; }
    @Override public void muda(Portador j) { recoge(j); entra(j); }
    static S s(Portador j) { return (S) j.suyo; }
    /** Lo que dejo en el mundo se va con el. */
    void recoge(Portador j) { S s = s(j); if (s == null) return; if (s.cuerpo != null && !s.cuerpo.isRemoved()) { s.cuerpo.pixeles(40); s.cuerpo.discard(); } s.cuerpo = null; for (UUID u : s.suyos) if (j.p.serverLevel().getEntity(u) instanceof LivingEntity q && q.getPersistentData().getBoolean("codecinis_prestado")) q.discard(); s.suyos.clear(); LAZOS.remove(j.p.getUUID()); }

    // ------------------------------------------------------------------ manos

    /** Pixeles que salen de ahi. */
    static void pix(Portador j, Vec3 v, int n, double ancho, double fuerza, int... colores) { CompoundTag t = new CompoundTag(); t.putDouble("x", v.x); t.putDouble("y", v.y); t.putDouble("z", v.z); t.putInt("n", Math.min(60, n)); t.putFloat("w", (float) ancho); t.putFloat("f", (float) fuerza); t.putIntArray("c", colores); Hilo.aTodos(j.p, "pixeles", t); }
    void salta(Portador j, Entity q, int n) { pix(j, q.position().add(0, q.getBbHeight() * .55, 0), n, q.getBbWidth() * .6, .12, color, fuerte, 0xFFFFFF & (color >> 1 & 0x7F7F7F)); }
    void linea(Portador j, Vec3 a, Vec3 b) { double d = a.distanceTo(b); for (double k = 0; k < d; k += 1.2) pix(j, a.lerp(b, k / d), 4, .08, .02, color, fuerte); }
    void anillo(Portador j, Vec3 c, double r) { for (int i = 0; i < 14; i++) { double a = i * Math.PI / 7; pix(j, c.add(Math.cos(a) * r, .15, Math.sin(a) * r), 3, .12, .04, color, fuerte); } }
    static Vec3 ojos(Portador j) { return j.p.getEyePosition().add(j.p.getLookAngle().scale(.6)).subtract(0, .3, 0); }
    static Vec3 medio(Entity q) { return q.position().add(0, q.getBbHeight() * .6, 0); }
    static void ef(LivingEntity q, MobEffect e, int ticks, int nivel) { q.addEffect(new MobEffectInstance(e, ticks, nivel, false, false, true)); }
    /** Entra entero aunque acaben de pegarle. */
    static boolean pega(Portador j, LivingEntity q, float d) { q.invulnerableTime = 0; return j.hiere(q, d * (1 + .06F * j.vivo.rango())); }
    static void echa(LivingEntity q, Vec3 desde, double f, double y) { Vec3 v = q.position().subtract(desde).multiply(1, 0, 1); v = v.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : v.normalize(); double k = 1 - Math.min(1, q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)); q.push(v.x * f * k, y * k, v.z * f * k); q.hurtMarked = true; }
    static void trae(LivingEntity q, Vec3 a, double f) { double k = 1 - Math.min(1, q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)); Vec3 v = a.subtract(q.position()); double d = Math.min(8, v.horizontalDistance()); v = v.multiply(1, 0, 1).normalize(); q.setDeltaMovement(v.x * d * f * k, .25 * k, v.z * d * f * k); q.hurtMarked = true; }
    static List<LivingEntity> cerca(Portador j, double r) { return j.enemigosCerca(j.p.position(), r); }
    static List<LivingEntity> cono(Portador j, double r, double ancho) { Vec3 o = j.p.getEyePosition(), m = j.p.getLookAngle(); return cerca(j, r).stream().filter(q -> medio(q).subtract(o).normalize().dot(m) > ancho && j.p.hasLineOfSight(q)).toList(); }
    static List<LivingEntity> fila(Portador j, double largo) { Vec3 o = j.p.getEyePosition(), m = j.p.getLookAngle(); List<LivingEntity> l = new ArrayList<>(); for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().expandTowards(m.scale(largo)).inflate(1), j::enemigo)) { Vec3 v = medio(q).subtract(o); double k = v.dot(m); if (k > 0 && k < largo && v.subtract(m.scale(k)).length() < .9 + q.getBbWidth() / 2 && j.p.hasLineOfSight(q)) l.add(q); } l.sort(Comparator.comparingDouble(q -> q.distanceToSqr(j.p))); return l; }
    static List<LivingEntity> gente(Portador j, double r) { return j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(r), q -> q.isAlive() && amigo(j, q)); }
    static boolean amigo(Portador j, LivingEntity q) { return !j.enemigo(q) && (q instanceof Player || q instanceof OwnableEntity || q instanceof net.minecraft.world.entity.animal.Animal || q instanceof net.minecraft.world.entity.npc.AbstractVillager); }
    static boolean jefe(LivingEntity q) { return q.getMaxHealth() > 100 || !q.canChangeDimensions(); }
    /** Deja de pelear un rato. A los jefes no les pasa. */
    static boolean calma(LivingEntity q, int ticks) { if (jefe(q) || !(q instanceof Mob m)) return false; m.setTarget(null); m.setLastHurtByMob(null); m.getNavigation().stop(); CALMOS.put(q.getUUID(), q.level().getGameTime() + ticks); return true; }
    static void limpia(LivingEntity q, boolean malos) { for (MobEffectInstance e : List.copyOf(q.getActiveEffects())) if (e.getEffect().isBeneficial() != malos) q.removeEffect(e.getEffect()); }
    static boolean malo(LivingEntity q) { return q.getActiveEffects().stream().anyMatch(e -> !e.getEffect().isBeneficial()); }
    static boolean bueno(LivingEntity q) { return q.getActiveEffects().stream().anyMatch(e -> e.getEffect().isBeneficial()); }
    static void ruido(Portador j, SoundEvent s, float v, float t) { j.suena(s, v, t * (.94F + .12F * j.p.getRandom().nextFloat())); }
    /** Todavia no: lo dice una vez y no gasta nada. */
    static boolean descansa(Portador j, int cual) { j.di("codecinis.viva.falta.espera"); j.brazo(); ruido(j, SoundEvents.DISPENSER_FAIL, .35F, 1.5F); return true; }
    void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }
    /** El golpe de siempre, con su propio peso. */
    boolean tajo(Portador j, double alcance, float d, SoundEvent s, float tono) { LivingEntity q = j.enemigoEnMira(alcance); j.brazo(); if (q == null) { ruido(j, SoundEvents.PLAYER_ATTACK_WEAK, .5F, 1); return true; } if (!pega(j, q, d)) return false; j.gesto(G_GOLPE, q.position()); salta(j, q, 10); ruido(j, s, .9F, tono); alPegar(j, q); return true; }
    void alPegar(Portador j, LivingEntity q) { }
    /** Uno de los cuerpos por partes, prestado: pelea por el y se deshace al cumplirse el rato. */
    @Nullable static Levantado levanta(Portador j, String[] receta, float vida, float dano, float escala, Partes.Hecho h, int ticks) {
        S s = s(j); if (s.cuerpo != null && s.cuerpo.isAlive()) { s.cuerpo.pixeles(30); s.cuerpo.discard(); } Levantado v = Registro.LEVANTADO.get().create(j.mundo()); if (v == null) return null;
        v.prestado(j.p, receta, vida, dano, escala, h); Vec3 m = Vec3.directionFromRotation(0, j.p.getYRot()).scale(2); v.moveTo(j.p.getX() + m.x, j.p.getY(), j.p.getZ() + m.z, j.p.getYRot(), 0); if (!j.mundo().noCollision(v)) v.moveTo(j.p.getX(), j.p.getY(), j.p.getZ(), j.p.getYRot(), 0); j.mundo().addFreshEntity(v); v.pixeles(60); s.cuerpo = v; s.hasta = j.ahora() + ticks; return v;
    }
    static boolean con(Portador j) { S s = s(j); return s.cuerpo != null && s.cuerpo.isAlive() && s.cuerpo.level() == j.p.level(); }

    // ------------------------------------------------------------------ cada segundo

    @Override public void segundo(Portador j) {
        S s = s(j); double d = Math.hypot(j.p.getX() - s.x, j.p.getZ() - s.z); s.x = j.p.getX(); s.z = j.p.getZ(); s.quieto = d < .15 ? s.quieto + 1 : 0; if (s.cuerpo != null && (!s.cuerpo.isAlive() || j.ahora() > s.hasta)) { if (s.cuerpo.isAlive()) { s.cuerpo.pixeles(40); s.cuerpo.discard(); } s.cuerpo = null; } pasa(j, s);
    }
    void pasa(Portador j, S s) { }
    @Override public boolean puede(Portador j, Boton b, Boton.Mira m) { return switch (b) { case GOLPE -> j.enemigoEnMira(alcance()) != null; case ESPECIAL -> j.falta(LARGA) == 0; case L2 -> m == Boton.Mira.ENEMIGO ? j.falta(CORTA) == 0 : m == Boton.Mira.ALIADO ? j.falta(OTRA) == 0 : j.falta(SOLA) == 0; case ORDENA -> true; default -> super.puede(j, b, m); }; }
    double alcance() { return 3.6; }

    // ------------------------------------------------------------------ lo que pasa en el mundo

    /** A quien cubre, y quien paga por el. */
    static final Map<UUID, UUID> LAZOS = new HashMap<>(); static final Map<UUID, Long> CALMOS = new HashMap<>();
    /** Las ultimas caidas de cada mundo: que fue, donde y cuando. */
    record Caida(String mundo, BlockPos donde, net.minecraft.network.chat.Component que, long cuando) { } static final ArrayDeque<Caida> CAIDAS = new ArrayDeque<>();
    private static boolean puesta;
    @Override public void registra(IEventBus bus) { if (puesta) return; puesta = true; MinecraftForge.EVENT_BUS.register(Mundo.class); }
    public static final class Mundo {
        @SubscribeEvent public static void alElegir(LivingChangeTargetEvent e) { if (CALMOS.isEmpty() || e.getNewTarget() == null) return; Long h = CALMOS.get(e.getEntity().getUUID()); if (h == null) return; if (e.getEntity().level().getGameTime() > h) CALMOS.remove(e.getEntity().getUUID()); else e.setCanceled(true); }
        /** El martir paga la mitad de lo que le toca al que cubre, y a los calmos se les pasa si alguien les pega. */
        @SubscribeEvent(priority = EventPriority.LOW) public static void alHerir(LivingHurtEvent e) {
            LivingEntity q = e.getEntity(); if (q.level().isClientSide) return; if (!CALMOS.isEmpty() && e.getSource().getEntity() != null) CALMOS.remove(q.getUUID()); if (LAZOS.isEmpty() || !(q.level() instanceof ServerLevel l)) return;
            for (var x : LAZOS.entrySet()) if (x.getValue().equals(q.getUUID()) && l.getEntity(x.getKey()) instanceof ServerPlayer p && p != q && p.isAlive() && p.distanceToSqr(q) < 1024) { float m = e.getAmount() / 2; e.setAmount(m); Portador j = Vivas.de(p); if (j != null && j.suyo instanceof S s) s.junta = Math.min(24, s.junta + m); if (p.getHealth() > m + 1) p.setHealth(p.getHealth() - m); return; }
        }
        @SubscribeEvent public static void alMorir(LivingDeathEvent e) { if (e.getEntity().level().isClientSide) return; if (e.getEntity() instanceof ServerPlayer p) { Portador j = Vivas.de(p); if (j != null && j.clase instanceof Cerrada c) c.recoge(j); } if (CAIDAS.size() >= 96) CAIDAS.removeFirst(); CAIDAS.addLast(new Caida(e.getEntity().level().dimension().location().toString(), e.getEntity().blockPosition(), e.getEntity().getDisplayName(), e.getEntity().level().getGameTime())); }
        @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { LAZOS.clear(); CALMOS.clear(); CAIDAS.clear(); }
    }
    static Conjuro c(String n, int descansa, Conjuro.Hace h, @Nullable Conjuro.Alcanza a) { return new Conjuro(n, descansa, h, a); }
    static Conjuro.Alcanza a(double r) { return j -> !cerca(j, r).isEmpty(); }
    static float f(int fuerza) { return fuerza == 0 ? .6F : fuerza == 2 ? 1.35F : 1; }
}
