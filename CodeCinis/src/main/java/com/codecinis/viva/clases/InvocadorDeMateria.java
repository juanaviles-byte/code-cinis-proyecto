package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import com.codecinis.viva.clases.invocador_de_materia.Cuerpo;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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

/**
 * Despierta bloques. Cada familia de material tiene su genio y cumple a su manera. El constructo no persigue: cuida ocho bloques
 * alrededor de donde se clavó la cuña. Todo lo que se mueve es una copia ({@link Cuerpo}): el mundo queda como estaba.
 *
 * <p>Modo: bit 0, la forma (0 alto, 1 ancho); bits 1 a 3, el genio de la cuña, que le da su color. Guarda: 0 el material, 1 el primero
 * que sobrevivió.
 */
public final class InvocadorDeMateria extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int CONFORME = 1, EMPACADO = 2, CON_GANAS = 3;
    private static final int MATERIAL = 0, PRIMERO = 1;
    private static final int E_CLAVA = 0, E_MANDA = 1, E_TAPA = 2, E_CASA = 3;
    static final int PIEDRA = 0, MADERA = 1, ARENA = 2, METAL = 3, VIDRIO = 4;
    private static final int[] AGUANTE = {8, 6, 4, 10, 2};
    private static final int G_MUESCA = 1, G_ABRE = 2, G_CUNA = 3, G_CAE = 4, G_TOPE = 5, G_ESCUCHA = 6;
    private static final double RADIO = 8;

    private static RegistryObject<Item> cuna;

    private static final class Suyo {
        // El constructo.
        final List<Cuerpo> cuerpo = new ArrayList<>(2);
        BlockPos clavada = BlockPos.ZERO;
        Vec3 casa = Vec3.ZERO, en = Vec3.ZERO;
        int genio, aguante, mandadas;
        long hasta, listo, mando;
        boolean tallado, chueco, empacado, peleo, ancho;
        @Nullable LivingEntity manda, blanco;
        // La muesca: en quién, de qué lado y hasta cuándo.
        @Nullable LivingEntity conMuesca;
        Vec3 lado = Vec3.ZERO;
        long muesca;
        // Copias sueltas de un golpe o de Despertar, para recogerlas si se va.
        final List<Cuerpo> sueltos = new ArrayList<>(2);
        // Lo último que miró y lo último que tuvo en la mano, para saber qué encajó.
        @Nullable BlockState mirado;
        boolean hay() { return !cuerpo.isEmpty() && !cuerpo.get(0).isRemoved(); }
    }

    public InvocadorDeMateria() { super(7, "invocador_de_materia"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .pide(5)
                .si(Hecho.PROPIO_A, -45, CONFORME, 12)
                .crece(1, Hecho.PROPIO_A, 6).crece(1, Hecho.VENCE, 6)
                .crece(2, Hecho.VENCE, 30).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 100).crece(3, Hecho.PROPIO_B, 25)
                .crece(4, Hecho.VENCE, 350).crece(4, Hecho.HACE, 12)
                .oye(Hecho.GOLPEA, Hecho.RECIBE, Hecho.ROMPE, Hecho.MUERE);
    }

    @Override
    public void registra(IEventBus modBus) {
        if (modBus == null) return;
        DeferredRegister<Item> cosas = DeferredRegister.create(ForgeRegistries.ITEMS, "codecinis");
        cuna = cosas.register("cuna_tallada", () -> com.codecinis.objetos.Cosas.deClase(7, new Item.Properties().stacksTo(1)));
        cosas.register(modBus);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.IMPREGNADO, Estado.QUEBRADO); }
    @Override public int modos() { return 2; }
    @Override public boolean suArma(ItemStack s) { return super.suArma(s) || esCuna(s); }
    @Override public boolean taller(BlockState s) { return sirve(s); }

    private static boolean esCuna(ItemStack s) { return cuna != null && !s.isEmpty() && s.is(cuna.get()); }

    @Override
    public void entra(Portador j) {
        j.suyo = new Suyo();
        pinta(j);
    }

    @Override public void sale(Portador j) { recoge(j); }

    @Override
    public void muda(Portador j) {
        recoge(j);
        j.suyo = new Suyo();
    }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    private static void recoge(Portador j) {
        Suyo s = s(j);
        s.cuerpo.forEach(Cuerpo::discard);
        s.cuerpo.clear();
        s.sueltos.forEach(Cuerpo::discard);
        s.sueltos.clear();
        s.manda = s.blanco = s.conMuesca = null;
    }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que) { j.di("codecinis.viva." + nombre + "." + que); }

    // ---------------------------------------------------------------- los materiales

    /** Entero, sin nada adentro y que se pueda romper. */
    static boolean sirve(BlockState s) {
        return !s.isAir() && !s.hasBlockEntity() && s.getFluidState().isEmpty() && s.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 0
                && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    static int genio(BlockState s) {
        SoundType t = s.getSoundType();
        if (t == SoundType.METAL || t == SoundType.COPPER || t == SoundType.NETHERITE_BLOCK || t == SoundType.ANVIL) return METAL;
        if (t == SoundType.GLASS || t == SoundType.AMETHYST) return VIDRIO;
        if (s.is(BlockTags.MINEABLE_WITH_AXE)) return MADERA;
        if (s.is(BlockTags.MINEABLE_WITH_SHOVEL) || s.is(BlockTags.MINEABLE_WITH_HOE) || t == SoundType.WOOL) return ARENA;
        return PIEDRA;
    }

    /** Desde Fragua, el bloque recuerda lo que fue: uno caliente quema y uno de muro ataja. */
    private static boolean caliente(BlockState s) {
        String n = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        return s.getLightEmission() > 2 || n.contains("nether") || n.contains("magma");
    }
    private static boolean deMuro(BlockState s) { return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("brick"); }

    /** La cuña toma ese material y su color. */
    private static void toma(Portador j, BlockState s) {
        j.vivo.propio(MATERIAL, Block.getId(s));
        pinta(j);
    }

    private static void pinta(Portador j) { j.vivo.modo(j.vivo.modo() & 1 | genio(Block.stateById(j.vivo.propio(MATERIAL))) << 1); }

    private static void migas(Portador j, BlockState b, Vec3 v, int cuantas, double ancho) {
        j.mundo().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), v.x, v.y + .4, v.z, cuantas, ancho, .3, ancho, .05);
    }

    private static void suenaBloque(Portador j, BlockState b, Vec3 v, float volumen, float tono) {
        j.mundo().playSound(null, v.x, v.y, v.z, b.getSoundType().getBreakSound(), net.minecraft.sounds.SoundSource.PLAYERS, volumen, tono);
    }

    /** Un golpe que entra aunque el enemigo acabe de recibir otro, sin tapar el siguiente. */
    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    private static Vec3 llano(Vec3 v) {
        Vec3 x = new Vec3(v.x, 0, v.z);
        return x.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : x.normalize();
    }

    // ---------------------------------------------------------------- pelea

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        Suyo s = s(j);
        if (j.trabaja()) ve(j, s);
        return switch (b) {
            case CAMBIA -> j.vivo.rango() >= 1 || s.hay() && s.cuerpo.size() > 1;
            case ORDENA -> s.hay();
            case ESPECIAL -> {
                LivingEntity q = j.enemigoEnMira(10);
                yield q != null && suelo(j, q.blockPosition()) != null;
            }
            case L2 -> switch (m) {
                case ENEMIGO -> { LivingEntity q = j.enemigoEnMira(16); yield s.hay() && q != null && q.position().distanceTo(s.casa) <= RADIO + 1; }
                case ALIADO -> s.hay() && j.falta(E_TAPA) == 0;
                case BLOQUE -> !(j.p.pick(5, 1, false) instanceof BlockHitResult h) || sirve(j.mundo().getBlockState(h.getBlockPos()));
                default -> true;
            };
            default -> super.puede(j, b, m);
        };
    }

    /** Estocada corta. Deja una muesca de ese lado; un golpe del lado contrario la abre, sea suyo o del constructo. */
    @Override
    public boolean golpe(Portador j) {
        Suyo s = s(j);
        if (s.empacado) {
            // Un toque y se le pasa.
            s.empacado = false;
            s.mandadas = 0;
            j.anima(CONFORME, 6);
            j.suena(SoundEvents.NETHER_BRICKS_HIT, 1, 1.4F);
            dice(j, "obedece");
        }
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return j.enemigoEnMira(7) == null || falta(j, "cerca");
        desde(j, q, j.p.position(), j.n("golpe", 5.5F), false);
        j.suena(SoundEvents.STONE_HIT, .8F, 1.3F);
        return true;
    }

    private void desde(Portador j, LivingEntity q, Vec3 donde, float dano, boolean ya) {
        Suyo s = s(j);
        Vec3 lado = llano(donde.subtract(q.position()));
        boolean abre = s.conMuesca == q && j.ahora() <= s.muesca && s.lado.dot(lado) < -.3;
        if (abre) {
            dano *= 1.6F;
            s.conMuesca = null;
        } else {
            s.conMuesca = q;
            s.lado = lado;
            s.muesca = j.ahora() + 160;
        }
        if (ya) ya(j, q, dano); else j.hiere(q, dano);
        j.gesto(abre ? G_ABRE : G_MUESCA, q.position().add(lado.scale(q.getBbWidth() * .5)).add(0, q.getBbHeight() * .5, 0));
        if (abre) {
            j.suena(SoundEvents.DEEPSLATE_BREAK, 1, .8F);
            migas(j, Block.stateById(j.vivo.propio(MATERIAL)), q.position(), 14, .3);
            j.avisa(Hecho.PROPIO_B, 1, null);
        }
    }

    /** El primer bloque que sirve bajo ese lugar, hasta tres más abajo. */
    @Nullable
    private static BlockPos suelo(Portador j, BlockPos b) {
        for (int y = 0; y <= 3; y++) if (sirve(j.mundo().getBlockState(b.below(y)))) return b.below(y);
        return null;
    }

    /** Arranca el bloque de abajo del enemigo, se lo echa encima y el bloque vuelve a su hoyo. El material decide. */
    @Override
    public boolean especial(Portador j) {
        LivingEntity q = j.enemigoEnMira(10);
        if (q == null) return falta(j, "enemigo");
        BlockPos b = suelo(j, q.blockPosition());
        if (b == null) return falta(j, "suelo");
        lanza(j, b, q, j.n("especial", 8));
        return true;
    }

    private void lanza(Portador j, BlockPos b, LivingEntity q, float dano) {
        BlockState m = j.mundo().getBlockState(b);
        Vec3 base = Vec3.atBottomCenterOf(b);
        Cuerpo c = new Cuerpo(j.mundo(), m, base);
        s(j).sueltos.add(c);
        toma(j, m);
        suenaBloque(j, m, base, 1, .7F);
        migas(j, m, base.add(0, 1, 0), 10, .3);
        int g = genio(m);
        j.despues(1, () -> c.va(new Vec3(0, .9, 0), .4F, .96F, 4));
        j.despues(6, () -> {
            Vec3 d = q.isAlive() ? q.position().add(0, q.getBbHeight() * .4, 0).subtract(base) : new Vec3(0, 1.2, 0);
            c.va(d.length() > 6 ? new Vec3(0, 1.4, 0) : d, 1.6F, .8F, 3);
        });
        j.despues(9, () -> { if (q.isAlive()) pega(j, m, g, q, dano, base); });
        j.despues(12, () -> c.va(Vec3.ZERO, 0, .98F, 7));
        boolean vuelve = j.despues(20, () -> {
            suenaBloque(j, m, base, .7F, 1.1F);
            c.discard();
            s(j).sueltos.remove(c);
        });
        if (!vuelve) {
            // Sin turno para volver, la copia no se queda flotando.
            c.discard();
            s(j).sueltos.remove(c);
        }
    }

    /** Lo que hace cada material al golpear. */
    private void pega(Portador j, BlockState m, int g, LivingEntity q, float dano, Vec3 de) {
        Vec3 lejos = llano(q.position().subtract(j.p.position()));
        ya(j, q, dano * (g == METAL ? 1.25F : 1));
        migas(j, m, q.position().add(0, .5, 0), 12, .3);
        suenaBloque(j, m, q.position(), 1, .9F);
        switch (g) {
            case PIEDRA -> { q.push(lejos.x * .8, .25, lejos.z * .8); q.hurtMarked = true; }
            case MADERA -> { q.push(0, .55, 0); q.hurtMarked = true; }
            case ARENA -> {
                if (q instanceof Mob x && q.getMaxHealth() < 100) x.setTarget(null);
                q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, false));
            }
            case VIDRIO -> { q.push(lejos.x * 1.3, .05, lejos.z * 1.3); q.hurtMarked = true; }
            default -> q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3, false, false));
        }
        if (j.vivo.rango() >= 2) {
            if (caliente(m)) q.setSecondsOnFire(4);
            if (deMuro(m)) q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, false));
        }
    }

    /** L2 a un enemigo cerca de la cuña: el constructo se le planta delante. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (!s.hay()) return falta(j, "constructo");
        if (q.position().distanceTo(s.casa) > RADIO + 1) return falta(j, "fuera");
        if (s.empacado) {
            suenaBloque(j, s.cuerpo.get(0).bloque(), s.en, .8F, .5F);
            return falta(j, "empacado");
        }
        if (!j.lista(E_MANDA, 15)) return false;
        // Al metal le gustan las órdenes. A los demás, tres seguidas los empacan.
        s.mandadas = j.ahora() - s.mando < 60 ? s.mandadas + 1 : 1;
        s.mando = j.ahora();
        if (s.mandadas >= 3 && s.genio != METAL) {
            s.empacado = true;
            j.anima(EMPACADO, 30);
            suenaBloque(j, s.cuerpo.get(0).bloque(), s.en, 1, .5F);
            dice(j, "se_empaco");
            return true;
        }
        s.manda = q;
        s.listo = Math.min(s.listo, j.ahora() + 10);
        Vec3 d = q.position().add(llano(j.p.position().subtract(q.position())).scale(1.1));
        anda(j, d, 8);
        if (q instanceof Mob m && q.getMaxHealth() < 100) m.setTarget(null);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
        j.deja(q, Estado.DISTRAIDO, 100);
        j.gesto(G_TOPE, q.position());
        return true;
    }

    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (!s.hay()) return falta(j, "constructo");
        if (q.position().distanceTo(s.casa) > RADIO) return falta(j, "fuera");
        if (!j.lista(E_TAPA, 200)) return false;
        anda(j, q.position().add(llano(q.getViewVector(1))), 8);
        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, false, true));
        j.gesto(G_TOPE, q.position());
        return true;
    }

    /** En el suelo clava la cuña y despierta ese material. En el constructo, le saca la llave. En una pared, la escucha. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        Suyo s = s(j);
        if (s.hay() && (b.equals(s.clavada.below()) || Vec3.atBottomCenterOf(b.above()).distanceTo(s.en) < .9)) return derrumba(j);
        ItemStack mano = j.p.getMainHandItem();
        if (!sirve(st)) return falta(j, "material");
        if (cara != Direction.UP) {
            j.suena(st.getSoundType().getHitSound(), 1, .6F + .15F * genio(st));
            j.gesto(G_ESCUCHA, Vec3.atCenterOf(b).add(Vec3.atLowerCornerOf(cara.getNormal()).scale(.5)));
            dice(j, "genio." + genio(st));
            return true;
        }
        if (!j.mundo().getBlockState(b.above()).getCollisionShape(j.mundo(), b.above()).isEmpty()) return falta(j, "espacio");
        boolean pronto = j.vivo.propio(PRIMERO) != 0 && j.vivo.propio(PRIMERO) == Block.getId(st);
        if (j.falta(E_CLAVA) > (pronto ? 40 : 0)) return falta(j, "cansado");
        boolean tallada = esCuna(mano);
        BlockState a = st, otro = null;
        boolean chueca = false;
        if (tallada && mano.getTag() != null) {
            var bloques = j.mundo().holderLookup(net.minecraft.core.registries.Registries.BLOCK);
            BlockState x = NbtUtils.readBlockState(bloques, mano.getTag().getCompound("abajo")), y = NbtUtils.readBlockState(bloques, mano.getTag().getCompound("arriba"));
            if (sirve(x)) a = x;
            if (sirve(y)) otro = y;
            chueca = mano.getTag().getBoolean("chueca");
        } else if (j.vivo.rango() >= 1) {
            otro = st;
        }
        clava(j, b.above(), a, otro, tallada, chueca);
        return true;
    }

    private void clava(Portador j, BlockPos b, BlockState abajo, @Nullable BlockState arriba, boolean tallado, boolean chueco) {
        Suyo s = s(j);
        s.cuerpo.forEach(Cuerpo::discard);
        s.cuerpo.clear();
        j.lista(E_CLAVA, 80);
        s.clavada = b.immutable();
        s.casa = s.en = Vec3.atBottomCenterOf(b);
        s.cuerpo.add(new Cuerpo(j.mundo(), abajo, s.casa));
        if (arriba != null) s.cuerpo.add(new Cuerpo(j.mundo(), arriba, s.casa));
        toma(j, abajo);
        s.genio = genio(abajo);
        s.aguante = AGUANTE[s.genio] * (tallado ? 3 : 2) / 2 + j.vivo.rango();
        s.tallado = tallado;
        s.chueco = chueco;
        s.empacado = s.peleo = false;
        s.mandadas = 0;
        s.manda = null;
        s.hasta = j.ahora() + (long) (j.n("dura", 900) * (tallado ? 2 : 1));
        s.listo = j.ahora() + 20;
        j.despues(1, () -> { if (s.hay()) acomoda(s, .2F, 8); });
        j.gesto(G_CUNA, s.casa);
        suenaBloque(j, abajo, s.casa, 1, .8F);
        migas(j, abajo, s.casa, 16, .3);
        dice(j, "despierta." + s.genio);
        j.avisa(Hecho.PROPIO_A, 1, null);
    }

    /** Pone cada bloque en su sitio según la forma: uno sobre otro, o lado a lado. */
    private static void acomoda(Suyo s, float giro, int ticks) { acomoda(s, giro, ticks, 0); }

    private static void acomoda(Suyo s, float giro, int ticks, double salto) {
        Vec3 d = s.en.subtract(s.casa).add(0, salto, 0);
        boolean solo = s.cuerpo.size() == 1;
        float mide = solo ? .9F : .8F;
        Vec3 lado = new Vec3(Math.cos(giro), 0, -Math.sin(giro)).scale(.42);
        for (int i = 0; i < s.cuerpo.size(); i++) {
            Vec3 x = solo ? d : s.ancho ? d.add(lado.scale(i == 0 ? 1 : -1)) : d.add(s.chueco && i == 1 ? .2 : 0, i * .8, 0);
            s.cuerpo.get(i).va(x, giro + (i == 1 && s.chueco ? .5F : 0), mide, ticks);
        }
    }

    /** Un paso a saltito hasta ese punto, sin salir de lo que cuida. */
    private static void anda(Portador j, Vec3 a, int ticks) {
        Suyo s = s(j);
        Vec3 d = a.subtract(s.casa);
        if (d.length() > RADIO) d = d.normalize().scale(RADIO);
        Vec3 antes = s.en, hasta = s.casa.add(d);
        float giro = (float) Math.atan2(hasta.x - antes.x, hasta.z - antes.z);
        s.ancho = (j.vivo.modo() & 1) == 1;
        s.en = antes.add(hasta).scale(.5);
        acomoda(s, giro, ticks / 2, .35);
        s.en = hasta;
        j.despues(ticks / 2, () -> { if (s.hay()) acomoda(s, giro, ticks - ticks / 2, 0); });
    }

    /** Le saca la llave: se viene abajo encima de lo que tenga cerca. */
    private boolean derrumba(Portador j) {
        Suyo s = s(j);
        if (!s.hay()) return falta(j, "constructo");
        float d = j.n("derrumbe", 8) * (s.tallado ? 1.3F : 1) * (s.cuerpo.size() > 1 ? 1.25F : 1);
        BlockState b = s.cuerpo.get(0).bloque();
        Vec3 en = s.en;
        for (LivingEntity q : j.enemigosCerca(en, 2.5)) {
            pega(j, b, s.genio, q, d, en);
            j.deja(q, Estado.DISTRAIDO, 60);
        }
        migas(j, b, en, 40, .9);
        j.gesto(G_CAE, en);
        suenaBloque(j, b, en, 1.4F, .6F);
        termina(j);
        return true;
    }

    private static void termina(Portador j) {
        Suyo s = s(j);
        s.cuerpo.forEach(Cuerpo::discard);
        s.cuerpo.clear();
        s.manda = null;
        s.empacado = false;
    }

    /** L2 al aire: la cuña dice de quién es y cómo está. */
    @Override
    public boolean alAire(Portador j) {
        j.gesto(G_ESCUCHA);
        BlockState m = Block.stateById(j.vivo.propio(MATERIAL));
        j.suena(m.isAir() ? SoundEvents.STONE_HIT : m.getSoundType().getHitSound(), .8F, 1.2F);
        dice(j, j.vivo.animo() == CON_GANAS ? "con_ganas" : m.isAir() ? "sin_material" : "genio." + genio(m));
        return true;
    }

    /** Alto pelea, ancho tapa. Hacen falta dos bloques: Llama, o una cuña tallada. */
    @Override
    public boolean cambia(Portador j) {
        Suyo s = s(j);
        if (j.vivo.rango() < 1 && !(s.hay() && s.cuerpo.size() > 1)) return falta(j, "llama");
        j.vivo.modo(j.vivo.modo() ^ 1);
        dice(j, "forma." + (j.vivo.modo() & 1));
        if (s.hay()) {
            s.ancho = (j.vivo.modo() & 1) == 1;
            acomoda(s, .2F, 8);
        }
        return true;
    }

    @Override public boolean ordena(Portador j) { return derrumba(j); }

    // ---------------------------------------------------------------- el constructo

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        if (j.vivo.animo() == 0 && j.falta(E_CASA) == 0) {
            // Cerca de los suyos calza sola.
            BlockState piso = j.mundo().getBlockState(j.p.blockPosition().below());
            BlockState m = Block.stateById(j.vivo.propio(MATERIAL));
            if (!m.isAir() && sirve(piso) && genio(piso) == genio(m) && j.lista(E_CASA, 1200)) {
                j.anima(CONFORME, 10);
                j.suena(SoundEvents.UI_BUTTON_CLICK.value(), .25F, 1.6F);
            }
        }
        if (s.cuerpo.isEmpty()) return;
        long t = j.ahora();
        if (!s.hay() || s.casa.distanceTo(j.p.position()) > 32 || t >= s.hasta) {
            if (s.hay() && s.peleo && j.vivo.propio(PRIMERO) == 0) j.vivo.propio(PRIMERO, j.vivo.propio(MATERIAL));
            if (s.hay()) migas(j, s.cuerpo.get(0).bloque(), s.en, 20, .5);
            termina(j);
            dice(j, "se_durmio");
            return;
        }
        if (t < s.listo || s.empacado) return;
        LivingEntity q = objetivo(j, s);
        if (q == null) {
            if (s.en.distanceTo(s.casa) > .6) anda(j, s.casa, 12);
            return;
        }
        s.peleo = true;
        actua(j, s, q);
    }

    /** En qué bloque trabaja. */
    private static void ve(Portador j, Suyo s) {
        if (j.lugar() != null) s.mirado = j.mundo().getBlockState(j.lugar());
    }

    @Nullable
    private static LivingEntity objetivo(Portador j, Suyo s) {
        if (vale(j, s, s.manda)) return s.manda;
        s.manda = null;
        if (vale(j, s, s.blanco)) return s.blanco;
        s.blanco = null;
        // El metal espera la orden exacta.
        if (s.genio == METAL) return null;
        LivingEntity mejor = null;
        // La madera es curiosa y llega a todo lo que cuida; los demás, a lo que se acerca.
        double llega = s.genio == MADERA ? RADIO : 5;
        for (LivingEntity q : j.enemigosCerca(s.casa, llega)) if (mejor == null || q.position().distanceTo(s.casa) < mejor.position().distanceTo(s.casa)) mejor = q;
        return mejor;
    }

    private static boolean vale(Portador j, Suyo s, @Nullable LivingEntity q) {
        return q != null && q.isAlive() && q.level() == j.p.level() && j.enemigo(q) && q.position().distanceTo(s.casa) <= RADIO + 1;
    }

    private void actua(Portador j, Suyo s, LivingEntity q) {
        long t = j.ahora();
        s.listo = t + new int[] {60, 40, 40, 60, 60}[s.genio];
        if (s.genio == ARENA && j.p.getRandom().nextInt(3) == 0) {
            // A medio camino se le olvida.
            double a = j.p.getRandom().nextDouble() * Math.PI * 2;
            anda(j, s.en.add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5), 12);
            return;
        }
        boolean tapa = (j.vivo.modo() & 1) == 1 && s.cuerpo.size() > 1;
        Vec3 lado = s.chueco ? llano(q.position().subtract(s.en)).yRot(1.57F) : llano(s.en.subtract(q.position()));
        anda(j, tapa ? q.position().add(llano(j.p.position().subtract(q.position())).scale(1.2)) : q.position().add(lado.scale(1.1)), 10);
        BlockState b = s.cuerpo.get(0).bloque();
        if (s.genio == VIDRIO) {
            // Avisa, y se quiebra.
            j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.8F);
            j.despues(16, () -> { if (s.hay()) derrumba(j); });
            return;
        }
        float d = j.n("constructo", 4) * new float[] {1.2F, .8F, .8F, 1.7F, 1}[s.genio] * (tapa ? .5F : 1) * (s.tallado ? 1.25F : 1);
        j.despues(10, () -> {
            if (!s.hay() || !vale(j, s, q)) return;
            desde(j, q, s.en, d, true);
            Vec3 v = llano(q.position().subtract(s.casa)).scale(tapa ? .7 : s.genio == PIEDRA ? .5 : .15);
            q.push(v.x, .1, v.z);
            q.hurtMarked = true;
            if (s.genio == ARENA && q instanceof Mob m && q.getMaxHealth() < 100) m.setTarget(null);
            if (tapa) q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
            if (j.vivo.rango() >= 2 && caliente(b)) q.setSecondsOnFire(3);
            suenaBloque(j, b, s.en, .8F, 1);
            migas(j, b, q.position(), 8, .2);
        });
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        switch (h) {
            case GOLPEA -> { if (con instanceof LivingEntity q) s.blanco = q; }
            case RECIBE -> {
                // Se cruza por él mientras aguante.
                if (!(con instanceof LivingEntity q) || !s.hay() || s.empacado || !vale(j, s, q) || q.distanceTo(j.p) > 5) return;
                Vec3 v = llano(q.position().subtract(j.p.position()));
                anda(j, j.p.position().add(v.scale(.9)), 6);
                q.push(v.x * .8, .2, v.z * .8);
                q.hurtMarked = true;
                j.gesto(G_TOPE, q.position());
                suenaBloque(j, s.cuerpo.get(0).bloque(), s.en, 1, .7F);
                s.peleo = true;
                if (--s.aguante <= 0) derrumba(j);
            }
            case ROMPE -> {
                if (con instanceof BlockState b && sirve(b) && genio(b) == genio(Block.stateById(j.vivo.propio(MATERIAL)))) j.vivo.necesita(-15);
                // Cuando avisa, el bloque todavía está: es el que mira.
                if (j.p.pick(6, 1, false) instanceof BlockHitResult v && v.getType() == HitResult.Type.BLOCK) {
                    Vec3 de = Vec3.atCenterOf(v.getBlockPos());
                    j.despues(1, () -> junta(j, de));
                }
            }
            case MUERE -> recoge(j);
            default -> { }
        }
    }

    /** Lo que pica no se desparrama: cae junto a sus pies. Solo lo que salió recién del bloque que él rompió. */
    private static void junta(Portador j, Vec3 de) {
        for (ItemEntity x : j.mundo().getEntitiesOfClass(ItemEntity.class, new AABB(de, de).inflate(.9), x -> x.tickCount <= 2 && suelto(j, x))) {
            x.setPos(j.p.getX(), j.p.getY() + .2, j.p.getZ());
            x.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** No es de otro: nadie más lo tiró, y no hay otro jugador cerca que lo pueda estar buscando. */
    private static boolean suelto(Portador j, ItemEntity x) {
        if (x.getOwner() != null && x.getOwner() != j.p) return false;
        for (net.minecraft.world.entity.player.Player p : j.mundo().players()) if (p != j.p && p.distanceTo(x) < 3) return false;
        return true;
    }

    /** Alguien más anda cerca: lo que haya en el suelo puede ser suyo. */
    private static boolean acompanado(Portador j) {
        for (net.minecraft.world.entity.player.Player p : j.mundo().players()) if (p != j.p && p.distanceTo(j.p) < 32) return true;
        return false;
    }

    @Override
    public boolean decide(Portador j) {
        BlockState m = Block.stateById(j.vivo.propio(MATERIAL));
        j.gesto(G_ESCUCHA);
        for (int i = 0; i < (j.vivo.animo() == CON_GANAS ? 4 : 2); i++) {
            float tono = 1 + .1F * i;
            j.despues(1 + 4 * i, () -> j.suena(m.isAir() ? SoundEvents.STONE_HIT : m.getSoundType().getHitSound(), .6F, tono));
        }
        if (j.vivo.animo() == CON_GANAS) dice(j, "con_ganas");
        return true;
    }

    /** Dos bloques encajados caben en una cuña. Si los golpes no fueron parejos, sale chueca: embiste de lado. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        // El segundo bloque es el que puso, no otro que lleve ahora en la mano.
        BlockState a = s.mirado, b = j.puesto(2).getItem() instanceof BlockItem x && sirve(x.getBlock().defaultBlockState()) ? x.getBlock().defaultBlockState() : null;
        if (a == null) a = Block.stateById(j.vivo.propio(MATERIAL));
        if (!sirve(a)) return que;
        // Sin el segundo bloque, la cuña guarda uno solo.
        if (b != null && !j.gasta(2)) b = null;
        toma(j, a);
        que.getOrCreateTag().put("abajo", NbtUtils.writeBlockState(a));
        if (b != null) que.getOrCreateTag().put("arriba", NbtUtils.writeBlockState(b));
        que.getOrCreateTag().putBoolean("chueca", calidad < 2);
        dice(j, calidad < 2 ? "chueca" : "derecha");
        return que;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("puno_prestado", 100, (j, fuerza) -> {
                LivingEntity q = blancoDelPuno(j);
                if (q == null) return falta(j, "enemigo");
                BlockPos b = muro(j, q);
                if (b == null) return falta(j, "suelo");
                lanza(j, b, q, 4 + 2 * fuerza);
                return true;
            }, j -> blancoDelPuno(j) != null),
            new Conjuro("despertar", 240, (j, fuerza) -> {
                BlockPos b = null;
                if (j.p.pick(8, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && sirve(j.mundo().getBlockState(h.getBlockPos()))) b = h.getBlockPos();
                if (b == null) b = suelo(j, j.p.blockPosition());
                if (b == null) return falta(j, "material");
                BlockState m = j.mundo().getBlockState(b);
                Cuerpo c = new Cuerpo(j.mundo(), m, Vec3.atBottomCenterOf(b).add(0, 1, 0));
                s(j).sueltos.add(c);
                toma(j, m);
                suenaBloque(j, m, c.position(), 1, 1.2F);
                sigue(j, c, 14 + 8 * fuerza, c.position());
                j.avisa(Hecho.PROPIO_A, 1, null);
                return true;
            }, null)
        };
    }

    /** A quien mira; o, si mira un bloque, a quien esté pegado a ese bloque. */
    @Nullable
    private static LivingEntity blancoDelPuno(Portador j) {
        LivingEntity q = j.enemigoEnMira(16);
        if (q != null) return q;
        if (!(j.p.pick(16, 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return null;
        List<LivingEntity> l = j.enemigosCerca(h.getLocation(), 2);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Un bloque de pared a dos pasos del enemigo; si no hay, el de abajo. */
    @Nullable
    private static BlockPos muro(Portador j, LivingEntity q) {
        BlockPos b = q.blockPosition().above();
        for (int k = 1; k <= 2; k++) for (Direction d : Direction.Plane.HORIZONTAL) if (sirve(j.mundo().getBlockState(b.relative(d, k)))) return b.relative(d, k);
        return suelo(j, q.blockPosition());
    }

    /** Diez segundos a saltitos detrás de él, trayendo lo que haya tirado. */
    private void sigue(Portador j, Cuerpo c, int pasos, Vec3 en) {
        if (pasos <= 0 || c.isRemoved() || c.level() != j.p.level() || en.distanceTo(j.p.position()) > 24) {
            if (!c.isRemoved()) migas(j, c.bloque(), en, 14, .3);
            c.discard();
            s(j).sueltos.remove(c);
            return;
        }
        Vec3 a = j.p.position().subtract(llano(j.p.getViewVector(1)).scale(1.6)), hasta = en.distanceTo(a) < .8 ? en : en.add(a.subtract(en).normalize().scale(Math.min(4, en.distanceTo(a))));
        float giro = (float) Math.atan2(hasta.x - en.x, hasta.z - en.z);
        c.va(en.add(hasta).scale(.5).subtract(c.position()).add(0, .4, 0), giro, .7F, 6);
        j.despues(6, () -> { if (!c.isRemoved()) c.va(hasta.subtract(c.position()), giro, .7F, 6); });
        if (!acompanado(j)) for (ItemEntity x : j.mundo().getEntitiesOfClass(ItemEntity.class, new AABB(hasta, hasta).inflate(4), x -> x.isAlive() && !x.hasPickUpDelay() && suelto(j, x))) x.setPos(j.p.getX(), j.p.getY() + .2, j.p.getZ());
        if (!hasta.equals(en)) suenaBloque(j, c.bloque(), hasta, .25F, 1.5F);
        if (!j.despues(12, () -> sigue(j, c, pasos - 1, hasta))) {
            c.discard();
            s(j).sueltos.remove(c);
        }
    }
}
