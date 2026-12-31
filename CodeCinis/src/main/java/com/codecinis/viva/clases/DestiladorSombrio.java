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
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Una sola nube, y tiene hambre. Suelta, mastica cada dos segundos a quien esté adentro; bien comida se porta, y si la deja afuera
 * mucho rato lo prueba a él. No quita antorchas ni toca luces del mundo: lo que come se ve solo en el dibujo.
 */
public final class DestiladorSombrio extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int SATISFECHA = 0, GORDA = 1, DESCONOCIDA = 2, FLACA = 3;
    private static final int E_SUELTA = 0;
    private static final int G_LATIGO = 1, G_NUBE = 2, G_ASPIRA = 3, G_MUERDE = 4, G_RED = 5, G_SILUETA = 6;
    /** Se guarda: 0, cuántas nieblas de cada carnada (de a cuatro bits); 1, lo que le gustó; 2, lo primero que comió. */
    private static final int CEBOS = 0, GUSTO = 1, PRIMERA = 2;
    /** En el modo: los dos bits bajos, la carnada elegida; este, que la nube anda con él. */
    private static final int CON_EL = 4;
    private static final String T = "codecinis.viva.destilador_sombrio.";

    /** De qué está hecha la próxima que suelte. */
    private enum Cebo {
        CRUDA, LUZ, RUIDO, MUDA;
        Component dice() { return Component.translatable(T + "cebo." + name().toLowerCase(Locale.ROOT)); }
    }

    /** Lo que se queda, y muestra otro día. */
    private static final SoundEvent[] GUSTOS = {SoundEvents.CHICKEN_AMBIENT, SoundEvents.NOTE_BLOCK_HARP.value(), SoundEvents.CAT_PURREOW, SoundEvents.FIRE_AMBIENT, SoundEvents.VILLAGER_CELEBRATE};

    private static final class Suyo {
        /** Dónde quedó la nube, o a quién se le pegó. Ninguno: en la redoma, o con él si lo dice el modo. */
        @Nullable Vec3 nube;
        @Nullable LivingEntity presa;
        Cebo cebo = Cebo.CRUDA;
        int bocados, afuera, gordura;
        boolean aspira;
    }

    public DestiladorSombrio() { super(24, "destilador_sombrio"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        // Pide comer. PROPIO_A: un bocado de la nube a un enemigo. PROPIO_B: uno que cayó ahogado.
        return new Reglas().pide(7)
                .crece(1, Hecho.PROPIO_A, 15).crece(1, Hecho.HACE, 1)
                .crece(2, Hecho.PROPIO_A, 70).crece(2, Hecho.HACE, 4)
                .crece(3, Hecho.PROPIO_A, 200).crece(3, Hecho.PROPIO_B, 20)
                .crece(4, Hecho.PROPIO_A, 500).crece(4, Hecho.HACE, 15)
                .oye(Hecho.AMANECE, Hecho.LLUEVE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.DISTRAIDO, Estado.SUJETO); }
    @Override public int modos() { return 4; }
    @Override public boolean taller(BlockState s) { return s.is(Blocks.COBWEB) || s.is(BlockTags.FENCES); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(5) != null;
            case ORDENA -> suelta(j);
            case CONJURO_B -> j.mira(6) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && separa(j.mundo().getBlockState(h.getBlockPos())) != null || mezclado(j);
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_SUELTA) == 0;
                case BLOQUE -> j.mira(5) instanceof BlockHitResult h && red(j, h.getBlockPos()) != null;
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

    @Override public void entra(Portador j) { j.suyo = new Suyo(); j.vivo.modo(j.vivo.modo() & 3); }
    @Override public void sale(Portador j) { guarda(j); }
    /** Al mudarse la base olvida lo pendiente: sin esto, la nube no volvía a masticar nunca. */
    @Override public void muda(Portador j) { guarda(j); }

    // ---------------------------------------------------------------- la nube

    private static boolean suelta(Portador j) { return x(j).nube != null || x(j).presa != null || (j.vivo.modo() & CON_EL) != 0; }

    private static void guarda(Portador j) {
        Suyo x = x(j);
        x.nube = null;
        x.presa = null;
        x.afuera = 0;
        x.bocados = 0;
        j.vivo.modo(j.vivo.modo() & 3);
        if (j.vivo.animo() == DESCONOCIDA) j.anima(SATISFECHA, 1);
    }

    private static int hay(Portador j, Cebo c) { return c == Cebo.CRUDA ? 1 : j.vivo.propio(CEBOS) >> 4 * (c.ordinal() - 1) & 15; }
    private static void suma(Portador j, Cebo c, int n) {
        if (c == Cebo.CRUDA) return;
        int s = 4 * (c.ordinal() - 1), v = Math.max(0, Math.min(9, hay(j, c) + n));
        j.vivo.propio(CEBOS, j.vivo.propio(CEBOS) & ~(15 << s) | v << s);
    }

    /** Toma la carnada elegida, si le queda. */
    private static void abre(Portador j) {
        Suyo x = x(j);
        Cebo c = Cebo.values()[j.vivo.modo() & 3];
        if (hay(j, c) == 0) c = Cebo.CRUDA;
        suma(j, c, -1);
        x.cebo = c;
        x.afuera = 0;
        x.bocados = (int) j.n("bocados", 5) + (j.vivo.animo() == GORDA ? 2 : 0);
        // Si todavía mastica de la vez anterior, sigue a su ritmo: soltarla de nuevo no adelanta el bocado.
        if (!j.corre("mastica")) j.cada("mastica", 4, () -> mastica(j));
        if (!j.corre("esconde") && esconde(j)) j.cada("esconde", 4, () -> esconde(j));
    }

    private static double radio(Portador j) { return 2.6 + .3 * j.vivo.rango(); }

    /** Adentro no lo ven. Un monstruo vuelve a buscar a cada rato, así que se lo hace olvidar cuatro ticks después; pegado a él, lo encuentra. */
    private static boolean esconde(Portador j) {
        Vec3 v = suelta(j) ? donde(j) : null;
        if (v == null) return false;
        if (j.p.position().distanceToSqr(v) < radio(j) * radio(j)) {
            for (LivingEntity q : j.enemigosCerca(j.p.position(), 8)) {
                if (!(q instanceof Mob m) || m.getTarget() != j.p || q.distanceToSqr(j.p) <= 6) continue;
                m.setTarget(null);
                m.getNavigation().stop();
            }
        }
        return true;
    }

    @Nullable
    private static Vec3 donde(Portador j) {
        Suyo x = x(j);
        if ((j.vivo.modo() & CON_EL) != 0) return j.p.position();
        if (x.presa != null && x.presa.isAlive()) return x.nube = x.presa.position();
        return x.nube;
    }

    /** Cada dos segundos se encoge y se abre: ese es el bocado. Solo corre con la nube afuera. */
    private static boolean mastica(Portador j) {
        Suyo x = x(j);
        if (!suelta(j)) return false;
        Vec3 v = donde(j);
        if (v == null) { guarda(j); return false; }
        boolean conEl = (j.vivo.modo() & CON_EL) != 0;
        if (!conEl) j.gesto(G_NUBE, v);
        double r = radio(j);
        int comio = 0;
        boolean hambre = j.vivo.necesidad() > 0;
        for (LivingEntity q : j.enemigosCerca(v, r)) {
            if (q.position().distanceToSqr(v) > (r + .6) * (r + .6)) continue;
            q.invulnerableTime = 0;
            // Satisfecha muerde menos; flaca, con todo.
            j.hiere(q, j.n("ahoga", 3) * (j.vivo.animo() == FLACA ? 1.3F : hambre ? 1 : .6F));
            j.deja(q, Estado.IMPREGNADO, 60);
            cebo(j, q, x.cebo);
            comio++;
            j.avisa(Hecho.PROPIO_A, 1, q);
            if (!q.isAlive()) j.avisa(Hecho.PROPIO_B, 1, q);
        }
        if (comio > 0) {
            come(j, 8 * comio);
            j.gesto(G_MUERDE, v.add(0, .6, 0));
            j.mundo().playSound(null, v.x, v.y, v.z, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, .8F, .6F);
        }
        x.afuera++;
        if (!conEl && --x.bocados <= 0) {
            j.di(T + "sola");
            guarda(j);
            return false;
        }
        // A los dieciséis segundos afuera se vuelve ajena. Desde Fragua no lo daña si está bien comida.
        if (x.afuera >= 8) {
            if (j.vivo.animo() != DESCONOCIDA) { j.anima(DESCONOCIDA, 10); j.di(T + "ajena"); j.suena(SoundEvents.PHANTOM_AMBIENT, .7F, .6F); }
            else j.anima(DESCONOCIDA, 10);
            boolean a = j.vivo.rango() >= 2 && j.vivo.necesidad() < 40;
            if (!a && j.p.position().distanceToSqr(v) < r * r && j.p.getHealth() > 2) { j.p.hurt(j.p.damageSources().magic(), 1); j.gesto(G_MUERDE, j.p.position().add(0, 1, 0)); }
        }
        // El primer bocado fue a los cuatro ticks; desde aquí, cada dos segundos.
        j.cada("mastica", 40, () -> mastica(j));
        return true;
    }

    private static void cebo(Portador j, LivingEntity q, Cebo c) {
        switch (c) {
            case LUZ -> { efecto(q, MobEffects.BLINDNESS, 70, 0); efecto(q, MobEffects.GLOWING, 70, 0); efecto(q, MobEffects.WEAKNESS, 70, 0); }
            case RUIDO -> {
                // Se buscan entre ellos.
                if (!(q instanceof Mob m)) return;
                for (LivingEntity o : j.enemigosCerca(q.position(), 6)) if (o != q && o.isAlive()) { m.setTarget(o); j.deja(q, Estado.DISTRAIDO, 60); return; }
                m.setTarget(null);
            }
            case MUDA -> { if (q instanceof Mob m) m.setTarget(null); efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 60, 1); }
            default -> efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 40, 0);
        }
    }

    /** Comer la calma. Sin hambre, engorda: rebalsa y pesa. */
    private static void come(Portador j, int n) {
        Suyo x = x(j);
        if (j.vivo.propio(PRIMERA) == 0) j.vivo.propio(PRIMERA, 1 + j.p.getRandom().nextInt(GUSTOS.length));
        if (j.vivo.necesidad() > 0) { j.vivo.necesita(-n); return; }
        x.gordura += n;
        if (x.gordura < 40 || j.vivo.animo() == DESCONOCIDA) return;
        x.gordura = 0;
        j.anima(GORDA, 25);
        efecto(j.p, MobEffects.MOVEMENT_SLOWDOWN, 60, 0);
        j.vivo.propio(GUSTO, 1 + j.p.getRandom().nextInt(GUSTOS.length));
        j.di(T + "gorda");
    }

    // ---------------------------------------------------------------- pelear

    /** Latigazo de niebla que muerde y vuelve. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(5);
        j.gesto(G_LATIGO);
        if (q == null || !j.hiere(q, j.n("golpe", 6) * (j.vivo.animo() == GORDA ? 1.15F : 1))) return false;
        j.gesto(G_MUERDE, q.position().add(0, q.getBbHeight() * .5, 0));
        j.suena(SoundEvents.PHANTOM_BITE, .5F, 1.4F);
        come(j, 3);
        return true;
    }

    /** Aspira: la nube vuelve y arrastra a los que estaban adentro. */
    @Override
    public boolean especial(Portador j) {
        Vec3 v = suelta(j) ? donde(j) : j.p.position().add(j.p.getViewVector(1).multiply(1, 0, 1).normalize().scale(3));
        if (v == null) v = j.p.position();
        x(j).aspira = true;
        int n = 0;
        for (LivingEntity q : j.enemigosCerca(v, 4.5)) {
            q.invulnerableTime = 0;
            j.hiere(q, j.n("especial", 9) * (suelta(j) ? 1 : .6F));
            n++;
        }
        tira(j, v, .55);
        j.gesto(G_ASPIRA);
        j.suena(SoundEvents.BOTTLE_FILL_DRAGONBREATH, 1, .7F);
        if (n > 0) come(j, 6 * n);
        if (suelta(j)) { guarda(j); j.di(T + "recogida"); }
        else if (n == 0) j.di(T + "nada");
        // También se traga las llamas que lleve encima.
        if (j.p.isOnFire()) { j.p.clearFire(); come(j, 10); }
        return true;
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        if (ticks > 40 || !x(j).aspira) return;
        j.gesto(G_ASPIRA);
        tira(j, j.p.position().add(j.p.getViewVector(1).multiply(1, 0, 1).normalize().scale(3)), .28);
    }

    @Override public void suelta(Portador j, int ticks) { x(j).aspira = false; }

    private static void tira(Portador j, Vec3 v, double f) {
        for (LivingEntity q : j.enemigosCerca(v, 5)) {
            Vec3 d = j.p.position().subtract(q.position()).multiply(1, 0, 1);
            if (d.length() < 1.8) continue;
            d = d.normalize().scale(f);
            q.push(d.x, .06, d.z);
            q.hurtMarked = true;
        }
    }

    /** Se la suelta encima, y se le queda pegada. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (q.distanceToSqr(j.p) > 196) return no(j, "falta.cerca");
        if (!j.lista(E_SUELTA, (int) j.n("suelta_cada", 80))) return no(j, "falta.espera");
        guarda(j);
        x(j).presa = q;
        x(j).nube = q.position();
        abre(j);
        j.deja(q, Estado.IMPREGNADO, 100);
        j.gesto(G_LATIGO);
        j.suena(SoundEvents.BOTTLE_EMPTY, 1, .6F);
        j.di(T + "suelta", x(j).cebo.dice());
        return true;
    }

    /** La suelta a su alrededor: adentro no lo ven. Otra vez, la recoge. */
    @Override
    public boolean alAire(Portador j) {
        if (suelta(j)) return ordena(j);
        if (!j.lista(E_SUELTA, 40)) return no(j, "falta.espera");
        j.vivo.modo(j.vivo.modo() | CON_EL);
        abre(j);
        j.suena(SoundEvents.BOTTLE_EMPTY, 1, .8F);
        j.di(T + "contigo", x(j).cebo.dice());
        return true;
    }

    @Override
    public boolean ordena(Portador j) {
        if (!suelta(j)) return no(j, "falta.adentro");
        boolean ajena = j.vivo.animo() == DESCONOCIDA;
        guarda(j);
        j.gesto(G_ASPIRA);
        j.suena(SoundEvents.BOTTLE_FILL, 1, ajena ? .6F : 1);
        j.di(T + "recogida");
        return true;
    }

    @Override
    public boolean cambia(Portador j) {
        int m = j.vivo.modo() & 3;
        for (int i = 0; i < 4; i++) {
            m = (m + 1) % 4;
            if (hay(j, Cebo.values()[m]) > 0) break;
        }
        j.vivo.modo(j.vivo.modo() & CON_EL | m);
        Cebo c = Cebo.values()[m];
        if (c == Cebo.CRUDA) j.di(T + (j.vivo.propio(CEBOS) == 0 ? "elegida.sola" : "elegida.cruda"));
        else j.di(T + "elegida", c.dice(), hay(j, c));
        return true;
    }

    @Override public boolean alAliado(Portador j, LivingEntity q) { return no(j, "falta.nadie"); }

    // ---------------------------------------------------------------- su oficio: redes

    @Nullable
    private static Lugar red(Portador j, BlockPos b) {
        Lugar l = j.lugares.en(b.asLong(), j.aqui());
        return l != null && l.tipo() >= 1 && l.tipo() <= 3 ? l : null;
    }

    /** Cómo va esa red. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        Lugar l = red(j, b);
        if (l == null) return no(j, taller(s) ? "falta.red" : "falta.lugar");
        j.gesto(G_RED, b.getCenter());
        j.di(T + (l.dato() == 1 ? "red.lista" : "red.espera"), Cebo.values()[l.tipo()].dice());
        return true;
    }

    /** La base ya soltó el taller cuando llama a {@code sale}: vale el bloque que mira. */
    @Nullable
    private static BlockPos lugar(Portador j) { return j.lugar() != null ? j.lugar() : j.mira(5) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK ? h.getBlockPos() : null; }

    /** Antes de gastar nada: una red por lugar, hasta dieciséis, y se estruja solo la que ya está lista. */
    @Override
    public boolean empieza(Portador j, Receta r, BlockPos b) {
        Lugar l = red(j, b);
        String no = r.nombre.startsWith("tiende_") ? l != null ? "ya.red" : j.lugares.de(1).size() + j.lugares.de(2).size() + j.lugares.de(3).size() >= 16 ? "falta.muchas" : null
                : l == null ? "falta.red" : l.dato() == 0 ? "falta.seca" : null;
        if (no != null) j.di(T + no);
        return no == null;
    }

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        BlockPos b = lugar(j);
        if (b == null) return ItemStack.EMPTY;
        if (r.nombre.startsWith("tiende_")) {
            Cebo c = Cebo.valueOf(r.nombre.substring(7).toUpperCase(Locale.ROOT));
            if (!j.recuerda(b, c.ordinal(), 0)) { j.despues(2, () -> j.di(T + "falta.muchas")); return ItemStack.EMPTY; }
            j.gesto(G_RED, b.getCenter());
            j.despues(2, () -> j.di(T + "tendida", c.dice()));
            return ItemStack.EMPTY;
        }
        Lugar l = red(j, b);
        if (l == null || l.dato() == 0) { j.despues(2, () -> j.di(T + (l == null ? "falta.red" : "falta.seca"))); return ItemStack.EMPTY; }
        j.lugares.quita(l);
        Cebo c = Cebo.values()[l.tipo()];
        int n = 2 + calidad;
        suma(j, c, n);
        j.vivo.modo(j.vivo.modo() & CON_EL | c.ordinal());
        boolean raro = que.is(net.minecraft.world.item.Items.PHANTOM_MEMBRANE);
        // Algo cruzó la red de noche: por un segundo, camina adentro algo que no está.
        if (raro) { suma(j, c, 2); j.gesto(G_SILUETA, b.getCenter().add(0, .5, 0)); }
        j.despues(2, () -> j.di(T + (raro ? "estrujada.raro" : "estrujada"), c.dice(), hay(j, c)));
        return ItemStack.EMPTY;
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h != Hecho.AMANECE && h != Hecho.LLUEVE) return;
        int n = 0;
        for (int t = 1; t <= 3; t++) for (Lugar l : List.copyOf(j.lugares.de(t))) {
            // La que se tendió hace menos de un minuto todavía no alcanza.
            if (l.dato() != 0 || j.ahora() / 20 - l.hora() < 60) continue;
            j.lugares.pone(new Lugar(l.pos(), l.mundo(), l.tipo(), 1, l.hora()));
            n++;
        }
        if (n > 0) { j.di(T + "llego", n); j.suena(SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, .7F, .7F); }
    }

    // ---------------------------------------------------------------- lo que pasa

    /** Muestra algo que le gustó, cuando nadie lo espera. */
    @Override
    public boolean decide(Portador j) {
        if (j.vivo.animo() == FLACA) {
            j.suena(SoundEvents.GLASS_HIT, 1, 1.4F);
            j.di(T + "flaca");
            return true;
        }
        int g = j.vivo.animo() == SATISFECHA && j.vivo.propio(PRIMERA) != 0 && j.p.getRandom().nextBoolean() ? j.vivo.propio(PRIMERA) : j.vivo.propio(GUSTO);
        j.gesto(G_LATIGO);
        j.suena(g == 0 ? SoundEvents.BOTTLE_FILL : GUSTOS[(g - 1) % GUSTOS.length], .5F, .7F);
        return true;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("niebla_con_hambre", 160, (j, fuerza) -> {
                // Busca al que respira más fuerte: el más grande de los que ve.
                LivingEntity q = null;
                for (LivingEntity o : j.enemigosCerca(j.p.position(), 8)) if (j.p.hasLineOfSight(o) && (q == null || o.getHealth() > q.getHealth())) q = o;
                if (q == null) q = j.enemigoEnMira(16);
                if (q == null) return no(j, "falta.enemigo");
                LivingEntity a = q;
                j.gesto(G_LATIGO);
                j.suena(SoundEvents.PHANTOM_AMBIENT, .8F, 1.3F);
                for (int i = 0; i < 3; i++) j.despues(6 + 14 * i, () -> {
                    if (!a.isAlive()) return;
                    a.invulnerableTime = 0;
                    j.hiere(a, j.n("hambre", 2) * (.6F + .4F * fuerza));
                    j.gesto(G_MUERDE, a.position().add(0, a.getBbHeight() * .5, 0));
                    j.mundo().playSound(null, a.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, .7F, 1.2F);
                    come(j, 8);
                });
                j.deja(a, Estado.IMPREGNADO, 120);
                return true;
            }, j -> !j.enemigosCerca(j.p.position(), 8).isEmpty() || j.enemigoEnMira(16) != null),
            new Conjuro("decantar", 60, DestiladorSombrio::decanta, null)
        };
    }

    private static boolean mezclado(Portador j) { for (MobEffectInstance e : j.p.getActiveEffects()) if (e.getEffect().getCategory() == MobEffectCategory.HARMFUL) return true; return false; }

    /** Lo que queda cuando lo mezclado se separa. Uno por uno: no multiplica nada. */
    @Nullable
    private static BlockState separa(BlockState s) {
        if (s.is(Blocks.MUD)) return Blocks.DIRT.defaultBlockState();
        if (s.is(Blocks.MUDDY_MANGROVE_ROOTS)) return Blocks.MANGROVE_ROOTS.defaultBlockState();
        if (s.is(Blocks.WET_SPONGE)) return Blocks.SPONGE.defaultBlockState();
        if (s.is(Blocks.MOSSY_COBBLESTONE)) return Blocks.COBBLESTONE.defaultBlockState();
        if (s.is(Blocks.MOSSY_STONE_BRICKS)) return Blocks.STONE_BRICKS.defaultBlockState();
        if (s.is(Blocks.COARSE_DIRT)) return Blocks.DIRT.defaultBlockState();
        return null;
    }

    /** Barro en tierra y agua. Sin un bloque mezclado delante, separa lo que él lleva adentro: se va un mal, y lo bueno queda. */
    private static boolean decanta(Portador j, int fuerza) {
        if (j.mira(6) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) {
            BlockPos b = h.getBlockPos();
            BlockState s = j.mundo().getBlockState(b), a = separa(s);
            if (a != null && j.mundo().mayInteract(j.p, b)) {
                int n = 0;
                for (BlockPos p : BlockPos.withinManhattan(b, fuerza, 0, fuerza)) {
                    if (n >= 1 + 4 * fuerza || !j.mundo().getBlockState(p).is(s.getBlock()) || !j.mundo().mayInteract(j.p, p)) continue;
                    j.mundo().setBlock(p, a, 3);
                    n++;
                }
                j.mundo().sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, b.getX() + .5, b.getY() + 1.1, b.getZ() + .5, 16, .5, .1, .5, .05);
                j.gesto(G_MUERDE, b.getCenter().add(0, .6, 0));
                j.suena(SoundEvents.BUCKET_FILL, .8F, 1.3F);
                j.di(T + "separo", a.getBlock().getName());
                return true;
            }
        }
        for (MobEffectInstance e : new ArrayList<>(j.p.getActiveEffects())) {
            if (e.getEffect().getCategory() != MobEffectCategory.HARMFUL) continue;
            j.p.removeEffect(e.getEffect());
            j.gesto(G_ASPIRA);
            j.suena(SoundEvents.BOTTLE_FILL, 1, 1.2F);
            j.di(T + "separo", e.getEffect().getDisplayName());
            return true;
        }
        return no(j, "falta.mezcla");
    }
}
