package com.codecinis.viva.clases;

import com.codecinis.canciller.Cancilleria;
import com.codecinis.canciller.Ojo;
import com.codecinis.canciller.Senuelo;
import com.codecinis.core.canciller.Ajedrez;
import com.codecinis.core.canciller.Ajedrez.Pieza;
import com.codecinis.core.canciller.Manera;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Portador;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * El Canciller del Velo. Conserva el nombre interno de siempre, para que nadie pierda lo que llevaba. El Edicto: pone puntos en el
 * suelo, los une y adentro rige una ley, también para él. Es una lista de esquinas: no pone nada en el mundo y no trabaja solo, se
 * mira una vez por segundo. Lo que acuerda con la gente, el señuelo y la lectura del campo viven en {@code canciller}.
 *
 * <p>Modo: la ley (0 nada arde, 1 los golpes pesan menos, 2 quien ataca queda marcado). Lugares: tipo 1, las cuatro esquinas del
 * sello trazado a mano; el dato es la ley, más 8 si salió girado. Encima de la ley, el modo lleva de qué manera se juega la clase:
 * viaja a todos los que lo ven, y con eso cambia un detalle del traje.
 */
public final class ArquitectoDelSello extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int CORRIGE = 1, HUECO = 2, CORRIDO = 3;
    private static final int ARDE = 0, PESA = 1, MARCA = 2;
    private static final int E_CIERRA = 0, E_ABRE = 1, E_LINEA = 2, E_ENROQUE = 3;
    private static final int G_PUNTO = 1, G_CORDEL = 2, G_CIERRA = 3, G_PLANO = 4, G_LINEA = 5;
    private static final DustParticleOptions TIZA = new DustParticleOptions(new Vector3f(.85F, .95F, 1), .9F), AZUL = new DustParticleOptions(new Vector3f(.35F, .6F, .95F), .9F);

    private static RegistryObject<Item> hoja;

    /** Una figura cerrada, con su ley. {@code girado}: rige afuera, a diez bloques, y no adentro. */
    private static final class Sello {
        final List<Vec3> esquinas;
        final Vec3 centro;
        final int ley;
        final boolean girado, calma;
        long hasta;
        /** La segunda, de quien vive de su ley. Rige más suave, y él tampoco puede romperla. */
        int otra = -1;
        boolean tiene(int l) { return ley == l || otra == l; }
        Sello(List<Vec3> e, int ley, boolean girado, boolean calma, long hasta) {
            Vec3 c = Vec3.ZERO;
            for (Vec3 v : e) c = c.add(v);
            centro = c.scale(1.0 / e.size());
            esquinas = ordena(e, centro);
            this.ley = ley;
            this.girado = girado;
            this.calma = calma;
            this.hasta = hasta;
        }
        boolean rige(Vec3 v) {
            if (Math.abs(v.y - centro.y) > 5) return false;
            boolean d = dentro(esquinas, v.x, v.z);
            return girado ? !d && v.distanceTo(centro) < 10 : d;
        }
        double radio() {
            double r = 0;
            for (Vec3 v : esquinas) r = Math.max(r, v.distanceTo(centro));
            return r;
        }
    }

    private static final class Suyo {
        final List<Vec3> puntos = new ArrayList<>(4);
        long puntoHasta;
        @Nullable Sello sello, fijo;
        final List<BlockPos> esquinas = new ArrayList<>(4);
        /** Si hay alguien a la vista para El Ojo: se mira una vez por segundo. */
        boolean alguien;
        /** La jugada: que pieza seria el cordel ahora, cuantos peones van seguidos, a quien cuida, y hasta cuando la dama lo deja al descubierto. */
        @Nullable Pieza pieza; int peones; @Nullable LivingEntity rey; long dama, avisoRey;
        // El cordel, mientras devuelve proyectiles.
        @Nullable Vec3 a, b;
        long lineaHasta;
    }

    public ArquitectoDelSello() { super(3, "arquitecto_del_sello"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .si(Hecho.BIOMA, 0, CORRIGE, 10)
                .crece(1, Hecho.PROPIO_A, 5).crece(1, Hecho.VENCE, 6)
                .crece(2, Hecho.PROPIO_A, 25).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 100).crece(3, Hecho.HACE, 5)
                .crece(4, Hecho.PROPIO_A, 160).crece(4, Hecho.HACE, 12)
                .oye(Hecho.RECIBE, Hecho.MUERE);
    }

    @Override
    public void registra(IEventBus modBus) {
        if (modBus == null) return;
        com.codecinis.canciller.ConectaCanciller.conecta(modBus);
        DeferredRegister<Item> cosas = DeferredRegister.create(ForgeRegistries.ITEMS, "codecinis");
        hoja = cosas.register("hoja_de_plano", () -> com.codecinis.objetos.Cosas.deClase(3, new Item.Properties().durability(8)));
        cosas.register(modBus);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.IMPREGNADO, Estado.QUEBRADO); }
    @Override public int modos() { return 3; }
    @Override public boolean suArma(ItemStack s) { return super.suArma(s) || esHoja(s); }
    @Override public boolean taller(BlockState s) { return !s.isAir() && !s.hasBlockEntity() && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }
    private static boolean esHoja(ItemStack s) { return hoja != null && !s.isEmpty() && s.is(hoja.get()); }
    /** La ley elegida, sin la manera que va encima. */
    private static int ley(Portador j) { return Math.min(j.vivo.modo() & 3, leyes(j.vivo.rango()) - 1); }
    private static boolean es(Portador j, Manera.Cual m) { return Cancilleria.manera(j.p) == m; }
    /** A quien vive de acuerdos sus edictos le duran un tercio menos. */
    private static float dura(Portador j) { return es(j, Manera.Cual.ACUERDO) ? 2 / 3F : 1; }
    private static int leyes(int rango) { return 1 + (rango >= 1 ? 1 : 0) + (rango >= 3 ? 1 : 0); }

    @Override
    public void entra(Portador j) {
        j.suyo = new Suyo();
        lee(j);
    }

    @Override public void sale(Portador j) { limpia(j); }

    @Override
    public void muda(Portador j) {
        limpia(j);
        lee(j);
    }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    private static void limpia(Portador j) {
        Suyo s = s(j);
        s.puntos.clear();
        s.esquinas.clear();
        s.sello = s.fijo = null;
        s.a = s.b = null;
    }

    /** El sello trazado a mano, si está en este mundo. */
    private static void lee(Portador j) {
        List<Lugares.Lugar> l = j.lugares.de(1);
        if (l.size() < 3 || l.get(0).mundo() != j.aqui()) return;
        List<Vec3> e = new ArrayList<>(4);
        for (Lugares.Lugar x : l) e.add(Vec3.atBottomCenterOf(BlockPos.of(x.pos()).above()));
        s(j).fijo = new Sello(e, l.get(0).dato() & 7, (l.get(0).dato() & 8) != 0, false, Long.MAX_VALUE);
    }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- figuras

    /** En orden alrededor del centro: así ninguna figura se cruza consigo misma. */
    static List<Vec3> ordena(List<Vec3> e, Vec3 c) {
        List<Vec3> l = new ArrayList<>(e);
        l.sort(Comparator.comparingDouble(v -> Math.atan2(v.z - c.z, v.x - c.x)));
        return l;
    }

    static boolean dentro(List<Vec3> e, double x, double z) {
        boolean d = false;
        for (int i = 0, k = e.size() - 1; i < e.size(); k = i++) {
            Vec3 a = e.get(i), b = e.get(k);
            if (a.z > z != b.z > z && x < (b.x - a.x) * (z - a.z) / (b.z - a.z) + a.x) d = !d;
        }
        return d;
    }

    static double area(List<Vec3> e) {
        double s = 0;
        for (int i = 0, k = e.size() - 1; i < e.size(); k = i++) s += e.get(k).x * e.get(i).z - e.get(i).x * e.get(k).z;
        return Math.abs(s) / 2;
    }

    static double aLaRaya(Vec3 a, Vec3 b, Vec3 p) {
        double x = b.x - a.x, z = b.z - a.z, l = x * x + z * z, t = l == 0 ? 0 : Math.max(0, Math.min(1, ((p.x - a.x) * x + (p.z - a.z) * z) / l));
        return Math.hypot(p.x - a.x - t * x, p.z - a.z - t * z);
    }

    /** Un trazo de tiza que dura un instante. */
    private static void raya(Portador j, Vec3 a, Vec3 b, DustParticleOptions c) {
        int n = (int) Math.min(24, Math.max(2, a.distanceTo(b) * 2.5));
        for (int i = 0; i <= n; i++) {
            Vec3 v = a.lerp(b, (double) i / n);
            j.mundo().sendParticles(c, v.x, v.y + .08, v.z, 1, 0, 0, 0, 0);
        }
    }

    private static void dibuja(Portador j, Sello x, DustParticleOptions c) {
        for (int i = 0; i < x.esquinas.size(); i++) raya(j, x.esquinas.get(i), x.esquinas.get((i + 1) % x.esquinas.size()), c);
    }

    private static Vec3 suelo(Portador j, Vec3 v) {
        BlockPos b = BlockPos.containing(v.x, v.y + .1, v.z);
        for (int y = 0; y < 4; y++) if (!j.mundo().getBlockState(b.below(y + 1)).getCollisionShape(j.mundo(), b.below(y + 1)).isEmpty()) return new Vec3(v.x, b.getY() - y, v.z);
        return v;
    }

    private static void punto(Portador j, Vec3 v) {
        Suyo s = s(j);
        if (j.ahora() > s.puntoHasta) s.puntos.clear();
        Vec3 p = suelo(j, v);
        s.puntos.removeIf(x -> x.distanceTo(p) < 1);
        if (s.puntos.size() >= 4) s.puntos.remove(0);
        s.puntos.add(p);
        s.puntoHasta = j.ahora() + 300; com.codecinis.aprende.Aprende.hizo(j.p, "punto");
        j.gesto(G_PUNTO, p);
        for (Vec3 x : s.puntos) j.mundo().sendParticles(TIZA, x.x, x.y + .1, x.z, 4, .1, .02, .1, 0);
        if (s.puntos.size() > 1) raya(j, s.puntos.get(s.puntos.size() - 2), p, TIZA);
        // Se ve la pieza antes de moverla: la que haria el cordel con este punto.
        Vec3 de = s.puntos.size() > 1 ? s.puntos.get(s.puntos.size() - 2) : j.p.position();
        s.pieza = pieza(s, de, p);
        muestra(j, "punto", s.pieza, de, p);
    }

    // ---------------------------------------------------------------- las jugadas

    private static Pieza pieza(Suyo s, Vec3 a, Vec3 b) { Pieza q = Ajedrez.de((int) Math.round(b.x - a.x), (int) Math.round(b.z - a.z)); return q == Pieza.PEON && s.peones >= Ajedrez.CORONA - 1 ? Pieza.DAMA : q; }
    /** El tablero se dibuja en el suelo, en el juego de cada uno: aqui solo se dice que se movio. */
    private static void muestra(Portador j, String que, @Nullable Pieza q, Vec3 a, Vec3 b) { net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag(); t.putString("que", que); t.putInt("de", j.p.getId()); t.putInt("p", q == null ? -1 : q.ordinal()); t.putDouble("x", a.x); t.putDouble("y", a.y); t.putDouble("z", a.z); t.putDouble("a", b.x); t.putDouble("b", b.y); t.putDouble("c", b.z); com.codecinis.hilo.Hilo.aTodos(j.p, "ajedrez", t); }

    /** Lo que agrega cada pieza al cordel. Devuelve cuanto mas hiere. */
    private float juega(Portador j, Suyo s, Pieza q, Vec3 a, Vec3 b) {
        boolean corona = q == Pieza.DAMA && s.peones >= Ajedrez.CORONA - 1; s.peones = q == Pieza.PEON ? s.peones + 1 : 0; muestra(j, "mueve", q, a, b); com.codecinis.aprende.Aprende.hizo(j.p, "pieza:" + q.clave()); if (corona) dice(j, "pieza.corona"); else dice(j, "pieza." + q.clave());
        switch (q) {
            // Avanza de a uno y sostiene la linea.
            case PEON -> { j.p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false)); return 1; }
            // Cierra el paso: mientras dura el cordel, nadie lo cruza.
            case TORRE -> { for (int i = 1; i < 10; i++) j.despues(i * 8, () -> cierraPaso(j, a, b)); return 1; }
            // Entra por el costado: a quien no lo mira le duele mas.
            case ALFIL -> { for (LivingEntity e : j.enemigosCerca(a.lerp(b, .5), a.distanceTo(b) / 2 + 1.5)) if (aLaRaya(a, b, e.position()) < 1.2 && e.getLookAngle().dot(j.p.position().subtract(e.position()).normalize()) < .5) j.deja(e, Estado.QUEBRADO, 100); return 1.35F; }
            // Salta por encima de los demas: saca de un cerco.
            case CABALLO -> { salta(j, b); return 1; }
            // Todas las direcciones, y su cara es perderla.
            default -> { s.dama = j.ahora() + 80; return corona ? 2 : 1.6F; }
        }
    }
    private static void cierraPaso(Portador j, Vec3 a, Vec3 b) { for (LivingEntity q : j.enemigosCerca(a.lerp(b, .5), a.distanceTo(b) / 2 + 1)) { if (aLaRaya(a, b, q.position()) > 1 || Math.abs(q.getY() - a.y) > 2) continue; Vec3 n = new Vec3(-(b.z - a.z), 0, b.x - a.x).normalize(); double l = q.position().subtract(a).dot(n), yo = j.p.position().subtract(a).dot(n); /* vuelve para el lado contrario al del jugador */ double f = yo >= 0 ? -1 : 1; if (l * f > .8) continue; q.push(n.x * f * .35, .06, n.z * f * .35); q.hurtMarked = true; } }
    private static void salta(Portador j, Vec3 b) {
        Vec3 o = j.p.position(); if (o.distanceTo(b) > 9 || o.distanceTo(b) < 1.2 || !j.mundo().noCollision(j.p, j.p.getBoundingBox().move(b.subtract(o)).deflate(.05)) || j.mundo().getBlockState(BlockPos.containing(b.x, b.y - .5, b.z)).getCollisionShape(j.mundo(), BlockPos.containing(b.x, b.y - .5, b.z)).isEmpty()) return;
        muestra(j, "salta", Pieza.CABALLO, o, b); j.p.teleportTo(b.x, b.y, b.z); j.p.fallDistance = 0; j.suena(SoundEvents.HORSE_JUMP, .8F, 1.2F); for (LivingEntity q : j.enemigosCerca(o, 4)) if (q instanceof net.minecraft.world.entity.Mob m) m.getNavigation().stop();
    }
    /** Las casillas a las que puede ir quien quedo adentro. Una linea del edicto, un muro o uno de los suyos la tapan. */
    private static int salidas(Portador j, Sello x, LivingEntity q) {
        Vec3 o = q.position(); List<LivingEntity> gente = j.mundo().getEntitiesOfClass(LivingEntity.class, q.getBoundingBox().inflate(3, 1, 3), e -> e != q && e.isAlive() && !j.enemigo(e));
        return Ajedrez.salidas((dx, dz) -> {
            double px = o.x + dx * 1.5, pz = o.z + dz * 1.5; for (int i = 0; i < x.esquinas.size(); i++) { Vec3 a = x.esquinas.get(i), b = x.esquinas.get((i + 1) % x.esquinas.size()); if (Ajedrez.cruza(o.x, o.z, px, pz, a.x, a.z, b.x, b.z)) return false; }
            if (!j.mundo().noCollision(q, q.getBoundingBox().move(dx * 1.1, .6, dz * 1.1).deflate(.1))) return false; for (LivingEntity e : gente) if (Math.hypot(e.getX() - px, e.getZ() - pz) < 1.1) return false; return true;
        });
    }
    /** Al cerrar: a quien le queda una salida, jaque; a quien no le queda ninguna, mate. */
    private void encierra(Portador j, Sello x, List<LivingEntity> son) {
        int mate = 0, jaque = 0; for (LivingEntity q : son) {
            if (!q.isAlive()) continue; Ajedrez.Estado e = Ajedrez.estado(salidas(j, x, q)); if (e == Ajedrez.Estado.LIBRE) continue; muestra(j, e == Ajedrez.Estado.MATE ? "mate" : "jaque", null, q.position(), q.position().add(0, q.getBbHeight(), 0));
            if (e == Ajedrez.Estado.MATE) { mate++; q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5, false, false)); if (q instanceof net.minecraft.world.entity.Mob m) m.setTarget(null); entra(j, q, Math.min(j.n("mate", 14), (q.getMaxHealth() - q.getHealth()) * .5F + 4)); } else { jaque++; q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false)); q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, false)); }
        }
        if (mate > 0) { j.suena(SoundEvents.BELL_BLOCK, 1, .6F); int n = mate; j.despues(12, () -> dice(j, n > 1 ? "mate.varios" : "mate", n)); } else if (jaque > 0) { j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), 1, .8F); j.despues(12, () -> dice(j, "jaque")); }
    }
    /** Su rey es a quien cuida. Si alguien va por el, lo sabe antes. */
    private void cuida(Portador j, Suyo s) {
        LivingEntity k = s.rey; if (k == null) return; if (!k.isAlive() || k.isRemoved() || k.level() != j.p.level() || k.distanceToSqr(j.p) > 48 * 48) { s.rey = null; return; } if (j.ahora() < s.avisoRey) return;
        for (LivingEntity q : j.enemigosCerca(k.position(), 7)) if (q instanceof net.minecraft.world.entity.Mob m && m.getTarget() == k) { s.avisoRey = j.ahora() + 120; muestra(j, "jaque", null, k.position(), k.position().add(0, k.getBbHeight(), 0)); j.p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1, .7F); dice(j, "rey.jaque", k.getDisplayName()); return; }
    }
    /** Enroque: el rey y su torre cambian de lugar. */
    private boolean enroca(Portador j, LivingEntity q) {
        Vec3 a = j.p.position(), b = q.position(); if (!j.lista(E_ENROQUE, 160)) return falta(j, "enroque"); if (!j.mundo().noCollision(j.p, j.p.getBoundingBox().move(b.subtract(a)).deflate(.05)) || !j.mundo().noCollision(q, q.getBoundingBox().move(a.subtract(b)).deflate(.05))) return falta(j, "enroque.lugar");
        q.teleportTo(a.x, a.y, a.z); j.p.teleportTo(b.x, b.y, b.z); q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1, false, false)); j.p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false)); s(j).rey = q; muestra(j, "enroque", Pieza.TORRE, a, b); j.suena(SoundEvents.STONE_BUTTON_CLICK_ON, 1.2F, .5F); dice(j, "enroque", q.getDisplayName()); return true;
    }

    // ---------------------------------------------------------------- pelea

    private static int cuantos(Portador j) { return j.ahora() > s(j).puntoHasta ? 0 : s(j).puntos.size(); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case ESPECIAL -> cuantos(j) >= 1;
            case L2 -> m != Boton.Mira.ENEMIGO || cuantos(j) >= 2 && j.falta(E_CIERRA) == 0;
            case CAMBIA -> leyes(j.vivo.rango()) > 1;
            case ORDENA -> s(j).alguien || s(j).sello != null || cuantos(j) > 0;
            case CONJURO_A -> j.falta(Senuelo.DOBLE) == 0 && super.puede(j, b, m);
            case CONJURO_B -> Cancilleria.porSellar(j) != null;
            default -> super.puede(j, b, m);
        };
    }

    /** Pinchazo de compás: donde pega queda un punto en el suelo. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.4);
        if (q == null) return j.enemigoEnMira(7) == null || falta(j, "cerca");
        // Su propia ley también lo obliga.
        Sello x = s(j).sello;
        boolean adentro = x != null && !x.calma && x.rige(j.p.position()), pesa = adentro && x.tiene(PESA);
        if (adentro) Cancilleria.hace(j.p, Manera.Cual.LEY, 1);
        // Rompe la que él mismo dictó: golpe con todo el peso donde los golpes pesan menos, o el primero contra quien no atacaba a nadie.
        if (adentro && es(j, Manera.Cual.LEY) && (x.tiene(PESA) && !j.p.onGround() && j.p.fallDistance > 0 && !j.p.isInWater() || x.tiene(MARCA) && q instanceof net.minecraft.world.entity.Mob m && m.getTarget() == null && m.getLastHurtMob() != j.p && Estados.de(q) != Estado.SENALADO)) return rompe(j, x);
        // Dictó que quien ataca queda marcado, y atacó adentro: queda marcado él.
        if (adentro && x.tiene(MARCA)) j.p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
        j.hiere(q, j.n("golpe", 6) * (pesa ? .8F : 1));
        punto(j, q.position());
        j.suena(SoundEvents.CALCITE_HIT, .9F, 1.4F);
        return true;
    }

    /** Su ley lo obliga primero a él: el edicto se borra ahí mismo, y ese golpe no sale. */
    private boolean rompe(Portador j, Sello x) {
        s(j).sello = null;
        dibuja(j, x, TIZA);
        j.suena(SoundEvents.CALCITE_BREAK, 1.2F, .6F);
        dice(j, "rompiste");
        return true;
    }

    /** Alguien encendió fuego en ese lugar. Si adentro él dictó que nada arda, rompió su ley. */
    public static void enciende(net.minecraft.server.level.ServerPlayer p, Vec3 donde) {
        Portador j = com.codecinis.viva.Vivas.de(p);
        if (j == null || !(j.clase instanceof ArquitectoDelSello c) || !es(j, Manera.Cual.LEY)) return;
        Sello x = s(j).sello;
        if (x != null && !x.calma && x.tiene(ARDE) && x.rige(donde)) c.rompe(j, x);
    }

    /** Tensa el cordel entre los dos últimos puntos, o entre él y el único que haya. Quien lo cruza tropieza y queda señalado. */
    @Override
    public boolean especial(Portador j) {
        int n = cuantos(j);
        if (n == 0) return falta(j, "puntos");
        Suyo s = s(j);
        Vec3 a = n > 1 ? s.puntos.get(n - 2) : suelo(j, j.p.position()), b = s.puntos.get(n - 1);
        j.suena(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1, 1.3F);
        j.gesto(G_CORDEL, a.lerp(b, .5));
        Pieza q = pieza(s, a, b);
        float mas = juega(j, s, q, a, b);
        tensa(j, a, b, new ArrayList<>(4), q == Pieza.CABALLO ? 2 : 8, mas);
        // Tenso, también devuelve lo que vuela. Descansa más que el cordel: no puede estar siempre.
        if (j.lista(E_LINEA, 160)) {
            boolean corre = s.a != null;
            s.a = a;
            s.b = b;
            s.lineaHasta = j.ahora() + 100;
            if (!corre) devuelve(j);
        }
        return true;
    }

    private void tensa(Portador j, Vec3 a, Vec3 b, List<LivingEntity> ya, int quedan, float mas) {
        raya(j, a, b, AZUL);
        for (LivingEntity q : j.enemigosCerca(a.lerp(b, .5), a.distanceTo(b) / 2 + 1)) {
            if (ya.contains(q) || aLaRaya(a, b, q.position()) > .9 || Math.abs(q.getY() - a.y) > 2) continue;
            ya.add(q);
            entra(j, q, j.n("especial", 7) * mas);
            q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5, false, false));
            j.deja(q, Estado.SENALADO, 120);
            j.suena(SoundEvents.TRIPWIRE_CLICK_ON, 1, .8F);
        }
        if (quedan > 0) j.despues(8, () -> tensa(j, a, b, ya, quedan - 1, mas));
    }

    private static boolean entra(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    /** Cierra la figura con los puntos que haya; si faltan, usa el lugar del enemigo y el suyo. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (cuantos(j) < 2) return falta(j, "dos_puntos");
        if (!j.lista(E_CIERRA, 60)) return false;
        Suyo s = s(j);
        List<Vec3> e = new ArrayList<>(s.puntos);
        Vec3 v = suelo(j, q.position());
        // El enemigo tiene que quedar adentro: el punto va un paso más allá.
        if (e.size() < 4 && !dentro(ordena(e, medio(e)), v.x, v.z)) e.add(v.add(v.subtract(medio(e)).multiply(1, 0, 1).normalize().scale(1.5)));
        if (e.size() < 3) e.add(suelo(j, j.p.position()));
        double area = area(ordena(e, medio(e)));
        if (area < 1.5) return falta(j, "derecho");
        // La chica es firme; la grande abarca a todos y se corta antes. Mojado, la mitad.
        long dura = (long) (j.n("sello", 240) * Math.max(.4, Math.min(1, 14 / area)) * (j.vivo.animo() == CORRIDO ? .5 : 1) * dura(j));
        cierra(j, new Sello(e, ley(j), false, false, j.ahora() + dura));
        s.puntos.clear();
        return true;
    }

    private static Vec3 medio(List<Vec3> e) {
        Vec3 c = Vec3.ZERO;
        for (Vec3 v : e) c = c.add(v);
        return c.scale(1.0 / e.size());
    }

    private void cierra(Portador j, Sello x) {
        s(j).sello = x; com.codecinis.aprende.Aprende.hizo(j.p, "edicto");
        if (es(j, Manera.Cual.LEY) && leyes(j.vivo.rango()) > 1) x.otra = (x.ley + 1) % leyes(j.vivo.rango());
        dibuja(j, x, AZUL);
        j.gesto(G_CIERRA, x.centro);
        if (x.otra >= 0) j.despues(8, () -> { j.gesto(G_CIERRA, x.centro.add(0, .35, 0)); j.suena(SoundEvents.STONE_BUTTON_CLICK_ON, 1, .9F); });
        j.suena(SoundEvents.STONE_BUTTON_CLICK_ON, 1.2F, .7F);
        j.suena(SoundEvents.BEACON_POWER_SELECT, .4F, 1.6F);
        List<LivingEntity> dentro = new ArrayList<>();
        for (LivingEntity q : j.enemigosCerca(x.centro, x.radio() + 1)) {
            if (!x.rige(q.position())) continue;
            dentro.add(q);
            Cancilleria.hace(j.p, Manera.Cual.LEY, 2);
            entra(j, q, j.n("cierra", 5));
            j.deja(q, Estado.SENALADO, 120);
            if (j.vivo.rango() >= 2 && x.esquinas.size() == 3) {
                // La figura importa: el triángulo empuja.
                Vec3 v = q.position().subtract(x.centro).multiply(1, 0, 1).normalize();
                q.push(v.x * .8, .3, v.z * .8);
                q.hurtMarked = true;
            }
        }
        rige(j, x);
        if (!x.girado) j.despues(4, () -> encierra(j, x, dentro));
        if (x.otra >= 0) dice(j, "dos", net.minecraft.network.chat.Component.translatable("codecinis.viva." + nombre + ".corta." + x.ley), net.minecraft.network.chat.Component.translatable("codecinis.viva." + nombre + ".corta." + x.otra));
        else dice(j, "ley." + x.ley);
        Cancilleria.edicto(j.p, x.ley, x.centro);
        Cancilleria.forma(j.p, 1, 40);
        j.avisa(Hecho.PROPIO_A, 1, null);
    }

    /** Lo que obliga la ley, una vez por segundo. A todos los que estén adentro. */
    private static void rige(Portador j, Sello x) {
        AABB caja = new AABB(x.centro, x.centro).inflate((x.girado ? 10 : x.radio()) + .5, 4, (x.girado ? 10 : x.radio()) + .5);
        int fuerte = j.vivo.rango() >= 2 && x.esquinas.size() == 4 ? 1 : 0;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, caja, q -> q.isAlive() && !q.isSpectator())) {
            if (!x.rige(q.position())) continue;
            boolean malo = j.enemigo(q);
            if (x.calma) {
                q.clearFire();
                if (!malo) q.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
                continue;
            }
            obliga(j, q, malo, x.ley, fuerte, false);
            if (x.otra >= 0) obliga(j, q, malo, x.otra, 0, true);
        }
    }

    /** @param suave la segunda ley de una figura: estorba a los otros, pero no protege a nadie */
    private static void obliga(Portador j, LivingEntity q, boolean malo, int ley, int fuerte, boolean suave) {
        switch (ley) {
            case ARDE -> {
                q.clearFire();
                if (q instanceof Creeper c && !c.isIgnited()) c.setSwellDir(-1);
                if (!malo && !suave) q.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false));
            }
            case PESA -> {
                q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, false));
                if (malo) q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, fuerte, false, false));
                else if (!suave) q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, fuerte, false, false));
            }
            default -> { if (malo && !suave) q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false)); }
        }
    }

    /** Con alguien de una aldea, conversa. A los pies de un compañero, un punto: le sirve de esquina, y ahí queda más firme. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (q instanceof Villager v) {
            Cancilleria.forma(j.p, 2, 100);
            return Cancilleria.habla(j.p, v);
        }
        if (j.p.isShiftKeyDown()) return enroca(j, q);
        s(j).rey = q;
        punto(j, q.position());
        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, true));
        j.suena(SoundEvents.CALCITE_PLACE, 1, 1.3F);
        return true;
    }

    /** En el suelo, un punto. Con una hoja de plano, extiende ahí el contorno que guarda. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        // Una esquina de cuatro iguales, por el lado o tocada dos veces: une las otras tres y adentro hay calma.
        ItemStack en = j.p.getMainHandItem();
        boolean repite = false;
        for (Vec3 v : s(j).puntos) if (j.ahora() <= s(j).puntoHasta && v.distanceTo(Vec3.atBottomCenterOf(b.above())) < .6) repite = true;
        if ((cara != Direction.UP || repite && !esHoja(en)) && j.falta(E_CIERRA) == 0) {
            List<Vec3> e = cuatro(j);
            if (e != null) return calma(j, e);
        }
        if (cara != Direction.UP) {
            j.gesto(G_PLANO);
            j.suena(SoundEvents.CALCITE_HIT, .7F, 1);
            dice(j, "suelo");
            return true;
        }
        ItemStack mano = j.p.getMainHandItem();
        if (!esHoja(mano)) {
            punto(j, Vec3.atBottomCenterOf(b.above()));
            j.suena(SoundEvents.CALCITE_PLACE, 1, 1.1F + .1F * cuantos(j));
            dice(j, "puntos", cuantos(j));
            return true;
        }
        if (mano.getTag() == null || !mano.getTag().contains("esquinas")) return falta(j, "hoja_vacia");
        if (!j.lista(E_CIERRA, 100)) return false;
        int[] d = mano.getTag().getIntArray("esquinas");
        List<Vec3> e = new ArrayList<>(4);
        for (int i = 0; i + 1 < d.length; i += 2) e.add(suelo(j, Vec3.atBottomCenterOf(b.offset(d[i], 1, d[i + 1]))));
        cierra(j, new Sello(e, ley(j), mano.getTag().getBoolean("girado"), false, j.ahora() + (long) (j.n("sello", 240) * dura(j))));
        mano.hurtAndBreak(1, j.p, p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
        return true;
    }

    /** Extiende el plano: repasa lo que borró la lluvia y mira si hay un hueco cerca. Nunca muestra minerales. */
    @Override
    public boolean alAire(Portador j) {
        boolean pedia = j.vivo.animo() == CORRIDO;
        j.vivo.necesita(-45);
        j.gesto(G_PLANO);
        j.suena(SoundEvents.BOOK_PAGE_TURN, 1, 1);
        Suyo s = s(j);
        if (s.fijo != null && s.fijo.centro.distanceTo(j.p.position()) < 32) dibuja(j, s.fijo, TIZA);
        if (pedia) { dice(j, "repaso"); return true; }
        if (!j.lista(E_ABRE, 100)) { dice(j, "sin_hueco"); return true; }
        BlockPos h = hueco(j);
        if (h == null) { dice(j, "sin_hueco"); return true; }
        j.anima(HUECO, 12);
        BlockPos p = j.p.blockPosition();
        Direction d = Direction.getNearest(h.getX() - p.getX(), 0, h.getZ() - p.getZ());
        boolean abajo = Math.abs(h.getX() - p.getX()) + Math.abs(h.getZ() - p.getZ()) <= 3;
        dice(j, abajo ? "hueco.abajo" : "hueco." + d.getName(), p.getY() - h.getY());
        return true;
    }

    /** Aire cerrado bajo el suelo: 25 columnas de 12 bloques, una vez por apertura. */
    @Nullable
    private static BlockPos hueco(Portador j) {
        BlockPos p = j.p.blockPosition(), mejor = null;
        for (int x = -8; x <= 8; x += 4) for (int z = -8; z <= 8; z += 4) {
            int firme = 0;
            for (int y = 1; y <= 12; y++) {
                BlockPos b = p.offset(x, -y, z);
                BlockState s = j.mundo().getBlockState(b);
                if (!s.isAir()) { firme++; continue; }
                if (firme >= 2 && j.mundo().getBlockState(b.below()).isAir() && (mejor == null || b.distSqr(p) < mejor.distSqr(p))) mejor = b;
                break;
            }
        }
        return mejor;
    }

    @Override
    public boolean cambia(Portador j) {
        int n = leyes(j.vivo.rango());
        if (n == 1) return falta(j, "llama");
        j.vivo.modo((ley(j) + 1) % n | j.vivo.modo() & 12);
        dice(j, "ley." + ley(j));
        return true;
    }

    /** El Ojo lee a los que están a la vista. Otra vez, o sin nadie, borra lo trazado: todos quedan libres de su ley, él también. */
    @Override
    public boolean ordena(Portador j) {
        Suyo s = s(j);
        if (!Ojo.mira(j) && Ojo.empieza(j)) return true;
        if (s.sello == null && cuantos(j) == 0) return falta(j, "nada");
        s.sello = null;
        s.puntos.clear();
        j.suena(SoundEvents.BRUSH_GENERIC, 1, 1);
        dice(j, "borrado");
        return true;
    }

    // ---------------------------------------------------------------- el tiempo

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        long t = j.ahora();
        s.alguien = Ojo.hay(j);
        cuida(j, s);
        if (j.p.isInWaterRainOrBubble()) {
            boolean antes = j.vivo.animo() == CORRIDO;
            j.vivo.necesita(4);
            if (!antes && j.vivo.animo() == CORRIDO) dice(j, "se_corrio");
        }
        if (s.sello != null) {
            if (t > s.sello.hasta) {
                s.sello = null;
                j.suena(SoundEvents.BRUSH_GENERIC, .7F, 1.2F);
            } else {
                rige(j, s.sello);
                dibuja(j, s.sello, s.sello.hasta - t < 60 ? TIZA : AZUL);
            }
        }
        if (s.fijo != null && s.fijo.centro.distanceTo(j.p.position()) < 32) rige(j, s.fijo);
        if (t > s.puntoHasta) s.puntos.clear();
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        if (h == Hecho.MUERE) limpia(j);
        // Lo hirieron con la dama afuera: la pierde, y con ella lo trazado.
        if (h == Hecho.RECIBE) { s.peones = 0; if (j.ahora() < s.dama) { s.dama = 0; s.puntos.clear(); muestra(j, "cae", Pieza.DAMA, j.p.position(), j.p.position()); j.despues(1, () -> dice(j, "pieza.perdida")); j.suena(SoundEvents.CALCITE_BREAK, 1, .7F); } }
        if (h != Hecho.RECIBE || !(con instanceof LivingEntity q) || !j.enemigo(q)) return;
        for (Sello x : new Sello[] {s.sello, s.fijo}) {
            if (x == null || !x.tiene(MARCA) || x.calma || !x.rige(q.position())) continue;
            float dano = j.n("ley", 3) * (x.ley == MARCA ? 1 : 1 / 3F);
            j.despues(1, () -> { if (q.isAlive()) entra(j, q, dano); });
            j.deja(q, Estado.SENALADO, 120);
            j.gesto(G_PUNTO, q.position());
        }
    }

    /** Encerrado, dibuja por dónde salir. Si no, borra una línea y la vuelve a trazar. */
    @Override
    public boolean decide(Portador j) {
        List<LivingEntity> l = j.enemigosCerca(j.p.position(), 6);
        j.gesto(G_PLANO);
        if (l.size() < 3) {
            j.suena(SoundEvents.CALCITE_HIT, .4F, 1.5F);
            return true;
        }
        Vec3 mejor = null;
        double libre = -1;
        for (int i = 0; i < 8; i++) {
            Vec3 v = new Vec3(Math.cos(i * Math.PI / 4), 0, Math.sin(i * Math.PI / 4)), a = j.p.position().add(v.scale(5));
            if (!j.mundo().getBlockState(BlockPos.containing(j.p.position().add(v.scale(2)).add(0, .5, 0))).isAir()) continue;
            double d = 99;
            for (LivingEntity q : l) d = Math.min(d, aLaRaya(j.p.position(), a, q.position()));
            if (d > libre) { libre = d; mejor = a; }
        }
        if (mejor != null) raya(j, j.p.position(), mejor, AZUL);
        dice(j, "salida");
        return true;
    }

    // ---------------------------------------------------------------- trazar en el suelo

    /** Las otras tres esquinas: R2 o L2 en el suelo, caminando. */
    @Override
    public boolean enOficio(Portador j, int boton, int ticks) {
        if (boton == 1) return true;
        if (!(j.p.pick(5, 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK || h.getDirection() != Direction.UP) return falta(j, "suelo");
        Suyo s = s(j);
        if (j.lugar() != null && (s.esquinas.isEmpty() || !s.esquinas.get(0).equals(j.lugar()))) {
            s.esquinas.clear();
            s.esquinas.add(j.lugar());
        }
        BlockPos b = h.getBlockPos();
        for (BlockPos x : s.esquinas) if (x.distManhattan(b) < 2) return falta(j, "otra_esquina");
        if (s.esquinas.size() >= 4) return true;
        raya(j, Vec3.atBottomCenterOf(s.esquinas.get(s.esquinas.size() - 1).above()), Vec3.atBottomCenterOf(b.above()), TIZA);
        s.esquinas.add(b.immutable());
        j.gesto(G_PUNTO, Vec3.atBottomCenterOf(b.above()));
        j.suena(SoundEvents.CALCITE_PLACE, 1, 1 + .15F * s.esquinas.size());
        j.avisa(Hecho.PROPIO_B, 1, null);
        return true;
    }

    /** Queda un sello en el lugar, uno a la vez, y una hoja con su contorno. Si la plomada se movía, sale girado. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        if (s.esquinas.size() < 3) return ItemStack.EMPTY;
        boolean girado = calidad < 2;
        int ley = ley(j);
        for (Lugares.Lugar l : j.lugares.de(1)) j.lugares.quita(l);
        int[] d = new int[s.esquinas.size() * 2];
        BlockPos a = s.esquinas.get(0);
        for (int i = 0; i < s.esquinas.size(); i++) {
            BlockPos b = s.esquinas.get(i);
            j.recuerda(b, 1, ley | (girado ? 8 : 0));
            d[2 * i] = b.getX() - a.getX();
            d[2 * i + 1] = b.getZ() - a.getZ();
        }
        s.esquinas.clear();
        lee(j);
        if (s.fijo != null) dibuja(j, s.fijo, AZUL);
        que.getOrCreateTag().putIntArray("esquinas", d);
        if (girado) que.getOrCreateTag().putBoolean("girado", true);
        dice(j, girado ? "girado" : "trazado");
        return que;
    }

    // ---------------------------------------------------------------- conjuros

    /** Los cuatro bloques iguales que forman una esquina cada uno, con el que mira; o nulo. */
    @Nullable
    private static List<Vec3> cuatro(Portador j) {
        if (!(j.p.pick(8, 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return null;
        BlockPos b = h.getBlockPos();
        Block x = j.mundo().getBlockState(b).getBlock();
        for (int a = 2; a <= 12; a++) for (int dx = -a; dx <= a; dx += 2 * a) {
            if (!j.mundo().getBlockState(b.offset(dx, 0, 0)).is(x)) continue;
            for (int c = 2; c <= 12; c++) for (int dz = -c; dz <= c; dz += 2 * c) {
                if (!j.mundo().getBlockState(b.offset(0, 0, dz)).is(x) || !j.mundo().getBlockState(b.offset(dx, 0, dz)).is(x)) continue;
                // Un piso entero del mismo bloque no son esquinas: al medio tiene que haber otra cosa.
                if (j.mundo().getBlockState(b.offset(dx / 2, 0, 0)).is(x) && j.mundo().getBlockState(b.offset(0, 0, dz / 2)).is(x)) continue;
                return List.of(Vec3.atBottomCenterOf(b), Vec3.atBottomCenterOf(b.offset(dx, 0, 0)), Vec3.atBottomCenterOf(b.offset(dx, 0, dz)), Vec3.atBottomCenterOf(b.offset(0, 0, dz)));
            }
        }
        return null;
    }

    private void devuelve(Portador j) {
        Suyo s = s(j);
        if (s.a == null || j.ahora() > s.lineaHasta) { s.a = null; return; }
        if (j.ahora() % 10 < 2) raya(j, s.a, s.b, AZUL);
        for (Projectile x : j.mundo().getEntitiesOfClass(Projectile.class, new AABB(s.a, s.b).inflate(1.2, 2.5, 1.2), x -> x.getOwner() != j.p && x.getDeltaMovement().lengthSqr() > .01)) {
            if (aLaRaya(s.a, s.b, x.position()) > 1.2) continue;
            x.setOwner(j.p);
            x.setDeltaMovement(x.getDeltaMovement().scale(-1.1));
            x.hurtMarked = true;
            j.gesto(G_LINEA, x.position());
            j.suena(SoundEvents.SHIELD_BLOCK, .8F, 1.5F);
        }
        if (!j.despues(2, () -> devuelve(j))) s.a = null;
    }

    /** Cuatro bloques iguales en cuadro: adentro nada se quema y nadie cae fuerte. */
    private boolean calma(Portador j, List<Vec3> e) {
        if (!j.lista(E_CIERRA, 200)) return false;
        Suyo s = s(j);
        Sello x = new Sello(e, ARDE, false, true, j.ahora() + (long) (500 * dura(j)));
        s.sello = x;
        s.puntos.clear();
        dibuja(j, x, AZUL);
        j.gesto(G_CIERRA, x.centro);
        j.suena(SoundEvents.BEACON_POWER_SELECT, .5F, 1.8F);
        rige(j, x);
        BlockPos a = BlockPos.containing(e.get(0)), b = BlockPos.containing(e.get(2));
        for (BlockPos p : BlockPos.betweenClosed(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), a.getY() + 3, Math.max(a.getZ(), b.getZ())))
            if (j.mundo().getBlockState(p).is(BlockTags.FIRE)) j.mundo().removeBlock(p, false);
        dice(j, "calma");
        return true;
    }

    /** Si ese punto cae dentro de un edicto que rige ahora. */
    private static boolean enEdicto(Portador j, Vec3 v) {
        Suyo s = s(j);
        return s.sello != null && s.sello.rige(v) || s.fijo != null && s.fijo.rige(v);
    }

    /** El Hilo es para pelear; El Sello, para el mundo. Van en las dos páginas de siempre, con su nombre interno: así nadie pierde sus pares. */
    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("linea_recta", 240, (j, fuerza) -> Senuelo.lanza(j, fuerza, v -> enEdicto(j, v)), j -> j.enemigoEnMira(16) != null),
            new Conjuro("cuatro_esquinas", 60, (j, fuerza) -> Cancilleria.sella(j, fuerza), null)
        };
    }
}
