package com.codecinis.viva.clases;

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
import net.minecraft.core.Rotations;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.SpellcasterIllager;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lee al rival. La mirada decide la guardia: arriba, al frente o abajo; no hay nada que elegir. Los rivales se agrupan en ocho
 * maneras de atacar, y cada manera entra por una guardia.
 *
 * <p>Modo: la última guardia, para el dibujo. Guarda: 0 lo que sabe de cada manera, dos bits por una; 1 la última manera que venció,
 * más uno, y cuántas seguidas; 2 la especie que lo venció primero; 3 la manera que lo venció la última vez, más uno.
 */
public final class CampeonDelCodice extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int ARRIBA = 0, FRENTE = 1, ABAJO = 2;
    private static final String[] GUARDIA = {"arriba", "frente", "abajo"};
    static final int ABRAZA = 0, FLECHA = 1, SALTA = 2, EXPLOTA = 3, EMBISTE = 4, VUELA = 5, CONJURA = 6, ENJAMBRE = 7;
    /** Por dónde entra cada manera. */
    private static final int[] ENTRA = {FRENTE, FRENTE, ARRIBA, ABAJO, ABAJO, ARRIBA, ARRIBA, ABAJO};
    private static final int ATENTA = 1, SEGURA = 2;
    private static final int SABE = 0, SEGUIDOS = 1, MAESTRO = 2, DERROTA = 3;
    private static final int E_TIENTA = 0, E_DA = 1, E_RETA = 2;
    /** Del 1 al 3, el golpe de cada guardia. */
    private static final int G_TAJO = 4, G_ESPERA = 5, G_DESVIA = 8, G_MUNECO = 9, G_DEBIL = 12;

    private static final class Suyo {
        final int[] ultimas = {-1, -1, -1};
        final int[] vistos = new int[8];
        boolean espera;
        int guardia = FRENTE;
        long desde;
        @Nullable LivingEntity tentado;
        long tentadoHasta;
        float ultimoGolpe;
        int ultimaManera = -1;
        // En el oficio: qué manera ensaya, qué guardia pide el muñeco y hasta cuándo.
        int ensaya = -1, pide = -1;
        long pideHasta;
        @Nullable ArmorStand muneco;
    }

    public CampeonDelCodice() { super(5, "campeon_del_codice"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.VENCE, 10).crece(1, Hecho.PROPIO_A, 3)
                .crece(2, Hecho.PROPIO_A, 20).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 130).crece(3, Hecho.HACE, 5)
                .crece(4, Hecho.PROPIO_A, 160).crece(4, Hecho.HACE, 9)
                .oye(Hecho.RECIBE, Hecho.MUERE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.QUEBRADO, Estado.SENALADO); }
    @Override public boolean taller(BlockState s) { return s.is(Blocks.HAY_BLOCK); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void sale(Portador j) { baja(j); suelta(s(j)); }
    @Override public void muda(Portador j) { suelta(s(j)); j.suyo = new Suyo(); }
    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- leer

    static int manera(Entity q) {
        if (q instanceof Creeper) return EXPLOTA;
        if (q instanceof FlyingMob || q instanceof Blaze || q instanceof Vex) return VUELA;
        if (q instanceof Witch || q instanceof SpellcasterIllager || q instanceof Guardian) return CONJURA;
        if (q instanceof Silverfish || q instanceof Endermite) return ENJAMBRE;
        if (q instanceof Spider || q instanceof Slime) return SALTA;
        if (q instanceof Ravager || q instanceof Hoglin || q instanceof Vindicator || q instanceof PiglinBrute) return EMBISTE;
        if (q instanceof RangedAttackMob) return FLECHA;
        return ABRAZA;
    }

    /** De qué manera es dueña esa cosa que suelta un rival; −1 si no dice nada. */
    static int manera(ItemStack s) {
        Item i = s.getItem();
        if (i == Items.ROTTEN_FLESH || i == Items.ENDER_PEARL) return ABRAZA;
        if (i == Items.BONE || i == Items.ARROW || i == Items.CROSSBOW) return FLECHA;
        if (i == Items.SPIDER_EYE || i == Items.STRING || i == Items.SLIME_BALL || i == Items.MAGMA_CREAM) return SALTA;
        if (i == Items.GUNPOWDER) return EXPLOTA;
        if (i == Items.LEATHER || i == Items.SADDLE || i == Items.IRON_AXE || i == Items.GOLDEN_AXE) return EMBISTE;
        if (i == Items.PHANTOM_MEMBRANE || i == Items.BLAZE_ROD || i == Items.GHAST_TEAR) return VUELA;
        if (i == Items.GLASS_BOTTLE || i == Items.PRISMARINE_SHARD || i == Items.EMERALD) return CONJURA;
        return i == Items.COBBLESTONE || i == Items.CHORUS_FRUIT ? ENJAMBRE : -1;
    }

    /** La guardia sale del ángulo de la mirada. */
    static int guardia(float angulo) { return angulo < -8 ? ARRIBA : angulo > 30 ? ABAJO : FRENTE; }

    private static int sabe(Portador j, int m) { return j.vivo.propio(SABE) >> m * 2 & 3; }
    private static void aprende(Portador j, int m) {
        int n = sabe(j, m);
        if (n < 3) j.vivo.propio(SABE, j.vivo.propio(SABE) + (1 << m * 2));
    }

    /** El que mira; con la mirada muy arriba o muy abajo, el que tenga delante. */
    @Nullable
    private static LivingEntity delante(Portador j, double alcance) {
        LivingEntity q = j.enemigoEnMira(alcance);
        if (q != null) return q;
        Vec3 v = Vec3.directionFromRotation(0, j.p.getYRot());
        for (LivingEntity x : j.enemigosCerca(j.p.position(), alcance)) {
            Vec3 d = x.position().subtract(j.p.position()).multiply(1, 0, 1);
            if (d.length() <= alcance && (d.lengthSqr() < .5 || d.normalize().dot(v) > .75) && j.p.hasLineOfSight(x) && (q == null || x.distanceTo(j.p) < q.distanceTo(j.p))) q = x;
        }
        return q;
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
        return switch (b) {
            case GOLPE -> delante(j, 3.6) != null;
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_TIENTA) == 0;
                case ALIADO -> j.falta(E_DA) == 0;
                default -> true;
            };
            case ORDENA -> j.falta(E_RETA) == 0;
            default -> super.puede(j, b, m);
        };
    }

    /** Tres guardias distintas, y la cuarta sale como Tajo. */
    @Override
    public boolean golpe(Portador j) {
        Suyo s = s(j);
        int g = guardia(j.p.getXRot());
        LivingEntity q = delante(j, g == FRENTE ? 4 : 3.4);
        if (q == null) return delante(j, 7) == null || falta(j, "cerca");
        int m = manera(q);
        boolean tajo = s.ultimas[0] >= 0 && s.ultimas[1] >= 0 && s.ultimas[2] >= 0 && s.ultimas[0] != s.ultimas[1] && s.ultimas[1] != s.ultimas[2] && s.ultimas[0] != s.ultimas[2];
        float d = j.n("golpe", 6) * (1 + .1F * sabe(j, m));
        j.vivo.modo(g);
        if (tajo) {
            java.util.Arrays.fill(s.ultimas, -1);
            j.hiere(q, d * 1.8F);
            j.deja(q, Estado.QUEBRADO, 100);
            j.gesto(G_TAJO, q.position());
            j.suena(SoundEvents.TRIDENT_RIPTIDE_1, .6F, 1.4F);
            j.suena(SoundEvents.PLAYER_ATTACK_CRIT, 1, .7F);
            dice(j, "tajo");
            j.avisa(Hecho.PROPIO_A, 1, null);
            return true;
        }
        boolean repite = s.ultimas[2] == g && s.ultimas[1] == g;
        s.ultimas[0] = s.ultimas[1];
        s.ultimas[1] = s.ultimas[2];
        s.ultimas[2] = g;
        switch (g) {
            case ARRIBA -> j.hiere(q, d * 1.1F);
            case FRENTE -> j.hiere(q, d);
            default -> {
                j.hiere(q, d * .8F);
                q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));
                int van = 0;
                for (LivingEntity x : j.enemigosCerca(q.position(), 1.5)) if (x != q && ++van <= 2) j.hiere(x, d * .5F);
            }
        }
        j.gesto(1 + g, q.position());
        j.suena(repite ? SoundEvents.CHAIN_HIT : SoundEvents.PLAYER_ATTACK_STRONG, .8F, 1.3F - .25F * g);
        if (repite) dice(j, "repites");
        else if (s.ultimas[0] >= 0 && s.ultimas[0] != s.ultimas[1] && s.ultimas[1] != g && s.ultimas[0] != g) dice(j, "viene_tajo");
        return true;
    }

    /** Espera con la hoja en esa guardia. Si el ataque entra por ahí, lo desvía. */
    @Override
    public boolean especial(Portador j) {
        Suyo s = s(j);
        s.espera = true;
        s.guardia = guardia(j.p.getXRot());
        s.desde = j.ahora();
        j.vivo.modo(s.guardia);
        aguanta(j);
        j.gesto(G_ESPERA + s.guardia);
        j.suena(SoundEvents.ARMOR_EQUIP_IRON, .8F, 1.4F);
        dice(j, "espera." + GUARDIA[s.guardia]);
        return true;
    }

    private static void aguanta(Portador j) {
        j.p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 1, false, false));
        j.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 2, false, false));
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        Suyo s = s(j);
        if (!s.espera) return;
        if (ticks > 120) { baja(j); dice(j, "se_canso"); return; }
        aguanta(j);
        int g = guardia(j.p.getXRot());
        if (g != s.guardia) {
            s.guardia = g;
            s.desde = j.ahora();
            j.vivo.modo(g);
            dice(j, "espera." + GUARDIA[g]);
        }
        if (ticks % 20 < 5) j.gesto(G_ESPERA + g);
    }

    @Override public void suelta(Portador j, int ticks) { baja(j); }
    private static void baja(Portador j) { s(j).espera = false; }

    /** Baja la hoja a propósito: el rival ataca antes, y se ve por dónde. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (!j.lista(E_TIENTA, 80)) return false;
        Suyo s = s(j);
        s.tentado = q;
        s.tentadoHasta = j.ahora() + 100;
        if (q instanceof Mob m) m.setTarget(j.p);
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false));
        j.gesto(G_DEBIL, q.position());
        j.suena(SoundEvents.VILLAGER_NO, .4F, 1.6F);
        int m = manera(q);
        if (sabe(j, m) == 0) j.anima(ATENTA, 8); else j.anima(SEGURA, 8);
        dice(j, "lee." + m);
        return true;
    }

    /** Le corrige la postura a un compañero. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (!j.lista(E_DA, 240)) return false;
        q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 0, false, true));
        j.gesto(G_DEBIL, q.position());
        j.suena(SoundEvents.ARMOR_EQUIP_IRON, .8F, 1.2F);
        return true;
    }

    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        j.gesto(1 + guardia(j.p.getXRot()));
        j.suena(SoundEvents.CHAIN_HIT, .5F, 1.5F);
        if (st.is(Blocks.HAY_BLOCK)) dice(j, "ensaya");
        return true;
    }

    /** Lee la hoja: cuántas lecciones lleva. */
    @Override
    public boolean alAire(Portador j) {
        int n = 0;
        for (int m = 0; m < 8; m++) if (sabe(j, m) > 0) n++;
        j.gesto(G_ESPERA + guardia(j.p.getXRot()));
        j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, .7F, 1.2F);
        dice(j, j.vivo.animo() == 3 ? "aburrida" : "sabe", n);
        return true;
    }

    /** Reta a todos los que estén cerca: vienen por él y no por los suyos. */
    @Override
    public boolean ordena(Portador j) {
        if (!j.lista(E_RETA, 160)) return false;
        List<LivingEntity> l = j.enemigosCerca(j.p.position(), 8);
        for (LivingEntity q : l) if (q instanceof Mob m) m.setTarget(j.p);
        j.gesto(G_TAJO);
        j.suena(SoundEvents.SHIELD_BLOCK, 1, 1.4F);
        dice(j, l.isEmpty() ? "nadie" : "reta");
        return true;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        switch (h) {
            case RECIBE -> { if (con instanceof LivingEntity q && q != j.p) recibe(j, s, cuanto, q); }
            case VENCE -> {
                if (!(con instanceof LivingEntity q)) return;
                int m = manera(q), antes = (j.vivo.propio(SEGUIDOS) & 15) - 1, seguidos = m == antes ? Math.min(99, (j.vivo.propio(SEGUIDOS) >> 4) + 1) : 1;
                j.vivo.propio(SEGUIDOS, m + 1 | seguidos << 4);
                // Vencer siempre a los mismos la aburre.
                j.vivo.necesita(m == antes ? seguidos > 3 ? 8 : 2 : -30);
            }
            case MUERE -> {
                baja(j);
                suelta(s);
                if (!(con instanceof LivingEntity q) || q == j.p) return;
                if (j.vivo.propio(MAESTRO) == 0) j.vivo.propio(MAESTRO, EntityType.getKey(q.getType()).hashCode() | 1);
                int m = manera(q);
                j.vivo.propio(DERROTA, m + 1);
                // Fragua: la revancha parte ya leída.
                if (j.vivo.rango() >= 2 && sabe(j, m) == 0) aprende(j, m);
            }
            default -> { }
        }
    }

    private void recibe(Portador j, Suyo s, int cuanto, LivingEntity q) {
        int m = manera(q);
        s.ultimoGolpe = Math.max(3, Math.min(10, cuanto));
        s.ultimaManera = m;
        s.vistos[m]++;
        if (sabe(j, m) == 0) {
            j.anima(ATENTA, 8);
            // Ceniza Eterna: al tercer ataque compone la lección ahí mismo.
            if (j.vivo.rango() >= 4 && s.vistos[m] >= 3) { aprende(j, m); dice(j, "compuso"); }
        } else j.anima(SEGURA, 8);
        if (!s.espera) return;
        boolean justa = s.guardia == ENTRA[m], atiempo = sabe(j, m) > 0 || j.ahora() - s.desde <= 40;
        if (!justa || !atiempo) {
            dice(j, justa ? "tarde" : "otra." + GUARDIA[ENTRA[m]]);
            return;
        }
        boolean tentado = s.tentado == q && j.ahora() < s.tentadoHasta;
        s.desde = j.ahora();
        float d = j.n("especial", 8) * (tentado ? 1.5F : 1);
        j.despues(1, () -> {
            j.cura(j.p, cuanto);
            if (!q.isAlive()) return;
            if (q.distanceTo(j.p) < 5 || m != FLECHA) ya(j, q, d); else ya(j, q, d * .6F);
            j.deja(q, Estado.QUEBRADO, 100);
            Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize();
            q.push(v.x * .5, .2, v.z * .5);
            q.hurtMarked = true;
        });
        j.gesto(G_DESVIA);
        j.suena(SoundEvents.SHIELD_BLOCK, 1, 1.7F);
        dice(j, "desvio");
        j.avisa(Hecho.PROPIO_A, 1, null);
    }

    @Override
    public boolean decide(Portador j) {
        // Le tuerce la muñeca: el próximo golpe no cuenta como repetido.
        s(j).ultimas[2] = (guardia(j.p.getXRot()) + 1) % 3;
        j.gesto(G_ESPERA + s(j).ultimas[2]);
        j.suena(j.vivo.animo() == 3 ? SoundEvents.LANTERN_HIT : SoundEvents.CHAIN_STEP, .6F, 1.3F);
        if (j.vivo.animo() == 3) dice(j, "aburrida");
        return true;
    }

    // ---------------------------------------------------------------- ensayar con el muñeco

    /** El muñeco pide una guardia. Se inclina, suena y se dice cuál es. */
    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        if (!j.trabaja() || j.paso() != 1) {
            if (s.muneco != null) suelta(s);
            if (!j.trabaja()) s.ensaya = -1;
            return;
        }
        if (s.ensaya < 0) {
            // De lo que puso, aunque ya haya cambiado de mano.
            s.ensaya = Math.max(0, manera(j.puesto(0)));
            List<ArmorStand> l = j.mundo().getEntitiesOfClass(ArmorStand.class, new AABB(j.lugar()).inflate(2.5));
            s.muneco = l.isEmpty() ? null : l.get(0);
            if (s.muneco == null) { dice(j, "no.soporte"); s.ensaya = -1; return; }
        }
        if (s.pide < 0 || j.ahora() > s.pideHasta) {
            if (s.pide >= 0) { j.suena(SoundEvents.PLAYER_ATTACK_NODAMAGE, 1, .8F); }
            pide(j, s);
        }
    }

    private void pide(Portador j, Suyo s) {
        // Más seguido, por donde entra de verdad ese rival.
        s.pide = j.p.getRandom().nextInt(2) == 0 ? ENTRA[s.ensaya] : j.p.getRandom().nextInt(3);
        s.pideHasta = j.ahora() + 50;
        if (s.muneco != null && s.muneco.isAlive()) {
            s.muneco.setBodyPose(new Rotations(s.pide == ARRIBA ? -14 : s.pide == ABAJO ? 20 : 8, 0, s.pide == FRENTE ? 6 : 0));
            j.gesto(G_MUNECO + s.pide, s.muneco.position());
        }
        j.suena(SoundEvents.ARMOR_STAND_HIT, 1, 1.4F - .3F * s.pide);
        dice(j, "pide." + GUARDIA[s.pide]);
    }

    private static void suelta(Suyo s) {
        if (s.muneco != null) s.muneco.setBodyPose(new Rotations(0, 0, 0));
        s.muneco = null;
        s.pide = -1;
    }

    @Override
    public boolean enOficio(Portador j, int boton, int ticks) {
        if (boton != 0) return true;
        Suyo s = s(j);
        if (s.pide < 0) return falta(j, "soporte");
        if (j.ahora() > s.pideHasta || guardia(j.p.getXRot()) != s.pide) {
            j.suena(SoundEvents.PLAYER_ATTACK_NODAMAGE, 1, .8F);
            dice(j, "te_gano." + GUARDIA[s.pide]);
            s.pideHasta = j.ahora() + 50;
            return false;
        }
        j.suena(SoundEvents.SHIELD_BLOCK, .8F, 1.5F);
        if (s.muneco != null) j.gesto(1 + s.pide, s.muneco.position());
        j.avisa(Hecho.PROPIO_B, 1, null);
        if (j.trabaja() && j.paso() == 1) pide(j, s);
        return true;
    }

