package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lleva una gota con dos metales entre las puntas de la pinza. No forja: calienta, vierte y rompe. Lo vivo es el genio de esa
 * aleación, que depende de qué par le tocó, en qué orden y cuánto fuego tuvo.
 */
public final class MaestroDelCrisol extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int AVENIDA = 0, PELEADA = 1, REBELDE = 2, FRIA = 3;
    private static final int E_VIERTE = 0, E_VACIADO = 1, E_FUEGO = 2;
    private static final int G_CALIENTA = 1, G_VIERTE = 2, G_PARTE = 3, G_NOTA = 4, G_GOLPE = 5, G_CARGA = 6;
    /** Se guarda: 0, la gota (metal, metal, cargas de cada uno); 1, el vaciado que lleva y sus usos; 2, la peor aleación. */
    private static final int GOTA = 0, VACIADO = 1, PEOR = 2;
    private static final String T = "codecinis.viva.maestro_del_crisol.";
    private static final int CARGAS = 8, CAMBIO = 200;
    private static final String CAMBIADO = "cambiado";

    /** Cada uno tiene su punto, en ticks de fuego, y su rasgo. */
    private enum Metal {
        HIERRO(Items.IRON_INGOT, 38), COBRE(Items.COPPER_INGOT, 28), ORO(Items.GOLD_INGOT, 18), NETHERITA(Items.NETHERITE_SCRAP, 48);
        final Item item;
        final int punto;
        Metal(Item i, int p) { item = i; punto = p; }
        Component dice() { return Component.translatable(T + "metal." + name().toLowerCase(Locale.ROOT)); }
    }

    /** Lo que se lleva del enemigo que partió, y lo que estampa en arena. */
    private enum Cosa {
        PATA, COSTADO, COSTILLA, MANO, TROZO, PLUMA, FLOR, HUESO, FLECHA;
        Component dice() { return Component.translatable(T + "cosa." + name().toLowerCase(Locale.ROOT)); }
        static Cosa de(LivingEntity q) {
            return q instanceof Spider ? PATA : q instanceof Creeper ? COSTADO : q instanceof AbstractSkeleton ? COSTILLA : q instanceof Zombie ? MANO : TROZO;
        }
    }

    private record Cambio(ResourceKey<Level> mundo, BlockPos donde, BlockState antes, BlockState ahora) { }

    private static final class Suyo {
        /** Los golpes que salen con metal, y con cuánta fuerza. */
        int listos;
        float fuerza;
        boolean rebelde, calienta;
        int calor;
        int cuajado;
        long cuaja;
        String color = "";
        @Nullable Cambio cambio;
    }

    public MaestroDelCrisol() { super(19, "maestro_del_crisol"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        // Pide fuego: a los once minutos sin acercarse a uno, la gota se enfría.
        return new Reglas().pide(10)
                .crece(1, Hecho.VENCE, 8).crece(1, Hecho.HACE, 2)
                .crece(2, Hecho.VENCE, 40).crece(2, Hecho.HACE, 6)
                .crece(3, Hecho.VENCE, 110).crece(3, Hecho.PROPIO_B, 20)
                .crece(4, Hecho.VENCE, 260).crece(4, Hecho.HACE, 20);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.IMPREGNADO, Estado.QUEBRADO); }
    @Override public int modos() { return Metal.values().length; }
    @Override public boolean taller(BlockState s) { return s.is(BlockTags.SAND); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case ESPECIAL -> metal(j, 0) != null;
            case CONJURO_A -> metal(j, 1) != null && j.enemigoEnMira(16) != null;
            case CONJURO_B -> j.mira(8) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && otro(j.mundo().getBlockState(h.getBlockPos())) != null;
            case ORDENA -> cosa(j) != null;
            case L2 -> switch (m) {
                case ENEMIGO -> metal(j, 1) != null && j.falta(E_VIERTE) == 0;
                case ALIADO -> j.mira(5) instanceof EntityHitResult e && e.getEntity() instanceof IronGolem;
                case BLOQUE -> j.mira(5) instanceof BlockHitResult h && (fuego(j.mundo().getBlockState(h.getBlockPos())) || suena(j.mundo().getBlockState(h.getBlockPos())));
                case AIRE -> j.p.getInventory().countItem(elegido(j).item) > 0;
            };
            default -> super.puede(j, b, m);
        };
    }

    private static Suyo x(Portador j) { return (Suyo) j.suyo; }

    /** La base dice lo general; un tick después, esto dice justo qué falta. */
    private static boolean no(Portador j, String clave, Object... con) {
        j.despues(1, () -> j.di(T + clave, con));
        return false;
    }

    private static void efecto(LivingEntity q, MobEffect e, int ticks, int nivel) { q.addEffect(new MobEffectInstance(e, ticks, nivel, false, false, true)); }

    @Override
    public void entra(Portador j) {
        j.suyo = new Suyo();
        // Si el juego se cerró de golpe con un bloque cambiado, vuelve ahora a lo que era.
        CompoundTag t = j.aparte().getCompound(CAMBIADO);
        if (!t.isEmpty()) {
            x(j).cambio = new Cambio(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("mundo"))), BlockPos.of(t.getLong("donde")),
                    NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), t.getCompound("antes")), NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), t.getCompound("ahora")));
            devuelve(j);
        }
        genio(j);
    }
    @Override public void sale(Portador j) { devuelve(j); }
    @Override public void muda(Portador j) { devuelve(j); x(j).listos = 0; }

    // ---------------------------------------------------------------- la gota

    private static Metal elegido(Portador j) { return Metal.values()[j.vivo.modo() % Metal.values().length]; }

    /** El primero o el segundo de la gota, si le quedan cargas. */
    @Nullable
    private static Metal metal(Portador j, int cual) {
        int v = j.vivo.propio(GOTA) >> 8 * cual & 255, n = v >> 4;
        return n == 0 ? null : Metal.values()[(v & 15) % Metal.values().length];
    }

    private static void pon(Portador j, int cual, @Nullable Metal m, int cargas) {
        int v = m == null || cargas <= 0 ? 0 : m.ordinal() | Math.min(15, cargas) << 4;
        j.vivo.propio(GOTA, j.vivo.propio(GOTA) & ~(255 << 8 * cual) | v << 8 * cual);
    }

    private static int cargas(Portador j, int cual) { return j.vivo.propio(GOTA) >> 8 * cual + 4 & 15; }

    private static void gasta(Portador j) {
        for (int i = 1; i >= 0; i--) if (metal(j, i) != null) pon(j, i, metal(j, i), cargas(j, i) - 1);
        // Si se acaba el primero, el segundo ocupa su lugar.
        if (metal(j, 0) == null && metal(j, 1) != null) {
            pon(j, 0, metal(j, 1), cargas(j, 1));
            pon(j, 1, null, 0);
        }
        genio(j);
    }

    /** Se llevan bien 1, se aguantan 0, no se soportan −1. El orden no cambia esto: cambia el golpe. */
    private static int trato(@Nullable Metal a, @Nullable Metal b) {
        if (a == null || b == null || a == b) return 0;
        int par = 1 << a.ordinal() | 1 << b.ordinal();
        return par == (1 << 1 | 1 << 2) || par == (1 << 2 | 1 << 3) ? 1 : par == (1 | 1 << 2) || par == (1 << 1 | 1 << 3) ? -1 : 0;
    }

    private static void genio(Portador j) {
        if (j.vivo.necesidad() >= Reglas.PIDE || j.vivo.animo() == REBELDE) return;
        boolean pelea = trato(metal(j, 0), metal(j, 1)) < 0;
        if (pelea && j.vivo.animo() != PELEADA) j.anima(PELEADA, 120);
        else if (!pelea && j.vivo.animo() == PELEADA) j.anima(AVENIDA, 1);
    }

    @Override
    public boolean cambia(Portador j) {
        super.cambia(j);
        Metal m = elegido(j);
        j.di(T + "elegido", m.dice(), j.p.getInventory().countItem(m.item));
        return true;
    }

    /** L2 a la nada: la pinza se come un lingote. El que había primero pasa a segundo. */
    @Override
    public boolean alAire(Portador j) {
        Metal m = elegido(j);
        if (metal(j, 0) == m && cargas(j, 0) >= CARGAS) return no(j, "falta.lleno", m.dice());
        Inventory i = j.p.getInventory();
        int k = i.findSlotMatchingItem(new ItemStack(m.item));
        if (k < 0) {
            for (k = i.getContainerSize() - 1; k >= 0 && !i.getItem(k).is(m.item); k--) { }
            if (k < 0) return no(j, "falta.metal", m.dice());
        }
        if (!j.p.getAbilities().instabuild) i.removeItem(k, 1);
        if (metal(j, 0) == m) pon(j, 0, m, CARGAS);
        else if (metal(j, 1) == m) pon(j, 1, m, CARGAS);
        else {
            if (metal(j, 0) != null) pon(j, 1, metal(j, 0), cargas(j, 0));
            pon(j, 0, m, CARGAS);
        }
        genio(j);
        j.gesto(G_CARGA);
        j.suena(SoundEvents.BUCKET_FILL_LAVA, .7F, 1.3F);
        int t = trato(metal(j, 0), metal(j, 1));
        if (metal(j, 1) == null) j.di(T + "carga.uno", m.dice());
        else j.di(T + (t > 0 ? "carga.bien" : t < 0 ? "carga.mal" : "carga.dos"), metal(j, 0).dice(), metal(j, 1).dice());
        if (t < 0 && j.vivo.propio(PEOR) == 0) j.vivo.propio(PEOR, 1 + metal(j, 0).ordinal() * 8 + metal(j, 1).ordinal());
        return true;
    }

    // ---------------------------------------------------------------- pelear

    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return false;
        Suyo x = x(j);
        float dano = j.n("golpe", 6);
        boolean parte = x.cuajado == q.getId() && j.ahora() < x.cuaja;
        if (parte) dano += j.n("parte", 7);
        if (j.vivo.animo() == FRIA) dano *= .85F;
        else if (x.calor > 0) dano += 1;                            // caliente, ablanda donde toca
        if (!j.hiere(q, dano)) return false;
        j.suena(SoundEvents.ANVIL_PLACE, .25F, j.vivo.animo() == FRIA ? .6F : 1.8F);
        if (x.calor > 0) q.setSecondsOnFire(2);
        if (x.listos > 0 && metal(j, 0) != null) {
            x.listos--;
            Metal a = metal(j, 0), b = metal(j, 1);
            rasgo(j, q, a, x.fuerza);
            // El segundo llega después y a medias; desde Corona, entero.
            if (b != null) j.despues(6, () -> { if (q.isAlive()) rasgo(j, q, b, x.fuerza * (j.vivo.rango() >= 3 ? 1 : .5F)); });
            if (x.rebelde) engancha(j, q);
            j.gesto(G_GOLPE, q.position().add(0, q.getBbHeight() * .5, 0));
            nota(j, a, b);
            gasta(j);
        }
        if (parte) parte(j, q);
        return true;
    }

    /** La nota dice cómo se llevan: larga y limpia, o temblando. */
    private static void nota(Portador j, Metal a, @Nullable Metal b) {
        int t = trato(a, b);
        j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), 1, .7F + .2F * a.ordinal());
        if (b == null) return;
        j.despues(t < 0 ? 2 : 5, () -> j.suena(t < 0 ? SoundEvents.NOTE_BLOCK_DIDGERIDOO.value() : SoundEvents.NOTE_BLOCK_BELL.value(), 1, .7F + .2F * b.ordinal() + (t < 0 ? .07F : 0)));
    }

    private static void rasgo(Portador j, LivingEntity q, Metal m, float f) {
        q.invulnerableTime = 0;
        float d = j.n("rasgo", 4) * f;
        switch (m) {
            case HIERRO -> {                                        // pesa
                j.hiere(q, d);
                efecto(q, MobEffects.MOVEMENT_SLOWDOWN, (int) (60 * f), 2);
                q.push(0, -.4, 0);
                j.suena(SoundEvents.ANVIL_LAND, .4F, .8F);
            }
            case COBRE -> {                                         // conduce: pasa a otro, y con lluvia a dos
                j.hiere(q, d * .6F);
                int van = j.mundo().isRainingAt(q.blockPosition()) ? 2 : 1;
                for (LivingEntity o : j.enemigosCerca(q.position(), 4)) {
                    if (o == q || van-- <= 0) continue;
                    j.hiere(o, d);
                    j.gesto(G_NOTA, o.position().add(0, o.getBbHeight() * .5, 0));
                }
                j.suena(SoundEvents.COPPER_HIT, 1, 1.6F);
            }
            case ORO -> {                                           // calma: olvida a quién seguía
                j.hiere(q, d * .4F);
                efecto(q, MobEffects.WEAKNESS, (int) (100 * f), 1);
                if (q instanceof Mob k && f > .4F) { k.setTarget(null); efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 30, 4); }
                j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4F);
            }
            case NETHERITA -> {                                     // quema por dentro
                j.hiere(q, d * 1.3F);
                q.setSecondsOnFire((int) Math.ceil(5 * f));
                j.suena(SoundEvents.FIRECHARGE_USE, .6F, .7F);
            }
        }
    }

    /** Rebelde: él quería una hoja y le salió un gancho. */
    private static void engancha(Portador j, LivingEntity q) {
        Vec3 v = j.p.position().subtract(q.position()).multiply(1, 0, 1).normalize();
        q.push(v.x * .7, .2, v.z * .7);
        q.hurtMarked = true;
        x(j).rebelde = false;
        j.di(T + "gancho");
    }

    // ---- calentar

    private static final String[] COLORES = {"rojo", "naranja", "amarillo", "blanco"};

    /** Cuánto fuego lleva: en el Nether corre, con lluvia o fría se demora. */
    private static int fuego(Portador j, int ticks) {
        float f = j.p.level().dimensionType().ultraWarm() || j.p.isOnFire() ? 1.3F : j.p.isInWaterOrRain() ? .7F : 1;
        return (int) (ticks * f * (j.vivo.animo() == FRIA ? .75F : 1));
    }

    private static int color(int fuego) { return fuego < 13 ? -1 : fuego < 23 ? 0 : fuego < 33 ? 1 : fuego < 43 ? 2 : fuego < 56 ? 3 : 4; }

    @Override
    public boolean especial(Portador j) {
        if (metal(j, 0) == null) return no(j, "falta.gota");
        x(j).color = "";
        x(j).calienta = true;
        sostiene(j, 9);
        return true;
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        Metal m = metal(j, 0);
        if (m == null || !x(j).calienta) return;
        int c = color(fuego(j, ticks));
        j.gesto(G_CALIENTA);
        if (c < 0) return;
        String s = c > 3 ? "pasado" : COLORES[c];
        if (s.equals(x(j).color)) return;
        x(j).color = s;
        boolean justo = c == color(m.punto);
        j.suena(justo ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.LAVA_POP, 1, .8F + .2F * c);
        j.di(T + (justo ? "color.justo" : "color"), Component.translatable(T + "color." + s), m.dice());
    }

    /** Soltar en el color del metal vuelve metal el próximo golpe. Uno al lado, a medias. Pasado, se rebela. */
    @Override
    public void suelta(Portador j, int ticks) {
        Suyo x = x(j);
        Metal m = metal(j, 0);
        // Si el especial no salió, la base igual avisa al seguir y al soltar: sin esto, se saltaba el descanso.
        if (m == null || !x.calienta) return;
        x.calienta = false;
        int c = color(fuego(j, ticks)), va = Math.abs(c - color(m.punto));
        x.calor = 6;
        x.rebelde = c > 3;
        x.listos = j.vivo.rango() >= 4 ? 3 : 1;
        x.fuerza = x.rebelde ? .8F : va == 0 ? 1 + .25F * Math.max(0, trato(m, metal(j, 1))) : va == 1 ? .6F : .3F;
        if (x.rebelde) j.anima(REBELDE, 12);
        j.vivo.necesita(-5);
        j.gesto(G_CARGA);
        j.suena(SoundEvents.FIRE_EXTINGUISH, .5F, 1.4F);
        j.di(T + (x.rebelde ? "listo.rebelde" : va == 0 ? "listo.justo" : "listo.medias"), m.dice());
    }

    // ---- verter y partir

    /** Le echa encima el segundo metal: cuaja, y el próximo golpe lo parte. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Metal b = metal(j, 1);
        if (b == null) return no(j, "falta.segundo");
        if (q.distanceToSqr(j.p) > 49) return no(j, "falta.cerca");
        if (!j.lista(E_VIERTE, (int) j.n("vierte_cada", 100))) return no(j, "falta.espera");
        pon(j, 1, null, 0);
        genio(j);
        j.gesto(G_VIERTE, q.position());
        j.suena(SoundEvents.BUCKET_EMPTY_LAVA, 1, 1.2F);
        Suyo x = x(j);
        j.despues(10, () -> {
            if (!q.isAlive()) return;
            efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 80, 3);
            j.deja(q, Estado.QUEBRADO, 120);
            x.cuajado = q.getId();
            x.cuaja = j.ahora() + 120;
            j.suena(SoundEvents.BASALT_PLACE, 1, .7F);
            j.di(T + "cuajo", b.dice());
        });
        return true;
    }

    private static void parte(Portador j, LivingEntity q) {
        Suyo x = x(j);
        x.cuajado = 0;
        j.gesto(G_PARTE, q.position().add(0, q.getBbHeight() * .5, 0));
        j.suena(SoundEvents.GLASS_BREAK, 1, .7F);
        if (q.isAlive()) return;
        Cosa c = Cosa.de(q);
        lleva(j, c, Metal.HIERRO, 1);
        j.di(T + "llevas", c.dice());
        if (q.getMaxHealth() >= 10) j.avisa(Hecho.PROPIO_B, 1, q);
    }

    // ---------------------------------------------------------------- el vaciado

    @Nullable
    private static Cosa cosa(Portador j) {
        int v = j.vivo.propio(VACIADO);
        return v == 0 ? null : Cosa.values()[(v & 255) % Cosa.values().length];
    }

    private static void lleva(Portador j, Cosa c, Metal m, int usos) { j.vivo.propio(VACIADO, c.ordinal() | m.ordinal() << 8 | usos << 16); }

    /** Cruceta derecha: usa el vaciado que cuelga del cinto. */
    @Override
    public boolean ordena(Portador j) {
        Cosa c = cosa(j);
        if (c == null) return no(j, "falta.vaciado");
        if (!j.lista(E_VACIADO, 20)) return no(j, "falta.espera");
        int v = j.vivo.propio(VACIADO), usos = v >> 16 & 255;
        Metal m = Metal.values()[(v >> 8 & 255) % Metal.values().length];
        LivingEntity q = j.enemigoEnMira(14);
        if ((c == Cosa.COSTILLA || c == Cosa.FLECHA) && q == null) return no(j, "falta.enemigo");
        int largo = m == Metal.HIERRO ? 2 : 1;
        usa(j, j.p, c, largo, q);
        // Cada metal le agrega lo suyo.
        if (m == Metal.ORO) j.cura(j.p, 4);
        if (m == Metal.NETHERITA) efecto(j.p, MobEffects.FIRE_RESISTANCE, 300, 0);
        if (m == Metal.COBRE) {
            for (ServerPlayer o : j.mundo().getEntitiesOfClass(ServerPlayer.class, j.p.getBoundingBox().inflate(6), o -> o != j.p && o.isAlive())) { usa(j, o, c, 1, null); break; }
        }
        j.gesto(G_NOTA);
        j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.2F);
        j.vivo.propio(VACIADO, usos <= 1 ? 0 : v - (1 << 16));
        j.di(T + "uso." + c.name().toLowerCase(Locale.ROOT));
        return true;
    }

    private static void usa(Portador j, LivingEntity a, Cosa c, int largo, @Nullable LivingEntity q) {
        switch (c) {
            case PATA -> { efecto(a, MobEffects.LEVITATION, 24 * largo, 3); efecto(a, MobEffects.SLOW_FALLING, 80 * largo, 0); }
            case COSTADO -> {
                if (a != j.p) return;
                j.mundo().sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, a.getX(), a.getY() + 1, a.getZ(), 2, .5, .3, .5, 0);
                j.suena(SoundEvents.GENERIC_EXPLODE, .8F, 1.2F);
                com.codecinis.terreno.Impacto.golpea(j.mundo(), a.position(), 3, j.p, 0xFF5A2C);
                for (LivingEntity o : j.enemigosCerca(a.position(), 4)) {
                    j.hiere(o, j.n("costado", 8));
                    Vec3 v = o.position().subtract(a.position()).multiply(1, 0, 1).normalize();
                    o.push(v.x * .8, .3, v.z * .8);
                    o.hurtMarked = true;
                }
            }
            case COSTILLA, FLECHA -> {
                if (q == null) return;
                j.hiere(q, j.n("costado", 8) * (c == Cosa.FLECHA ? 1.2F : 1));
                j.gesto(G_PARTE, q.position().add(0, q.getBbHeight() * .5, 0));
                j.suena(SoundEvents.ARROW_HIT, 1, .8F);
            }
            case MANO, HUESO -> efecto(a, MobEffects.ABSORPTION, 300 * largo, c == Cosa.HUESO ? 1 : 0);
            case TROZO -> efecto(a, MobEffects.DAMAGE_RESISTANCE, 100 * largo, 0);
            case PLUMA -> { efecto(a, MobEffects.JUMP, 200 * largo, 1); efecto(a, MobEffects.SLOW_FALLING, 200 * largo, 0); efecto(a, MobEffects.MOVEMENT_SPEED, 200 * largo, 0); }
            case FLOR -> {
                if (a != j.p) return;
                for (LivingEntity o : j.enemigosCerca(a.position(), 7)) {
                    efecto(o, MobEffects.WEAKNESS, 120 * largo, 1);
                    if (o instanceof Mob k) k.setTarget(null);
                    j.gesto(G_NOTA, o.position().add(0, o.getBbHeight(), 0));
                }
            }
        }
    }

    /** Lo que sale de la arena no es un objeto: cuelga del cinto, y la cosa estampada volvió a su mano. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Cosa c = Cosa.valueOf(r.nombre.substring(0, r.nombre.indexOf('_')).toUpperCase(Locale.ROOT));
        boolean raro = que.is(Items.AMETHYST_SHARD);
        lleva(j, c, elegido(j), raro ? 3 : calidad == 2 ? 2 : 1);
        j.despues(2, () -> j.di(T + (raro ? "raro" : "vaciado"), c.dice(), elegido(j).dice()));
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- el mundo

    private static boolean fuego(BlockState s) {
        return s.getFluidState().is(FluidTags.LAVA) || s.is(BlockTags.FIRE) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.LAVA_CAULDRON) || s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)
                || s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) && s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) && s.hasBlockEntity();
    }

    private static boolean suena(BlockState s) {
        SoundType t = s.getSoundType();
        return t == SoundType.METAL || t == SoundType.COPPER || t == SoundType.ANVIL || t == SoundType.NETHERITE_BLOCK || t == SoundType.CHAIN || t == SoundType.LANTERN || s.is(Blocks.BELL);
    }

    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (fuego(s)) {
            j.vivo.necesita(-60);
            x(j).calor = 20;
            j.gesto(G_CARGA);
            j.suena(SoundEvents.LAVA_AMBIENT, 1, 1.4F);
            j.di(T + "calienta");
            return true;
        }
        if (!suena(s)) return no(j, "falta.bloque");
        // El metal contesta con su nota: grave, duro; aguda, blando.
        float duro = Math.max(0, s.getDestroySpeed(j.mundo(), b));
        j.gesto(G_NOTA, b.getCenter());
        j.suena(SoundEvents.NOTE_BLOCK_BELL.value(), 1, Math.max(.5F, 1.9F - .2F * duro));
        // Desde Fragua lo entiende.
        j.di(T + (j.vivo.rango() < 2 ? "oye" : duro >= 5 ? "oye.duro" : "oye.blando"));
        return true;
    }

    /** A un gólem de hierro le tapa la grieta con un lingote. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (!(q instanceof IronGolem)) return no(j, "falta.golem");
        if (q.getHealth() >= q.getMaxHealth()) { j.gesto(G_NOTA, q.position().add(0, 1.6, 0)); j.di(T + "golem.sano"); return true; }
        if (metal(j, 0) != Metal.HIERRO && metal(j, 1) != Metal.HIERRO) return no(j, "falta.hierro");
        int k = metal(j, 0) == Metal.HIERRO ? 0 : 1;
        pon(j, k, Metal.HIERRO, cargas(j, k) - 1);
        j.cura(q, 12);
        j.gesto(G_VIERTE, q.position());
        j.suena(SoundEvents.IRON_GOLEM_REPAIR, 1, 1);
        return true;
    }

    @Override
    public void segundo(Portador j) {
        Suyo x = x(j);
        if (x.calor > 0) x.calor--;
        if (j.p.isOnFire() || j.p.isInLava()) j.vivo.necesita(-10);
        // Corona: el fuego no lo hiere.
        if (j.vivo.rango() >= 3 && j.lista(E_FUEGO, 200)) efecto(j.p, MobEffects.FIRE_RESISTANCE, 260, 0);
        genio(j);
    }

    @Override
    public boolean decide(Portador j) {
        if (metal(j, 0) == null) return false;
        j.gesto(G_CALIENTA);
        // La peor aleación que hizo quedó en la pinza: suena antes de que otra salga mal.
        boolean mala = j.vivo.animo() == PELEADA && j.vivo.propio(PEOR) != 0;
        j.suena(mala ? SoundEvents.NOTE_BLOCK_DIDGERIDOO.value() : SoundEvents.LAVA_POP, .7F, j.vivo.animo() == FRIA ? .5F : 1.2F);
        if (j.vivo.animo() == FRIA) j.di(T + "fria");
        return true;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("dos_metales", 160, (j, fuerza) -> {
                LivingEntity q = j.enemigoEnMira(16);
                if (q == null) return no(j, "falta.enemigo");
                Metal a = metal(j, 0), b = metal(j, 1);
                if (b == null) return no(j, "falta.dos");
                float f = .5F + .3F * fuerza;
                j.gesto(G_GOLPE, q.position().add(0, q.getBbHeight() * .5, 0));
                rasgo(j, q, a, f);
                j.despues(4, () -> {
                    if (!q.isAlive()) return;
                    rasgo(j, q, b, f);
                    // Si no se soportan, chocan: salpica a los demás.
                    if (trato(a, b) < 0) for (LivingEntity o : j.enemigosCerca(q.position(), 3)) if (o != q) j.hiere(o, 3 * f);
                });
                nota(j, a, b);
                gasta(j);
                return true;
            }, j -> metal(j, 1) != null && j.enemigoEnMira(16) != null),
            new Conjuro("punto_justo", 100, MaestroDelCrisol::cambiaBloque, null)
        };
    }

    /** El otro estado de cada bloque. */
    @Nullable
    private static BlockState otro(BlockState s) {
        if (s.is(Blocks.SAND) || s.is(Blocks.RED_SAND)) return Blocks.GLASS.defaultBlockState();
        if (s.is(Blocks.GLASS)) return Blocks.SAND.defaultBlockState();
        if (s.is(Blocks.ICE)) return Blocks.WATER.defaultBlockState();
        if (s.is(Blocks.WATER) && s.getFluidState().isSource()) return Blocks.ICE.defaultBlockState();
        if (s.is(Blocks.CLAY)) return Blocks.TERRACOTTA.defaultBlockState();
        if (s.is(Blocks.COBBLESTONE)) return Blocks.STONE.defaultBlockState();
        if (s.is(Blocks.STONE)) return Blocks.COBBLESTONE.defaultBlockState();
        if (s.is(Blocks.MUD)) return Blocks.PACKED_MUD.defaultBlockState();
        return null;
    }

    private static boolean cambiaBloque(Portador j, int fuerza) {
        BlockHitResult h = j.mundo().clip(new net.minecraft.world.level.ClipContext(j.p.getEyePosition(), j.p.getEyePosition().add(j.p.getViewVector(1).scale(8)),
                net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY, j.p));
        if (h.getType() != HitResult.Type.BLOCK) return no(j, "falta.estado");
        BlockPos b = h.getBlockPos();
        BlockState s = j.mundo().getBlockState(b), o = otro(s);
        if (o == null || !j.mundo().mayInteract(j.p, b)) return no(j, "falta.estado");
        devuelve(j);
        Cambio c = new Cambio(j.mundo().dimension(), b.immutable(), s, o);
        x(j).cambio = c;
        CompoundTag t = new CompoundTag();
        t.putString("mundo", c.mundo.location().toString());
        t.putLong("donde", b.asLong());
        t.put("antes", NbtUtils.writeBlockState(s));
        t.put("ahora", NbtUtils.writeBlockState(o));
        j.aparte().put(CAMBIADO, t);
        j.mundo().setBlock(b, o, 2);
        j.gesto(G_NOTA, b.getCenter());
        j.suena(SoundEvents.FIRE_EXTINGUISH, .7F, 1.5F);
        j.di(T + "punto", o.getBlock().getName());
        j.despues(CAMBIO * (1 + fuerza) / 2, () -> { if (x(j).cambio == c) devuelve(j); });
        return true;
    }

    /** Vuelve a lo que era, solo si sigue siendo lo que él dejó: si alguien lo sacó, ya es suyo y no se repone. */
    private static void devuelve(Portador j) {
        Suyo x = x(j);
        Cambio c = x == null ? null : x.cambio;
        if (c == null) return;
        x.cambio = null;
        j.aparte().remove(CAMBIADO);
        ServerLevel l = j.p.server.getLevel(c.mundo);
        if (l != null && l.getBlockState(c.donde).is(c.ahora.getBlock())) l.setBlock(c.donde, c.antes, 3);
    }
}
