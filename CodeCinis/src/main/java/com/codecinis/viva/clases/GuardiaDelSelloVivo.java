package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares.Lugar;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Escolta. Lleva una frontera de cuentas en el suelo, a tres pasos, y pelea caminando: a paso parejo, la frontera empuja sola.
 * Correr la corta. Su oficio es la ronda: una casa queda segura porque alguien pasó a mirar.
 */
public final class GuardiaDelSelloVivo extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final String T = "codecinis.viva.guardia_del_sello_vivo.";
    private static final int CORDIAL = 1, DESCONFIADA = 2, SIN_ALIENTO = 3;
    private static final int G_VARA = 1, G_BORDE = 2, G_PULSO = 3, G_SACA = 4, G_CONOCE = 5, G_VUELTA = 6, G_CIERRA = 7;
    private static final int E_SACA = 0, E_CONOCE = 1, E_ANUNCIA = 2, E_CASA = 3;
    /** Se guardan: la especie que ya cruzó una vez, y cuántas rondas cerró. */
    private static final int INTRUSO = 0, RONDAS = 1;
    /** Lugares: una casa rondada, y algo con candado. */
    private static final int CASA = 1, CANDADO = 2;
    private static final double RADIO = 3;

    private static final class Suyo {
        double x, z;
        int parejo;
        boolean firme, paso;
        @Nullable BlockPos puerta;
        /** En Ceniza Eterna: con quién dejó la frontera. */
        @Nullable LivingEntity con;
        long conHasta;
    }

    public GuardiaDelSelloVivo() { super(18, "guardia_del_sello_vivo"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .si(Hecho.CORRE, 9, 0, 0)
                .si(Hecho.QUIETO, -6, 0, 0)
                .si(Hecho.DUERME, -100, 0, 1)
                .crece(1, Hecho.PROPIO_B, 10)                                   // PROPIO_B: la frontera empujó a alguien al paso
                .crece(2, Hecho.PROPIO_B, 80).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 150).crece(3, Hecho.HACE, 6)
                .crece(4, Hecho.PROPIO_B, 500).crece(4, Hecho.HACE, 12)
                .oye(Hecho.RECIBE, Hecho.AMANECE, Hecho.ANOCHECE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SENALADO, Estado.QUEBRADO); }
    @Override public boolean taller(BlockState s) { return s.is(BlockTags.DOORS); }

    @Override
    public void entra(Portador j) {
        Suyo s = new Suyo();
        s.x = j.p.getX();
        s.z = j.p.getZ();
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

    private static int especie(LivingEntity q) { return EntityType.getKey(q.getType()).toString().hashCode() | 1; }

    /** Lo echa desde ese centro hacia afuera. Al que ya cruzó una vez, más fuerte. */
    private static void echa(Portador j, Vec3 centro, LivingEntity q, double fuerza) {
        Vec3 v = q.position().subtract(centro).multiply(1, 0, 1);
        // Con el paso abierto, en Corona, todos salen por delante de él.
        if (s(j).paso) v = j.p.position().add(Vec3.directionFromRotation(0, j.p.getYRot()).scale(5)).subtract(q.position()).multiply(1, 0, 1);
        v = v.lengthSqr() < .01 ? Vec3.directionFromRotation(0, j.p.getYRot()) : v.normalize();
        if (j.vivo.rango() >= 2 && especie(q) == j.vivo.propio(INTRUSO)) fuerza *= 1.5;
        fuerza *= 1 - Math.min(1, q.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (fuerza <= 0) return;
        q.setDeltaMovement(v.x * fuerza, Math.min(.35, .12 + fuerza * .2), v.z * fuerza);
        q.hurtMarked = true;
    }

    // ---------------------------------------------------------------- pelear

    /** Golpe de vara: lo corre hacia el borde, y el borde lo termina de botar. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.6);
        if (q == null) {
            suena(j, SoundEvents.PLAYER_ATTACK_WEAK, .5F, 1);
            return true;
        }
        if (!j.hiere(q, j.n("golpe", 6))) return false;
        echa(j, j.p.position(), q, .75);
        j.gesto(G_VARA, q.position());
        suena(j, SoundEvents.BAMBOO_WOOD_HIT, 1, .8F);
        if (j.vivo.animo() == SIN_ALIENTO) return true;
        j.despues(7, () -> {
            if (!q.isAlive() || q.level() != j.p.level()) return;
            double lejos = q.position().subtract(j.p.position()).horizontalDistance();
            if (lejos < RADIO - .3 || lejos > RADIO + 3) return;
            borde(j, q, j.n("borde", 2));
        });
        return true;
    }

    private static void borde(Portador j, LivingEntity q, float dano) {
        entero(j, q, dano);
        echa(j, j.p.position(), q, .6);
        j.gesto(G_BORDE, q.position());
        suena(j, SoundEvents.AMETHYST_BLOCK_HIT, 1, .7F);
    }

    /** Paso firme: la frontera se cierra. Dura mientras camine sin correr. */
    @Override
    public boolean especial(Portador j) {
        s(j).firme = true;
        suena(j, SoundEvents.SHIELD_BLOCK, .7F, .7F);
        cierra(j);
        for (LivingEntity q : j.enemigosCerca(j.p.position(), RADIO)) entero(j, q, j.n("especial", 4));
        return true;
    }

    @Override public void sostiene(Portador j, int ticks) { if (s(j).firme) cierra(j); }
    @Override public void suelta(Portador j, int ticks) { s(j).firme = false; }

    private static void cierra(Portador j) {
        if (j.p.isSprinting()) {
            s(j).firme = false;
            j.di(T + "corriste");
            return;
        }
        j.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 0, false, false, false));
        j.p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 0, false, false, false));
        for (LivingEntity q : j.enemigosCerca(j.p.position(), RADIO + .3)) echa(j, j.p.position(), q, .55);
        j.gesto(G_PULSO);
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(RADIO), q -> conocido(j, q))) j.deja(q, Estado.RESPALDADO, 60);
    }

    private static boolean conocido(Portador j, LivingEntity q) { return q != j.p && q.isAlive() && !j.enemigo(q) && (q instanceof Player || q instanceof AbstractVillager || q instanceof Animal); }

    /** Lo saca: abre la raya, lo bota y la cierra. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (q.distanceToSqr(j.p) > 30) return false;
        if (!j.lista(E_SACA, (int) j.n("saca", 70))) return no(j, "espera");
        entero(j, q, j.n("sacar", 4));
        echa(j, j.p.position(), q, 1.7);
        j.gesto(G_SACA, q.position());
        suena(j, SoundEvents.IRON_DOOR_CLOSE, .8F, 1.2F);
        return true;
    }

    /** Ya es conocido: entra y queda cubierto. En Ceniza Eterna, agachado, le deja la frontera un minuto. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (!conocido(j, q)) return false;
        if (!j.lista(E_CONOCE, 80)) return no(j, "espera");
        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
        j.deja(q, Estado.RESPALDADO, 160);
        j.anima(CORDIAL, 8);
        j.gesto(G_CONOCE, q.position());
        suena(j, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 1.2F);
        if (j.vivo.rango() >= 4 && j.p.isShiftKeyDown()) {
            s(j).con = q;
            s(j).conHasta = j.ahora() + 1200;
            j.di(T + "le_dejas");
        }
        return true;
    }

    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (taller(s) && j.p.isShiftKeyDown()) return no(j, "oficio.pide");
        return alAire(j);
    }

    /** Dice cómo va su paso. */
    @Override
    public boolean alAire(Portador j) {
        j.di(T + (j.vivo.animo() == SIN_ALIENTO ? "sin_aliento" : s(j).parejo > 0 ? "parejo" : "camina"));
        j.gesto(G_PULSO);
        suena(j, SoundEvents.AMETHYST_BLOCK_STEP, 1, 1);
        return true;
    }

    /** Dónde quedaron sus casas rondadas y sus candados. */
    @Override
    public boolean cambia(Portador j) {
        int casas = j.lugares.de(CASA).size(), candados = j.lugares.de(CANDADO).size();
        if (casas + candados == 0) return no(j, "cambia.falta");
        j.di(T + "cuida", casas, candados);
        return true;
    }

    /** Desde Corona abre un paso adelante: todos salen por ahí. */
    @Override
    public boolean ordena(Portador j) {
        if (j.vivo.rango() < 3) return no(j, "ordena.falta");
        s(j).paso = !s(j).paso;
        j.di(T + (s(j).paso ? "abre" : "cierra"));
        suena(j, s(j).paso ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, 1, 1);
        return true;
    }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(3.6) != null;
            case ORDENA -> j.vivo.rango() >= 3;
            case CAMBIA -> !j.lugares.vacio();
            case CONJURO_B -> cerradura(j.mundo().getBlockState(mirado(j)));
            case L2 -> switch (m) {
                case ENEMIGO -> { LivingEntity q = j.enemigoEnMira(16); yield q != null && q.distanceToSqr(j.p) <= 30 && j.falta(E_SACA) == 0; }
                case ALIADO -> j.falta(E_CONOCE) == 0;
                default -> true;
            };
            default -> super.puede(j, b, m);
        };
    }

    private static BlockPos mirado(Portador j) {
        HitResult h = j.p.pick(16, 1, false);
        return h instanceof BlockHitResult r && h.getType() == HitResult.Type.BLOCK ? r.getBlockPos() : BlockPos.containing(h.getLocation());
    }

    // ---------------------------------------------------------------- la frontera

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        double anduvo = Math.sqrt((j.p.getX() - s.x) * (j.p.getX() - s.x) + (j.p.getZ() - s.z) * (j.p.getZ() - s.z));
        s.x = j.p.getX();
        s.z = j.p.getZ();
        if (j.trabaja()) s.puerta = j.lugar();
        // Un segundo andando son cuatro pasos. Parejo: ni corriendo, ni parado, ni a saltos.
        boolean parejo = !j.p.isSprinting() && anduvo > 1 && anduvo < 5.6 && j.p.getVehicle() == null;
        s.parejo = parejo ? s.parejo + 1 : 0;
        if (parejo) j.vivo.necesita(-5);
        if (s.con != null && (s.conHasta <= j.ahora() || !s.con.isAlive() || s.con.level() != j.p.level())) s.con = null;
        cuida(j);
        if (s.con != null) {
            pulso(j, s.con.position(), .7);
            return;
        }
        if (j.vivo.animo() == SIN_ALIENTO) {
            if (j.lista(E_ANUNCIA, 200)) j.di(T + "sin_aliento");
            return;
        }
        if (parejo && !s.firme) pulso(j, j.p.position(), .8);
    }

    /** Cada cuatro pasos parejos la frontera da un empujón sola. */
    private static void pulso(Portador j, Vec3 centro, double fuerza) {
        int n = 0;
        for (LivingEntity q : j.enemigosCerca(centro, RADIO + 1)) {
            entero(j, q, j.n("pulso", 2));
            echa(j, centro, q, fuerza);
            n++;
        }
        if (n == 0) return;
        if (centro.distanceToSqr(j.p.position()) < .01) j.gesto(G_PULSO);
        else j.gesto(G_VUELTA, centro);
        j.anima(DESCONFIADA, 3);
        suena(j, SoundEvents.AMETHYST_BLOCK_HIT, .8F, .9F);
        j.avisa(Hecho.PROPIO_B, 1, null);
    }

    /** Las casas rondadas y los candados cercanos: empujan a quien se arrime. Como mucho tres por segundo. */
    private static void cuida(Portador j) {
        if (j.lugares.vacio() || !j.lista(E_CASA, 20)) return;
        int n = 0;
        for (Lugar x : j.lugares.todos()) {
            if (x.mundo() != j.aqui()) continue;
            // Una noche: lo que quedó de otra se olvida solo.
            if (j.ahora() / 20 - x.hora() > 1200) {
                j.lugares.quita(x);
                continue;
            }
            BlockPos b = BlockPos.of(x.pos());
            if (n >= 3 || b.distSqr(j.p.blockPosition()) > 48 * 48 || !j.mundo().isLoaded(b)) continue;
            n++;
            Vec3 c = Vec3.atBottomCenterOf(b);
            for (LivingEntity q : j.enemigosCerca(c, x.tipo() == CASA ? 5 + Math.min(3, j.vivo.propio(RONDAS) / 2) : 2)) {
                echa(j, c, q, .9);
                j.mundo().sendParticles(ParticleTypes.GLOW, q.getX(), q.getY() + 1, q.getZ(), 4, .3, .4, .3, 0);
            }
        }
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        switch (h) {
            // Quien cruzó una vez queda conocido como intruso.
            case RECIBE -> { if (con instanceof LivingEntity q && j.enemigo(q) && q.distanceToSqr(j.p) < 9) j.vivo.propio(INTRUSO, especie(q)); }
            case AMANECE -> { for (Lugar x : j.lugares.todos()) j.lugares.quita(x); }
            // De noche, la casa rondada canta bajo.
            case ANOCHECE -> { if (!j.lugares.de(CASA).isEmpty()) canta(j, .3F); }
            default -> { }
        }
    }

    private static void canta(Portador j, float volumen) {
        float[] notas = {.7F, .94F, 1.06F, 1.41F, .94F};
        for (int i = 0; i < notas.length; i++) {
            float t = notas[i];
            j.despues(2 + i * 7, () -> suena(j, SoundEvents.NOTE_BLOCK_BELL.value(), volumen, t));
        }
    }

    /** Mira hacia un animal que quedó afuera, y le deja el paso. */
    @Override
    public boolean decide(Portador j) {
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(6), q -> q instanceof Animal)) {
            j.anima(CORDIAL, 6);
            j.gesto(G_CONOCE, q.position());
            suena(j, SoundEvents.FENCE_GATE_OPEN, .6F, 1.4F);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- la ronda

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        BlockPos b = s(j).puerta != null ? s(j).puerta : mirado(j);
        if (j.mundo().getBlockState(b).getBlock() instanceof DoorBlock && j.mundo().getBlockState(b).getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) b = b.below();
        // Dos casas a la vez: la más vieja se suelta.
        while (j.lugares.de(CASA).size() >= 2) j.lugares.quita(j.lugares.de(CASA).get(0));
        j.recuerda(b, CASA, calidad);
        j.vivo.propio(RONDAS, Math.min(30000, j.vivo.propio(RONDAS) + 1));
        j.gesto(G_VUELTA, Vec3.atBottomCenterOf(b));
        canta(j, .8F);
        j.di(T + "rondada");
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- sus dos conjuros

    private static boolean cerradura(BlockState s) { return s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS) || s.is(BlockTags.FENCE_GATES) || s.getBlock() instanceof ChestBlock || s.getBlock() instanceof BarrelBlock; }

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("vuelta", 120, this::vuelta, j -> !j.enemigosCerca(j.p.position(), 5).isEmpty()),
            new Conjuro("candado", 60, this::candado, null)
        };
    }

    /** El anillo da tres vueltas, y cada una empuja más lejos. */
    private boolean vuelta(Portador j, int fuerza) {
        if (j.enemigosCerca(j.p.position(), 5).isEmpty()) return false;
        for (int i = 0; i < 3; i++) {
            int k = i;
            j.despues(1 + i * 10, () -> {
                for (LivingEntity q : j.enemigosCerca(j.p.position(), 4 + k)) {
                    entero(j, q, j.n("vuelta", 2) + fuerza);
                    echa(j, j.p.position(), q, .5 + .25 * k);
                }
                j.gesto(G_VUELTA, j.p.position());
                suena(j, SoundEvents.CHAIN_PLACE, 1, .7F + .2F * k);
            });
        }
        return true;
    }

    /** Una puerta o un cofre: esta noche ningún monstruo se le arrima. */
    private boolean candado(Portador j, int fuerza) {
        BlockPos b = mirado(j);
        if (!cerradura(j.mundo().getBlockState(b))) return false;
        while (j.lugares.de(CANDADO).size() >= 4) j.lugares.quita(j.lugares.de(CANDADO).get(0));
        if (!j.recuerda(b, CANDADO, fuerza)) return false;
        j.gesto(G_CIERRA, Vec3.atBottomCenterOf(b));
        j.mundo().sendParticles(ParticleTypes.GLOW, b.getX() + .5, b.getY() + .8, b.getZ() + .5, 14, .5, .5, .5, 0);
        suena(j, SoundEvents.IRON_TRAPDOOR_CLOSE, 1, .7F);
        j.di(T + "cerrado");
        return true;
    }
}
