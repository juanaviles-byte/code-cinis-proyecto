package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Acude. Corre con la lanza abajo, y mientras más lejos parte, más fuerte llega. Cruza hasta quien está en apuros y lo cubre. Si
 * pelea solo, planta el pendón: volver a él también es llegar. Su oficio son los caminos que él mismo corrió.
 */
public final class CaballeroDelAlba extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final String T = "codecinis.viva.caballero_del_alba.";
    private static final int INQUIETO = 1, DESPLEGADO = 2, DE_LUTO = 3;
    private static final int G_ESTOCA = 1, G_CARRERA = 2, G_CUBRE = 3, G_GANCHO = 4, G_PLANTA = 5, G_ONDEA = 6, G_LUZ = 7;
    private static final int E_ACUDE = 0, E_GANCHO = 1, E_BUSCA = 2, E_ANUNCIA = 3;
    /** Se guardan: a cuántos alcanzó y a cuántos no. */
    private static final int SALVADOS = 0, PERDIDOS = 1;
    private static final int PUNTOS = 48;
    private static final DustParticleOptions ORO = new DustParticleOptions(new Vector3f(1, .82F, .38F), 1.2F);

    private static final class Suyo {
        /** Dónde está plantado el pendón, y hasta cuándo. */
        @Nullable Vec3 pendon;
        long hasta, embistio = -1000;
        @Nullable LivingEntity apuro;
        /** La carrera en curso. */
        @Nullable Vec3 parte;
        final List<LivingEntity> tocados = new ArrayList<>();
        /** El camino que está corriendo, y el que ya quedó. */
        final List<BlockPos> corre = new ArrayList<>();
        long[] camino = new long[0];
        int mundo;
    }

    public CaballeroDelAlba() { super(15, "caballero_del_alba"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .si(Hecho.DUERME, -100, 0, 1)
                .crece(1, Hecho.PROPIO_B, 5)                                    // PROPIO_B: llegó a tiempo
                .crece(2, Hecho.PROPIO_B, 35).crece(2, Hecho.HACE, 1)
                .crece(3, Hecho.PROPIO_B, 100).crece(3, Hecho.HACE, 3)
                .crece(4, Hecho.PROPIO_B, 220).crece(4, Hecho.HACE, 6)
                .oye(Hecho.CORRE, Hecho.AMANECE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.QUEBRADO, Estado.RESPALDADO); }
    @Override public boolean taller(BlockState s) { return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND); }

    @Override
    public void entra(Portador j) {
        Suyo s = new Suyo();
        s.camino = j.aparte().getLongArray("camino");
        s.mundo = j.aparte().getInt("mundo");
        j.suyo = s;
    }
    @Override public void sale(Portador j) { j.suyo = null; }
    @Override public void muda(Portador j) { entra(j); }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** Un golpe que no es el toque: entra entero, aunque el toque haya sido hace nada. */
    private static boolean entero(Portador j, LivingEntity q, float dano) { q.invulnerableTime = 0; return j.hiere(q, dano); }

    /** Nunca suena dos veces igual: el tono se mueve un poco. */
    private static void suena(Portador j, SoundEvent que, float volumen, float tono) { j.suena(que, volumen, tono * (.94F + .12F * j.p.getRandom().nextFloat())); }

    /** No se pudo, y ya dijo por qué. Con {@code false}, en cambio, lo dice la base. */
    private static boolean no(Portador j, String que) {
        j.di(T + que);
        j.brazo();
        suena(j, SoundEvents.DISPENSER_FAIL, .35F, 1.5F);
        return true;
    }

    /** A quien se puede ir a ayudar. */
    private static boolean amigo(Portador j, @Nullable LivingEntity q) {
        return q != null && q != j.p && q.isAlive() && !j.enemigo(q) && (q instanceof Player x && !x.isSpectator() || q instanceof AbstractVillager || q instanceof Animal || q instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    private static boolean pendon(Portador j) { return s(j).pendon != null && s(j).hasta > j.ahora(); }

    // ---------------------------------------------------------------- pelear

    /** Estocada larga: mantiene a distancia. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(4.6);
        if (q == null) {
            suena(j, SoundEvents.PLAYER_ATTACK_WEAK, .5F, .9F);
            return true;
        }
        if (!j.hiere(q, j.n("golpe", 6))) return false;
        Vec3 f = j.p.getForward();
        q.knockback(.45, -f.x, -f.z);
        j.gesto(G_ESTOCA, q.position());
        suena(j, SoundEvents.TRIDENT_HIT, .8F, 1.2F);
        return true;
    }

    /** Carrera con la lanza abajo. */
    @Override
    public boolean especial(Portador j) {
        corre(j, 4, j.n("especial", 7));
        return true;
    }

    /** Cuatro empujones de cuatro ticks: puede doblar un poco, no frenar. */
    private void corre(Portador j, int empujones, float dano) {
        Suyo s = s(j);
        s.parte = j.p.position();
        s.tocados.clear();
        s.embistio = j.ahora();
        if (j.vivo.rango() >= 2) j.p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        j.anima(DESPLEGADO, 4);
        j.gesto(G_CARRERA);
        suena(j, SoundEvents.TRIDENT_RIPTIDE_1, .7F, 1.2F);
        empuja(j, s, empujones * 2, dano);
    }

    private void empuja(Portador j, Suyo s, int quedan, float dano) {
        if (j.suyo != s || s.parte == null) return;
        Vec3 f = Vec3.directionFromRotation(0, j.p.getYRot());
        if (quedan % 2 == 0 && quedan > 0) {
            var lleva = j.p.getVehicle() != null ? j.p.getVehicle() : j.p;
            lleva.setDeltaMovement(f.x * 1.15, Math.max(-.1, lleva.getDeltaMovement().y), f.z * 1.15);
            lleva.hurtMarked = true;
        }
        double lejos = j.p.position().subtract(s.parte).horizontalDistance();
        for (LivingEntity q : j.enemigosCerca(j.p.position().add(f), 1.4)) {
            if (s.tocados.contains(q)) continue;
            s.tocados.add(q);
            entero(j, q, dano + (float) Math.min(8, lejos * .8));
            Vec3 lado = q.position().subtract(j.p.position()).normalize();
            q.push(lado.x * .7 + f.x * .5, .25, lado.z * .7 + f.z * .5);
            q.hurtMarked = true;
            j.gesto(G_ESTOCA, q.position());
            suena(j, SoundEvents.TRIDENT_HIT, 1, .8F);
        }
        j.mundo().sendParticles(ORO, j.p.getX(), j.p.getY() + .15, j.p.getZ(), 4, .25, .05, .25, 0);
        if (quedan > 0) j.despues(2, () -> empuja(j, s, quedan - 1, dano));
        else s.parte = null;
    }

    /** Lo engancha con el pendón y lo tira detrás de él, lejos de los suyos. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (q.distanceToSqr(j.p) > 81) return false;
        if (!j.lista(E_GANCHO, (int) j.n("gancho", 80))) return no(j, "espera");
        Vec3 v = j.p.position().subtract(q.position()).multiply(1, 0, 1);
        double suelto = 1 - Math.min(1, q.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
        v = v.normalize().scale((.5 + v.length() * .22) * suelto);
        q.setDeltaMovement(v.x, .38 * suelto, v.z);
        q.hurtMarked = true;
        if (q instanceof net.minecraft.world.entity.Mob m) m.setTarget(j.p);
        j.gesto(G_GANCHO, q.position());
        suena(j, SoundEvents.FISHING_BOBBER_RETRIEVE, 1, .7F);
        return true;
    }

    @Override public boolean alAliado(Portador j, LivingEntity q) { return acude(j, q); }

    /** Cruza hasta él y lo cubre. */
    private boolean acude(Portador j, LivingEntity q) {
        if (!amigo(j, q)) return false;
        if (!j.lista(E_ACUDE, (int) j.n("acude", 80))) return no(j, "espera");
        boolean mal = q.getHealth() < q.getMaxHealth() || q == s(j).apuro;
        Vec3 desde = j.p.position();
        // En Corona, agachado, cambia de lugar con él, si hay espacio para los dos.
        if (j.vivo.rango() >= 3 && j.p.isShiftKeyDown() && cabe(j, j.p, q.position()) && cabe(j, q, desde)) {
            Vec3 alla = q.position();
            q.teleportTo(desde.x, desde.y, desde.z);
            j.p.teleportTo(alla.x, alla.y, alla.z);
        } else if (q.distanceToSqr(j.p) > 4 && !llega(j, q.position())) return no(j, "sin_lugar");
        cubre(j, q, mal);
        return true;
    }

    private void cubre(Portador j, LivingEntity q, boolean mal) {
        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
        if (mal) j.cura(q, 4);
        j.deja(q, Estado.RESPALDADO, 160);
        for (LivingEntity e : j.enemigosCerca(q.position(), 3)) {
            Vec3 v = e.position().subtract(q.position()).multiply(1, 0, 1).normalize();
            e.push(v.x * .8, .25, v.z * .8);
            e.hurtMarked = true;
            // En Ceniza Eterna, quienes ya salvó prestan un golpe de luz.
            if (j.vivo.rango() >= 4) entero(j, e, Math.min(6, j.vivo.propio(SALVADOS)) * j.n("prestado", 1.5F));
        }
        j.gesto(G_CUBRE, q.position());
        suena(j, SoundEvents.ARMOR_EQUIP_IRON, 1, 1);
        if (!mal) return;
        s(j).apuro = null;
        j.vivo.propio(SALVADOS, Math.min(30000, j.vivo.propio(SALVADOS) + 1));
        j.vivo.necesita(-100);
        j.anima(DESPLEGADO, 5);
        j.di(T + "llegaste");
        j.avisa(Hecho.PROPIO_B, 1, q);
    }

    private static boolean cabe(Portador j, LivingEntity quien, Vec3 a) { return j.mundo().noCollision(quien, quien.getBoundingBox().move(a.subtract(quien.position())).deflate(.05)); }

    /** Queda al lado, del lado por donde venía. */
    private static boolean llega(Portador j, Vec3 a) {
        Vec3 v = j.p.position().subtract(a).multiply(1, 0, 1).normalize();
        for (float g : new float[] {0, 90, -90, 180}) {
            Vec3 b = a.add(v.yRot(g * (float) Math.PI / 180).scale(1.3));
            for (double y : new double[] {0, 1, -1}) {
                Vec3 c = b.add(0, y, 0);
                if (!cabe(j, j.p, c) || y <= 0 && j.mundo().getBlockState(BlockPos.containing(c.x, c.y - .5, c.z)).getCollisionShape(j.mundo(), BlockPos.containing(c.x, c.y - .5, c.z)).isEmpty()) continue;
                for (int i = 1; i < 8; i++) {
                    Vec3 k = j.p.position().lerp(c, i / 8.);
                    j.mundo().sendParticles(ORO, k.x, k.y + .4, k.z, 2, .1, .2, .1, 0);
                }
                j.p.teleportTo(c.x, c.y, c.z);
                j.p.fallDistance = 0;
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- el pendón

    /** Lo planta: ese lugar también es alguien a quien llegar. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (cara != Direction.UP) return false;
        Suyo x = s(j);
        x.pendon = Vec3.atBottomCenterOf(b.above());
        x.hasta = j.ahora() + 1200;
        j.gesto(G_PLANTA, x.pendon);
        suena(j, SoundEvents.WOOD_PLACE, 1, .8F);
        j.di(T + "plantado");
        return true;
    }

    /** Una vez por segundo mientras esté plantado, y no más de un minuto. */
    private void flamea(Portador j, Suyo s) {
        if (s.pendon == null) return;
        if (s.hasta <= j.ahora()) {
            s.pendon = null;
            return;
        }
        for (int i = 0; i < 5; i++) j.mundo().sendParticles(ORO, s.pendon.x, s.pendon.y + .3 + i * .4, s.pendon.z, 1, .02, .05, .02, 0);
    }

    /** Mira lejos: si ve a alguien, acude. Si no, vuelve a su pendón. */
    @Override
    public boolean alAire(Portador j) {
        if (j.mira(alcance(j)) instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity q && amigo(j, q)) return acude(j, q);
        LivingEntity a = s(j).apuro;
        if (a != null && a.isAlive() && a.level() == j.p.level() && a.distanceToSqr(j.p) < alcance(j) * alcance(j) && j.p.hasLineOfSight(a)) return acude(j, a);
        if (!pendon(j)) return false;
        Suyo s = s(j);
        if (s.pendon.distanceToSqr(j.p.position()) > 32 * 32) return no(j, "pendon_lejos");
        if (!j.lista(E_ACUDE, (int) j.n("acude", 80))) return no(j, "espera");
        if (!llega(j, s.pendon)) return no(j, "sin_lugar");
        j.gesto(G_CUBRE, s.pendon);
        suena(j, SoundEvents.ARMOR_EQUIP_IRON, 1, 1.2F);
        // Volver a tiempo, después de embestir, lo cubre a él.
        if (j.ahora() - s.embistio > 200) return true;
        s.embistio = -1000;
        j.p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0));
        j.di(T + "a_tiempo");
        if (!s.tocados.isEmpty()) j.avisa(Hecho.PROPIO_B, 1, null);
        s.tocados.clear();
        return true;
    }

    /** Desde Fragua, mientras peor está el otro, más lejos llega. */
    private static double alcance(Portador j) {
        LivingEntity a = s(j).apuro;
        return j.vivo.rango() >= 2 && a != null && a.getHealth() < a.getMaxHealth() / 2 ? 24 : 16;
    }

    /** Recoge el pendón. */
    @Override
    public boolean cambia(Portador j) {
        if (!pendon(j)) return no(j, "cambia.falta");
        s(j).pendon = null;
        suena(j, SoundEvents.WOOD_BREAK, .7F, 1.3F);
        return true;
    }

    /** Dice cuántos alcanzó y cuántos no. */
    @Override
    public boolean ordena(Portador j) {
        j.di(T + "cuenta", j.vivo.propio(SALVADOS), j.vivo.propio(PERDIDOS));
        return true;
    }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        if (b == Boton.GOLPE) return j.enemigoEnMira(4.6) != null;
        if (b == Boton.CAMBIA) return pendon(j);
        if (b == Boton.CONJURO_B) return montura(j) != null;
        if (b != Boton.L2) return super.puede(j, b, m);
        return switch (m) {
            case ENEMIGO -> { LivingEntity q = j.enemigoEnMira(16); yield q != null && q.distanceToSqr(j.p) <= 81 && j.falta(E_GANCHO) == 0; }
            case ALIADO -> j.falta(E_ACUDE) == 0;
            case BLOQUE -> true;
            case AIRE -> j.falta(E_ACUDE) == 0 && (pendon(j) || s(j).apuro != null || j.mira(alcance(j)) instanceof EntityHitResult);
        };
    }

    // ---------------------------------------------------------------- vivir

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        if (j.trabaja()) apunta(j, s);
        else if (!s.corre.isEmpty()) s.corre.clear();
        camina(j, s);
        flamea(j, s);
        if (s.apuro != null) {
            if (s.apuro.isDeadOrDying()) {
                // No alcanzó.
                s.apuro = null;
                j.vivo.propio(PERDIDOS, Math.min(30000, j.vivo.propio(PERDIDOS) + 1));
                j.vivo.necesita(100);
                j.anima(DE_LUTO, 120);
                suena(j, SoundEvents.BELL_RESONATE, .7F, .5F);
                j.di(T + "no_alcanzaste");
            } else if (s.apuro.isRemoved() || s.apuro.level() != j.p.level() || s.apuro.getHealth() >= s.apuro.getMaxHealth() || s.apuro.distanceToSqr(j.p) > 40 * 40) s.apuro = null;
        }
        if (!j.lista(E_BUSCA, 40)) return;
        LivingEntity peor = s.apuro;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(16, 8, 16), q -> q.getLastDamageSource() != null && amigo(j, q) && q.getHealth() < q.getMaxHealth())) {
            // Solo quien está recibiendo daño ahora, y no de él.
            if (q.getLastDamageSource().getEntity() == j.p) continue;
            if (peor == null || q.getHealth() / q.getMaxHealth() < peor.getHealth() / peor.getMaxHealth()) peor = q;
        }
        if (peor == null) return;
        s.apuro = peor;
        if (j.vivo.animo() != DE_LUTO) j.anima(INQUIETO, 4);
        if (!j.lista(E_ANUNCIA, 160)) return;
        ondea(j, peor.position());
        j.di(T + "apuro", peor.getDisplayName(), (int) peor.distanceTo(j.p));
    }

    /** El pendón se estira hacia allá, sin viento. */
    private static void ondea(Portador j, Vec3 a) {
        Vec3 o = j.p.position().add(0, 1, 0), v = a.add(0, 1, 0).subtract(o).normalize();
        for (int i = 2; i < 8; i++) j.mundo().sendParticles(j.p, ORO, true, o.x + v.x * i * .5, o.y + v.y * i * .5, o.z + v.z * i * .5, 1, .02, .02, .02, 0);
        j.gesto(G_ONDEA);
        suena(j, SoundEvents.WOOL_PLACE, 1, 1.5F);
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h == Hecho.CORRE && cuanto >= 2 && j.vivo.animo() == 0) j.anima(DESPLEGADO, 2);
        if (h == Hecho.AMANECE && s(j).camino.length > 0 && s(j).mundo == j.aqui()) {
            // Con el primer sol, el camino se pone dorado un momento.
            for (int vez = 0; vez < 5; vez++) j.despues(1 + vez * 20, () -> {
                for (long l : s(j).camino) {
                    BlockPos b = BlockPos.of(l);
                    if (b.distSqr(j.p.blockPosition()) < 64 * 64) j.mundo().sendParticles(j.p, ORO, true, b.getX() + .5, b.getY() + .2, b.getZ() + .5, 5, .9, .05, .9, 0);
                }
            });
        }
    }

    @Override
    public boolean decide(Portador j) {
        LivingEntity a = s(j).apuro;
        if (a == null) return false;
        ondea(j, a.position());
        return true;
    }

    // ---------------------------------------------------------------- hacer caminos

    /** Mientras trabaja, anota por dónde va: un punto cada cuatro bloques. */
    private static void apunta(Portador j, Suyo s) {
        BlockPos b = j.p.blockPosition();
        if (s.corre.size() >= PUNTOS) return;
        for (BlockPos k : s.corre) if (k.distSqr(b) < 14) return;
        s.corre.add(b.immutable());
        j.mundo().sendParticles(ORO, b.getX() + .5, b.getY() + .1, b.getZ() + .5, 3, .3, .02, .3, 0);
    }

    /** Por su camino, él y su montura van más rápido. */
    private static void camina(Portador j, Suyo s) {
        if (s.camino.length == 0 || s.mundo != j.aqui()) return;
        BlockPos b = j.p.blockPosition();
        for (long l : s.camino) {
            // La misma medida con que se anota: si no, quedaban pedazos del camino sin punto cerca.
            if (BlockPos.of(l).distSqr(b) >= 14) continue;
            MobEffectInstance e = new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, true, false, true);
            j.p.addEffect(e);
            if (j.p.getVehicle() instanceof LivingEntity v) v.addEffect(new MobEffectInstance(e));
            return;
        }
    }

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        s.camino = s.corre.stream().mapToLong(BlockPos::asLong).toArray();
        s.mundo = j.aqui();
        s.corre.clear();
        j.aparte().putLongArray("camino", s.camino);
        j.aparte().putInt("mundo", s.mundo);
        j.gesto(G_PLANTA, j.p.position());
        j.di(T + "camino", s.camino.length * 4);
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- sus dos conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("carrera_de_luz", 140, this::carrera, null),
            new Conjuro("relevo", 100, this::relevo, null)
        };
    }

    /** La embestida deja una huella: los suyos que la pisen quedan amparados. */
    private boolean carrera(Portador j, int fuerza) {
        Suyo s = s(j);
        List<Vec3> huella = new ArrayList<>();
        corre(j, 5, j.n("carrera", 5) + 2 * fuerza);
        for (int i = 0; i < 5; i++) j.despues(1 + i * 5, () -> huella.add(j.p.position()));
        for (int i = 1; i <= 5 + fuerza; i++) j.despues(20 + i * 20, () -> {
            if (huella.isEmpty() || j.suyo != s) return;
            AABB todo = new AABB(huella.get(0), huella.get(0));
            for (Vec3 v : huella) {
                todo = todo.minmax(new AABB(v, v));
                j.mundo().sendParticles(ORO, v.x, v.y + .1, v.z, 6, .6, .03, .6, 0);
            }
            for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, todo.inflate(2), q -> q == j.p || amigo(j, q))) {
                boolean pisa = false;
                for (Vec3 v : huella) pisa |= v.distanceToSqr(q.position()) < 5;
                if (!pisa) continue;
                q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
                q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
            }
        });
        return true;
    }

    /** Un animal o un compañero: el que monta, el que mira, o nadie. */
    @Nullable
    private static LivingEntity montura(Portador j) {
        if (j.p.getVehicle() instanceof LivingEntity v) return v;
        return j.mira(16) instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity q && amigo(j, q) ? q : null;
    }

    /** Le quita el cansancio. */
    private boolean relevo(Portador j, int fuerza) {
        LivingEntity q = montura(j);
        if (q == null) return false;
        j.cura(q, 3 + 2 * fuerza);
        q.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        q.removeEffect(MobEffects.WEAKNESS);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400 + 200 * fuerza, 1));
        j.gesto(G_LUZ, q.position());
        j.mundo().sendParticles(ParticleTypes.HAPPY_VILLAGER, q.getX(), q.getY() + .8, q.getZ(), 10, .5, .4, .5, 0);
        suena(j, SoundEvents.HORSE_BREATHE, 1, 1.1F);
        return true;
    }
}
