package com.codecinis.viva.clases;

import com.codecinis.core.mundo.Causas;
import com.codecinis.core.tarot.Cielo;
import com.codecinis.core.tarot.Cielo.*;
import com.codecinis.core.viva.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.mundo.Mundo;
import com.codecinis.viva.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.Nullable;

/**
 * Lee el cielo y tuerce la suerte. Cada carta que cae queda clavada como una estrella; al unir tres, cuatro o cinco se cierra una
 * figura. Cerca de los suyos la carta cae derecha y ayuda; sobre un enemigo cae invertida. No anuncia desgracias: propone una pregunta.
 */
public final class Tarotista extends ClaseViva {
    public static final boolean ENCENDIDA = true; public static final int NUMERO = 45; public static final String QUE = "tarot";
    private static final String T = "codecinis.viva.tarotista."; private static final int E_INVIERTE = 0, E_PRESTA = 1, E_TIRADA = 2, E_CIELO = 3, MAXIMO = 5, DURA = 500;
    private static final class Estrella { final Vec3 v; final Carta c; final long hasta; Estrella(Vec3 v, Carta c, long hasta) { this.v = v; this.c = c; this.hasta = hasta; } }
    private static final class Suyo { final List<Estrella> son = new ArrayList<>(); final List<Carta> mano = new ArrayList<>(); final Random r = new Random(); /** Tiros que faltan para la ultima de la tirada. */ int despues; int visto = -1; }

