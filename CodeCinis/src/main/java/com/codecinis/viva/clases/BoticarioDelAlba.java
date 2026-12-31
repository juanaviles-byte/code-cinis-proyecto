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
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cura, y se queda con el mal. Cada mal que quita queda en el incensario y es su munición. Lo vivo es un hilo de humo que va por el
 * suelo y encuentra a quien no pidió ayuda. Hay un solo humo: si está sanando, no está atacando.
 */
public final class BoticarioDelAlba extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int MANSO = 0, BUSCANDO = 1, TRABAJANDO = 2, RANCIO = 3;
    private static final int E_CURA = 0, E_DEVUELVE = 1, E_RESPIRA = 2, E_MIRA = 3, E_FLOR = 4;
    private static final int G_HUMO = 1, G_BOCANADA = 2, G_CURA = 3, G_ENREDA = 4, G_RAMO = 5;
    /** De 7 a 12, el humo del color de cada mal. */
    private static final int G_MAL = 7;
    /** Se guarda: 0, cuántos lleva de cada mal; 1, el sahumerio listo; 2, la hierba colgada; 3, el primero que salvó. */
    private static final int MALES = 0, SAHUMERIO = 1, COLGADA = 2, PRIMERO = 3;
    private static final int CABEN = 5;
    private static final String T = "codecinis.viva.boticario_del_alba.";

    private enum Mal {
        VENENO, HERIDA, FUEGO, FRIO, MIEDO, MALDICION;
        Component dice() { return Component.translatable(T + "mal." + name().toLowerCase(Locale.ROOT)); }
    }

    private static final class Suyo {
        @Nullable LivingEntity paciente;
        boolean ataca;
        int van;
        /** Ceniza Eterna: quién lleva un hilo de humo; y desde cuándo puede volver a llevarlo el que ya lo gastó. */
        final java.util.LinkedHashMap<java.util.UUID, Long> hilos = new java.util.LinkedHashMap<>(), gastados = new java.util.LinkedHashMap<>();
    }

    public BoticarioDelAlba() { super(22, "boticario_del_alba"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        // Pide hierbas frescas. PROPIO_A: curó de verdad a otro. PROPIO_B: venció con un mal devuelto.
        return new Reglas().pide(9)
                .crece(1, Hecho.PROPIO_A, 6).crece(1, Hecho.HACE, 1)
                .crece(2, Hecho.PROPIO_A, 30).crece(2, Hecho.HACE, 4)
                .crece(3, Hecho.PROPIO_A, 90).crece(3, Hecho.PROPIO_B, 12)
                .crece(4, Hecho.PROPIO_A, 220).crece(4, Hecho.HACE, 15)
                .oye(Hecho.AMANECE, Hecho.VENCE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.IMPREGNADO, Estado.SENALADO); }
    @Override public int modos() { return Mal.values().length; }
    @Override public boolean taller(BlockState s) { return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(CodeCinis.PEDESTAL.get()); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case ORDENA -> j.vivo.propio(SAHUMERIO) != 0;
            case CAMBIA -> j.vivo.propio(MALES) != 0;
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_DEVUELVE) == 0 && (j.vivo.propio(MALES) != 0 || j.enemigoEnMira(12) != null && suyo(j.enemigoEnMira(12)) != null);
                case ALIADO -> j.falta(E_CURA) == 0 && j.mira(5) instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity q && (q instanceof Player || mal(j, q) != null);
                case AIRE -> mal(j, j.p) != null && j.falta(E_RESPIRA) == 0;
                case BLOQUE -> j.mira(5) instanceof net.minecraft.world.phys.BlockHitResult h && planta(j.mundo().getBlockState(h.getBlockPos()));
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

    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void muda(Portador j) { x(j).paciente = null; }

    // ---------------------------------------------------------------- los males

    private static int hay(Portador j, Mal m) { return j.vivo.propio(MALES) >> 3 * m.ordinal() & 7; }

    private static void suma(Portador j, Mal m, int n) {
        int c = 3 * m.ordinal(), v = Math.max(0, Math.min(CABEN, hay(j, m) + n));
        j.vivo.propio(MALES, j.vivo.propio(MALES) & ~(7 << c) | v << c);
        if (n > 0) j.vivo.modo(m.ordinal());
    }

    /** Qué efecto del juego es cada mal, o nulo si no es uno que se quite. */
    @Nullable
    private static Mal de(MobEffect e) {
        if (e == MobEffects.POISON) return Mal.VENENO;
        if (e == MobEffects.MOVEMENT_SLOWDOWN || e == MobEffects.DIG_SLOWDOWN) return Mal.FRIO;
        if (e == MobEffects.BLINDNESS || e == MobEffects.CONFUSION || e == MobEffects.DARKNESS) return Mal.MIEDO;
        return e == MobEffects.WITHER || e == MobEffects.WEAKNESS || e == MobEffects.UNLUCK || e == MobEffects.HUNGER ? Mal.MALDICION : null;
    }

    /** El peor mal que tiene y que él ya sabe curar. El miedo y la maldición se aprenden en Fragua. */
    @Nullable
    private static Mal mal(Portador j, LivingEntity q) {
        Mal peor = null;
        for (MobEffectInstance e : q.getActiveEffects()) {
            Mal m = de(e.getEffect());
            if (m == null || m.ordinal() >= Mal.MIEDO.ordinal() && j.vivo.rango() < 2) continue;
            if (peor == null || m == Mal.VENENO || m == Mal.MALDICION) peor = m;
        }
        if (peor != null) return peor;
        if (q.isOnFire()) return Mal.FUEGO;
        if (q.getTicksFrozen() > 60) return Mal.FRIO;
        return q.getHealth() < q.getMaxHealth() - .5F ? Mal.HERIDA : null;
    }

    private static void quita(LivingEntity q, Mal m) {
        for (MobEffectInstance e : new ArrayList<>(q.getActiveEffects())) if (de(e.getEffect()) == m) q.removeEffect(e.getEffect());
        if (m == Mal.FUEGO) q.clearFire();
        if (m == Mal.FRIO) q.setTicksFrozen(0);
    }

    /** Lo cura, y el mal pasa al incensario. */
    private static boolean sana(Portador j, LivingEntity q, float cuanto) {
        Mal m = mal(j, q);
        if (m == null) return false;
        quita(q, m);
        j.cura(q, cuanto * (j.vivo.animo() == RANCIO ? .5F : 1));
        suma(j, m, 1);
        j.gesto(G_MAL + m.ordinal(), q.position());
        j.suena(SoundEvents.HONEY_BLOCK_SLIDE, .8F, 1.4F);
        if (q != j.p) {
            if (j.vivo.propio(PRIMERO) == 0) {
                j.vivo.propio(PRIMERO, net.minecraft.world.entity.EntityType.getKey(q.getType()).toString().hashCode());
                j.di(T + "primero", q.getDisplayName());
            } else j.di(T + "curo", m.dice(), hay(j, m));
            j.avisa(Hecho.PROPIO_A, 1, q);
        } else j.di(T + "respiro", m.dice(), hay(j, m));
        return true;
    }

    // ---------------------------------------------------------------- pelear

    /** Revoleo: pega, y deja una bocanada donde pegó. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.6);
        if (q == null || !j.hiere(q, j.n("golpe", 6))) return false;
        j.gesto(G_BOCANADA, q.position().add(0, q.getBbHeight() * .4, 0));
        j.suena(SoundEvents.CHAIN_HIT, .7F, 1.5F);
        for (LivingEntity o : j.enemigosCerca(q.position(), 2)) efecto(o, MobEffects.WEAKNESS, 50, 0);
        return true;
    }

    /** Abre la tapa y el humo sale a buscar: al más herido de los suyos, o a las piernas del enemigo. Dura mientras se mantenga. */
    @Override
    public boolean especial(Portador j) {
        Suyo x = x(j);
        x.van = 0;
        x.paciente = busca(j, 12);
        x.ataca = x.paciente == null;
        if (x.ataca) x.paciente = j.enemigoEnMira(10);
        if (x.paciente == null) return no(j, "falta.nadie");
        j.gesto(G_HUMO);
        j.suena(SoundEvents.CAMPFIRE_CRACKLE, 1, 1.5F);
        if (!x.ataca) { j.anima(TRABAJANDO, 5); j.di(T + "va", x.paciente.getDisplayName()); }
        return true;
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        Suyo x = x(j);
        LivingEntity q = x.paciente;
        if (q == null || !q.isAlive() || q.distanceToSqr(j.p) > 256 || x.van++ >= 14) { x.paciente = null; return; }
        j.gesto(G_HUMO);
        if (x.ataca) {
            efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 15, 2);
            if (x.van % 2 == 0) { q.invulnerableTime = 0; j.hiere(q, j.n("especial", 9) / 6); }
            j.gesto(G_ENREDA, q.position());
            return;
        }
        // Primero el mal; después, de a poco, la vida.
        Mal m = mal(j, q);
        if (m != null && m != Mal.HERIDA) sana(j, q, 1);
        else if (m == Mal.HERIDA) {
            j.cura(q, j.n("sana", 1) * (j.vivo.animo() == RANCIO ? .5F : 1));
            j.gesto(G_CURA, q.position());
            if (x.van == 4) { suma(j, Mal.HERIDA, 1); if (q != j.p) j.avisa(Hecho.PROPIO_A, 1, q); }
        } else {
            if (q instanceof Player && q != j.p) j.deja(q, Estado.RESPALDADO, 160);
            x.paciente = null;
            j.di(T + "sano", q.getDisplayName());
        }
    }

    @Override public void suelta(Portador j, int ticks) { x(j).paciente = null; }

    private static boolean delos(Portador j, LivingEntity q) { return q.isAlive() && !j.enemigo(q) && (q instanceof Player || q instanceof Animal || q instanceof AbstractVillager) && !q.isSpectator(); }

    /** El que peor está, de los suyos. Él mismo cuenta. */
    @Nullable
    private static LivingEntity busca(Portador j, double r) {
        LivingEntity peor = null;
        float nota = 1;
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(r, 6, r), q -> delos(j, q))) {
            Mal m = mal(j, q);
            if (m == null) continue;
            float n = q.getHealth() / q.getMaxHealth() - (m == Mal.HERIDA ? 0 : .5F) - (q instanceof Player && q != j.p ? .2F : 0);
            if (n < nota) { nota = n; peor = q; }
        }
        return peor;
    }

    /** El mal que ese enemigo trae puesto: también se le puede devolver. */
    @Nullable
    private static Mal suyo(@Nullable LivingEntity q) {
        if (q == null) return null;
        return q instanceof Spider ? Mal.VENENO : q instanceof Blaze || q.isOnFire() ? Mal.FUEGO : q instanceof Stray ? Mal.FRIO : q instanceof WitherSkeleton ? Mal.MALDICION : null;
    }

    /** Se lo sopla en la cara. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (q.distanceToSqr(j.p) > 144) return no(j, "falta.cerca");
        Mal m = Mal.values()[j.vivo.modo() % 6];
        boolean prestado = false;
        if (hay(j, m) == 0) {
            m = null;
            for (Mal o : Mal.values()) if (hay(j, o) > 0) m = o;
            if (m == null) { m = suyo(q); prestado = true; }
        }
        if (m == null) return no(j, "falta.mal");
        if (!j.lista(E_DEVUELVE, (int) j.n("devuelve_cada", 50))) return no(j, "falta.espera");
        if (!prestado) suma(j, m, -1);
        Mal cual = m;
        float f = prestado ? .6F : 1;
        j.gesto(G_HUMO);
        j.suena(SoundEvents.FIRE_EXTINGUISH, .6F, 1.6F);
        j.di(T + "devuelve", m.dice(), hay(j, m));
        j.despues(Math.max(2, (int) (q.distanceTo(j.p) / 1.5)), () -> {
            if (!q.isAlive()) return;
            float d = j.n("mal", 4) * f;
            // A los que no se envenenan, el mal los quema igual.
            boolean inmune = cual == Mal.VENENO && q.getMobType() == MobType.UNDEAD;
            j.hiere(q, cual == Mal.HERIDA ? d * 2 : inmune ? d * 1.5F : d);
            switch (cual) {
                case VENENO -> efecto(q, MobEffects.POISON, (int) (120 * f), 1);
                case FUEGO -> q.setSecondsOnFire((int) Math.ceil(6 * f));
                case FRIO -> { efecto(q, MobEffects.MOVEMENT_SLOWDOWN, (int) (100 * f), 4); q.setTicksFrozen(200); }
                case MIEDO -> {
                    efecto(q, MobEffects.WEAKNESS, 120, 1);
                    if (q instanceof net.minecraft.world.entity.PathfinderMob k) {
                        k.setTarget(null);
                        Vec3 v = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(k, 12, 5, j.p.position());
                        if (v != null) k.getNavigation().moveTo(v.x, v.y, v.z, 1.4);
                    }
                }
                case MALDICION -> efecto(q, MobEffects.WITHER, (int) (100 * f), 1);
                default -> { }
            }
            j.gesto(G_MAL + cual.ordinal(), q.position());
            if (!q.isAlive()) j.avisa(Hecho.PROPIO_B, 1, q);
        });
        return true;
    }

    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (!delos(j, q)) return no(j, "falta.nadie");
        boolean mal = mal(j, q) != null;
        if (!mal && !(q instanceof Player)) return no(j, "falta.sano");
        if (!j.lista(E_CURA, (int) j.n("cura_cada", 50))) return no(j, "falta.espera");
        if (mal) {
            Mal m = mal(j, q);
            sana(j, q, j.n("cura", 5));
            // Corona: una sola cura llega a todos los del mismo mal.
            if (j.vivo.rango() >= 3) for (LivingEntity o : j.mundo().getEntitiesOfClass(LivingEntity.class, q.getBoundingBox().inflate(8), o -> o != q && delos(j, o) && mal(j, o) == m)) sana(j, o, 3);
        }
        if (q instanceof Player) {
            j.deja(q, Estado.RESPALDADO, 160);
            j.gesto(G_CURA, q.position());
            j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, .8F, 1.2F);
        }
        return true;
    }

    /** Se lo respira él: su propio veneno o fuego pasa al incensario. */
    @Override
    public boolean alAire(Portador j) {
        if (mal(j, j.p) == null) return no(j, "falta.propio");
        if (!j.lista(E_RESPIRA, (int) j.n("respira_cada", 80))) return no(j, "falta.espera");
        j.gesto(G_HUMO);
        return sana(j, j.p, j.n("respira", 3));
    }

    @Override
    public boolean cambia(Portador j) {
        for (int i = 1; i <= 6; i++) {
            Mal m = Mal.values()[(j.vivo.modo() + i) % 6];
            if (hay(j, m) == 0) continue;
            j.vivo.modo(m.ordinal());
            j.di(T + "elegido", m.dice(), hay(j, m));
            return true;
        }
        return no(j, "falta.mal");
    }

    // ---------------------------------------------------------------- hierbas y sahumerio

    private static boolean planta(BlockState s) { return s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(net.minecraft.world.level.block.Blocks.GRASS) || s.is(net.minecraft.world.level.block.Blocks.FERN); }

    /** Oler una planta viva refresca el humo. No la gasta. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (!planta(s)) return no(j, "falta.planta");
        if (!j.lista(E_FLOR, 100)) return no(j, "falta.espera");
        j.vivo.necesita(s.is(BlockTags.FLOWERS) ? -40 : -20);
        j.gesto(G_RAMO);
        j.gesto(G_CURA, b.getCenter().add(0, -.5, 0));
        j.suena(SoundEvents.FLOWERING_AZALEA_HIT, 1, 1.2F);
        j.di(T + "fresca");
        return true;
    }

    /** Usa el sahumerio en quien mira, o en él. A quien tiene justo ese mal le hace el doble. */
    @Override
    public boolean ordena(Portador j) {
        int v = j.vivo.propio(SAHUMERIO);
        if (v == 0) return no(j, "falta.sahumerio");
        Mal para = Mal.values()[(v & 7) % 6];
        LivingEntity q = j.mira(5) instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity o && delos(j, o) ? o : j.p;
        // Sirve para cualquier mal, también los que todavía no sabe quitar con las manos.
        boolean justo = q.getHealth() < q.getMaxHealth() && para == Mal.HERIDA || para == Mal.FUEGO && q.isOnFire();
        for (MobEffectInstance e : q.getActiveEffects()) justo |= de(e.getEffect()) == para;
        for (Mal m : Mal.values()) quita(q, m);
        j.cura(q, justo ? 12 : 6);
        efecto(q, MobEffects.REGENERATION, justo ? 160 : 80, 0);
        if (q instanceof Player && q != j.p) j.deja(q, Estado.RESPALDADO, 200);
        if (q != j.p) j.avisa(Hecho.PROPIO_A, 1, q);
        int n = (v >> 3) - 1;
        j.vivo.propio(SAHUMERIO, n <= 0 ? 0 : para.ordinal() | n << 3);
        j.gesto(G_MAL + para.ordinal(), q.position());
        j.gesto(G_RAMO);
        j.suena(SoundEvents.FIRECHARGE_USE, .4F, 1.8F);
        j.di(T + (justo ? "sahumo.justo" : "sahumo"), q.getDisplayName());
        return true;
    }

    /** La hierba colgada: cuál, y si ya secó. */
    private static boolean seca(Portador j) { return (j.vivo.propio(COLGADA) & 8) != 0; }

    /** La base ya soltó el taller cuando llama a {@code sale}: vale el bloque que mira. */
    @Nullable
    private static BlockPos lugar(Portador j) { return j.lugar() != null ? j.lugar() : j.mira(5) instanceof net.minecraft.world.phys.BlockHitResult h && h.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? h.getBlockPos() : null; }

    /** Una hierba a la vez, y un sahumerio a la vez: lo que ya está no se pisa. */
    @Override
    public boolean empieza(Portador j, Receta r, BlockPos donde) {
        String no = null;
        if (r.nombre.startsWith("cuelga_")) no = j.vivo.propio(COLGADA) == 0 ? null : seca(j) ? "ya.seca" : "ya.colgada";
        else if (!seca(j)) no = "falta.seca";
        else if (j.vivo.propio(SAHUMERIO) != 0) no = "ya.sahumerio";
        if (no != null) j.di(T + no);
        return no == null;
    }

    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        if (r.nombre.startsWith("cuelga_")) {
            Mal m = Mal.valueOf(r.nombre.substring(7).toUpperCase(Locale.ROOT));
            BlockPos b = lugar(j);
            // Con una fogata cerca se seca en un minuto. Si no, hasta que amanezca.
            boolean humo = b != null && j.mundo().getBlockStates(new net.minecraft.world.phys.AABB(b).inflate(2, 3, 2)).anyMatch(s -> s.is(BlockTags.CAMPFIRES) && s.getValue(net.minecraft.world.level.block.CampfireBlock.LIT));
            j.vivo.propio(COLGADA, m.ordinal() | 16);
            j.vivo.necesita(-30);
            if (humo) j.despues(1200, () -> seca(j, true));
            j.despues(2, () -> j.di(T + (humo ? "colgada.humo" : "colgada"), m.dice()));
            return ItemStack.EMPTY;
        }
        if (!seca(j)) {
            j.despues(2, () -> j.di(T + "falta.seca"));
            return new ItemStack(Items.CHARCOAL);
        }
        Mal m = Mal.values()[(j.vivo.propio(COLGADA) & 7) % 6];
        j.vivo.propio(COLGADA, 0);
        if (que.is(Items.WITHER_ROSE)) {
            // El humo cura el mal, pero lo deja en la planta: florece negra.
            suma(j, m, CABEN);
            j.despues(2, () -> j.di(T + "negra", m.dice()));
        } else j.despues(2, () -> j.di(T + "listo", m.dice()));
        j.vivo.propio(SAHUMERIO, m.ordinal() | 1 + calidad << 3);
        return ItemStack.EMPTY;
    }

    private static void seca(Portador j, boolean dice) {
        int v = j.vivo.propio(COLGADA);
        if (v == 0 || (v & 8) != 0) return;
        j.vivo.propio(COLGADA, v | 8);
        if (dice) { j.gesto(G_RAMO); j.suena(SoundEvents.AZALEA_LEAVES_HIT, 1, .8F); j.di(T + "seca"); }
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h == Hecho.AMANECE) seca(j, true);
        if (h == Hecho.PROPIO_A && con instanceof LivingEntity q && j.vivo.rango() >= 4) ata(j, q);
    }

    // ---------------------------------------------------------------- Ceniza Eterna: el hilo de humo

    /** A quien cura le queda un hilo. Hasta ocho; el más viejo se suelta. Al que ya levantó, no le prende otro por cinco minutos. */
    private static void ata(Portador j, LivingEntity q) {
        Suyo x = x(j);
        java.util.UUID id = q.getUUID();
        if (q == j.p || x.gastados.getOrDefault(id, 0L) > j.ahora()) return;
        x.gastados.remove(id);
        if (x.hilos.put(id, j.ahora()) != null) return;
        if (x.hilos.size() > 8) x.hilos.remove(x.hilos.keySet().iterator().next());
        j.gesto(G_CURA, q.position());
        j.despues(2, () -> j.di(T + "hilo", q.getDisplayName()));
    }

    /** Cae cerca, y el hilo tira de él: se levanta una vez. */
    @Override
    public boolean salva(Portador j, LivingEntity q) {
        Suyo x = x(j);
        if (j.vivo.rango() < 4 || x.hilos.remove(q.getUUID()) == null) return false;
        if (x.gastados.size() >= 32) x.gastados.remove(x.gastados.keySet().iterator().next());
        x.gastados.put(q.getUUID(), j.ahora() + (long) j.n("hilo_cada", 6000));
        for (Mal m : Mal.values()) quita(q, m);
        q.setHealth(Math.max(1, q.getMaxHealth() * j.n("hilo", .3F)));
        efecto(q, MobEffects.REGENERATION, 100, 1);
        efecto(q, MobEffects.DAMAGE_RESISTANCE, 60, 2);
        j.gesto(G_HUMO);
        j.gesto(G_MAL + Mal.HERIDA.ordinal(), q.position());
        j.suena(SoundEvents.BREWING_STAND_BREW, 1, 1.5F);
        j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8F);
        j.di(T + "hilo.levanta", q.getDisplayName());
        if (q instanceof Player p) p.displayClientMessage(Component.translatable(T + "hilo.te", j.p.getDisplayName()), true);
        return true;
    }

    @Override
    public void segundo(Portador j) {
        if ("muele".equals(j.receta()) && !seca(j)) j.di(T + "falta.seca");
        if (j.vivo.animo() == RANCIO || j.vivo.animo() == TRABAJANDO || !j.lista(E_MIRA, 50)) return;
        LivingEntity q = busca(j, 12);
        if (q == null) return;
        // Se estira hacia él.
        if (j.vivo.animo() != BUSCANDO) j.anima(BUSCANDO, 4);
        else j.vivo.anima(BUSCANDO, 4);
        if (q != j.p) j.gesto(G_CURA, q.position());
    }

    /** Encuentra a quien no pidió ayuda. */
    @Override
    public boolean decide(Portador j) {
        LivingEntity q = busca(j, 12);
        j.gesto(G_HUMO);
        if (j.vivo.animo() == RANCIO) {
            j.suena(SoundEvents.PANDA_SNEEZE, .8F, .8F);
            j.di(T + "rancio");
            return true;
        }
        if (q == null || q == j.p) { j.suena(SoundEvents.CAT_PURR, .5F, 1.2F); return true; }
        Mal m = mal(j, q);
        j.gesto(G_MAL + m.ordinal(), q.position());
        j.di(T + "encontro", q.getDisplayName(), m.dice());
        return true;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("vapor_manso", 200, (j, fuerza) -> {
                double r = 5 + 2 * fuerza;
                int n = 0;
                for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(r), q -> delos(j, q))) {
                    if (n >= 8 || mal(j, q) == null) continue;
                    // El mal que tenía es lo que lo cura: mientras más, mejor.
                    float cura = 2 + fuerza;
                    for (MobEffectInstance e : q.getActiveEffects()) if (de(e.getEffect()) != null) cura += 2;
                    sana(j, q, cura);
                    if (q instanceof Player && q != j.p) j.deja(q, Estado.RESPALDADO, 160);
                    n++;
                }
                if (n == 0) return no(j, "falta.nadie");
                j.gesto(G_HUMO);
                j.suena(SoundEvents.BREWING_STAND_BREW, 1, 1.2F);
                return true;
            }, null),
            new Conjuro("sahumerio", 160, BoticarioDelAlba::calma, null)
        };
    }

    /** Calma a aldeanos y animales, y muestra cuál está enfermo. */
    private static boolean calma(Portador j, int fuerza) {
        List<Mob> l = j.mundo().getEntitiesOfClass(Mob.class, j.p.getBoundingBox().inflate(8 + 4 * fuerza), q -> q.isAlive() && !(q instanceof Enemy));
        int enfermos = 0;
        for (Mob q : l) {
            q.setTarget(null);
            q.setLastHurtByMob(null);
            if (q instanceof NeutralMob n) n.stopBeingAngry();
            q.getNavigation().stop();
            q.getLookControl().setLookAt(j.p, 30, 30);
            Mal m = mal(j, q);
            if (m == null || enfermos++ >= 6) continue;
            efecto(q, MobEffects.GLOWING, 120, 0);
            j.gesto(G_MAL + m.ordinal(), q.position());
        }
        j.gesto(G_HUMO);
        j.gesto(G_RAMO);
        j.suena(SoundEvents.CAMPFIRE_CRACKLE, 1, .8F);
        if (l.isEmpty()) j.di(T + "calma.nadie");
        else j.di(T + (enfermos == 0 ? "calma.sanos" : "calma"), enfermos);
        return true;
    }
}
