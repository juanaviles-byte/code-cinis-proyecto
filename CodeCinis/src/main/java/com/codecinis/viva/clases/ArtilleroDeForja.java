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
import com.codecinis.viva.clases.artillero_de_forja.Boquete;
import com.codecinis.viva.clases.artillero_de_forja.Piezas;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.eventbus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

/**
 * Pega más mientras más cerca, y el tiro lo bota a él. Lo vivo es un cañón mañoso: se ensucia, se encariña con una cápsula y a
 * veces se guarda un tiro. No rompe bloques ni enciende fuego.
 */
public final class ArtilleroDeForja extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int SUAVE = 0, TIBIO = 1, ACOSTUMBRADO = 2, ATORADO = 3;
    private static final int E_CAPSULA = 0, E_SALTO = 1, E_LIMPIA = 2;
    private static final int G_TIRO = 1, G_PRESION = 2, G_IMPACTO = 3, G_CAPSULA = 4, G_LIMPIA = 5, G_HUMO = 6;
    /** Se guarda: 0, dos cápsulas (cuatro capas de tres bits y cuántas quedan); 1, si lleva la porfiada. */
    private static final int CAPSULAS = 0, PORFIADA = 1;
    private static final String T = "codecinis.viva.artillero_de_forja.";
    /** La de siempre: hierro abajo y pólvora arriba. No se gasta. */
    private static final int COMUN = Capa.HIERRO.ordinal() + 1 | Capa.POLVORA.ordinal() + 1 << 3;

    /** Lo que se pone abajo sale al final. */
    private enum Capa {
        POLVORA, CARBON, ARENA, HIERRO, TINTE, SEMILLA;
        Component dice() { return Component.translatable(T + "capa." + name().toLowerCase(Locale.ROOT)); }
        boolean es(ItemStack s) {
            return switch (this) {
                case POLVORA -> s.is(Items.GUNPOWDER);
                case CARBON -> s.is(ItemTags.COALS);
                case ARENA -> s.is(ItemTags.SAND);
                case HIERRO -> s.is(Items.IRON_NUGGET);
                case TINTE -> s.getItem() instanceof DyeItem;
                case SEMILLA -> s.is(Tags.Items.SEEDS);
            };
        }
        @Nullable static Capa de(ItemStack s) { for (Capa c : values()) if (c.es(s)) return c; return null; }
    }

    private static final class Suyo {
        int calor, iguales, ultima = -1, marca;
        /** Lo que tiene clavado, y cuándo revienta. */
        @Nullable LivingEntity clavada;
        int capas;
        long revienta;
        /** La porfiada puesta en el suelo. */
        @Nullable Vec3 mina;
        long hasta;
        /** A medio hacer: de abajo hacia arriba. */
        final List<Capa> arma = new ArrayList<>(4);
        /** La cosa exacta de cada capa, para gastar esa y no otra parecida. */
        final List<ItemStack> cosas = new ArrayList<>(4);
        int apretada;
        boolean presion;
        long tarde;
        /** Ceniza Eterna: los tiros que el cañón se quiso guardar, y si ya los soltó en esta pelea. */
        int guardados, calma;
        boolean solto;
    }

    public ArtilleroDeForja() { super(21, "artillero_de_forja"); }

    @Override public boolean encendida() { return ENCENDIDA; }
    @Override public void registra(IEventBus modBus) { if (modBus != null) Piezas.registra(modBus); }

    @Override
    protected Reglas comoEs() {
        // Pide limpieza: la mugre es la necesidad, y la pone cada tiro.
        return new Reglas()
                .crece(1, Hecho.VENCE, 8).crece(1, Hecho.HACE, 1)
                .crece(2, Hecho.VENCE, 40).crece(2, Hecho.HACE, 5)
                .crece(3, Hecho.VENCE, 110).crece(3, Hecho.HACE, 12)
                .crece(4, Hecho.VENCE, 260).crece(4, Hecho.PROPIO_B, 30)
                .oye(Hecho.CAE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SENALADO, Estado.SUJETO); }
    /** La común, y las dos que inventó. */
    @Override public int modos() { return 3; }
    @Override public boolean taller(BlockState s) { return s.is(CodeCinis.PEDESTAL.get()); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(8) != null;
            case ORDENA -> j.vivo.rango() >= 2 && j.falta(E_SALTO) == 0;
            case CONJURO_B -> j.mira(6) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && cede(j, h.getBlockPos());
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_CAPSULA) == 0;
                case BLOQUE -> j.vivo.propio(PORFIADA) != 0;
                case ALIADO -> false;
                case AIRE -> true;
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
    private static void suena(Portador j, Vec3 v, SoundEvent s, float volumen, float tono) { j.mundo().playSound(null, v.x, v.y, v.z, s, SoundSource.PLAYERS, volumen, tono); }

    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void sale(Portador j) { recoge(j); }
    @Override public void muda(Portador j) { recoge(j); }

    /** La porfiada que quedó en el suelo vuelve al cinto: no se pierde. */
    private static void recoge(Portador j) {
        Suyo x = x(j);
        if (x.mina != null) j.vivo.propio(PORFIADA, 1);
        x.mina = null;
        x.clavada = null;
        x.arma.clear();
        x.cosas.clear();
    }

    // ---------------------------------------------------------------- tirar

    /** Mientras más cerca, más pega: entera a dos bloques, un tercio a ocho. */
    private static float cerca(double d) { return (float) Math.max(.33, Math.min(1, 1 - (d - 2) * .111)); }

    @Override
    public boolean golpe(Portador j) {
        if (j.vivo.animo() == ATORADO) {
            // Suena a seco, y sale después, cuando él quiere. Avisa con humo.
            j.suena(SoundEvents.DISPENSER_FAIL, 1, .7F);
            j.gesto(G_HUMO);
            if (j.ahora() < x(j).tarde) return true;
            x(j).tarde = j.ahora() + 24;
            j.despues(22, () -> tira(j, 8, j.n("golpe", 6) * 1.2F, 1));
            j.di(T + "atorado");
            return true;
        }
        tira(j, 8, j.n("golpe", 6) * (j.vivo.animo() == ACOSTUMBRADO ? 1.1F : 1), .8F);
        return true;
    }

    /** Un tiro hacia donde mira. Sale siempre, haya o no a quién. */
    @Nullable
    private static LivingEntity tira(Portador j, double alcance, float dano, float patada) {
        Suyo x = x(j);
        LivingEntity q = j.enemigoEnMira(alcance);
        double d = q == null ? alcance : q.distanceTo(j.p);
        j.gesto(G_TIRO);
        j.suena(SoundEvents.GENERIC_EXPLODE, .35F, 1.7F);
        j.suena(SoundEvents.CROSSBOW_SHOOT, .8F, .7F);
        Vec3 boca = j.p.getEyePosition().add(j.p.getViewVector(1).scale(1.2)).add(0, -.3, 0);
        j.mundo().sendParticles(ParticleTypes.SMOKE, boca.x, boca.y, boca.z, 6, .1, .1, .1, .03);
        if (q != null) {
            boolean clavada = x.clavada == q;
            q.invulnerableTime = 0;
            if (j.hiere(q, dano * cerca(d))) {
                Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().scale(.35 * patada);
                q.push(v.x, .08, v.z);
                q.hurtMarked = true;
                j.gesto(G_IMPACTO, q.position().add(0, q.getBbHeight() * .55, 0));
                // Tirarle encima a la cápsula la adelanta.
                if (clavada) revienta(j);
            }
        }
        // El que sale volando es él: más fuerte mientras más cerca tenga al otro.
        patea(j, patada * (q == null ? .35F : cerca(d)));
        ensucia(j, 4);
        x.calor = Math.min(12, x.calor + 3);
        return q;
    }

    /** Hacia atrás. Desde Fragua el retroceso es suyo: también lo levanta, y no le cobra la caída. */
    private static void patea(Portador j, float f) {
        Vec3 v = j.p.getViewVector(1).scale(-f);
        if (j.p.isShiftKeyDown()) v = v.scale(.25);             // agachado se afirma
        double y = j.vivo.rango() >= 2 ? v.y * .9 : Math.min(.12, Math.max(0, v.y * .3));
        j.p.push(v.x * .9, y, v.z * .9);
        j.p.hurtMarked = true;
        if (y > .2) j.p.fallDistance = 0;
    }

    private static void ensucia(Portador j, int n) { j.vivo.necesita(n); }

    // ---- presión

    private static int marca(Portador j, int ticks) {
        int m = Math.max(4, (int) j.n("marca", 13));
        return ticks >= 3 * m + 22 ? 4 : Math.min(3, ticks / m);
    }

    @Override
    public boolean especial(Portador j) {
        x(j).marca = 0;
        x(j).presion = true;
        j.gesto(G_PRESION);
        j.suena(SoundEvents.PISTON_CONTRACT, .6F, .8F);
        return true;
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        if (!x(j).presion) return;
        int m = marca(j, ticks);
        j.gesto(G_PRESION);
        if (m == x(j).marca) return;
        x(j).marca = m;
        j.suena(m > 3 ? SoundEvents.LAVA_EXTINGUISH : SoundEvents.NOTE_BLOCK_HAT.value(), 1, .7F + .3F * m);
        j.di(T + (m > 3 ? "presion.pasada" : "presion." + m));
    }

    /** Cada marca cambia peso, alcance y patada. Pasada, se le va por la válvula. */
    @Override
    public void suelta(Portador j, int ticks) {
        // Si el especial no salió, la base igual avisa al seguir y al soltar: sin esto, se saltaba el descanso.
        if (!x(j).presion) return;
        x(j).presion = false;
        int m = Math.max(1, marca(j, ticks));
        if (m > 3) {
            j.gesto(G_HUMO);
            j.suena(SoundEvents.FIRE_EXTINGUISH, 1, .6F);
            ensucia(j, 15);
            j.di(T + "valvula");
            return;
        }
        LivingEntity q = tira(j, 6 + 5 * m, j.n("especial", 9) * (.55F + .35F * m), .6F + .4F * m);
        if (q != null && q.isAlive() && m >= 2) j.deja(q, Estado.QUEBRADO, 60 + 20 * m);
        if (m == 3) todosJuntos(j);
    }

    // ---- la cápsula

    private static int capsula(Portador j, int modo) {
        if (modo == 0) return COMUN;
        int v = j.vivo.propio(CAPSULAS) >>> 16 * (modo - 1) & 0xFFFF;
        return v >> 12 == 0 ? 0 : v & 0xFFF;
    }
    private static int quedan(Portador j, int modo) { return j.vivo.propio(CAPSULAS) >>> 16 * (modo - 1) + 12 & 15; }
    private static void pon(Portador j, int modo, int capas, int n) {
        int c = 16 * (modo - 1);
        j.vivo.propio(CAPSULAS, j.vivo.propio(CAPSULAS) & ~(0xFFFF << c) | (n <= 0 ? 0 : capas | n << 12) << c);
    }

    /** Se lee en el orden en que se abre: la de arriba primero. */
    private static Component dice(int capas) {
        MutableComponent m = Component.empty();
        boolean primera = true;
        for (int i = 3; i >= 0; i--) {
            int k = capas >> 3 * i & 7;
            if (k == 0) continue;
            if (!primera) m.append(", ");
            m.append(Capa.values()[(k - 1) % 6].dice());
            primera = false;
        }
        return m;
    }

    @Override
    public boolean cambia(Portador j) {
        int m = j.vivo.modo();
        for (int i = 0; i < 3; i++) {
            m = (m + 1) % 3;
            if (capsula(j, m) != 0) break;
        }
        j.vivo.modo(m);
        if (m == 0) j.di(T + "elegida.comun", dice(COMUN));
        else j.di(T + "elegida", dice(capsula(j, m)), quedan(j, m));
        return true;
    }

    /** Le clava una cápsula con mecha. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo x = x(j);
        if (q.distanceToSqr(j.p) > 144) return no(j, "falta.cerca");
        if (!j.lista(E_CAPSULA, (int) j.n("capsula_cada", 100))) return no(j, "falta.espera");
        int m = j.vivo.modo(), c = capsula(j, m);
        if (c == 0) { m = 0; c = COMUN; j.vivo.modo(0); }
        x.iguales = x.ultima == c ? x.iguales + 1 : 0;
        x.ultima = c;
        if (m > 0) pon(j, m, c, quedan(j, m) - 1);
        int mecha = (int) j.n("mecha", 50);
        x.clavada = q;
        x.capas = c;
        x.revienta = j.ahora() + mecha;
        long esta = x.revienta;
        j.gesto(G_CAPSULA, q.position().add(0, q.getBbHeight() * .7, 0));
        j.suena(SoundEvents.CROSSBOW_LOADING_END, 1, .8F);
        j.suena(SoundEvents.TNT_PRIMED, .7F, 1.5F);
        j.di(T + "clavada", dice(c));
        j.despues(mecha, () -> { if (x.clavada == q && x.revienta == esta) revienta(j); });
        ensucia(j, 6);
        if (x.iguales >= 3) j.anima(ACOSTUMBRADO, 30);
        return true;
    }

    /** Se abre en orden: la de arriba primero. */
    private static void revienta(Portador j) {
        Suyo x = x(j);
        LivingEntity q = x.clavada;
        x.clavada = null;
        if (q == null) return;
        Vec3 donde = q.position();
        int t = 1;
        for (int i = 3; i >= 0; i--) {
            int k = x.capas >> 3 * i & 7;
            if (k == 0) continue;
            Capa c = Capa.values()[(k - 1) % 6];
            j.despues(t, () -> capa(j, q, q.isAlive() ? q.position() : donde, c));
            t += 7;
        }
    }

    private static void capa(Portador j, LivingEntity q, Vec3 v, Capa c) {
        float d = j.n("capa", 4);
        boolean habia = q.isAlive();
        List<LivingEntity> l = new ArrayList<>(j.enemigosCerca(v, c == Capa.SEMILLA ? 5 : 2.5));
        if (habia && j.enemigo(q) && !l.contains(q)) l.add(q);
        j.gesto(G_IMPACTO, v.add(0, 1, 0));
        com.codecinis.terreno.Impacto.golpea(j.mundo(), v, 4, j.p, 0xFF5A2C);
        for (LivingEntity o : l) {
            o.invulnerableTime = 0;
            switch (c) {
                case POLVORA -> {
                    j.hiere(o, d);
                    Vec3 e = o.position().subtract(o == q ? j.p.position() : v).multiply(1, 0, 1).normalize().scale(.7);
                    o.push(e.x, .3, e.z);
                    o.hurtMarked = true;
                }
                case CARBON -> { efecto(o, MobEffects.BLINDNESS, 80, 0); if (o instanceof Mob m) m.setTarget(null); }
                case ARENA -> { j.hiere(o, d * .5F); efecto(o, MobEffects.WEAKNESS, 100, 0); efecto(o, MobEffects.MOVEMENT_SLOWDOWN, 60, 1); }
                case HIERRO -> { j.hiere(o, o == q ? d * 1.8F : d * .5F); if (o == q && o.isAlive()) j.deja(o, Estado.QUEBRADO, 80); }
                case TINTE -> efecto(o, MobEffects.GLOWING, 160, 0);
                case SEMILLA -> j.hiere(o, d * .8F);
            }
        }
        if (habia && !q.isAlive()) j.avisa(Hecho.PROPIO_B, 1, q);
        SimpleParticleType p = c == Capa.CARBON ? ParticleTypes.LARGE_SMOKE : c == Capa.TINTE ? ParticleTypes.END_ROD : c == Capa.POLVORA ? ParticleTypes.EXPLOSION : ParticleTypes.CRIT;
        j.mundo().sendParticles(p, v.x, v.y + 1, v.z, c == Capa.POLVORA ? 1 : 10, .5, .4, .5, .05);
        switch (c) {
            case POLVORA -> suena(j, v, SoundEvents.GENERIC_EXPLODE, .6F, 1.5F);
            case CARBON -> suena(j, v, SoundEvents.FIRE_EXTINGUISH, .8F, .6F);
            case ARENA -> suena(j, v, SoundEvents.SAND_BREAK, 1, .8F);
            case HIERRO -> suena(j, v, SoundEvents.ANVIL_LAND, .5F, 1.7F);
            case TINTE -> suena(j, v, SoundEvents.DYE_USE, 1, 1);
            case SEMILLA -> suena(j, v, SoundEvents.CROP_BREAK, 1, 1.4F);
        }
    }

    // ---------------------------------------------------------------- lo demás

    /** Le pasa la baqueta. */
    @Override
    public boolean alAire(Portador j) {
        if (j.vivo.necesidad() == 0) {
            j.di(T + "limpio");
            j.suena(SoundEvents.IRON_TRAPDOOR_CLOSE, .5F, 1.8F);
            return true;
        }
        if (!j.lista(E_LIMPIA, 12)) return true;
        j.vivo.necesita(-35);
        j.gesto(G_LIMPIA);
        j.suena(SoundEvents.BRUSH_GENERIC, 1, .8F);
        j.di(T + (j.vivo.necesidad() == 0 ? "limpio" : "limpia"));
        return true;
    }

    /** Pone en el suelo la porfiada: humea hasta que alguien la pisa o llueve. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        Suyo x = x(j);
        if (j.vivo.propio(PORFIADA) == 0) return no(j, "falta.porfiada");
        if (x.mina != null) return no(j, "falta.puesta");
        if (cara != Direction.UP) return no(j, "falta.suelo");
        j.vivo.propio(PORFIADA, 0);
        x.mina = b.getCenter().add(0, .5, 0);
        x.hasta = j.ahora() + 1200;
        j.gesto(G_CAPSULA, x.mina);
        j.suena(SoundEvents.TNT_PRIMED, 1, .6F);
        j.di(T + "porfiada.puesta");
        j.cada("porfiada", 10, () -> vigila(j));
        return true;
    }

    private static boolean vigila(Portador j) {
        Suyo x = x(j);
        Vec3 v = x.mina;
        if (v == null) return false;
        if (j.ahora() % 40 < 10) {
            j.mundo().sendParticles(ParticleTypes.SMOKE, v.x, v.y + .2, v.z, 2, .1, .1, .1, .01);
            j.gesto(G_CAPSULA, v);
        }
        boolean pisan = false;
        for (LivingEntity q : j.enemigosCerca(v, 1.5)) pisan |= q.distanceToSqr(v) < 3.2;
        if (!pisan && j.ahora() < x.hasta && !j.mundo().isRainingAt(BlockPos.containing(v))) return true;
        x.mina = null;
        // Hace todo junto, y para arriba.
        for (LivingEntity q : j.enemigosCerca(v, 3)) {
            j.hiere(q, j.n("porfiada", 10));
            q.push(0, .9, 0);
            q.hurtMarked = true;
            j.deja(q, Estado.QUEBRADO, 100);
        }
        j.gesto(G_IMPACTO, v.add(0, 1, 0));
        j.mundo().sendParticles(ParticleTypes.EXPLOSION, v.x, v.y + .6, v.z, 3, .4, .6, .4, 0);
        suena(j, v, SoundEvents.GENERIC_EXPLODE, 1, 1);
        return false;
    }

    @Override public boolean alAliado(Portador j, LivingEntity q) { return no(j, "falta.nadie"); }

    /** Desde Fragua, un tiro sin bala: lo que se mueve es él. */
    @Override
    public boolean ordena(Portador j) {
        if (j.vivo.rango() < 2) return no(j, "falta.fragua");
        if (!j.lista(E_SALTO, 60)) return no(j, "falta.espera");
        Vec3 v = j.p.getViewVector(1).scale(-1.25);
        j.p.setDeltaMovement(v.x, Math.max(v.y, .2), v.z);
        j.p.hurtMarked = true;
        j.p.fallDistance = 0;
        j.gesto(G_TIRO);
        j.suena(SoundEvents.GENERIC_EXPLODE, .5F, 1.5F);
        ensucia(j, 6);
        return true;
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) { if (h == Hecho.CAE) ensucia(j, 3); }

    @Override
    public void segundo(Portador j) {
        Suyo x = x(j);
        if (x.calor > 0) x.calor--;
        // Diez segundos sin nadie cerca: terminó esa pelea.
        if (x.solto && (x.calma = j.enemigosCerca(j.p.position(), 8).isEmpty() ? x.calma + 1 : 0) >= 10) x.solto = false;
        if (j.vivo.necesidad() < Reglas.PIDE && x.calor > 6 && j.vivo.animo() == SUAVE) j.anima(TIBIO, 4);
        // La lluvia lo lava de a poco.
        if (j.p.isInWaterOrRain() && j.p.getRandom().nextInt(5) == 0) j.vivo.necesita(-3);
    }

    /**
     * Ceniza Eterna: con la presión en la tercera marca salen juntos los que el cañón se guardó, uno tras otro, repartidos entre los que
     * tenga delante. Una vez por pelea.
     */
    private static void todosJuntos(Portador j) {
        Suyo x = x(j);
        if (j.vivo.rango() < 4 || x.guardados == 0 || x.solto) return;
        List<LivingEntity> l = new ArrayList<>();
        Vec3 v = j.p.getViewVector(1);
        for (LivingEntity o : j.enemigosCerca(j.p.position().add(v.scale(5)), 8)) {
            if (o.getBoundingBox().getCenter().subtract(j.p.getEyePosition()).normalize().dot(v) > .7 && j.p.hasLineOfSight(o)) l.add(o);
        }
        // Sin nadie delante no se gastan.
        if (l.isEmpty()) return;
        l.sort(java.util.Comparator.comparingDouble(o -> o.distanceToSqr(j.p)));
        int n = x.guardados;
        x.guardados = 0;
        x.solto = true;
        x.calma = 0;
        j.di(T + "juntos", n);
        for (int i = 0; i < n; i++) {
            int k = i;
            j.despues(3 + 3 * i, () -> {
                LivingEntity q = null;
                for (int s = 0; s < l.size() && q == null; s++) if (l.get((k + s) % l.size()).isAlive()) q = l.get((k + s) % l.size());
                j.gesto(G_TIRO);
                j.suena(SoundEvents.GENERIC_EXPLODE, .5F, 1.3F + .12F * k);
                if (q == null) return;
                q.invulnerableTime = 0;
                j.hiere(q, j.n("guardado", 5));
                j.gesto(G_IMPACTO, q.position().add(0, q.getBbHeight() * .55, 0));
            });
        }
        // El retroceso también se junta.
        patea(j, .3F * n);
        ensucia(j, 5 * n);
    }

    /** Se guarda un tiro. Suena vacío, y dos segundos después sale. Desde Ceniza Eterna se lo queda, hasta cuatro. */
    @Override
    public boolean decide(Portador j) {
        j.gesto(G_HUMO);
        if (j.enemigosCerca(j.p.position(), 8).isEmpty()) {
            j.suena(SoundEvents.CAMPFIRE_CRACKLE, 1, 1.4F);
            return true;
        }
        j.suena(SoundEvents.DISPENSER_FAIL, 1, .8F);
        if (j.vivo.rango() >= 4 && !x(j).solto) {
            x(j).guardados = Math.min(4, x(j).guardados + 1);
            j.di(T + "guardo.suma", x(j).guardados);
            return true;
        }
        j.di(T + "guardo");
        j.despues(40, () -> {
            LivingEntity q = null;
            for (LivingEntity o : j.enemigosCerca(j.p.position(), 8)) if (j.p.hasLineOfSight(o) && (q == null || o.distanceToSqr(j.p) < q.distanceToSqr(j.p))) q = o;
            if (q == null) return;
            j.hiere(q, j.n("especial", 9));
            j.gesto(G_TIRO);
            j.gesto(G_IMPACTO, q.position().add(0, q.getBbHeight() * .55, 0));
            j.suena(SoundEvents.GENERIC_EXPLODE, .5F, 1.6F);
        });
        return true;
    }

    // ---------------------------------------------------------------- su oficio: cápsulas por capas

    /** Con el papel puesto: L2 echa capas, R2 corto las aprieta, R2 mantenido corta la mecha y cierra. */
    @Override
    public boolean enOficio(Portador j, int boton, int ticks) {
        Suyo x = x(j);
        int caben = j.vivo.rango() >= 3 ? 4 : 2;
        if (boton == 2) {
            Capa c = Capa.de(j.p.getMainHandItem());
            if (c == null) return no(j, "falta.capa");
            if (x.arma.size() >= caben) return no(j, "falta.cabe");
            if (hay(j, c) <= veces(x.arma, c)) return no(j, "falta.otra");
            x.arma.add(c);
            x.cosas.add(j.p.getMainHandItem().copyWithCount(1));
            x.apretada = 0;
            j.suena(SoundEvents.SAND_PLACE, 1, 1 + .15F * x.arma.size());
            j.di(T + "capa", c.dice(), x.arma.size(), caben);
            return true;
        }
        if (boton == 0) {
            if (x.arma.isEmpty()) return true;
            x.apretada++;
            j.suena(SoundEvents.PISTON_EXTEND, .5F, 1.2F + .15F * Math.min(4, x.apretada));
            if (x.apretada == 3) j.di(T + "firme");
            if (x.apretada > 6) { j.gesto(G_HUMO); j.di(T + "humea"); }
            return true;
        }
        if (x.arma.isEmpty()) return no(j, "falta.capa");
        j.avisa(Hecho.PROPIO_A, 1, null);
        return true;
    }

    private static int veces(List<Capa> l, Capa c) { int n = 0; for (Capa o : l) if (o == c) n++; return n; }
    private static int hay(Portador j, Capa c) {
        Inventory i = j.p.getInventory();
        int n = 0;
        for (int k = 0; k < i.getContainerSize(); k++) if (c.es(i.getItem(k))) n += i.getItem(k).getCount();
        return n;
    }

    /** Sale una cápsula cargada en el cañón, no un objeto. Aquí se gastan las capas, todas o ninguna. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo x = x(j);
        List<Capa> l = List.copyOf(x.arma);
        List<ItemStack> cosas = List.copyOf(x.cosas);
        // El toque con que empieza a mantener también cuenta: de tres a seis es firme.
        boolean firme = x.apretada >= 3 && x.apretada <= 6, falta = l.isEmpty();
        x.arma.clear();
        x.cosas.clear();
        x.apretada = 0;
        for (Capa c : l) falta |= hay(j, c) < veces(l, c);
        if (falta) {
            j.despues(2, () -> j.di(T + "falta.otra"));
            return new ItemStack(Items.PAPER);
        }
        Inventory i = j.p.getInventory();
        int capas = 0;
        for (int n = 0; n < l.size(); n++) {
            capas |= l.get(n).ordinal() + 1 << 3 * n;
            if (j.p.getAbilities().instabuild) continue;
            // La misma que echó; si ya no está, otra que sirva para esa capa.
            int cual = -1;
            for (int k = 0; k < i.getContainerSize() && cual < 0; k++) if (n < cosas.size() && ItemStack.isSameItemSameTags(i.getItem(k), cosas.get(n))) cual = k;
            for (int k = 0; k < i.getContainerSize() && cual < 0; k++) if (l.get(n).es(i.getItem(k))) cual = k;
            if (cual >= 0) i.removeItem(cual, 1);
        }
        if (que.is(Items.FIRE_CHARGE)) {
            j.vivo.propio(PORFIADA, 1);
            j.despues(2, () -> j.di(T + "porfiada"));
            return ItemStack.EMPTY;
        }
        int m = capsula(j, 1) == 0 || capsula(j, 1) == capas ? 1 : capsula(j, 2) == 0 || capsula(j, 2) == capas ? 2 : Math.max(1, j.vivo.modo());
        int habia = capsula(j, m) == capas ? quedan(j, m) : 0, listo = capas;
        pon(j, m, capas, Math.min(15, habia + (firme ? 6 : 4)));
        j.vivo.modo(m);
        j.despues(2, () -> j.di(T + "lista", dice(listo), quedan(j, m)));
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("rebote", 100, ArtilleroDeForja::rebota, j -> j.enemigoEnMira(16) != null || !j.enemigosCerca(j.p.position(), 8).isEmpty()),
            new Conjuro("boquete", 200, ArtilleroDeForja::abreHueco, null)
        };
    }

    /** Cuántas veces devuelve el tiro ese bloque: la lana se lo traga, la piedra lo rebota, el metal canta. */
    private static int saltos(BlockState s, float dureza) {
        SoundType t = s.getSoundType();
        if (t == SoundType.METAL || t == SoundType.COPPER || t == SoundType.NETHERITE_BLOCK || t == SoundType.ANVIL) return 4;
        if (t == SoundType.WOOL || t == SoundType.SNOW || t == SoundType.SLIME_BLOCK) return 0;
        return dureza < 0 || dureza >= 1.5F ? 3 : dureza >= .6F ? 2 : dureza >= .5F ? 1 : 0;
    }

    private static boolean rebota(Portador j, int fuerza) {
        LivingEntity q = j.enemigoEnMira(16);
        float d = j.n("rebote", 5) * (.6F + .4F * fuerza);
        Vec3 v;
        int quedan = 2;
        Set<LivingEntity> ya = new HashSet<>();
        if (q != null) {
            j.hiere(q, d);
            ya.add(q);
            v = q.position().add(0, 1, 0);
        } else {
            if (!(j.mira(16) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return no(j, "falta.rebote");
            BlockState s = j.mundo().getBlockState(h.getBlockPos());
            quedan = saltos(s, s.getDestroySpeed(j.mundo(), h.getBlockPos()));
            v = h.getLocation();
            if (quedan == 0) { j.gesto(G_IMPACTO, v); j.suena(SoundEvents.WOOL_HIT, 1, .7F); return no(j, "falta.duro"); }
        }
        j.gesto(G_TIRO);
        j.gesto(G_IMPACTO, v);
        j.suena(SoundEvents.CROSSBOW_SHOOT, 1, .6F);
        salta(j, v, d, quedan, ya);
        return true;
    }

    private static void salta(Portador j, Vec3 v, float d, int quedan, Set<LivingEntity> ya) {
        if (quedan <= 0) return;
        j.despues(4, () -> {
            LivingEntity q = null;
            for (LivingEntity o : j.enemigosCerca(v, 7)) if (!ya.contains(o) && (q == null || o.distanceToSqr(v) < q.distanceToSqr(v))) q = o;
            if (q == null) return;
            ya.add(q);
            j.hiere(q, d);
            Vec3 w = q.position().add(0, q.getBbHeight() * .55, 0);
            j.gesto(G_IMPACTO, w);
            suena(j, w, SoundEvents.COPPER_HIT, 1, 1 + .2F * ya.size());
            salta(j, w, d, quedan - 1, ya);
        });
    }

    /** Un bloque que se puede abrir: común, entero, sin nada guardado adentro y que no sostenga arena. */
    private static boolean cede(Portador j, BlockPos b) {
        BlockState s = j.mundo().getBlockState(b);
        float d = s.getDestroySpeed(j.mundo(), b);
        return !s.isAir() && s.getFluidState().isEmpty() && !s.hasBlockEntity() && d >= 0 && d <= 5 && s.isCollisionShapeFullBlock(j.mundo(), b) && !(s.getBlock() instanceof FallingBlock)
                && !(j.mundo().getBlockState(b.above()).getBlock() instanceof FallingBlock) && !s.is(Tags.Blocks.ORES) && j.mundo().mayInteract(j.p, b);
    }

    /** Un paso de dos de alto, hacia adentro, que se cierra solo. */
    private static boolean abreHueco(Portador j, int fuerza) {
        if (!(j.mira(6) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return no(j, "falta.muro");
        Direction d = h.getDirection().getOpposite();
        BlockPos b = h.getBlockPos();
        if (!cede(j, b)) return no(j, "falta.muro");
        int n = 0;
        for (int i = 0; i < 1 + fuerza; i++) {
            BlockPos c = b.relative(d, i), otro = d.getAxis().isVertical() ? c : c.getY() > j.p.getBlockY() ? c.below() : c.above();
            for (BlockPos p : new BlockPos[] {c, otro}) {
                if (!cede(j, p)) continue;
                BlockState s = j.mundo().getBlockState(p);
                j.mundo().setBlock(p, Piezas.BOQUETE.get().defaultBlockState(), 2 | 16);
                if (j.mundo().getBlockEntity(p) instanceof Boquete.Guarda g) g.guarda(s);
                j.mundo().scheduleTick(p, Piezas.BOQUETE.get(), Boquete.DURA + 6 * i);
                n++;
            }
        }
        if (n == 0) return no(j, "falta.muro");
        j.gesto(G_TIRO);
        j.gesto(G_IMPACTO, h.getLocation());
        j.suena(SoundEvents.GENERIC_EXPLODE, .7F, .9F);
        j.di(T + "boquete");
        return true;
    }
}