    public Tarotista() { super(NUMERO, "tarotista"); }
    @Override public boolean encendida() { return ENCENDIDA; }
    @Override protected Reglas comoEs() {
        // PROPIO_A: cerro una figura. PROPIO_B: uno que cayo con una carta o una figura.
        return new Reglas().crece(1, Hecho.PROPIO_A, 4).crece(2, Hecho.PROPIO_A, 25).crece(2, Hecho.HACE, 1).crece(3, Hecho.PROPIO_A, 80).crece(3, Hecho.PROPIO_B, 30).crece(4, Hecho.PROPIO_A, 180).crece(4, Hecho.HACE, 6).oye(Hecho.ANOCHECE, Hecho.AMANECE);
    }
    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.DISTRAIDO, Estado.IMPREGNADO); }
    @Override public int modos() { return 3; }
    @Override public boolean taller(BlockState s) { return s.is(Blocks.CARTOGRAPHY_TABLE) || s.is(Blocks.LECTERN); }
    private static Suyo x(Portador j) { return (Suyo) j.suyo; }
    private static boolean no(Portador j, String que, Object... con) { j.despues(1, () -> j.di(T + "falta." + que, con)); return false; }

    // ---------------------------------------------------------------- el cielo

    private static int clima(ServerLevel l) { return l.isThundering() ? 2 : l.isRaining() ? 1 : 0; }
    private static long hora(ServerLevel l) { return l.dimensionType().hasFixedTime() ? 18000 : l.getDayTime() % 24000; }
    private static int luna(ServerLevel l) { return l.dimensionType().hasFixedTime() ? 4 : l.getMoonPhase(); }
    private static float fuerza(Portador j, Casa c) { ServerLevel l = j.mundo(); return Cielo.fuerza(c, hora(l), luna(l), clima(l)); }
    private static Casa casa(Portador j) { return Casa.values()[Math.floorMod(j.vivo.modo(), 3)]; }

    @Override public void entra(Portador j) { Suyo s = new Suyo(); j.suyo = s; llena(j, s); cuenta(j, s); }
    @Override public void sale(Portador j) { CompoundTag t = new CompoundTag(); t.putString("que", "fuera"); t.putInt("de", j.p.getId()); Hilo.aTodos(j.p, QUE, t); j.suyo = null; }
    @Override public void muda(Portador j) { entra(j); }
    private static void llena(Portador j, Suyo s) { ServerLevel l = j.mundo(); while (s.mano.size() < 3) s.mano.add(Cielo.saca(casa(j), hora(l), luna(l), clima(l), s.mano, s.r)); }
    /** Las tres que vienen, para que las vea antes de tirar. */
    private static void cuenta(Portador j, Suyo s) { CompoundTag t = new CompoundTag(); t.putString("que", "mano"); t.putIntArray("c", s.mano.stream().mapToInt(Enum::ordinal).toArray()); t.putInt("d", s.despues); t.putInt("m", Cielo.manda(hora(j.mundo()), luna(j.mundo()), clima(j.mundo())).ordinal()); Hilo.a(j.p, QUE, t); }

    // ---------------------------------------------------------------- lanzar

    /** Un naipe. Va a lo que mira, y donde cae queda. */
    @Override public boolean golpe(Portador j) {
        Suyo s = x(j); HitResult h = j.mira(18); LivingEntity q = j.enemigoEnMira(18); LivingEntity amigo = q == null && h instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity a && suyo(j, a) ? a : null; Vec3 v = q != null ? q.position().add(0, q.getBbHeight() * .6, 0) : amigo != null ? amigo.position().add(0, .1, 0) : h.getLocation();
        if (q == null && amigo == null && h.getType() == HitResult.Type.MISS) { BlockPos b = BlockPos.containing(v); int i = 0; while (i++ < 12 && j.mundo().getBlockState(b).getCollisionShape(j.mundo(), b).isEmpty()) b = b.below(); if (i > 12) return no(j, "suelo"); v = new Vec3(v.x, b.getY() + 1.02, v.z); }
        boolean fuerte = s.despues == 1; if (s.despues > 0) s.despues--; Carta c = s.mano.remove(0); llena(j, s); cuenta(j, s); clava(j, s, new Estrella(v, c, j.ahora() + DURA), q == null); j.brazo(); j.suena(SoundEvents.BOOK_PAGE_TURN, .9F, 1.5F); float k = fuerza(j, c.casa) * (fuerte ? 2 : 1); Vec3 en = v;
        // Llega cuando se ve llegar.
        int tarda = 2 + (int) (j.p.position().distanceTo(v) / 5); j.despues(tarda, () -> { if (q != null && q.isAlive()) invertida(j, q, c, k); else if (q == null) { LivingEntity w = amigo != null && amigo.isAlive() ? amigo : j.p.position().distanceToSqr(en) < 16 ? j.p : null; if (w != null) derecha(j, w, c, k); else for (LivingEntity o : j.enemigosCerca(en, 1.6)) { invertida(j, o, c, k * .8F); break; } } }); return true;
    }
    private void clava(Portador j, Suyo s, Estrella e, boolean derecha) {
        s.son.removeIf(o -> o.hasta < j.ahora()); if (s.son.size() >= MAXIMO) s.son.remove(0); s.son.add(e); CompoundTag t = new CompoundTag(); t.putString("que", "estrella"); t.putInt("de", j.p.getId()); t.putDouble("x", e.v.x); t.putDouble("y", e.v.y); t.putDouble("z", e.v.z); t.putInt("c", e.c.ordinal()); t.putBoolean("d", derecha); t.putInt("n", s.son.size()); t.putInt("dura", DURA); Hilo.aTodos(j.p, QUE, t);
    }
    private static boolean suyo(Portador j, LivingEntity q) { return q != j.p && q.isAlive() && !j.enemigo(q) && (q instanceof Player || q instanceof net.minecraft.world.entity.npc.AbstractVillager || q instanceof net.minecraft.world.entity.animal.Animal || q instanceof OwnableEntity o && o.getOwnerUUID() != null); }
    private static void ef(LivingEntity q, MobEffect e, float ticks, int nivel) { q.addEffect(new MobEffectInstance(e, Math.max(20, (int) ticks), nivel, false, false, true)); }
    private static boolean hiere(Portador j, LivingEntity q, float n) { q.invulnerableTime = 0; boolean si = j.hiere(q, n); if (si && !q.isAlive()) j.avisa(Hecho.PROPIO_B, 1, q); return si; }

    /** Al reves, sobre un enemigo. {@code k}: lo que hoy pesa su casa. */
    private void invertida(Portador j, LivingEntity q, Carta c, float k) {
        float n = j.n("golpe", 5) * k; switch (c) {
            case MAREA -> { hiere(j, q, n * .8F); Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize(); q.push(v.x * k, .3, v.z * k); q.hurtMarked = true; }
            case VELO -> { hiere(j, q, n * .6F); ef(q, MobEffects.BLINDNESS, 80 * k, 0); if (q instanceof Mob m) { m.setTarget(null); m.getNavigation().stop(); } j.deja(q, Estado.DISTRAIDO, 80); }
            case POZO -> { hiere(j, q, n * .7F); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 80 * k, 2); j.deja(q, Estado.SUJETO, 60); }
            case ASCUA -> { hiere(j, q, n * .8F); q.setSecondsOnFire((int) (3 * k)); }
            case MEDIODIA -> { hiere(j, q, n * 1.4F); ef(q, MobEffects.GLOWING, 100, 0); }
            case ESPEJO -> { hiere(j, q, n * .7F); ef(q, MobEffects.WEAKNESS, 120 * k, 1); }
            case RUEDA -> { /* el dado se ve: suena tantas veces como pego */ int d = 1 + x(j).r.nextInt(3); hiere(j, q, n * .6F * d); for (int i = 0; i < d; i++) { int z = i; j.despues(1 + i * 3, () -> j.suena(SoundEvents.NOTE_BLOCK_CHIME.value(), .7F, 1 + z * .25F)); } }
            case PUENTE -> { hiere(j, q, n * .8F); int van = 0; for (LivingEntity o : j.enemigosCerca(q.position(), 6)) if (o != q && van++ < 1 + j.vivo.rango() / 2) { hiere(j, o, n * .7F); raya(j, q.position().add(0, q.getBbHeight() * .5, 0), o.position().add(0, o.getBbHeight() * .5, 0), c.casa); } }
            case SEMILLA -> { hiere(j, q, n * .5F); ef(q, MobEffects.POISON, 90 * k, 0); j.deja(q, Estado.IMPREGNADO, 100); }
        }
        j.mundo().playSound(null, q.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, .9F, .7F);
    }
    /** Derecha, sobre uno de los suyos o sobre si mismo. */
    private void derecha(Portador j, LivingEntity q, Carta c, float k) {
        float t = j.n("derecha", 120) * k; switch (c) {
            case MAREA -> ef(q, MobEffects.MOVEMENT_SPEED, t, 0); case VELO -> ef(q, MobEffects.INVISIBILITY, t * .6F, 0); case POZO -> ef(q, MobEffects.DAMAGE_RESISTANCE, t * .7F, 0); case ASCUA -> ef(q, MobEffects.FIRE_RESISTANCE, t * 1.5F, 0); case MEDIODIA -> ef(q, MobEffects.DAMAGE_BOOST, t * .7F, 0); case ESPEJO -> ef(q, MobEffects.ABSORPTION, t, k > 1.2F ? 1 : 0); case RUEDA -> ef(q, MobEffects.LUCK, t * 3, 0); case PUENTE -> ef(q, MobEffects.JUMP, t, 1); case SEMILLA -> { if (q == j.p) j.p.heal(2 * k); else j.cura(q, 3 * k); ef(q, MobEffects.REGENERATION, 50 * k, 0); }
        }
        j.mundo().playSound(null, q.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .9F, 1.2F);
    }
    private static void raya(Portador j, Vec3 a, Vec3 b, Casa c) { CompoundTag t = new CompoundTag(); t.putString("que", "raya"); t.putDouble("x", a.x); t.putDouble("y", a.y); t.putDouble("z", a.z); t.putDouble("a", b.x); t.putDouble("b", b.y); t.putDouble("c", b.z); t.putInt("k", c.ordinal()); Hilo.aTodos(j.p, QUE, t); }

    // ---------------------------------------------------------------- unir

    /** Une las estrellas y cierra la figura. */
    @Override public boolean especial(Portador j) {
        Suyo s = x(j); s.son.removeIf(o -> o.hasta < j.ahora() || o.v.distanceToSqr(j.p.position()) > 40 * 40); Figura f = Figura.de(s.son.size()); if (f == null) return no(j, "estrellas", 3 - s.son.size()); List<Carta> cartas = s.son.stream().map(o -> o.c).toList(); Casa manda = Cielo.domina(cartas); double[][] p = new double[s.son.size()][]; for (int i = 0; i < p.length; i++) p[i] = new double[] {s.son.get(i).v.x, s.son.get(i).v.z}; int[] o = Cielo.une(p); double[][] q = new double[p.length][]; double[] pts = new double[p.length * 3]; double y = 0;
        for (int i = 0; i < o.length; i++) { q[i] = p[o[i]]; Vec3 v = s.son.get(o[i]).v; pts[i * 3] = v.x; pts[i * 3 + 1] = v.y; pts[i * 3 + 2] = v.z; y += v.y / o.length; } s.son.clear(); CompoundTag t = new CompoundTag(); t.putString("que", "une"); t.putInt("de", j.p.getId()); t.putInt("f", f.ordinal()); t.putInt("k", manda.ordinal()); net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag(); for (double d : pts) l.add(net.minecraft.nbt.DoubleTag.valueOf(d)); t.put("p", l); Hilo.aTodos(j.p, QUE, t);
        for (int i = 0; i < q.length; i++) { int z = i; j.despues(1 + i * 3, () -> j.suena(SoundEvents.NOTE_BLOCK_CHIME.value(), .8F, .8F + z * .15F)); } float k = fuerza(j, manda); double alto = y; j.despues(q.length * 3 + 3, () -> cierra(j, f, manda, q, alto, k)); j.brazo(); j.avisa(Hecho.PROPIO_A, 1, null); j.di(T + "figura." + f.clave(), Component.translatable(T + "casa." + manda.name().toLowerCase(Locale.ROOT))); return true;
    }
    private void cierra(Portador j, Figura f, Casa m, double[][] q, double y, float k) {
        double x = 0, z = 0, r = 0; for (double[] a : q) { x += a[0] / q.length; z += a[1] / q.length; } for (double[] a : q) r = Math.max(r, Math.hypot(a[0] - x, a[1] - z)); AABB caja = new AABB(x - r - 2, y - 5, z - r - 2, x + r + 2, y + 6, z + r + 2); j.mundo().playSound(null, BlockPos.containing(x, y, z), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2F, .6F); int van = 0;
        for (LivingEntity e : j.mundo().getEntitiesOfClass(LivingEntity.class, caja, LivingEntity::isAlive)) {
            double cerca = 1e9; int hasta = f == Figura.LANZA ? q.length - 1 : q.length; for (int i = 0; i < hasta; i++) cerca = Math.min(cerca, Cielo.lejos(q[i], q[(i + 1) % q.length], e.getX(), e.getZ())); boolean toca = cerca < 1 + e.getBbWidth() / 2, dentro = f != Figura.LANZA && Cielo.dentro(q, e.getX(), e.getZ()); if (!toca && !dentro) continue;
            if (j.enemigo(e)) { if (van++ > 16) continue; float n = j.n("especial", 10) * k * (f == Figura.LANZA ? 1.1F : f == Figura.CASA ? .6F : 1.4F); hiere(j, e, n); if (e.isAlive()) switch (m) { case LUNA -> { ef(e, MobEffects.MOVEMENT_SLOWDOWN, 100 * k, f == Figura.CORONA ? 4 : 1); j.deja(e, Estado.SUJETO, 80); } case SOL -> e.setSecondsOnFire((int) (5 * k)); case ESTRELLAS -> { ef(e, MobEffects.LEVITATION, 24, 1); ef(e, MobEffects.WEAKNESS, 120 * k, 0); } } }
            else if (f == Figura.CASA && (e == j.p || suyo(j, e))) { if (e == j.p) j.p.heal(3 * k); else j.cura(e, 5 * k); ef(e, MobEffects.DAMAGE_RESISTANCE, 120 * k, 0); j.deja(e, Estado.RESPALDADO, 160); }
        }
        // Con las estrellas al mando, la suerte vuelve: la mano se renueva y la proxima cae doble.
        if (m == Casa.ESTRELLAS && j.suyo instanceof Suyo s) { s.despues = 1; cuenta(j, s); }
    }

    // ---------------------------------------------------------------- L2

    /** Le da vuelta la carta: lo que mas lo ayuda empieza a pesarle. */
    @Override public boolean alEnemigo(Portador j, LivingEntity q) {
        if (!j.lista(E_INVIERTE, (int) j.n("invierte", 100))) return no(j, "espera"); MobEffectInstance mejor = null; for (MobEffectInstance e : q.getActiveEffects()) if (e.getEffect().isBeneficial() && (mejor == null || e.getAmplifier() > mejor.getAmplifier() || e.getAmplifier() == mejor.getAmplifier() && e.getDuration() > mejor.getDuration())) mejor = e;
        if (mejor != null) { MobEffect al = reves(mejor.getEffect()); int d = Math.min(300, Math.max(80, mejor.getDuration())), a = Math.min(2, mejor.getAmplifier()); q.removeEffect(mejor.getEffect()); if (al == null) q.setSecondsOnFire(5); else ef(q, al, d, a); j.di(T + "invierte", mejor.getEffect().getDisplayName()); }
        else if (q instanceof Creeper c) { c.setSwellDir(-1); c.setTarget(null); ef(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 1); j.di(T + "invierte.apagado"); }
        else { /* sin nada a favor, se le da vuelta lo que quiere: por un rato su enemigo es otro */ LivingEntity otro = null; for (LivingEntity o : j.enemigosCerca(q.position(), 8)) if (o != q) { otro = o; break; } ef(q, MobEffects.WEAKNESS, 100, 0); if (q instanceof Mob m && otro != null) { m.setTarget(otro); j.deja(q, Estado.DISTRAIDO, 100); j.di(T + "invierte.otro"); } else j.di(T + "invierte.fuerza"); }
        raya(j, j.p.getEyePosition().add(0, -.4, 0), q.position().add(0, q.getBbHeight() * .6, 0), casa(j)); j.brazo(); j.suena(SoundEvents.ENCHANTMENT_TABLE_USE, .8F, .7F); return true;
    }
    @Nullable private static MobEffect reves(MobEffect e) { return e == MobEffects.DAMAGE_BOOST ? MobEffects.WEAKNESS : e == MobEffects.MOVEMENT_SPEED ? MobEffects.MOVEMENT_SLOWDOWN : e == MobEffects.REGENERATION ? MobEffects.POISON : e == MobEffects.INVISIBILITY ? MobEffects.GLOWING : e == MobEffects.DAMAGE_RESISTANCE ? MobEffects.WEAKNESS : e == MobEffects.FIRE_RESISTANCE ? null : MobEffects.MOVEMENT_SLOWDOWN; }

    /** Le presta la primera carta, derecha. */
    @Override public boolean alAliado(Portador j, LivingEntity q) {
        if (!suyo(j, q)) return false; if (!j.lista(E_PRESTA, (int) j.n("presta", 60))) return no(j, "espera"); Suyo s = x(j); Carta c = s.mano.remove(0); llena(j, s); cuenta(j, s); clava(j, s, new Estrella(q.position().add(0, .1, 0), c, j.ahora() + DURA), true); derecha(j, q, c, fuerza(j, c.casa) * 1.2F); j.brazo(); j.di(T + "presta", Component.translatable(T + "carta." + c.clave())); return true;
    }
    /** Antes, ahora y despues: cambia las tres, y la ultima cae con el doble. */
    @Override public boolean alAire(Portador j) {
        if (!j.lista(E_TIRADA, (int) j.n("tirada", 400))) return no(j, "tirada", Math.max(1, j.falta(E_TIRADA) / 20)); Suyo s = x(j); s.mano.clear(); llena(j, s); s.despues = 3; cuenta(j, s); CompoundTag t = new CompoundTag(); t.putString("que", "tirada"); t.putIntArray("c", s.mano.stream().mapToInt(Enum::ordinal).toArray()); t.putInt("p", s.r.nextInt(6)); Hilo.a(j.p, QUE, t); for (int i = 0; i < 3; i++) { int z = i; j.despues(4 + i * 10, () -> j.suena(SoundEvents.BOOK_PAGE_TURN, .9F, .9F + z * .15F)); } return true;
    }
    @Override public boolean cambia(Portador j) { super.cambia(j); Suyo s = x(j); /* la primera se queda: cambiar de casa no deshace lo que ya se vio */ while (s.mano.size() > 1) s.mano.remove(1); llena(j, s); cuenta(j, s); Casa c = casa(j); j.di(T + "casa", Component.translatable(T + "casa." + c.name().toLowerCase(Locale.ROOT)), Component.translatable(T + "pesa." + pesa(fuerza(j, c)))); j.suena(SoundEvents.NOTE_BLOCK_CHIME.value(), .6F, .9F + c.ordinal() * .2F); return true; }
    private static int pesa(float f) { return f < .85F ? 0 : f < 1.15F ? 1 : 2; }

    /** Mira el cielo: que se viene entre los libros. Con dudas, y mas claro mientras mas sabe. */
    @Override public boolean ordena(Portador j) {
        if (!j.lista(E_CIELO, 40)) return no(j, "espera"); ServerLevel l = j.mundo(); if (!l.canSeeSky(j.p.blockPosition().above())) return no(j, "cielo"); Causas c = Mundo.de(j.p.server).c; CompoundTag t = new CompoundTag(); t.putString("que", "cielo"); t.putInt("m", Cielo.manda(hora(l), luna(l), clima(l)).ordinal());
        List<Causas.Lee> hay = c.lee(); if (c.abierto != null) { t.putInt("a", c.abierto.a); t.putInt("b", c.abierto.b); t.putInt("duda", -1); }
        else if (!hay.isEmpty()) { /* la duda depende del dia y no de cuantas veces se mire: insistir no aclara */ Random r = new Random(l.getSeed() ^ c.dia() * 7919L); double nubla = Math.max(.05, .45 - .1 * j.vivo.rango()) * (clima(l) > 0 ? 1.5 : 1); Causas.Lee x = r.nextDouble() < nubla ? hay.get(r.nextInt(hay.size())) : hay.get(0); t.putInt("a", x.a()); t.putInt("b", x.b()); t.putInt("duda", x.probable() > .22 ? 2 : x.probable() > .09 ? 1 : 0); }
        Hilo.a(j.p, QUE, t); j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, .7F, .6F); return true;
    }

    @Override public boolean puede(Portador j, Boton b, Boton.Mira m) {
        if (j.suyo == null) return false; return switch (b) { case GOLPE -> true; case ESPECIAL -> x(j).son.size() >= 3; case ORDENA -> j.falta(E_CIELO) == 0 && j.mundo().canSeeSky(j.p.blockPosition().above()); case L2 -> switch (m) { case ENEMIGO -> j.falta(E_INVIERTE) == 0; case ALIADO -> j.falta(E_PRESTA) == 0; case BLOQUE -> false; case AIRE -> j.falta(E_TIRADA) == 0; }; default -> super.puede(j, b, m); };
    }

    // ---------------------------------------------------------------- conjuros

    @Override protected Conjuro[] conjuros() { return new Conjuro[] {new Conjuro("tres_a_la_vez", 100, Tarotista::tres, j -> !j.enemigosCerca(j.p.position().add(j.p.getLookAngle().scale(6)), 8).isEmpty()), new Conjuro("estrella_que_guia", 200, Tarotista::guia, null)}; }
    /** Las tres que tiene a la vista, juntas, a los tres mas cercanos de donde mira. */
    private static boolean tres(Portador j, int fuerza) {
        Suyo s = x(j); List<LivingEntity> q = j.enemigosCerca(j.p.position().add(j.p.getLookAngle().scale(6)), 8); if (q.isEmpty()) return false; List<Carta> son = new ArrayList<>(s.mano); s.mano.clear(); llena(j, s); cuenta(j, s); Tarotista yo = (Tarotista) j.clase; for (int i = 0; i < 3; i++) { LivingEntity e = q.get(i % q.size()); Carta c = son.get(i); j.despues(1 + i * 4, () -> { if (!e.isAlive()) return; yo.clava(j, s, new Estrella(e.position().add(0, .1, 0), c, j.ahora() + DURA), false); yo.invertida(j, e, c, fuerza(j, c.casa) * (.9F + .15F * fuerza)); }); } return true;
    }
    /** Una hilera de estrellas hacia donde duerme. */
    private static boolean guia(Portador j, int fuerza) {
        BlockPos b = j.p.getRespawnPosition(); if (b == null || j.p.getRespawnDimension() != j.p.level().dimension()) b = j.mundo().dimension() == net.minecraft.world.level.Level.OVERWORLD ? j.mundo().getSharedSpawnPos() : null; if (b == null) { j.di(T + "guia.no"); return false; } CompoundTag t = new CompoundTag(); t.putString("que", "guia"); t.putInt("x", b.getX()); t.putInt("y", b.getY()); t.putInt("z", b.getZ()); Hilo.a(j.p, QUE, t); j.di(T + "guia", (int) Math.sqrt(b.distSqr(j.p.blockPosition()))); return true;
    }

    // ---------------------------------------------------------------- vivir

    @Override public void segundo(Portador j) { Suyo s = x(j); int m = Cielo.manda(hora(j.mundo()), luna(j.mundo()), clima(j.mundo())).ordinal(); if (m != s.visto) { if (s.visto >= 0) j.di(T + "manda", Component.translatable(T + "casa." + Casa.values()[m].name().toLowerCase(Locale.ROOT))); s.visto = m; cuenta(j, s); } }
}
