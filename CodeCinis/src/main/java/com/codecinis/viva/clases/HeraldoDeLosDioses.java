package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares;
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
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DoorBlock;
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
 * Jura, y le va bien o mal según cumpla. Un voto es una condición y un plazo; la vela del cáliz muestra cuánto queda. El voto es
 * suyo y ante quien lo escucha.
 *
 * <p>Modo: qué voto jura (0 no retrocedo, 1 este primero, 2 nadie más cae). La necesidad es el plazo gastado. Guarda: 0 votos
 * cumplidos por clase de voto, de a ocho bits; 1 el día de la última flor; 2 la vela puesta en el cáliz (1 derecha, 2 torcida).
 * Lugares: tipo 1, cuidado por una vela; tipo 2, por un voto cumplido. El dato, los minutos que dura.
 */
public final class HeraldoDeLosDioses extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int DERECHA = 1, DUDOSA = 2;
    private static final int FIRME = 0, PRIMERO = 1, NADIE = 2;
    private static final int CUMPLIDOS = 0, FLOR = 1, VELA = 2;
    private static final int E_NOMBRA = 0, E_DA = 1, E_ROTO = 2, E_VELAS = 3;
    private static final int G_CERA = 1, G_JURA = 2, G_NOMBRA = 3, G_CUMPLE = 4, G_ROTO = 5, G_INCLINA = 6, G_LINEA = 7, G_UMBRAL = 8;
    private static final UUID PIES = UUID.fromString("5b0f6f0a-1c1b-4f0e-9a55-0c1d5e0a9a01");

    private static RegistryObject<Item> vela;

    private static final class Suyo {
        int voto = -1, dudas;
        long hasta, dura;
        Vec3 desde = Vec3.ZERO;
        @Nullable LivingEntity nombrado, cuidado;
        boolean peleo;
        // La cera sobre el último que tocó.
        @Nullable LivingEntity conCera;
        int capas;
        long cera;
        @Nullable Vec3 umbral;
        long umbralHasta;
    }

    public HeraldoDeLosDioses() { super(0, "heraldo_de_los_dioses"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_A, 3).crece(1, Hecho.VENCE, 6)
                .crece(2, Hecho.PROPIO_A, 12).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.PROPIO_A, 35).crece(3, Hecho.VENCE, 100)
                .crece(4, Hecho.PROPIO_A, 90).crece(4, Hecho.HACE, 10)
                .oye(Hecho.GOLPEA, Hecho.MUERE);
    }

    @Override
    public void registra(IEventBus modBus) {
        if (modBus == null) return;
        DeferredRegister<Item> cosas = DeferredRegister.create(ForgeRegistries.ITEMS, "codecinis");
        vela = cosas.register("vela_de_voto", () -> com.codecinis.objetos.Cosas.deClase(0, new Item.Properties().stacksTo(16)));
        cosas.register(modBus);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SENALADO, Estado.QUEBRADO); }
    @Override public int modos() { return 3; }
    @Override public boolean suArma(ItemStack s) { return super.suArma(s) || esVela(s); }
    @Override public boolean taller(BlockState s) { return s.is(BlockTags.CAULDRONS); }
    private static boolean esVela(ItemStack s) { return vela != null && !s.isEmpty() && s.is(vela.get()); }

    @Override
    public void entra(Portador j) {
        j.suyo = new Suyo();
        j.vivo.necesita(-100);
    }

    @Override public void sale(Portador j) { suelta(j); }
    @Override public void muda(Portador j) { suelta(j); }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }
    private static boolean jura(Suyo s) { return s.voto >= 0; }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- los votos

    private static void pies(Portador j, boolean firmes) {
        AttributeInstance a = j.p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (a == null) return;
        a.removeModifier(PIES);
        if (firmes) a.addTransientModifier(new AttributeModifier(PIES, "codecinis voto", 1, AttributeModifier.Operation.ADDITION));
    }

    /** Lo deja sin voto, sin premio ni castigo. */
    private static void suelta(Portador j) {
        Suyo s = s(j);
        s.voto = -1;
        s.nombrado = s.cuidado = null;
        s.umbral = null;
        pies(j, false);
        j.vivo.necesita(-100);
        j.anima(0, 1);
    }

    private void jura(Portador j, int voto, @Nullable LivingEntity con) {
        Suyo s = s(j);
        boolean larga = j.vivo.propio(VELA) != 0;
        s.voto = voto;
        s.dudas = 0;
        s.peleo = false;
        s.dura = (long) j.n("voto", 400) * (larga ? 2 : 1);
        s.hasta = j.ahora() + s.dura;
        s.desde = j.p.position();
        s.nombrado = voto == PRIMERO ? con : null;
        s.cuidado = voto == NADIE ? con : null;
        pies(j, voto == FIRME);
        j.vivo.necesita(-100);
        j.anima(DERECHA, (int) (s.dura * 7 / 200));
        j.gesto(G_JURA);
        if (con != null) j.gesto(G_NOMBRA, con.position());
        j.suena(SoundEvents.FLINTANDSTEEL_USE, .8F, .9F);
        j.suena(SoundEvents.BELL_BLOCK, .35F, .9F + .2F * voto);
        dice(j, "juro." + voto, s.dura / 20);
    }

    /** A quién cuidaría ahora: jugador, mascota, aldeano o animal, el más cercano a seis bloques. */
    @Nullable
    private static LivingEntity cuidable(Portador j) {
        LivingEntity mejor = null;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(6), q -> q != j.p && deLosSuyos(j, q)))
            if (mejor == null || q instanceof Player && !(mejor instanceof Player) || q.distanceTo(j.p) < mejor.distanceTo(j.p) && q instanceof Player == mejor instanceof Player) mejor = q;
        return mejor;
    }

    private static boolean deLosSuyos(Portador j, LivingEntity q) {
        return q.isAlive() && !q.isSpectator() && !j.enemigo(q) && (q instanceof Player || q instanceof AbstractVillager || q instanceof net.minecraft.world.entity.animal.Animal);
    }

    /** Alza el cáliz y jura lo que eligió con la cruceta. */
    @Override
    public boolean especial(Portador j) {
        if (jura(s(j))) return falta(j, "ya_juro");
        if (j.falta(E_ROTO) > 0) return falta(j, "roto");
        int voto = j.vivo.modo();
        LivingEntity con = voto == PRIMERO ? j.enemigoEnMira(16) : voto == NADIE ? cuidable(j) : null;
        if (voto == PRIMERO && con == null) return falta(j, "enemigo");
        if (voto == NADIE && con == null) return falta(j, "a_quien");
        jura(j, voto, con);
        return true;
    }

    private void duda(Portador j, Suyo s) {
        j.suena(SoundEvents.CANDLE_EXTINGUISH, 1, .7F);
        if (++s.dudas >= 3) {
            rompe(j);
            return;
        }
        j.anima(DUDOSA, 4);
        j.gesto(G_INCLINA);
        dice(j, "duda." + s.voto);
    }

    private void rompe(Portador j) {
        suelta(j);
        j.vivo.propio(VELA, 0);
        j.lista(E_ROTO, 200);
        j.gesto(G_ROTO);
        j.p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true));
        j.suena(SoundEvents.GLASS_BREAK, .8F, .6F);
        dice(j, "rompio");
    }

    /** La vela da un golpe de luz: quema a los enemigos y respalda a los suyos. */
    private void cumple(Portador j) {
        Suyo s = s(j);
        int voto = s.voto, puesta = j.vivo.propio(VELA);
        float fuerza = puesta != 0 ? 1.6F : 1;
        Vec3 en = j.p.position();
        suelta(j);
        j.vivo.propio(VELA, 0);
        int van = j.vivo.propio(CUMPLIDOS), n = van >> voto * 8 & 255;
        if (n < 255) j.vivo.propio(CUMPLIDOS, van + (1 << voto * 8));
        j.gesto(G_CUMPLE, en);
        j.suena(SoundEvents.BELL_RESONATE, .8F, 1.2F);
        j.suena(SoundEvents.PLAYER_LEVELUP, .5F, .8F);
        for (LivingEntity q : j.enemigosCerca(en, 5)) {
            ya(j, q, j.n("cumple", 7) * fuerza * (q.getMobType() == MobType.UNDEAD ? 1.4F : 1));
        }
        LivingEntity fragil = null;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, new AABB(en, en).inflate(8), q -> q == j.p || deLosSuyos(j, q))) {
            j.cura(q, 4 * fuerza);
            if (q instanceof Player && q != j.p) j.deja(q, Estado.RESPALDADO, 200);
            if (fragil == null || q.getHealth() < fragil.getHealth()) fragil = q;
        }
        // La torcida no cuida lo prometido, sino a lo más frágil que tenga cerca.
        if (puesta == 2 && fragil != null) fragil.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1, false, true));
        if (j.vivo.rango() >= 4) j.recuerda(j.p.blockPosition(), 2, 10);
        flor(j);
        dice(j, "cumplio");
        j.avisa(Hecho.PROPIO_A, 1, null);
    }

    /** Un aldeano que lo vio cumplir le deja una flor, una al día. */
    private static void flor(Portador j) {
        int dia = com.codecinis.memoria.Memoria.dia(j.mundo().getServer()) + 1;
        if (j.vivo.propio(FLOR) == dia) return;
        List<AbstractVillager> l = j.mundo().getEntitiesOfClass(AbstractVillager.class, j.p.getBoundingBox().inflate(8), LivingEntity::isAlive);
        if (l.isEmpty()) return;
        j.vivo.propio(FLOR, dia);
        AbstractVillager v = l.get(0);
        ItemEntity x = new ItemEntity(j.mundo(), v.getX(), v.getY() + .5, v.getZ(), new ItemStack(j.p.getRandom().nextBoolean() ? Items.OXEYE_DAISY : Items.CORNFLOWER));
        x.setDefaultPickUpDelay();
        j.mundo().addFreshEntity(x);
    }

    // ---------------------------------------------------------------- pelea

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        Suyo s = s(j);
        return switch (b) {
            case ESPECIAL -> !jura(s) && j.falta(E_ROTO) == 0 && switch (j.vivo.modo()) {
                case PRIMERO -> j.enemigoEnMira(16) != null;
                case NADIE -> cuidable(j) != null;
                default -> true;
            };
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_NOMBRA) == 0 && j.falta(E_ROTO) == 0;
                case ALIADO -> jura(s) && j.falta(E_DA) == 0;
                default -> true;
            };
            case CONJURO_B -> umbral(j) != null;
            default -> super.puede(j, b, m);
        };
    }

    /** Revés con el cáliz: la cera se seca encima, y cada capa lo hace más lento. Con lluvia o frío agarra al tiro; con calor, quema. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return j.enemigoEnMira(7) == null || falta(j, "cerca");
        Suyo s = s(j);
        float calor = j.mundo().getBiome(j.p.blockPosition()).value().getBaseTemperature();
        boolean frio = calor < .2F || j.mundo().isRainingAt(j.p.blockPosition().above()), quema = !frio && (calor > 1.4F || j.p.isOnFire());
        if (s.conCera != q || j.ahora() > s.cera) s.capas = 0;
        s.conCera = q;
        s.cera = j.ahora() + 100;
        s.capas = Math.min(3, s.capas + (frio ? 2 : 1));
        float d = j.n("golpe", 5.5F) + (quema ? 1 : 0);
        if (s.voto == FIRME) d *= 1.25F;
        if (s.voto == PRIMERO) d *= q == s.nombrado ? 1.35F : 1;
        j.hiere(q, d);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, s.capas - 1, false, false));
        if (quema) q.setSecondsOnFire(1);
        j.mundo().sendParticles(ParticleTypes.WAX_ON, q.getX(), q.getY() + q.getBbHeight() * .6, q.getZ(), 3 + 3 * s.capas, .3, .3, .3, 0);
        j.gesto(G_CERA, q.position());
        j.suena(SoundEvents.HONEY_BLOCK_HIT, .9F, 1.1F - .15F * s.capas);
        return true;
    }

    /** Lo nombra: desde ahí, cumplir es vencerlo a él. Sin voto, es jurar «este primero». */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (j.falta(E_ROTO) > 0) return falta(j, "roto");
        if (!j.lista(E_NOMBRA, 60)) return false;
        q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
        if (!jura(s)) {
            jura(j, PRIMERO, q);
            return true;
        }
        s.voto = PRIMERO;
        s.nombrado = q;
        s.dudas = 0;
        pies(j, false);
        j.gesto(G_NOMBRA, q.position());
        j.suena(SoundEvents.BELL_BLOCK, .4F, 1.3F);
        dice(j, "nombro");
        return true;
    }

    /** Le pasa llama de su voto: lo cura y le quita un mal, y a su vela le queda menos. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (!jura(s)) return falta(j, "voto");
        if (!j.lista(E_DA, 40)) return false;
        s.hasta -= 60;
        j.cura(q, 3);
        for (MobEffectInstance e : List.copyOf(q.getActiveEffects())) if (!e.getEffect().isBeneficial()) { q.removeEffect(e.getEffect()); break; }
        if (j.vivo.rango() >= 2 && s.voto == NADIE) s.cuidado = q;
        j.gesto(G_NOMBRA, q.position());
        j.suena(SoundEvents.CANDLE_AMBIENT, 1.5F, 1.2F);
        j.mundo().sendParticles(ParticleTypes.WAX_ON, q.getX(), q.getY() + 1, q.getZ(), 8, .3, .4, .3, 0);
        return true;
    }

    /** Enciende velas. Con una vela de voto en la mano, esa puerta o esa cama queda cuidada. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        ItemStack mano = j.p.getMainHandItem();
        if (esVela(mano)) {
            if (!(st.getBlock() instanceof DoorBlock) && !(st.getBlock() instanceof BedBlock)) return falta(j, "puerta");
            if (j.lugares.en(b.asLong(), j.aqui()) != null) return falta(j, "ya_cuidada");
            boolean torcida = mano.getTag() != null && mano.getTag().getBoolean("torcida");
            if (!j.recuerda(b, 1, torcida ? 6 : 12)) return falta(j, "muchas");
            if (!j.p.getAbilities().instabuild) mano.shrink(1);
            j.gesto(G_UMBRAL, Vec3.atBottomCenterOf(b));
            j.suena(SoundEvents.CANDLE_PLACE, 1, 1);
            dice(j, "cuidada");
            return true;
        }
        if (CandleBlock.canLight(st) && (jura(s(j)) || j.vivo.rango() >= 1)) {
            j.mundo().setBlockAndUpdate(b, st.setValue(AbstractCandleBlock.LIT, true));
            j.suena(SoundEvents.FLINTANDSTEEL_USE, .6F, 1.2F);
            return true;
        }
        j.gesto(G_INCLINA);
        j.suena(SoundEvents.HONEY_BLOCK_PLACE, .6F, 1);
        return true;
    }

    /** Dice cuánto le queda al voto. Con una vela en la mano, la pone en el cáliz para el próximo. */
    @Override
    public boolean alAire(Portador j) {
        ItemStack mano = j.p.getMainHandItem();
        if (esVela(mano)) {
            if (j.vivo.propio(VELA) != 0) return falta(j, "ya_vela");
            j.vivo.propio(VELA, mano.getTag() != null && mano.getTag().getBoolean("torcida") ? 2 : 1);
            if (!j.p.getAbilities().instabuild) mano.shrink(1);
            j.gesto(G_JURA);
            j.suena(SoundEvents.CANDLE_PLACE, 1, .8F);
            dice(j, "vela_puesta");
            return true;
        }
        Suyo s = s(j);
        j.gesto(G_INCLINA);
        j.suena(SoundEvents.CANDLE_AMBIENT, 1.5F, 1);
        if (jura(s)) dice(j, "queda." + s.voto, Math.max(0, (s.hasta - j.ahora()) / 20)); else dice(j, "sin_voto." + j.vivo.modo());
        return true;
    }

    @Override
    public boolean cambia(Portador j) {
        j.vivo.modo((j.vivo.modo() + 1) % 3);
        dice(j, "voto." + j.vivo.modo());
        return true;
    }

    /** Se arrepiente a tiempo: suelta el voto sin premio ni castigo, si todavía no dudó. */
    @Override
    public boolean ordena(Portador j) {
        Suyo s = s(j);
        if (!jura(s)) return falta(j, "voto");
        if (s.dudas > 0) return falta(j, "ya_dudo");
        suelta(j);
        j.suena(SoundEvents.CANDLE_EXTINGUISH, 1, 1);
        dice(j, "solto");
        return true;
    }

    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    // ---------------------------------------------------------------- el tiempo

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        long t = j.ahora();
        if (s.umbral != null) {
            if (t > s.umbralHasta) s.umbral = null; else aparta(j, s.umbral, 3.5, true);
        }
        if (!j.lugares.de(1).isEmpty() || !j.lugares.de(2).isEmpty()) cuida(j, t);
        if (!jura(s)) return;
        // El plazo gastado es la necesidad: desde 70, la vela está corta.
        int gastado = (int) (100 - Math.max(0, s.hasta - t) * 100 / Math.max(1, s.dura));
        j.vivo.necesita(Math.min(99, gastado) - j.vivo.necesidad());
        if (j.lista(E_VELAS, 100)) prende(j);
        switch (s.voto) {
            case FIRME -> { if (j.p.position().distanceTo(s.desde) > 5) { duda(j, s); if (jura(s)) s.desde = s.desde.lerp(j.p.position(), .35); } }
            case PRIMERO -> {
                if (s.nombrado == null || s.nombrado.isRemoved() && !s.nombrado.isDeadOrDying()) { suelta(j); dice(j, "se_fue"); return; }
                if (s.nombrado.level() != j.p.level() || s.nombrado.distanceTo(j.p) > 24) duda(j, s);
            }
            default -> {
                LivingEntity c = s.cuidado;
                if (c == null || c.isDeadOrDying()) { rompe(j); return; }
                if (c.isRemoved() || c.level() != j.p.level() || c.distanceTo(j.p) > 12) duda(j, s);
                else {
                    c.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, j.vivo.rango() >= 2 ? 1 : 0, false, false));
                    if (t % 60 < 20) j.gesto(G_NOMBRA, c.position());
                }
            }
        }
        if (!jura(s) || t < s.hasta) return;
        // Se acabó el plazo. «Este primero» solo se cumple venciéndolo.
        if (s.voto == PRIMERO) rompe(j);
        else if (s.voto == FIRME && !s.peleo) { suelta(j); dice(j, "nadie_probo"); }
        else cumple(j);
    }

    /** Las velas apagadas a dos bloques se prenden solas con un voto encendido. */
    private static void prende(Portador j) {
        BlockPos b = j.p.blockPosition();
        for (BlockPos x : BlockPos.betweenClosed(b.offset(-2, 0, -2), b.offset(2, 2, 2))) {
            BlockState st = j.mundo().getBlockState(x);
            if (!CandleBlock.canLight(st)) continue;
            j.mundo().setBlockAndUpdate(x, st.setValue(AbstractCandleBlock.LIT, true));
            j.mundo().playSound(null, x, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, .3F, 1.4F);
            return;
        }
    }

    /** Los lugares cuidados: mientras él ande cerca, ahí no entran enemigos. */
    private static void cuida(Portador j, long t) {
        for (int tipo = 1; tipo <= 2; tipo++) for (Lugares.Lugar l : List.copyOf(j.lugares.de(tipo))) {
            if (t / 20 - l.hora() > l.dato() * 60L) { j.lugares.quita(l); continue; }
            if (l.mundo() != j.aqui()) continue;
            Vec3 v = Vec3.atBottomCenterOf(BlockPos.of(l.pos()));
            if (v.distanceTo(j.p.position()) < 40) aparta(j, v, tipo == 1 ? 4 : 7, false);
        }
    }

    private static void aparta(Portador j, Vec3 v, double radio, boolean soloMuertos) {
        for (LivingEntity q : j.enemigosCerca(v, radio)) {
            if (soloMuertos && q.getMobType() != MobType.UNDEAD) continue;
            Vec3 d = q.position().subtract(v).multiply(1, 0, 1);
            d = d.lengthSqr() < .01 ? new Vec3(1, 0, 0) : d.normalize();
            q.push(d.x * .7, .15, d.z * .7);
            q.hurtMarked = true;
            if (q instanceof Mob m && q.getMaxHealth() < 100) m.setTarget(null);
            j.mundo().sendParticles(ParticleTypes.WAX_ON, q.getX(), q.getY() + 1, q.getZ(), 4, .2, .3, .2, 0);
        }
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        switch (h) {
            case GOLPEA -> {
                s.peleo = true;
                if (s.voto == PRIMERO && con instanceof LivingEntity q && q != s.nombrado && j.falta(9) == 0 && j.lista(9, 20)) duda(j, s);
            }
            case VENCE -> { if (s.voto == PRIMERO && con == s.nombrado) cumple(j); }
            case MUERE -> suelta(j);
            default -> { }
        }
    }

    /** La llama se acuesta hacia alguien que necesita ayuda. */
    @Override
    public boolean decide(Portador j) {
        j.gesto(G_INCLINA);
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(16), q -> q != j.p && deLosSuyos(j, q) && q.getHealth() < q.getMaxHealth() * .5F)) {
            j.gesto(G_NOMBRA, q.position());
            dice(j, "necesita");
            break;
        }
        j.suena(SoundEvents.CANDLE_AMBIENT, 1, .8F);
        return true;
    }

    /** Sin fuego bajo el caldero, o apurada, sale torcida. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        boolean caliente = j.mira(6) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && fuego(j.mundo().getBlockState(h.getBlockPos().below()));
        if (calidad < 2 || !caliente) {
            que.getOrCreateTag().putBoolean("torcida", true);
            dice(j, caliente ? "torcida" : "sin_fuego");
        } else dice(j, "derecha");
        return que;
    }

    private static boolean fuego(BlockState s) { return s.is(BlockTags.CAMPFIRES) || s.is(BlockTags.FIRE) || s.is(net.minecraft.world.level.block.Blocks.LAVA) || s.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK); }

    // ---------------------------------------------------------------- conjuros

    /** Entre los que tiene a la vista, el que ya decidió atacar a alguien. */
    @Nullable
    private static LivingEntity elPrimero(Portador j) {
        LivingEntity mira = j.enemigoEnMira(16);
        if (mira instanceof Mob m && m.getTarget() != null) return mira;
        for (LivingEntity q : j.enemigosCerca(j.p.position(), 8)) if (q instanceof Mob m && m.getTarget() != null && j.p.hasLineOfSight(q)) return q;
        return mira;
    }

    @Nullable
    private static BlockPos umbral(Portador j) {
        if (!(j.p.pick(8, 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return null;
        BlockPos b = h.getBlockPos();
        BlockState s = j.mundo().getBlockState(b);
        if (s.getBlock() instanceof DoorBlock || s.is(BlockTags.FENCE_GATES) || s.is(BlockTags.TRAPDOORS)) return b;
        // Un arco: el hueco junto al bloque que mira, con algo a los dos lados.
        BlockPos x = b.relative(h.getDirection());
        for (Direction d : new Direction[] {Direction.EAST, Direction.SOUTH}) if (firme(j, x.relative(d), 2, d) && firme(j, x.relative(d.getOpposite()), 2, d.getOpposite())) return x;
        return null;
    }

    private static boolean firme(Portador j, BlockPos b, int hasta, Direction d) {
        for (int i = 0; i < hasta; i++) if (!j.mundo().getBlockState(b.relative(d, i)).getCollisionShape(j.mundo(), b.relative(d, i)).isEmpty()) return true;
        return false;
    }

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("testigo", 120, (j, fuerza) -> {
                LivingEntity q = elPrimero(j);
                if (q == null) return falta(j, "enemigo");
                boolean empezo = q instanceof Mob m && m.getTarget() != null;
                j.gesto(G_LINEA, q.position());
                j.suena(SoundEvents.BELL_BLOCK, .6F, 1.5F);
                j.despues(6, () -> {
                    if (!q.isAlive()) return;
                    ya(j, q, (4 + 2 * fuerza) * (empezo ? 1.4F : 1));
                    q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                    j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8F);
                });
                return true;
            }, j -> elPrimero(j) != null),
            new Conjuro("umbral_claro", 160, (j, fuerza) -> {
                BlockPos b = umbral(j);
                if (b == null) return falta(j, "umbral");
                Suyo s = s(j);
                s.umbral = Vec3.atBottomCenterOf(b);
                s.umbralHasta = j.ahora() + 160 + 120L * fuerza;
                j.gesto(G_UMBRAL, s.umbral);
                j.suena(SoundEvents.BELL_RESONATE, .7F, 1.5F);
                aparta(j, s.umbral, 3.5, true);
                dice(j, "en_calma", 8 + 6 * fuerza);
                return true;
            }, null)
        };
    }
}
