package com.codecinis.viva.clases;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares.Lugar;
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
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Quema para que brote. Su toque pega una espora: en tierra echa raíz y sujeta. Después hay que elegir: soplar, que quema fuerte
 * pero la suelta, o regar, que no pega pero sujeta más y sana. Ningún fuego suyo es fuego de verdad: nada se incendia.
 */
public final class BotanicoDeCeniza extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final String T = "codecinis.viva.botanico_de_ceniza.";
    private static final int ENCENDIDO = 1, AGRADECIDO = 2, CANSADO = 3;
    private static final int G_ESPORA = 1, G_RAIZ = 2, G_FUEGO = 3, G_RIEGO = 4, G_SOPLO = 5, G_SIEMBRA = 6, G_BROTE = 7;
    private static final int E_RIEGA = 0, E_CUIDA = 1, E_SITIO = 2, E_MISMO = 3, E_CALMA = 4;
    /** Lo primero que quemó, más uno. */
    private static final int PRIMERA = 0;
    /** Lugares: un sitio donde ardió algo; el dato es qué. */
    private static final int SITIO = 1;
    private static final int FLOR = 0, HUESO = 1, LANA = 2, HOJA = 3, MADERA = 4, BRASA = 5;
    private static final String[] ASPECTOS = {"flor", "hueso", "lana", "hoja", "madera", "brasa"};
    private static final int DIA = 1200;

    private static RegistryObject<Block> planta;
    private static RegistryObject<Item> suObjeto;

    /** Pegada a un enemigo, o en el suelo esperando. */
    private static final class Espora {
        @Nullable LivingEntity q;
        @Nullable Vec3 suelo;
        boolean raiz, brasa;
        float dano;
        long hasta, otraRaiz;
        Vec3 donde() { return q != null ? q.position() : suelo; }
    }

    private static final class Suyo {
        final List<Espora> esporas = new ArrayList<>();
        Vec3 fuego = Vec3.ZERO;
        int sitio;
    }

    public BotanicoDeCeniza() { super(11, "botanico_de_ceniza"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    public void registra(IEventBus modBus) {
        if (modBus == null || planta != null) return;
        DeferredRegister<Block> b = DeferredRegister.create(ForgeRegistries.BLOCKS, CodeCinis.ID);
        DeferredRegister<Item> i = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
        planta = b.register("planta_de_ceniza", Planta::new);
        suObjeto = i.register("planta_de_ceniza", () -> new BlockItem(planta.get(), new Item.Properties()));
        b.register(modBus);
        i.register(modBus);
    }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .si(Hecho.DUERME, -100, 0, 1)
                .si(Hecho.LLUEVE, -40, AGRADECIDO, 20)
                .si(Hecho.HACE, -30, AGRADECIDO, 30)
                .crece(1, Hecho.PROPIO_B, 6)                                    // PROPIO_B: quemó una raíz
                .crece(2, Hecho.PROPIO_B, 40).crece(2, Hecho.HACE, 3)
                .crece(3, Hecho.VENCE, 150).crece(3, Hecho.HACE, 8)
                .crece(4, Hecho.PROPIO_B, 250).crece(4, Hecho.HACE, 15)
                .oye(Hecho.MUERE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.IMPREGNADO, Estado.RESPALDADO); }
    @Override public boolean taller(BlockState s) { return s.is(BlockTags.DIRT) || s.is(Blocks.FARMLAND); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void sale(Portador j) { j.suyo = null; }
    @Override public void muda(Portador j) { j.suyo = new Suyo(); }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** Un golpe sin nadie delante: silba y no reclama, porque así empieza también el mantenido. */
    private static boolean alVacio(Portador j) { suena(j, SoundEvents.PLAYER_ATTACK_WEAK, .5F, .8F); return true; }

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

    private static boolean tierra(BlockState s) { return s.is(BlockTags.DIRT) || s.is(Blocks.FARMLAND) || s.is(BlockTags.SAND); }

    /** Las que siguen vivas. */
    private static List<Espora> esporas(Portador j) {
        long t = j.ahora();
        s(j).esporas.removeIf(e -> e.hasta <= t || e.q != null && (!e.q.isAlive() || e.q.level() != j.p.level()));
        return s(j).esporas;
    }

    @Nullable
    private static Espora de(Portador j, LivingEntity q) {
        for (Espora e : esporas(j)) if (e.q == q) return e;
        return null;
    }

    private static void polvo(Portador j, ParticleOptions que, Vec3 v, int n, double ancho, double alto) {
        j.mundo().sendParticles(que, v.x, v.y + alto, v.z, n, ancho, alto * .6, ancho, .01);
    }

    // ---------------------------------------------------------------- pelear

    /** Lanza una espora que se pega. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(10);
        if (q == null) return alVacio(j);
        if (!j.hiere(q, j.n("golpe", 4))) return false;
        suena(j, SoundEvents.AZALEA_LEAVES_PLACE, 1, 1.3F);
        pega(j, q);
        return true;
    }

    private void pega(Portador j, LivingEntity q) {
        Espora e = de(j, q);
        if (e == null) {
            e = new Espora();
            e.q = q;
            if (s(j).esporas.size() >= 12) s(j).esporas.remove(0);
            s(j).esporas.add(e);
        }
        e.hasta = j.ahora() + 240;
        j.gesto(G_ESPORA, q.position());
        Espora x = e;
        if (!e.raiz && e.otraRaiz <= j.ahora()) j.despues(j.vivo.animo() == CANSADO ? 28 : 8, () -> enraiza(j, x));
    }

    /** Un paso después: en tierra echa raíz; en piedra se queda ahí, lista para arder. */
    private void enraiza(Portador j, Espora e) {
        if (e.q == null || !e.q.isAlive() || e.raiz) return;
        if (!tierra(e.q.level().getBlockState(e.q.getOnPos())) && !tierra(e.q.level().getBlockState(e.q.blockPosition().below()))) return;
        e.raiz = true;
        e.otraRaiz = j.ahora() + 160;
        e.q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3, false, false));
        j.deja(e.q, Estado.SUJETO, 100);
        j.gesto(G_RAIZ, e.q.position());
        suena(j, SoundEvents.ROOTED_DIRT_PLACE, 1, .7F);
        Espora x = e;
        j.despues(80, () -> { if (x.q != null && !x.q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) x.raiz = false; });
    }

    /** Abre la bolsa y sopla: arde toda espora del abanico, y de una a otra. */
    @Override
    public boolean especial(Portador j) {
        Vec3 a = j.p.position(), f = Vec3.directionFromRotation(0, j.p.getYRot());
        List<Espora> quedan = new ArrayList<>(esporas(j)), arden = new ArrayList<>();
        for (Espora e : quedan) {
            Vec3 d = e.donde().subtract(a).multiply(1, 0, 1);
            if (d.length() < 1.5 || d.length() <= 7 && d.normalize().dot(f) > .55) arden.add(e);
        }
        quedan.removeAll(arden);
        for (int i = 0; i < arden.size(); i++) {
            Vec3 de = arden.get(i).donde();
            for (Espora e : List.copyOf(quedan)) if (e.donde().distanceToSqr(de) <= 16 && quedan.remove(e)) arden.add(e);
        }
        j.gesto(G_SOPLO, a.add(f.scale(2)));
        suena(j, SoundEvents.BLAZE_SHOOT, .6F, .7F);
        for (int i = 1; i <= 3; i++) polvo(j, ParticleTypes.SMALL_FLAME, a.add(f.scale(i * 1.7)), 5 * i, .25 * i, .7);
        if (arden.isEmpty()) {
            // Sin esporas no quema: solo aparta.
            for (LivingEntity q : j.enemigosCerca(a.add(f.scale(2.5)), 2.5)) q.knockback(.7, -f.x, -f.z);
            j.di(T + "sin_esporas");
            return true;
        }
        int n = 0;
        for (Espora e : arden) {
            s(j).esporas.remove(e);
            j.despues(2 + Math.min(10, n++) * 3, () -> quema(j, e));
        }
        boolean mismo = j.falta(E_MISMO) > 0 && s(j).fuego.distanceToSqr(a) < 25;
        s(j).fuego = a;
        j.lista(E_MISMO, 900);
        boolean estaba = j.vivo.necesidad() >= Reglas.PIDE;
        j.vivo.necesita(mismo ? 16 : 9);
        if (j.vivo.necesidad() < Reglas.PIDE) j.anima(ENCENDIDO, 8);
        else if (!estaba) {
            j.anima(CANSADO, 1);
            j.di(T + "cansado");
        }
        return true;
    }

    private void quema(Portador j, Espora e) {
        Vec3 v = e.donde();
        float d = (e.brasa ? e.dano : j.n("especial", 7)) * (e.raiz ? 1.5F : 1) * (j.vivo.animo() == CANSADO ? .6F : 1);
        j.gesto(G_FUEGO, v);
        polvo(j, ParticleTypes.FLAME, v, 14, .35, .8);
        suena(j, SoundEvents.FIRECHARGE_USE, .7F, 1.2F);
        if (e.q == null) {
            for (LivingEntity q : j.enemigosCerca(v, 2.2)) entero(j, q, d);
            return;
        }
        if (!e.q.isAlive()) return;
        entero(j, e.q, d);
        if (!e.raiz) return;
        // Desde Fragua su fuego no quema lo que él plantó: la raíz sigue.
        if (j.vivo.rango() < 2) e.q.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        j.avisa(Hecho.PROPIO_B, 1, e.q);
    }

    /** Riega la raíz: sujeta más y suelta hojas que curan. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Espora e = de(j, q);
        if (e == null || !e.raiz) return false;
        if (!j.lista(E_RIEGA, (int) j.n("riega", 80))) return no(j, "espera");
        riega(j, e);
        // En Corona las raíces se recuerdan entre ellas.
        if (j.vivo.rango() >= 3) for (Espora o : esporas(j)) if (o != e && o.raiz && o.q != null && o.q.distanceToSqr(q) <= 64) riega(j, o);
        boolean bestia = false;
        for (LivingEntity b : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(8), b -> b instanceof OwnableEntity o && j.p.getUUID().equals(o.getOwnerUUID()))) {
            j.cura(b, 4);
            polvo(j, ParticleTypes.HAPPY_VILLAGER, b.position(), 5, .4, .5);
            bestia = true;
        }
        if (!bestia) j.p.heal(2);
        suena(j, SoundEvents.BONE_MEAL_USE, 1, 1);
        return true;
    }

    private static void riega(Portador j, Espora e) {
        e.hasta = j.ahora() + 300;
        e.q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 5, false, false));
        j.deja(e.q, Estado.SUJETO, 140);
        j.gesto(G_RIEGO, e.q.position());
        polvo(j, ParticleTypes.HAPPY_VILLAGER, e.q.position(), 8, .4, .4);
        j.despues(120, () -> e.raiz = false);
    }

    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (q.getHealth() >= q.getMaxHealth()) return false;
        if (!j.lista(E_CUIDA, 100)) return no(j, "espera");
        j.cura(q, 3);
        polvo(j, ParticleTypes.HAPPY_VILLAGER, q.position(), 6, .4, .5);
        suena(j, SoundEvents.AZALEA_LEAVES_PLACE, 1, 1);
        return true;
    }

    // ---------------------------------------------------------------- el suelo

    /** En tierra deja una espora que se pega a quien la pise. A una planta de ceniza la riega. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (planta != null && s.is(planta.get())) {
            if (!j.lista(E_CUIDA, 100)) return no(j, "espera");
            if (s.getValue(Planta.BROTE) && j.p.getRandom().nextInt(3) == 0) j.mundo().setBlockAndUpdate(b, s.setValue(Planta.BROTE, false));
            j.vivo.necesita(-15);
            j.anima(AGRADECIDO, 30);
            j.gesto(G_BROTE, Vec3.atBottomCenterOf(b));
            suena(j, SoundEvents.BONE_MEAL_USE, 1, 1.2F);
            return true;
        }
        if (j.p.isShiftKeyDown() && taller(s)) return no(j, "oficio.pide");
        if (!tierra(s) || !j.mundo().getBlockState(b.above()).getCollisionShape(j.mundo(), b.above()).isEmpty()) return false;
        long hay = esporas(j).stream().filter(e -> e.q == null && !e.brasa).count();
        if (hay >= 3) return no(j, "tres");
        siembra(j, Vec3.atBottomCenterOf(b.above()), false, 0, 600);
        return true;
    }

    private void siembra(Portador j, Vec3 v, boolean brasa, float dano, int dura) {
        Espora e = new Espora();
        e.suelo = v;
        e.brasa = brasa;
        e.dano = dano;
        e.hasta = j.ahora() + dura;
        Suyo s = s(j);
        s.esporas.add(e);
        j.gesto(G_SIEMBRA, v);
        suena(j, SoundEvents.CROP_PLANTED, 1, brasa ? .6F : 1.1F);
        j.cada("suelo", 10, () -> vigila(j, s));
    }

    /** Dos veces por segundo, solo mientras haya algo sembrado: quién lo pisa. */
    private boolean vigila(Portador j, Suyo s) {
        if (j.suyo != s) return false;
        boolean queda = false;
        for (Espora e : List.copyOf(esporas(j))) {
            if (e.q != null) continue;
            List<LivingEntity> l = j.enemigosCerca(e.suelo, .6);
            if (l.isEmpty()) {
                queda = true;
                j.mundo().sendParticles(e.brasa ? ParticleTypes.SMALL_FLAME : ParticleTypes.COMPOSTER, e.suelo.x, e.suelo.y + .15, e.suelo.z, 1, .1, .05, .1, 0);
                continue;
            }
            s.esporas.remove(e);
            if (e.brasa) quema(j, e);
            else pega(j, l.get(0));
        }
        return queda;
    }

    /** Cuenta sus esporas. */
    @Override
    public boolean alAire(Portador j) {
        j.di(j.vivo.animo() == CANSADO ? T + "cansado" : T + "cuantas", esporas(j).size());
        suena(j, SoundEvents.AZALEA_LEAVES_STEP, 1, 1);
        return true;
    }

    /** De sitio en sitio: dónde ardió algo y qué tan lejos queda. */
    @Override
    public boolean cambia(Portador j) {
        List<Lugar> l = j.lugares.de(SITIO);
        l.removeIf(x -> x.mundo() != j.aqui());
        if (l.isEmpty()) return no(j, "cambia.falta");
        Lugar x = l.get(s(j).sitio++ % l.size());
        BlockPos b = BlockPos.of(x.pos());
        j.di(T + "sitio", b.getX(), b.getZ(), (int) Math.sqrt(b.distSqr(j.p.blockPosition())));
        return true;
    }

    @Override public boolean ordena(Portador j) { return no(j, "ordena.falta"); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        if (b == Boton.GOLPE) return j.enemigoEnMira(10) != null;
        if (b == Boton.CONJURO_B) return tierra(j.mundo().getBlockState(mirado(j))) || j.mundo().getBlockState(mirado(j).above()).getBlock() instanceof BaseFireBlock;
        if (b != Boton.L2) return super.puede(j, b, m);
        return switch (m) {
            case ENEMIGO -> {
                LivingEntity q = j.enemigoEnMira(16);
                Espora e = q == null ? null : de(j, q);
                yield e != null && e.raiz && j.falta(E_RIEGA) == 0;
            }
            case ALIADO -> j.falta(E_CUIDA) == 0 && j.mira(5) instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() instanceof LivingEntity q && q.getHealth() < q.getMaxHealth();
            case BLOQUE -> {
                BlockState s = j.mundo().getBlockState(mirado(j));
                yield tierra(s) || planta != null && s.is(planta.get());
            }
            default -> true;
        };
    }

    private static BlockPos mirado(Portador j) {
        HitResult h = j.p.pick(16, 1, false);
        return h instanceof BlockHitResult r && h.getType() == HitResult.Type.BLOCK ? r.getBlockPos() : BlockPos.containing(h.getLocation());
    }

    // ---------------------------------------------------------------- el jardín que vuelve

    @Override
    public void segundo(Portador j) {
        // Sin fuego, descansa de a poco.
        if (j.vivo.necesidad() > 0 && j.falta(E_MISMO) < 700 && j.lista(E_CALMA, 80)) j.vivo.necesita(-1);
        if (j.lugares.vacio() || !j.lista(E_SITIO, 200)) return;
        for (Lugar x : j.lugares.de(SITIO)) {
            BlockPos b = BlockPos.of(x.pos());
            if (x.mundo() != j.aqui() || j.ahora() / 20 - x.hora() < DIA || b.distSqr(j.p.blockPosition()) > 48 * 48 || !j.mundo().isLoaded(b)) continue;
            j.lugares.quita(x);
            int primera = j.vivo.propio(PRIMERA) - 1, sale = primera >= 0 && j.p.getRandom().nextInt(3) == 0 ? primera : (x.dato() + 1 + j.p.getRandom().nextInt(4)) % 5;
            if (!planta(j, b, sale, false)) continue;
            j.gesto(G_BROTE, Vec3.atBottomCenterOf(b));
            j.anima(AGRADECIDO, 30);
            j.di(T + "broto", (int) Math.sqrt(b.distSqr(j.p.blockPosition())));
            return;
        }
    }

    private static boolean planta(Portador j, BlockPos b, int aspecto, boolean brote) {
        if (planta == null || !j.mundo().getBlockState(b).isAir() && !j.mundo().getBlockState(b).canBeReplaced() || !j.mundo().getFluidState(b).isEmpty()) return false;
        BlockState s = planta.get().defaultBlockState().setValue(Planta.ASPECTO, aspecto).setValue(Planta.BROTE, brote);
        return s.canSurvive(j.mundo(), b) && j.p.mayInteract(j.mundo(), b) && j.mundo().setBlockAndUpdate(b, s);
    }

    /** Hasta tres, y no dos juntos. */
    private static void anota(Portador j, BlockPos b, int que) {
        List<Lugar> l = j.lugares.de(SITIO);
        if (l.size() >= 3) return;
        for (Lugar x : l) if (x.mundo() == j.aqui() && BlockPos.of(x.pos()).distSqr(b) < 144) return;
        if (tierra(j.mundo().getBlockState(b.below()))) j.recuerda(b, SITIO, que);
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        switch (h) {
            case VENCE -> { if (con instanceof LivingEntity q) anota(j, q.blockPosition(), j.p.getRandom().nextInt(5)); }
            case LLUEVE -> {
                for (Lugar x : j.lugares.de(SITIO)) {
                    BlockPos b = BlockPos.of(x.pos());
                    if (x.mundo() == j.aqui() && j.mundo().isLoaded(b)) j.mundo().sendParticles(j.p, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, b.getX() + .5, b.getY() + .5, b.getZ() + .5, 8, .4, .5, .4, .02);
                }
            }
            case MUERE -> {
                // En Ceniza Eterna, donde él cae nace un huerto.
                if (j.vivo.rango() < 4) return;
                BlockPos b = j.p.blockPosition();
                int i = 0;
                for (BlockPos k : new BlockPos[] {b, b.north(), b.south(), b.east(), b.west()}) planta(j, k, i++ % 5, false);
            }
            default -> { }
        }
    }

    @Override
    public boolean decide(Portador j) {
        if (j.vivo.animo() != CANSADO) return false;
        j.di(T + "cansado");
        suena(j, SoundEvents.AZALEA_LEAVES_FALL, 1, .6F);
        return true;
    }

    // ---------------------------------------------------------------- el huerto

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        int cual = List.of(ASPECTOS).indexOf(r.nombre);
        if (cual < 0) return que;
        if (j.vivo.propio(PRIMERA) == 0) j.vivo.propio(PRIMERA, cual + 1);
        BlockPos b = mirado(j);
        anota(j, b.above(), cual);
        Vec3 v = Vec3.atBottomCenterOf(b.above());
        j.gesto(G_FUEGO, v);
        polvo(j, ParticleTypes.ASH, v, 20, .5, .4);
        // Si el fuego se cortó antes de cubrirlo todo, a veces brota mitad planta y mitad brasa.
        return cosa(calidad < 2 && j.p.getRandom().nextInt(3) == 0 ? BRASA : cual, que.getCount());
    }

    /** La planta en la mano: al ponerla en tierra sale un brote, y al otro día es ella. */
    public static ItemStack cosa(int aspecto, int cuantas) {
        ItemStack s = new ItemStack(suObjeto.get(), cuantas);
        CompoundTag estado = new CompoundTag();
        estado.putString("aspecto", Integer.toString(aspecto));
        s.getOrCreateTag().put("BlockStateTag", estado);
        s.getOrCreateTag().putInt("CustomModelData", aspecto + 1);
        String clave = "codecinis.cosa.planta_" + ASPECTOS[aspecto];
        s.setHoverName(Component.translatable(clave).withStyle(e -> e.withItalic(false)));
        ListTag dice = new ListTag();
        dice.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable(clave + ".hace").withStyle(e -> e.withItalic(false).withColor(0xA9B59A)))));
        s.getOrCreateTagElement("display").put("Lore", dice);
        return s;
    }

    /** El único bloque nuevo. Sirve a cualquiera, no solo a él. */
    public static final class Planta extends BushBlock {
        public static final IntegerProperty ASPECTO = IntegerProperty.create("aspecto", 0, 5);
        public static final BooleanProperty BROTE = BooleanProperty.create("brote");
        private static final VoxelShape FIGURA = box(2, 0, 2, 14, 13, 14), MULLIDA = box(1, 0, 1, 15, 8, 15);

        Planta() {
            super(BlockBehaviour.Properties.of().noCollission().instabreak().randomTicks().sound(SoundType.AZALEA_LEAVES).pushReaction(PushReaction.DESTROY).noLootTable()
                    .lightLevel(s -> s.getValue(BROTE) ? 0 : s.getValue(ASPECTO) == MADERA ? 11 : s.getValue(ASPECTO) == BRASA ? 7 : 0));
            registerDefaultState(stateDefinition.any().setValue(ASPECTO, FLOR).setValue(BROTE, true));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ASPECTO, BROTE); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FIGURA; }
        @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return es(s, LANA) ? MULLIDA : Shapes.empty(); }
        @Override public boolean isRandomlyTicking(BlockState s) { return s.getValue(BROTE); }
        @Override public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) { return List.of(cosa(s.getValue(ASPECTO), 1)); }
        @Override public ItemStack getCloneItemStack(BlockGetter l, BlockPos p, BlockState s) { return cosa(s.getValue(ASPECTO), 1); }
        private static boolean es(BlockState s, int aspecto) { return !s.getValue(BROTE) && s.getValue(ASPECTO) == aspecto; }

        /** Cerca de medio día de juego. */
        @Override
        public void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (s.getValue(BROTE) && r.nextInt(6) == 0) l.setBlockAndUpdate(p, s.setValue(BROTE, false));
        }

        /** La mullida: se cae encima sin daño. */
        @Override
        public void fallOn(Level l, BlockState s, BlockPos p, Entity e, float alto) {
            if (!es(s, LANA)) super.fallOn(l, s, p, e, alto);
            else l.playSound(null, p, SoundEvents.WOOL_FALL, net.minecraft.sounds.SoundSource.BLOCKS, 1, .7F);
        }

        @Override
        public void entityInside(BlockState s, Level l, BlockPos p, Entity e) {
            if (l.isClientSide || s.getValue(BROTE) || !(e instanceof LivingEntity q) || !q.isAlive()) return;
            switch (s.getValue(ASPECTO)) {
                case FLOR -> { if (q instanceof Player && q.tickCount % 20 == 0) q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false)); }
                case HUESO -> { if (q instanceof Enemy) q.hurt(l.damageSources().cactus(), 2); }
                case HOJA -> { if (q instanceof Animal && q.tickCount % 20 == 0) q.heal(1); }
                case BRASA -> {
                    if (!(q instanceof Enemy)) return;
                    q.hurt(l.damageSources().cactus(), 8);
                    if (l instanceof ServerLevel m) m.sendParticles(ParticleTypes.FLAME, p.getX() + .5, p.getY() + .4, p.getZ() + .5, 16, .3, .3, .3, .02);
                    l.playSound(null, p, SoundEvents.FIRECHARGE_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
                    l.setBlockAndUpdate(p, s.setValue(BROTE, true));
                }
                default -> { }
            }
        }
    }

    // ---------------------------------------------------------------- sus dos conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("brasa_dormida", 120, this::brasa, null),
            new Conjuro("renuevo", 160, this::renuevo, null)
        };
    }

    /** Deja una brasa en el suelo que mira, o a los pies del enemigo que mira. */
    private boolean brasa(Portador j, int fuerza) {
        LivingEntity q = j.enemigoEnMira(12);
        BlockPos b = mirado(j);
        Vec3 v = q != null ? q.position() : j.mundo().getBlockState(b).isAir() ? null : Vec3.atBottomCenterOf(b.above());
        if (v == null) return false;
        esporas(j).removeIf(e -> e.brasa);
        siembra(j, v, true, j.n("brasa", 7) + 2 * fuerza, 600);
        return true;
    }

    /** Lo pelado y lo quemado vuelve a crecer, distinto. */
    private boolean renuevo(Portador j, int fuerza) {
        BlockPos b = mirado(j);
        ServerLevel l = j.mundo();
        RandomSource r = j.p.getRandom();
        Block[] brotes = {Blocks.GRASS, Blocks.FERN, Blocks.DANDELION, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER};
        int n = 0;
        for (int i = 0; i < 24 && n < 5 + 2 * fuerza; i++) {
            BlockPos k = i == 0 ? b : b.offset(r.nextInt(5) - 2, r.nextInt(3) - 1, r.nextInt(5) - 2);
            BlockState s = l.getBlockState(k), arriba = l.getBlockState(k.above());
            boolean fuego = arriba.getBlock() instanceof BaseFireBlock;
            if (!l.isLoaded(k) || !s.is(BlockTags.DIRT) || !arriba.isAir() && !fuego || !j.p.mayInteract(l, k)) continue;
            if (s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.ROOTED_DIRT)) l.setBlockAndUpdate(k, Blocks.GRASS_BLOCK.defaultBlockState());
            l.setBlockAndUpdate(k.above(), brotes[r.nextInt(brotes.length)].defaultBlockState());
            polvo(j, ParticleTypes.HAPPY_VILLAGER, Vec3.atBottomCenterOf(k.above()), 4, .3, .3);
            n++;
        }
        if (n == 0) return false;
        j.gesto(G_BROTE, Vec3.atBottomCenterOf(b.above()));
        suena(j, SoundEvents.BONE_MEAL_USE, 1, .8F);
        j.vivo.necesita(-8);
        return true;
    }
}
