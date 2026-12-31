package com.codecinis.viva.clases;

import com.codecinis.CodeCinis;
import com.codecinis.alchemy.PressureFlaskItem;
import com.codecinis.core.viva.Hecho;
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
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * El matraz trabaja con lo que a él le pasa: pegar lo agita, el sol lo apura, la cueva lo frena. El Matraz de Presión en la mano
 * sigue igual que siempre, con su carga y su estallido; esto es lo que se le suma con la mano libre.
 *
 * <p>Modo: 0 lanza presión, 1 lanza la fórmula. La necesidad es cuánto falta para que silbe. Guarda: 0 las dos sustancias del
 * fermento, más uno, de a cuatro bits; 1 cuánto ha trabajado, de 0 a 1200; 2 la madre, más uno; 3 la fórmula lista, más uno, y los
 * tiros que le quedan.
 */
public final class GranAlquimista extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int TRABAJA = 1, TURBIO = 2, SILBA = 3;
    private static final int LOTE = 0, VAN = 1, MADRE = 2, FORMULA = 3;
    /** El fermento está justo entre estos dos; antes sale flojo y después estalla. */
    static final int JUSTO = 850, PASADO = 1050, ESTALLA = 1200;
    private static final int E_LANZA = 0, E_DA = 1;
    private static final int G_AGITA = 1, G_CHORRO = 2, G_CAE = 3, G_DESTAPA = 4, G_BURBUJA = 5, G_NUBE = 6, G_ESTALLA = 7;
    private static final Item[] SUSTANCIA = {Items.SUGAR, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.GUNPOWDER, Items.SLIME_BALL, Items.SPIDER_EYE, Items.HONEY_BOTTLE, Items.KELP, Items.SNOWBALL, Items.CHARCOAL, Items.BONE_MEAL, Items.BROWN_MUSHROOM};

    private static final class Suyo {
        float presion;
        boolean destapa;
        long tapon;
        // En su oficio: lo que lleva en la mano en cada paso.
        int a = -1, b = -1;
    }

    public GranAlquimista() { super(2, "gran_alquimista"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_A, 5).crece(1, Hecho.HACE, 1)
                .crece(2, Hecho.PROPIO_A, 30).crece(2, Hecho.PROPIO_B, 3)
                .crece(3, Hecho.VENCE, 110).crece(3, Hecho.PROPIO_B, 8)
                .crece(4, Hecho.PROPIO_A, 200).crece(4, Hecho.PROPIO_B, 20)
                .oye(Hecho.GOLPEA, Hecho.RECIBE, Hecho.CAE, Hecho.CORRE, Hecho.MUERE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SUJETO, Estado.DISTRAIDO); }
    @Override public int modos() { return 2; }
    @Override public boolean taller(BlockState s) { return s.is(CodeCinis.PEDESTAL.get()); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); alDia(j); }
    @Override public void sale(Portador j) { j.suyo = new Suyo(); }
    @Override public void muda(Portador j) { j.suyo = new Suyo(); alDia(j); }
    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- la presión y el fermento

    private static boolean fermenta(Portador j) { return j.vivo.propio(LOTE) != 0; }
    private static int formula(Portador j) { return (j.vivo.propio(FORMULA) & 15) - 1; }
    private static int tiros(Portador j) { return j.vivo.propio(FORMULA) >> 4; }

    /** Lo que se nota: manda lo que esté más cerca de estallar. */
    private static void alDia(Portador j) {
        int f = fermenta(j) ? j.vivo.propio(VAN) * 100 / ESTALLA : 0;
        j.vivo.necesita(Math.min(99, Math.max((int) (s(j).presion * .95F), f)) - j.vivo.necesidad());
    }

    /** Sube la presión. Al pasarse, estalla en la mano, como siempre. */
    private void agita(Portador j, float n) {
        Suyo s = s(j);
        s.presion = Math.max(0, s.presion + n);
        if (fermenta(j) && n > 0) j.vivo.propio(VAN, j.vivo.propio(VAN) + (int) (n / 2));
        if (s.presion > 100) {
            s.presion = 0;
            j.gesto(G_ESTALLA, j.p.position());
            j.despues(1, () -> PressureFlaskItem.burst(j.mundo(), j.p, false));
            dice(j, "estallo");
        }
        alDia(j);
    }

    /** Cuánto trabaja por segundo: el sol apura, la cueva frena, el frío casi lo duerme. */
    private static float paso(Portador j) {
        BlockPos b = j.p.blockPosition();
        float calor = j.mundo().getBiome(b).value().getBaseTemperature();
        float n = j.mundo().canSeeSky(b.above()) ? j.mundo().isDay() ? 3.2F : 2 : 1.4F;
        return n * (calor > 1.4F ? 1.4F : calor < .2F ? .5F : 1);
    }

    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    // ---------------------------------------------------------------- pelea

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        Suyo s = s(j);
        if (j.trabaja()) ve(j);
        return switch (b) {
            case ESPECIAL -> s.presion >= 10 || fermenta(j);
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_LANZA) == 0 && (j.vivo.modo() == 1 && tiros(j) > 0 || s.presion >= 15);
                case ALIADO -> tiros(j) > 0 && j.falta(E_DA) == 0;
                default -> true;
            };
            case CAMBIA -> tiros(j) > 0 || j.vivo.modo() == 1;
            case ORDENA -> s.presion > 0;
            case CONJURO_B -> fuente(j) != 0;
            default -> super.puede(j, b, m);
        };
    }

    /** Golpe con el culo del matraz: pega poco, pero agita. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.2);
        if (q == null) return j.enemigoEnMira(7) == null || falta(j, "cerca");
        j.hiere(q, j.n("golpe", 5));
        j.gesto(G_AGITA);
        j.suena(SoundEvents.GLASS_HIT, 1, .7F + s(j).presion / 120);
        // Con la mano libre también cuenta el aviso de haber pegado: allí se agita.
        return true;
    }

    /** Afloja el corcho hacia adelante: un chorro que empuja y baja la presión. Si hay fermento, lo destapa al soltar. */
    @Override
    public boolean especial(Portador j) {
        Suyo s = s(j);
        if (fermenta(j)) {
            s.destapa = true;
            j.gesto(G_DESTAPA);
            j.suena(SoundEvents.FIRE_EXTINGUISH, .3F, 1.8F);
            dice(j, "aflojas");
            return true;
        }
        if (s.presion < 10) return falta(j, "presion");
        float fuerza = s.presion / 100;
        Vec3 v = Vec3.directionFromRotation(0, j.p.getYRot()), en = j.p.position().add(v.scale(2.4));
        j.gesto(G_CHORRO);
        j.suena(SoundEvents.FIRE_EXTINGUISH, .9F, 1.2F);
        for (int i = 1; i <= 8; i++) j.mundo().sendParticles(ParticleTypes.CLOUD, j.p.getX() + v.x * i * .5, j.p.getY() + 1.1, j.p.getZ() + v.z * i * .5, 2, .1 * i / 2, .1, .1 * i / 2, .01);
        for (LivingEntity q : j.enemigosCerca(en, 2)) {
            ya(j, q, j.n("especial", 5) * (.5F + fuerza));
            q.push(v.x * (.6 + fuerza), .2, v.z * (.6 + fuerza));
            q.hurtMarked = true;
            j.deja(q, Estado.IMPREGNADO, 100);
        }
        s.presion *= .4F;
        alDia(j);
        return true;
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        if (s(j).destapa && ticks % 10 < 5) { j.gesto(G_DESTAPA); j.suena(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, .7F, .6F + j.vivo.propio(VAN) / 900F); }
    }

    @Override
    public void suelta(Portador j, int ticks) {
        if (!s(j).destapa) return;
        s(j).destapa = false;
        if (ticks < 16) { dice(j, "corcho"); return; }
        abre(j);
    }

    /** Destapa: antes sale flojo, justo sale la fórmula entera, y muy cerca de estallar queda además la madre. */
    private void abre(Portador j) {
        int van = j.vivo.propio(VAN), a = (j.vivo.propio(LOTE) & 15) - 1, b = (j.vivo.propio(LOTE) >> 4 & 15) - 1;
        j.vivo.propio(LOTE, 0);
        j.vivo.propio(VAN, 0);
        int f = formula(((net.minecraft.server.level.ServerLevel) j.p.server.overworld()).getSeed(), a, b);
        // La madre completa una mezcla floja, con lo que ella recuerda.
        boolean madre = van < JUSTO && j.vivo.rango() >= 2 && j.vivo.propio(MADRE) > 0;
        if (madre) f = j.vivo.propio(MADRE) - 1;
        int tiros = van >= JUSTO || madre ? 4 : van >= JUSTO / 2 ? 2 : 1;
        j.vivo.propio(FORMULA, f + 1 | tiros << 4);
        j.vivo.modo(1);
        if (van > PASADO && j.vivo.propio(MADRE) == 0) {
            j.vivo.propio(MADRE, f + 1);
            j.despues(40, () -> dice(j, "madre"));
        }
        j.gesto(G_BURBUJA);
        j.suena(SoundEvents.BOTTLE_FILL, 1, 1);
        j.suena(van >= JUSTO ? SoundEvents.PLAYER_LEVELUP : SoundEvents.BREWING_STAND_BREW, .7F, 1.2F);
        dice(j, "formula." + f, tiros);
        if (van >= JUSTO) j.avisa(Hecho.PROPIO_B, 1, null);
        alDia(j);
    }

    /** Doce fórmulas, repartidas distinto en cada mundo. Da lo mismo el orden de las sustancias. */
    static int formula(long semilla, int a, int b) {
        long x = semilla ^ (Math.min(a, b) + 1L) * 0x9E3779B97F4A7C15L ^ (Math.max(a, b) + 1L) * 0xC2B2AE3D27D4EB4FL;
        x = (x ^ x >>> 30) * 0xBF58476D1CE4E5B9L;
        return (int) Long.remainderUnsigned(x ^ x >>> 27, 12);
    }

    /** Lanza: la presión que juntó o, si eligió la fórmula, un tiro de ella. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo s = s(j);
        boolean f = j.vivo.modo() == 1 && tiros(j) > 0;
        if (!f && s.presion < 15) return falta(j, "agitar");
        if (!j.lista(E_LANZA, 20)) return false;
        Vec3 a = j.p.getEyePosition().subtract(0, .3, 0), b = q.position();
        for (int i = 1; i <= 8; i++) {
            double k = i / 8.0;
            Vec3 v = a.lerp(b, k).add(0, 1.4 * Math.sin(k * Math.PI), 0);
            j.mundo().sendParticles(f ? ParticleTypes.EFFECT : ParticleTypes.CLOUD, v.x, v.y, v.z, 1, 0, 0, 0, 0);
        }
        j.suena(SoundEvents.SPLASH_POTION_THROW, .8F, .7F);
        if (f) {
            int cual = formula(j), quedan = tiros(j) - 1;
            j.vivo.propio(FORMULA, quedan == 0 ? 0 : cual + 1 | quedan << 4);
            if (quedan == 0) j.vivo.modo(0);
            j.despues(6, () -> cae(j, q.isAlive() ? q.position() : b, cual));
            return true;
        }
        float fuerza = s.presion / 100;
        s.presion = 0;
        alDia(j);
        j.despues(6, () -> {
            Vec3 en = q.isAlive() ? q.position() : b;
            j.gesto(G_CAE, en);
            j.suena(SoundEvents.GLASS_BREAK, .8F, .9F);
            for (LivingEntity x : j.enemigosCerca(en, 1.5 + 1.5 * fuerza)) {
                // Al rojo, pega el doble.
                ya(j, x, j.n("lanza", 6) * (.3F + fuerza) * (fuerza > .85F ? 1.5F : 1));
                Vec3 v = x.position().subtract(en).multiply(1, 0, 1).normalize();
                x.push(v.x * .5, .2, v.z * .5);
                x.hurtMarked = true;
                j.deja(x, Estado.IMPREGNADO, 120);
            }
            j.mundo().sendParticles(ParticleTypes.CLOUD, en.x, en.y + .3, en.z, 8 + (int) (14 * fuerza), .8, .2, .8, .04);
            if (fuerza > .85F) dice(j, "al_rojo");
            j.avisa(Hecho.PROPIO_A, 1, null);
        });
        return true;
    }

    /** La fórmula hecha nube: siete hieren o estorban, y cinco además sirven a los suyos. */
    private void cae(Portador j, Vec3 en, int f) {
        SimpleParticleType[] c = {ParticleTypes.ITEM_SNOWBALL, ParticleTypes.SNEEZE, ParticleTypes.FLAME, ParticleTypes.END_ROD, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.CRIT, ParticleTypes.POOF, ParticleTypes.ASH, ParticleTypes.SQUID_INK, ParticleTypes.ITEM_SLIME, ParticleTypes.WAX_ON, ParticleTypes.ELECTRIC_SPARK};
        j.gesto(G_NUBE, en);
        j.mundo().sendParticles(c[f], en.x, en.y + .6, en.z, 40, 1.4, .5, 1.4, .03);
        j.suena(SoundEvents.GLASS_BREAK, .8F, 1);
        float d = j.n("formula", 6);
        for (LivingEntity q : j.enemigosCerca(en, 3)) {
            Vec3 v = q.position().subtract(en).multiply(1, 0, 1).normalize();
            switch (f) {
                case 0 -> { ya(j, q, d * .6F); da(q, MobEffects.MOVEMENT_SLOWDOWN, 120, 3); }
                case 1 -> { ya(j, q, d * .4F); da(q, MobEffects.POISON, 100, 1); da(q, MobEffects.WITHER, 60, 0); }
                case 2 -> { ya(j, q, d * .6F); q.setSecondsOnFire(6); }
                case 3 -> { ya(j, q, d * .5F); da(q, MobEffects.LEVITATION, 40, 1); }
                case 6 -> { ya(j, q, d); q.push(v.x * 1.4, .4, v.z * 1.4); q.hurtMarked = true; }
                case 7 -> { ya(j, q, d * .6F); da(q, MobEffects.WEAKNESS, 160, 1); }
                case 8 -> { ya(j, q, d * .5F); da(q, MobEffects.BLINDNESS, 120, 0); if (q instanceof Mob m && q.getMaxHealth() < 100) m.setTarget(null); }
                case 9 -> { ya(j, q, d * .7F); q.push(-v.x * .7, .1, -v.z * .7); q.hurtMarked = true; da(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 2); }
                case 11 -> { ya(j, q, d * 1.2F); da(q, MobEffects.GLOWING, 100, 0); }
                default -> ya(j, q, d * .5F);
            }
            j.deja(q, Estado.IMPREGNADO, 120);
        }
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, new AABB(en, en).inflate(3), q -> q.isAlive() && (q instanceof Player || q instanceof Animal) && !j.enemigo(q))) alivia(j, q, f);
        j.avisa(Hecho.PROPIO_A, 1, null);
    }

    private static void alivia(Portador j, LivingEntity q, int f) {
        switch (f) {
            case 4 -> j.cura(q, 6);
            case 5 -> da(q, MobEffects.DAMAGE_BOOST, 200, 0);
            case 10 -> { da(q, MobEffects.REGENERATION, 120, 1); da(q, MobEffects.DAMAGE_RESISTANCE, 120, 0); }
            case 2 -> da(q, MobEffects.FIRE_RESISTANCE, 200, 0);
            default -> da(q, MobEffects.MOVEMENT_SPEED, 100, 0);
        }
    }

    private static void da(LivingEntity q, MobEffect e, int ticks, int nivel) { q.addEffect(new MobEffectInstance(e, ticks, nivel, false, true)); }

    /** Le da un sorbo de la fórmula. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (tiros(j) == 0) return falta(j, "formula");
        if (!j.lista(E_DA, 40)) return false;
        int f = formula(j), quedan = tiros(j) - 1;
        j.vivo.propio(FORMULA, quedan == 0 ? 0 : f + 1 | quedan << 4);
        if (quedan == 0) j.vivo.modo(0);
        alivia(j, q, f);
        j.gesto(G_BURBUJA);
        j.suena(SoundEvents.GENERIC_DRINK, .8F, 1);
        return true;
    }

    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        if (st.is(BlockTags.CAMPFIRES) && st.getValue(CampfireBlock.LIT) || st.is(BlockTags.FIRE) || st.is(Blocks.LAVA) || st.is(Blocks.MAGMA_BLOCK)) {
            agita(j, 20);
            j.suena(SoundEvents.LAVA_POP, 1, 1);
            if (s(j).presion > 0) dice(j, "caliente", (int) s(j).presion);
            return true;
        }
        j.gesto(G_AGITA);
        j.suena(SoundEvents.GLASS_HIT, .6F, 1.3F);
        dice(j, st.is(BlockTags.CAULDRONS) ? "burbujea" : "calienta");
        return true;
    }

    /** Mira el matraz: cómo va lo que lleva adentro. */
    @Override
    public boolean alAire(Portador j) {
        j.gesto(G_BURBUJA);
        int van = j.vivo.propio(VAN);
        j.suena(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1, fermenta(j) ? .5F + van / 900F : 1);
        if (fermenta(j)) dice(j, van > PASADO ? "silba" : van >= JUSTO ? "listo" : van > JUSTO / 2 ? "medio" : "crudo");
        else if (tiros(j) > 0) dice(j, "formula." + formula(j), tiros(j));
        else dice(j, "presion", (int) s(j).presion);
        return true;
    }

    @Override
    public boolean cambia(Portador j) {
        if (tiros(j) == 0 && j.vivo.modo() == 0) return falta(j, "formula");
        j.vivo.modo(tiros(j) == 0 ? 0 : j.vivo.modo() ^ 1);
        if (j.vivo.modo() == 1) dice(j, "formula." + formula(j), tiros(j)); else dice(j, "modo.0");
        return true;
    }

    /** Suelta el vapor sin ruido: baja la presión a cero. En Ceniza Eterna, el matraz se traga el mal que lleve encima. */
    @Override
    public boolean ordena(Portador j) {
        Suyo s = s(j);
        if (s.presion <= 0) return falta(j, "presion");
        s.presion = 0;
        if (j.vivo.rango() >= 4) { j.p.clearFire(); j.p.removeEffect(MobEffects.POISON); j.p.removeEffect(MobEffects.WITHER); }
        alDia(j);
        j.suena(SoundEvents.FIRE_EXTINGUISH, .5F, 1.6F);
        dice(j, "vapor");
        return true;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        if (s.presion > 0) s.presion = Math.max(0, s.presion - 1.5F);
        if (fermenta(j)) {
            int antes = j.vivo.propio(VAN), van = antes + Math.round(paso(j) + j.p.getRandom().nextFloat() - .5F);
            j.vivo.propio(VAN, van);
            if (antes < JUSTO && van >= JUSTO) { dice(j, "listo"); j.suena(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1, 1.4F); }
            if (antes < PASADO && van >= PASADO) { dice(j, "silba"); j.suena(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1, 2); espantaAnimales(j); }
            if (van >= ESTALLA) {
                j.vivo.propio(LOTE, 0);
                j.vivo.propio(VAN, 0);
                j.gesto(G_ESTALLA, j.p.position());
                PressureFlaskItem.burst(j.mundo(), j.p, false);
                dice(j, "se_paso");
            } else if (van % 40 < 4 && j.vivo.animo() == 0) j.anima(TRABAJA, 6);
        }
        alDia(j);
    }

    /** Los animales avisan antes del silbido. */
    private static void espantaAnimales(Portador j) {
        for (Animal a : j.mundo().getEntitiesOfClass(Animal.class, j.p.getBoundingBox().inflate(6))) {
            Vec3 v = a.position().subtract(j.p.position()).multiply(1, 0, 1).normalize();
            a.push(v.x * .4, .25, v.z * .4);
        }
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        switch (h) {
            case GOLPEA -> {
                // Pegar de cerca agita, con la mano libre o con el Matraz.
                if (con instanceof LivingEntity q && q.distanceTo(j.p) < 4 && j.p.swinging && j.falta(9) == 0) {
                    j.lista(9, 8);
                    if (j.p.getMainHandItem().isEmpty() || j.p.getMainHandItem().is(CodeCinis.FLASK.get())) agita(j, j.n("agita", 14));
                }
            }
            case RECIBE -> {
                if (j.ahora() < s.tapon) { tapon(j, s, cuanto, con); return; }
                agita(j, 6);
                if (fermenta(j)) j.anima(TURBIO, 5);
            }
            case CAE -> { agita(j, 12); if (fermenta(j)) j.anima(TURBIO, 8); }
            case CORRE -> { if (s.presion > 0 || fermenta(j)) agita(j, 1.5F); }
            case MUERE -> { s.presion = 0; s.tapon = 0; alDia(j); }
            default -> { }
        }
    }

    /** La burbuja se traga el golpe, y revienta un poco después. */
    private void tapon(Portador j, Suyo s, int cuanto, @Nullable Object con) {
        s.tapon = 0;
        j.despues(1, () -> j.cura(j.p, cuanto));
        j.gesto(G_BURBUJA);
        j.suena(SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1, .8F);
        dice(j, "trago");
        float d = Math.min(14, 3 + cuanto);
        j.despues(24, () -> {
            Vec3 en = con instanceof LivingEntity q && q.isAlive() && q.distanceTo(j.p) < 8 ? q.position() : j.p.position();
            j.gesto(G_CAE, en);
            j.mundo().sendParticles(ParticleTypes.BUBBLE_POP, en.x, en.y + 1, en.z, 30, .8, .6, .8, .05);
            j.suena(SoundEvents.GENERIC_EXPLODE, .5F, 1.8F);
            for (LivingEntity q : j.enemigosCerca(en, 2.5)) { ya(j, q, d); j.deja(q, Estado.IMPREGNADO, 120); }
        });
    }

    /** Lo olvidó cargado: el matraz prepara algo con lo que él pisó. */
    @Override
    public boolean decide(Portador j) {
        j.gesto(j.vivo.animo() == SILBA ? G_DESTAPA : G_BURBUJA);
        j.suena(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, .8F, j.vivo.animo() == SILBA ? 1.9F : .8F);
        if (fermenta(j) || tiros(j) > 0 || s(j).presion > 0 || j.vivo.recuerda(Hecho.HACE) == 0) return true;
        BlockState p = j.mundo().getBlockState(j.p.blockPosition().below());
        int f = p.is(BlockTags.SNOW) || p.is(BlockTags.ICE) ? 0 : p.is(BlockTags.SAND) ? 8 : p.is(BlockTags.DIRT) ? 9 : p.is(BlockTags.LOGS) || p.is(BlockTags.LEAVES) ? 4 : 7;
        j.vivo.propio(FORMULA, f + 1 | 1 << 4);
        j.vivo.modo(1);
        dice(j, "solo");
        return true;
    }

    // ---------------------------------------------------------------- echar y tapar

    private static int cual(ItemStack s) {
        for (int i = 0; i < SUSTANCIA.length; i++) if (s.is(SUSTANCIA[i])) return i;
        return -1;
    }

    /** Al terminar, la base ya gastó las dos: se anotan antes. */
    private static void ve(Portador j) {
        int c = cual(j.p.getMainHandItem());
        if (c < 0) return;
        if (j.paso() >= 1) s(j).b = c;
    }

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        s.b = cual(j.puesto(1));
        int a = r.nombre.startsWith("con_") ? Integer.parseInt(r.nombre.substring(4)) : Math.max(0, s.a), b = s.b < 0 ? a : s.b;
        s.a = s.b = -1;
        if (!j.gasta(1)) {
            // Ya no tiene la segunda: la primera vuelve a su mano.
            falta(j, "segunda");
            return new ItemStack(SUSTANCIA[a]);
        }
        j.vivo.propio(LOTE, a + 1 | b + 1 << 4);
        j.vivo.propio(VAN, 0);
        j.gesto(G_BURBUJA);
        j.suena(SoundEvents.BOTTLE_EMPTY, 1, .7F);
        dice(j, "tapado");
        alDia(j);
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- conjuros

    /** Qué hay para juntar: 1 agua, 2 humo, 0 nada. */
    private static int fuente(Portador j) {
        BlockPos b = j.p.blockPosition();
        if (j.mundo().isRainingAt(b.above())) return 1;
        int hay = 0;
        for (BlockPos x : BlockPos.betweenClosed(b.offset(-4, -1, -4), b.offset(4, 2, 4))) {
            BlockState s = j.mundo().getBlockState(x);
            if (s.isAir()) continue;
            if (s.is(BlockTags.CAMPFIRES) && s.getValue(CampfireBlock.LIT) || s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK)) return 2;
            if (s.getFluidState().is(FluidTags.WATER) || s.is(Blocks.WATER_CAULDRON)) hay = 1;
        }
        return hay;
    }

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("tapon", 200, (j, fuerza) -> {
                s(j).tapon = j.ahora() + 120 + 60L * fuerza;
                j.gesto(G_BURBUJA);
                j.suena(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1, 1.4F);
                LivingEntity q = j.enemigoEnMira(10);
                if (q != null) {
                    ya(j, q, 2 + fuerza);
                    j.deja(q, Estado.IMPREGNADO, 100);
                    j.gesto(G_CAE, q.position());
                }
                dice(j, "tapon");
                return true;
            }, j -> j.enemigoEnMira(10) != null),
            new Conjuro("precipitar", 200, (j, fuerza) -> {
                int que = fuente(j);
                if (que == 0) return falta(j, "fuente");
                Vec3 en = j.p.pick(10, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK ? h.getLocation() : j.p.position().add(j.p.getViewVector(1).scale(6));
                LivingEntity mira = j.enemigoEnMira(12);
                Vec3 v = mira != null ? mira.position() : en;
                j.gesto(G_NUBE, v);
                j.mundo().sendParticles(que == 1 ? ParticleTypes.FALLING_WATER : ParticleTypes.CAMPFIRE_COSY_SMOKE, v.x, v.y + 2.5, v.z, 40, 1.6, .4, 1.6, .01);
                j.suena(que == 1 ? SoundEvents.WEATHER_RAIN : SoundEvents.FIRE_EXTINGUISH, 1, 1);
                for (LivingEntity q : j.enemigosCerca(v, 3)) {
                    ya(j, q, 3 + 1.5F * fuerza);
                    if (que == 1) { q.clearFire(); da(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 1); } else da(q, MobEffects.BLINDNESS, 80, 0);
                    j.deja(q, Estado.IMPREGNADO, 140);
                }
                if (que == 1) {
                    BlockPos b = BlockPos.containing(v);
                    for (BlockPos x : BlockPos.betweenClosed(b.offset(-2, -1, -2), b.offset(2, 2, 2))) {
                        BlockState s = j.mundo().getBlockState(x);
                        if (s.is(BlockTags.FIRE)) j.mundo().removeBlock(x, false);
                        else if (s.is(Blocks.CAULDRON)) j.mundo().setBlockAndUpdate(x, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
                    }
                }
                dice(j, que == 1 ? "llovio" : "humo");
                return true;
            }, null)
        };
    }
}