/** Saca una de esas. La base, con una etiqueta, gastaría la primera que encuentre y no la que él puso. */
    /** La lección queda en la hoja. A veces el muñeco aprende, y enseña de otra manera que él no conocía. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        int m = Math.max(0, s.ensaya);
        j.gasta(0);
        suelta(s);
        s.ensaya = -1;
        aprende(j, m);
        j.vivo.necesita(-60);
        j.anima(SEGURA, 20);
        dice(j, "leccion." + m);
        if (j.p.getRandom().nextInt(100) < (calidad == 2 ? 18 : 9)) {
            List<Integer> l = new ArrayList<>();
            for (int i = 0; i < 8; i++) if (sabe(j, i) == 0) l.add(i);
            if (!l.isEmpty()) {
                int otra = l.get(j.p.getRandom().nextInt(l.size()));
                aprende(j, otra);
                j.despues(40, () -> dice(j, "amague." + otra));
            }
        }
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("devolver", 120, (j, fuerza) -> {
                Suyo s = s(j);
                LivingEntity q = j.enemigoEnMira(16);
                if (q == null) return falta(j, "enemigo");
                if (s.ultimaManera < 0) return falta(j, "golpe");
                int m = s.ultimaManera;
                float d = s.ultimoGolpe * (.8F + .3F * fuerza);
                j.gesto(G_DESVIA);
                Vec3 a = j.p.getEyePosition().subtract(0, .3, 0), b = q.getBoundingBox().getCenter();
                for (int i = 1; i <= 8; i++) { Vec3 v = a.lerp(b, i / 8.0); j.mundo().sendParticles(ParticleTypes.CRIT, v.x, v.y, v.z, 1, 0, 0, 0, 0); }
                if (m == EXPLOTA || m == ENJAMBRE) for (LivingEntity x : j.enemigosCerca(q.position(), 3)) if (x != q) ya(j, x, d * .6F);
                ya(j, q, d);
                switch (m) {
                    case ABRAZA -> q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, false));
                    case SALTA, VUELA -> { q.push(0, .6, 0); q.hurtMarked = true; }
                    case EMBISTE, EXPLOTA -> { Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize(); q.push(v.x, .3, v.z); q.hurtMarked = true; }
                    case CONJURA -> q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, false));
                    default -> { }
                }
                j.gesto(G_TAJO, q.position());
                j.suena(SoundEvents.SHIELD_BLOCK, 1, .9F);
                dice(j, "devolvio." + m);
                return true;
            }, j -> s(j).ultimaManera >= 0 && j.enemigoEnMira(16) != null),
            new Conjuro("leccion", 80, (j, fuerza) -> {
                HitResult h = j.mira(16);
                LivingEntity q = h instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity v && v.isAlive() ? v : j.enemigoEnMira(16);
                j.suena(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.1F);
                if (q != null && j.enemigo(q)) {
                    q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100 + 60 * fuerza, 0, false, false));
                    j.deja(q, Estado.QUEBRADO, 80 + 20 * fuerza);
                    j.gesto(G_DEBIL, q.position());
                    dice(j, "lee." + manera(q));
                    return true;
                }
                if (q != null) {
                    j.gesto(G_DEBIL, q.position());
                    j.di("codecinis.viva." + nombre + ".vida", (int) Math.ceil(q.getHealth()), (int) q.getMaxHealth());
                    return true;
                }
                if (!(h instanceof BlockHitResult b) || h.getType() != HitResult.Type.BLOCK) return falta(j, "mirar");
                BlockState s = j.mundo().getBlockState(b.getBlockPos());
                j.gesto(G_DEBIL, b.getLocation());
                dice(j, s.is(BlockTags.MINEABLE_WITH_PICKAXE) ? "bloque.pico" : s.is(BlockTags.MINEABLE_WITH_AXE) ? "bloque.hacha" : s.is(BlockTags.MINEABLE_WITH_SHOVEL) ? "bloque.pala" : s.is(BlockTags.MINEABLE_WITH_HOE) ? "bloque.azada" : "bloque.mano");
                return true;
            }, null)
        };
    }
}
