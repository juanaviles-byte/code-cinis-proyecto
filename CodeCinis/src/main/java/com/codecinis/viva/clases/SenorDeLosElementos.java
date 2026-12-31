package com.codecinis.viva.clases;

import com.codecinis.CodeCinis;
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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Pelea con lo que pisa. Cuatro elementos viven en sus nudillos y piden turnos: el que usa siempre crece, y el que olvida se ofende
 * y se cuela donde no lo llaman. Los surcos son dibujo: nunca mueve agua ni lava ni rompe el suelo.
 *
 * <p>Modo: bits 0 y 1, el elemento elegido; bits 2 y 3, el último que usó. Guarda: 0 los usos recientes, un byte por elemento; 1 el
 * de su casa, más uno.
 */
public final class SenorDeLosElementos extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    static final int BRASA = 0, ESCARCHA = 1, CHISPA = 2, GUIJARRO = 3;
    private static final String[] NOMBRE = {"brasa", "escarcha", "chispa", "guijarro"};
    private static final int AGRANDADO = 1, REVUELTOS = 2, OFENDIDO = 3;
    private static final int USOS = 0, CASA = 1;
    private static final int E_CHOCA = 0, E_DA = 1, E_PIEDRA = 2;
    /** Del 1 al 4, cada elemento donde pega. */
    private static final int G_CHOQUE = 5, G_NUDILLOS = 6, G_SURCO = 7, G_SUELO = 8;
    private static final SimpleParticleType[] MIGA = {ParticleTypes.FLAME, ParticleTypes.SNOWFLAKE, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.ASH};
    private static final SoundEvent[] SUENA = {SoundEvents.FIRECHARGE_USE, SoundEvents.PLAYER_HURT_FREEZE, SoundEvents.COPPER_HIT, SoundEvents.DEEPSLATE_BREAK};

    private static RegistryObject<Item> piedra;

    private record Lugar(BlockPos b, long hasta) { }
    private record Cambiado(BlockPos b, int elemento, long hasta) { }

    private static final class Suyo {
        int prestado = -1, veces;
        @Nullable LivingEntity mojado;
        int en;
        long mojadoHasta, avisado;
        final List<Lugar> cansado = new ArrayList<>(8);
        final List<Cambiado> cambiados = new ArrayList<>(2);
        // En su oficio: la nota que trae, y las que ya están en el Pedestal.
        int nota = -1, primero = -1, segundo = -1;
        long notaHasta;
    }

    public SenorDeLosElementos() { super(4, "senor_de_los_elementos"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_A, 5).crece(1, Hecho.VENCE, 6)
                .crece(2, Hecho.PROPIO_A, 30).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 110).crece(3, Hecho.HACE, 6)
                .crece(4, Hecho.PROPIO_A, 220).crece(4, Hecho.HACE, 12)
                .oye(Hecho.DUERME, Hecho.LLUEVE, Hecho.MUERE);
    }

    @Override
    public void registra(IEventBus modBus) {
        if (modBus == null) return;
        DeferredRegister<Item> cosas = DeferredRegister.create(ForgeRegistries.ITEMS, "codecinis");
        piedra = cosas.register("piedra_de_encuentro", () -> com.codecinis.objetos.Cosas.cosa("piedra_de_encuentro", 1));
        cosas.register(modBus);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.IMPREGNADO, Estado.SUJETO); }
    @Override public int modos() { return 4; }
    @Override public boolean suArma(ItemStack s) { return super.suArma(s) || esPiedra(s); }
    @Override public boolean taller(BlockState s) { return s.is(CodeCinis.PEDESTAL.get()); }
    private static boolean esPiedra(ItemStack s) { return piedra != null && !s.isEmpty() && s.is(piedra.get()); }

    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void sale(Portador j) { j.suyo = new Suyo(); }
    @Override public void muda(Portador j) { j.suyo = new Suyo(); }
    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- de dónde sale cada uno

    /** El elemento de ese bloque. Casi todo es guijarro: la piedra siempre está. */
    static int elemento(BlockState s) {
        if (s.getFluidState().is(FluidTags.WATER)) return ESCARCHA;
        if (s.getFluidState().is(FluidTags.LAVA)) return BRASA;
        String n = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        if (n.contains("ice") || n.contains("snow") || n.contains("prismarine") || n.contains("mud") || n.equals("clay") || n.contains("water_cauldron")) return ESCARCHA;
        if (n.contains("magma") || n.contains("nether") || n.contains("fire") || n.contains("lava") || n.contains("soul") || n.contains("blackstone") || n.contains("torch") || n.contains("shroomlight")) return BRASA;
        SoundType t = s.getSoundType();
        if (t == SoundType.COPPER || t == SoundType.METAL || t == SoundType.AMETHYST || n.contains("redstone") || n.contains("lightning")) return CHISPA;
        return GUIJARRO;
    }

    /** Lo que pisa ahora: el suelo, y lo que el clima le hace. */
    private static int pisa(Portador j, BlockPos b) {
        for (Cambiado c : s(j).cambiados) if (c.hasta > j.ahora() && c.b.distManhattan(b) <= 3) return c.elemento;
        BlockState s = j.mundo().getBlockState(b);
        if (s.isAir() || s.getCollisionShape(j.mundo(), b).isEmpty() && s.getFluidState().isEmpty()) s = j.mundo().getBlockState(b.below());
        int e = elemento(s);
        if (e != GUIJARRO) return e;
        // La arena al sol quema; lo mojado por la tormenta salta.
        if (s.is(net.minecraft.tags.BlockTags.SAND) && j.mundo().isDay() && j.mundo().canSeeSky(b.above()) && !j.mundo().isRaining()) return BRASA;
        if (j.mundo().isThundering() && j.mundo().isRainingAt(b.above())) return CHISPA;
        return GUIJARRO;
    }

    private static BlockPos pies(LivingEntity q) { return BlockPos.containing(q.getX(), q.getY() - .2, q.getZ()); }

    /** Una fuente distinta del suelo, a dos bloques. */
    private static int cerca(Portador j, int menos) {
        BlockPos b = j.p.blockPosition();
        for (BlockPos x : BlockPos.betweenClosed(b.offset(-2, -1, -2), b.offset(2, 1, 2))) {
            BlockState s = j.mundo().getBlockState(x);
            if (s.isAir()) continue;
            int e = elemento(s);
            if (e != GUIJARRO && e != menos) return e;
        }
        return -1;
    }

    // ---------------------------------------------------------------- los turnos

    private static int usos(Portador j, int e) { return j.vivo.propio(USOS) >> e * 8 & 255; }

    /** El que lleva más sin salir, si ya está ofendido. */
    private static int ofendido(Portador j) {
        if (j.vivo.animo() != OFENDIDO) return -1;
        int m = 0;
        for (int e = 1; e < 4; e++) if (usos(j, e) < usos(j, m)) m = e;
        return m;
    }

    /** Le dio turno a ese. Repetir ofende; variar calma. */
    private void turno(Portador j, int e) {
        int ultimo = j.vivo.modo() >> 2, total = 0, u = 0;
        for (int i = 0; i < 4; i++) total += usos(j, i);
        for (int i = 0; i < 4; i++) {
            int n = usos(j, i) + (i == e ? 1 : 0);
            // Se olvida de a poco: importan los últimos veinte.
            u |= (total >= 20 ? n * 3 / 4 : n) << i * 8;
        }
        boolean habia = j.vivo.animo() == OFENDIDO;
        j.vivo.propio(USOS, u);
        j.vivo.necesita(ultimo == e ? 5 : -14);
        j.vivo.modo(j.vivo.modo() & 3 | e << 2);
        if (!habia && j.vivo.animo() == OFENDIDO) dice(j, "se_ofendio." + NOMBRE[ofendido(j)]);
        else if (usos(j, e) >= 6 && usos(j, e) * 2 > total + 1 && j.vivo.animo() == 0) j.anima(AGRANDADO, 8);
    }

    /** El que sale ahora: el prestado por una fuente que tocó, o el del suelo. */
    private static int toma(Portador j) {
        Suyo s = s(j);
        if (s.prestado >= 0 && s.veces > 0) {
            int e = s.prestado;
            if (--s.veces == 0) s.prestado = -1;
            return e;
        }
        return pisa(j, pies(j.p));
    }

    /** Tres golpes desde el mismo lugar y ese suelo descansa diez segundos. */
    private static boolean cansado(Portador j) {
        Suyo s = s(j);
        long t = j.ahora();
        BlockPos b = pies(j.p);
        s.cansado.removeIf(x -> x.hasta <= t);
        int n = 0;
        for (Lugar x : s.cansado) if (x.b.distManhattan(b) <= 1) n++;
        if (n >= 3) return true;
        if (s.cansado.size() >= 12) s.cansado.remove(0);
        s.cansado.add(new Lugar(b, t + 200));
        return false;
    }

    // ---------------------------------------------------------------- lo que hace cada uno

    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    private static void da(LivingEntity q, MobEffect e, int ticks, int nivel) { q.addEffect(new MobEffectInstance(e, ticks, nivel, false, false)); }

    private static void empuja(Portador j, LivingEntity q, Vec3 de, double k, double alto) {
        Vec3 v = q.position().subtract(de).multiply(1, 0, 1);
        v = v.lengthSqr() < .01 ? j.p.getForward() : v.normalize();
        q.push(v.x * k, alto, v.z * k);
        q.hurtMarked = true;
    }

    private static void muestra(Portador j, int e, Vec3 v, int cuantas) {
        j.gesto(1 + e, v);
        j.mundo().sendParticles(MIGA[e], v.x, v.y + .8, v.z, cuantas, .3, .4, .3, .03);
        j.suena(SUENA[e], .6F, e == GUIJARRO ? 1.2F : 1.4F);
    }

    /** El efecto suelto de un elemento, sobre uno. */
    private static void toca(Portador j, int e, LivingEntity q) {
        switch (e) {
            case BRASA -> q.setSecondsOnFire(3);
            case ESCARCHA -> da(q, MobEffects.MOVEMENT_SLOWDOWN, 50, 2);
            case CHISPA -> {
                for (LivingEntity x : j.enemigosCerca(q.position(), 4)) {
                    if (x == q) continue;
                    ya(j, x, 2);
                    j.mundo().sendParticles(ParticleTypes.ELECTRIC_SPARK, x.getX(), x.getY() + 1, x.getZ(), 6, .2, .4, .2, .05);
                    break;
                }
            }
            default -> empuja(j, q, j.p.position(), .6, .15);
        }
    }

    // ---------------------------------------------------------------- pelea

    private static boolean mojado(Portador j, @Nullable LivingEntity q) { return q != null && s(j).mojado == q && j.ahora() < s(j).mojadoHasta; }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case ESPECIAL -> j.enemigoEnMira(12) != null;
            case L2 -> switch (m) {
                case ENEMIGO -> (esPiedra(j.p.getMainHandItem()) || mojado(j, j.enemigoEnMira(16))) && j.falta(E_CHOCA) == 0;
                case ALIADO -> j.falta(E_DA) == 0;
                default -> true;
            };
            case CAMBIA -> j.vivo.rango() >= 1;
            case ORDENA -> ofendido(j) >= 0;
            default -> super.puede(j, b, m);
        };
    }

    /** Golpe de diapasón: saca el elemento de lo que pisa. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return j.enemigoEnMira(7) == null || falta(j, "cerca");
        boolean prestado = s(j).veces > 0, seco = !prestado && cansado(j);
        int e = toma(j);
        float d = j.n("golpe", 6) * (seco ? .6F : j.vivo.animo() == AGRANDADO && j.vivo.modo() >> 2 == e ? 1.2F : 1);
        j.hiere(q, d);
        if (seco) {
            // Se ve gris y suena sordo.
            j.mundo().sendParticles(ParticleTypes.ASH, j.p.getX(), j.p.getY() + .1, j.p.getZ(), 14, .4, .05, .4, 0);
            j.suena(SoundEvents.GRAVEL_BREAK, .8F, .5F);
            dice(j, "suelo_cansado");
            return true;
        }
        toca(j, e, q);
        muestra(j, e, q.position(), 8);
        cuela(j, q, e);
        turno(j, e);
        return true;
    }

    /** El olvidado se mete en el golpe de otro. */
    private void cuela(Portador j, LivingEntity q, int e) {
        int o = ofendido(j);
        if (o < 0 || o == e || j.p.getRandom().nextInt(3) != 0) return;
        j.despues(4, () -> {
            if (!q.isAlive()) return;
            toca(j, o, q);
            muestra(j, o, q.position(), 10);
            j.vivo.necesita(-30);
            j.anima(REVUELTOS, 5);
            dice(j, "se_colo." + NOMBRE[o]);
        });
    }

    /** Raya un surco hasta el enemigo y le manda lo que haya cerca. Queda impregnado. */
    @Override
    public boolean especial(Portador j) {
        LivingEntity q = j.enemigoEnMira(12);
        if (q == null) return falta(j, "enemigo");
        int piso = pisa(j, pies(j.p)), otro = s(j).veces > 0 ? s(j).prestado : cerca(j, j.vivo.modo() >> 2);
        if (otro < 0 && piso == GUIJARRO && j.vivo.rango() >= 2 && j.vivo.propio(CASA) > 0) otro = j.vivo.propio(CASA) - 1;
        int e = otro >= 0 ? otro : piso;
        if (s(j).veces > 0) toma(j);
        surco(j, e, j.p.position(), q);
        j.despues(6, () -> {
            if (!q.isAlive()) return;
            ya(j, q, j.n("especial", 7));
            toca(j, e, q);
            moja(j, q, e, 160);
            muestra(j, e, q.position(), 14);
            dice(j, "impregnado." + NOMBRE[e]);
        });
        turno(j, e);
        return true;
    }

    private static void moja(Portador j, LivingEntity q, int e, int ticks) {
        Suyo s = s(j);
        s.mojado = q;
        s.en = e;
        s.mojadoHasta = j.ahora() + ticks;
        j.deja(q, Estado.IMPREGNADO, ticks);
    }

    private static void surco(Portador j, int e, Vec3 a, LivingEntity q) {
        Vec3 b = q.position();
        int n = (int) Math.min(20, a.distanceTo(b) * 2);
        for (int i = 1; i <= n; i++) {
            Vec3 v = a.lerp(b, (double) i / n);
            j.mundo().sendParticles(MIGA[e], v.x, v.y + .1, v.z, 2, .08, .02, .08, 0);
        }
        j.gesto(G_SURCO);
        j.suena(SoundEvents.AMETHYST_BLOCK_RESONATE, .8F, .7F + .2F * e);
    }

    /** L2 a un impregnado: llama al elegido y los dos chocan. El orden importa. Con una piedra de encuentro, sale lo que guarda. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        ItemStack mano = j.p.getMainHandItem();
        if (esPiedra(mano) && mano.getTag() != null) {
            if (!j.lista(E_CHOCA, 40)) return false;
            int a = mano.getTag().getInt("a"), b = mano.getTag().getInt("b"), c = mano.getTag().contains("c") ? mano.getTag().getInt("c") : -1;
            if (!j.p.getAbilities().instabuild) mano.shrink(1);
            surco(j, a & 3, j.p.position(), q);
            choca(j, q, a & 3, b & 3, 1.3F);
            if (c >= 0) j.despues(10, () -> { if (q.isAlive()) choca(j, q, b & 3, c & 3, .8F); });
            return true;
        }
        if (!mojado(j, q)) return falta(j, "impregnar");
        if (!j.lista(E_CHOCA, 30)) return false;
        int b = j.vivo.rango() >= 1 ? j.vivo.modo() & 3 : pisa(j, pies(j.p)), a = s(j).en;
        s(j).mojado = null;
        choca(j, q, a, b, 1);
        turno(j, b);
        if (j.vivo.rango() >= 4 && ofendido(j) < 0 && j.p.getRandom().nextInt(3) == 0) {
            // Ceniza Eterna: los cuatro en ronda.
            for (int i = 0; i < 2; i++) { int e = (b + 1 + i) & 3; j.despues(8 + 8 * i, () -> { if (q.isAlive()) { toca(j, e, q); ya(j, q, 3); muestra(j, e, q.position(), 10); } }); }
        }
        return true;
    }

    /** Seis pares, y cada par sale de dos maneras según quién llegó primero. */
    private void choca(Portador j, LivingEntity q, int a, int b, float k) {
        Vec3 en = q.position();
        float n = j.n("choque", 7) * k;
        List<LivingEntity> todos = j.enemigosCerca(en, 3);
        j.gesto(G_CHOQUE, en);
        j.mundo().sendParticles(MIGA[a], en.x, en.y + 1, en.z, 12, .5, .5, .5, .06);
        j.mundo().sendParticles(MIGA[b], en.x, en.y + 1, en.z, 16, .6, .5, .6, .08);
        String que;
        if (a == b) {
            que = "igual";
            ya(j, q, n * .7F);
            toca(j, b, q);
        } else switch (a * 4 + b) {
            case BRASA * 4 + ESCARCHA -> {
                que = "vapor";
                j.mundo().sendParticles(ParticleTypes.CLOUD, en.x, en.y + 1, en.z, 30, 1.2, .6, 1.2, .02);
                for (LivingEntity x : todos) { ya(j, x, n * .6F); if (x instanceof Mob m && x.getMaxHealth() < 100) m.setTarget(null); da(x, MobEffects.BLINDNESS, 60, 0); }
            }
            case ESCARCHA * 4 + BRASA -> { que = "barro"; ya(j, q, n); da(q, MobEffects.MOVEMENT_SLOWDOWN, 50, 6); }
            case ESCARCHA * 4 + CHISPA -> { que = "corriente"; for (LivingEntity x : j.enemigosCerca(en, 5)) { ya(j, x, n * .7F); da(x, MobEffects.GLOWING, 20, 0); } }
            case CHISPA * 4 + ESCARCHA -> { que = "aguja"; ya(j, q, n * 1.3F); da(q, MobEffects.MOVEMENT_SLOWDOWN, 40, 1); }
            case BRASA * 4 + CHISPA -> { que = "estallido"; for (LivingEntity x : todos) { ya(j, x, n * .7F); empuja(j, x, en.add(j.p.position().subtract(en).scale(.2)), .9, .35); } }
            case CHISPA * 4 + BRASA -> { que = "reguero"; for (LivingEntity x : todos) { ya(j, x, n * .4F); x.setSecondsOnFire(6); } }
            case GUIJARRO * 4 + CHISPA -> { que = "trueno"; ya(j, q, n * 1.4F); j.suena(SoundEvents.LIGHTNING_BOLT_IMPACT, .5F, 1.4F); }
            case CHISPA * 4 + GUIJARRO -> { que = "iman"; for (LivingEntity x : j.enemigosCerca(en, 6)) { ya(j, x, n * .5F); if (x != q) empuja(j, x, en, -.7, .15); } }
            case GUIJARRO * 4 + BRASA -> { que = "colada"; ya(j, q, n * .8F); q.setSecondsOnFire(5); da(q, MobEffects.MOVEMENT_SLOWDOWN, 60, 2); }
            case BRASA * 4 + GUIJARRO -> { que = "canto"; ya(j, q, n * 1.3F); empuja(j, q, j.p.position(), 1.1, .3); }
            case ESCARCHA * 4 + GUIJARRO -> { que = "alud"; for (LivingEntity x : todos) { ya(j, x, n * .6F); da(x, MobEffects.MOVEMENT_SLOWDOWN, 60, 3); } }
            default -> { que = "grieta"; ya(j, q, n); da(q, MobEffects.WEAKNESS, 100, 0); }
        }
        j.suena(SUENA[b], 1, .8F);
        j.suena(SoundEvents.AMETHYST_CLUSTER_BREAK, .8F, .9F);
        j.anima(REVUELTOS, 6);
        dice(j, "choque." + que);
        j.avisa(Hecho.PROPIO_A, 1, null);
    }

    /** Le presta al compañero lo que hay en el suelo. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (!j.lista(E_DA, 200)) return false;
        int e = pisa(j, pies(j.p));
        q.addEffect(new MobEffectInstance(new MobEffect[] {MobEffects.FIRE_RESISTANCE, MobEffects.WATER_BREATHING, MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_RESISTANCE}[e], 200, 0, false, true));
        muestra(j, e, q.position(), 8);
        dice(j, "presta." + NOMBRE[e]);
        return true;
    }

    /** Toca una fuente: los próximos tres golpes llevan ese elemento, aunque el suelo no lo tenga. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        int e = agua(j) ? ESCARCHA : elemento(st);
        Suyo s = s(j);
        s.prestado = e;
        s.veces = 3;
        muestra(j, e, Vec3.atCenterOf(b).add(Vec3.atLowerCornerOf(cara.getNormal()).scale(.6)).subtract(0, .5, 0), 6);
        dice(j, "toma." + NOMBRE[e]);
        return true;
    }

    /** Agua o lava antes que el bloque que mira. */
    private static boolean agua(Portador j) {
        return j.p.pick(5, 1, true) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && j.mundo().getFluidState(h.getBlockPos()).is(FluidTags.WATER);
    }

    @Override
    public boolean alAire(Portador j) {
        if (agua(j)) {
            s(j).prestado = ESCARCHA;
            s(j).veces = 3;
            j.suena(SUENA[ESCARCHA], .6F, 1.4F);
            dice(j, "toma.escarcha");
            return true;
        }
        j.gesto(G_NUDILLOS);
        j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8F);
        int o = ofendido(j);
        if (o >= 0) dice(j, "se_ofendio." + NOMBRE[o]); else dice(j, "suelo." + NOMBRE[pisa(j, pies(j.p))]);
        return true;
    }

    @Override
    public boolean cambia(Portador j) {
        if (j.vivo.rango() < 1) return falta(j, "llama");
        j.vivo.modo(j.vivo.modo() & 12 | (j.vivo.modo() + 1) & 3);
        dice(j, "sigue." + NOMBRE[j.vivo.modo() & 3]);
        return true;
    }

    /** Le da el turno al ofendido: los próximos dos golpes son suyos. A veces se va para otro lado. */
    @Override
    public boolean ordena(Portador j) {
        int o = ofendido(j);
        if (o < 0) return falta(j, "ofendido");
        s(j).prestado = o;
        s(j).veces = 2;
        j.vivo.necesita(-45);
        j.gesto(G_NUDILLOS);
        j.suena(SUENA[o], .8F, 1);
        if (j.p.getRandom().nextInt(3) == 0) {
            List<LivingEntity> l = j.enemigosCerca(j.p.position(), 6);
            if (!l.isEmpty()) {
                LivingEntity q = l.get(j.p.getRandom().nextInt(l.size()));
                ya(j, q, 4);
                toca(j, o, q);
                muestra(j, o, q.position(), 10);
            }
        }
        dice(j, "turno." + NOMBRE[o]);
        return true;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        if (s.cambiados.isEmpty()) return;
        long t = j.ahora();
        s.cambiados.removeIf(c -> c.hasta <= t);
        for (Cambiado c : s.cambiados) {
            Vec3 v = Vec3.atBottomCenterOf(c.b.above());
            j.mundo().sendParticles(MIGA[c.elemento], v.x, v.y + .1, v.z, 6, 1, .02, 1, 0);
            for (LivingEntity q : j.enemigosCerca(v, 2)) if (q.onGround()) { ya(j, q, 1); toca(j, c.elemento, q); }
        }
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        switch (h) {
            case DUERME -> j.vivo.propio(CASA, 1 + pisa(j, j.p.blockPosition().below()));
            case LLUEVE -> { j.gesto(G_NUDILLOS); j.suena(SUENA[CHISPA], .6F, 1.6F); }
            case MUERE -> j.suyo = new Suyo();
            default -> { }
        }
    }

    @Override
    public boolean decide(Portador j) {
        j.gesto(G_NUDILLOS);
        int o = ofendido(j);
        j.suena(o >= 0 ? SUENA[o] : SoundEvents.AMETHYST_BLOCK_CHIME, .5F, 1.5F);
        if (o >= 0) dice(j, "se_ofendio." + NOMBRE[o]);
        return true;
    }

    // ---------------------------------------------------------------- abrir acequias

    /** Toca una fuente, camina con la nota encendida y toca el Pedestal. Dos veces, con dos distintas. */
    @Override
    public boolean enOficio(Portador j, int boton, int ticks) {
        if (boton == 1) return true;
        if (!(j.p.pick(5, 1, true) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return falta(j, "fuente");
        Suyo s = s(j);
        BlockPos b = h.getBlockPos();
        if (!b.equals(j.lugar())) {
            int e = elemento(j.mundo().getBlockState(b));
            if (e == s.primero && j.paso() == 1) return falta(j, "otra_fuente");
            s.nota = e;
            s.notaHasta = j.ahora() + 300;
            muestra(j, e, Vec3.atCenterOf(b), 6);
            dice(j, "nota." + NOMBRE[e]);
            return true;
        }
        if (s.nota < 0 || j.ahora() > s.notaHasta) return falta(j, "nota");
        if (j.paso() == 0) s.primero = s.nota; else s.segundo = s.nota;
        muestra(j, s.nota, Vec3.atBottomCenterOf(b.above()), 12);
        s.nota = -1;
        j.avisa(Hecho.PROPIO_B, 1, null);
        return true;
    }

    /** Agachado, entra primero el segundo. Si hay uno ofendido, se mete por su cuenta. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        if (s.primero < 0 || s.segundo < 0) return ItemStack.EMPTY;
        boolean vuelta = j.p.isShiftKeyDown();
        que.getOrCreateTag().putInt("a", vuelta ? s.segundo : s.primero);
        que.getOrCreateTag().putInt("b", vuelta ? s.primero : s.segundo);
        int o = ofendido(j);
        if (o >= 0) {
            que.getOrCreateTag().putInt("c", o);
            j.vivo.necesita(-45);
        }
        dice(j, o >= 0 ? "tres" : "dos");
        s.primero = s.segundo = -1;
        return que;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("contagio", 120, (j, fuerza) -> {
                LivingEntity q = j.enemigoEnMira(16);
                if (q == null) return falta(j, "enemigo");
                int e = pisa(j, pies(q));
                ya(j, q, 4 + 2 * fuerza);
                toca(j, e, q);
                moja(j, q, e, 160);
                muestra(j, e, q.position(), 14);
                // Pasa a los que pisan lo mismo.
                int van = 0;
                for (LivingEntity x : j.enemigosCerca(q.position(), 4)) {
                    if (x == q || van >= 1 + fuerza || pisa(j, pies(x)) != e) continue;
                    van++;
                    ya(j, x, 2 + fuerza);
                    toca(j, e, x);
                    j.mundo().sendParticles(MIGA[e], x.getX(), x.getY() + 1, x.getZ(), 8, .3, .4, .3, .02);
                }
                dice(j, "impregnado." + NOMBRE[e]);
                return true;
            }, j -> j.enemigoEnMira(16) != null),
            new Conjuro("cambio_de_suelo", 200, (j, fuerza) -> {
                if (!(j.p.pick(12, 1, true) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return falta(j, "bloque");
                BlockPos a = pies(j.p), b = h.getBlockPos();
                int ea = pisa(j, a), eb = pisa(j, b);
                if (ea == eb) return falta(j, "mismo");
                Suyo s = s(j);
                long hasta = j.ahora() + 200 + 100L * fuerza;
                s.cambiados.clear();
                s.cambiados.add(new Cambiado(a, eb, hasta));
                s.cambiados.add(new Cambiado(b.immutable(), ea, hasta));
                s.cansado.clear();
                j.gesto(G_SUELO, Vec3.atBottomCenterOf(b.above()));
                j.suena(SUENA[ea], .8F, .8F);
                j.suena(SUENA[eb], .8F, 1.2F);
                dice(j, "cambio." + NOMBRE[eb]);
                return true;
            }, null)
        };
    }
}
