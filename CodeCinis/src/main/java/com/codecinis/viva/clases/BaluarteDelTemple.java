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
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Aguanta, guarda lo que aguantó y lo suelta de una vez. Cada golpe guardado abre una grieta; dorarla con calma deja una veta que
 * recuerda ese golpe y lo resiste mejor.
 *
 * <p>Modo: cuántos golpes lleva guardados. Guarda: 0 las grietas, dos bits por familia; 1 las vetas despiertas, tres de cuatro bits
 * (familia más uno); 2 la especie que lo quebró primero.
 */
public final class BaluarteDelTemple extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    static final int ESTALLA = 0, FLECHA = 1, MUERDE = 2, CAE = 3, QUEMA = 4, EMBISTE = 5, MAGIA = 6;
    private static final int SENTIDO = 1, TERCO = 2, ABIERTO = 3;
    private static final int GRIETAS = 0, VETAS = 1, ROMPEDOR = 2;
    private static final int E_DA = 0, E_RETA = 1, E_ONDA = 2;
    private static final int G_EMPUJA = 1, G_PLANTA = 2, G_GUARDA = 3, G_ONDA = 4, G_GRIETA = 5, G_DA = 6, G_HONDO = 7, G_PUNTAL = 8;
    private static final UUID PIES = UUID.fromString("7c1e2f50-52a1-4b0b-8a63-2f6f9a0e9a09");

    private static final class Suyo {
        boolean plantado;
        long desde, puntalHasta;
        int golpes, firme;
        float carga;
        // Lo que sostiene el conjuro Puntal.
        final List<FallingBlockEntity> sostiene = new ArrayList<>();
        @Nullable Vec3 puntal;
        // Qué le pasó hace poco: para saber de qué fue cada grieta.
        Vec3 donde = Vec3.ZERO;
    }

    public BaluarteDelTemple() { super(9, "baluarte_del_temple"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_A, 6).crece(1, Hecho.VENCE, 4)
                .crece(2, Hecho.PROPIO_A, 35).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.PROPIO_A, 100).crece(3, Hecho.HACE, 6)
                .crece(4, Hecho.PROPIO_A, 260).crece(4, Hecho.HACE, 14)
                .oye(Hecho.RECIBE, Hecho.QUIETO, Hecho.MUERE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SUJETO, Estado.RESPALDADO); }
    @Override public boolean taller(BlockState s) { return !s.isAir() && !s.hasBlockEntity() && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); s(j).donde = j.p.position(); pinta(j); }
    @Override public void sale(Portador j) { deja(j); }
    @Override public void muda(Portador j) { deja(j); j.suyo = new Suyo(); s(j).donde = j.p.position(); pinta(j); }
    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    private static void deja(Portador j) {
        s(j).plantado = false;
        suelta(s(j));
        pies(j, 0);
    }

    private static void suelta(Suyo s) {
        for (FallingBlockEntity x : s.sostiene) if (!x.isRemoved()) x.setNoGravity(false);
        s.sostiene.clear();
        s.puntal = null;
    }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- grietas y vetas

    static int familia(@Nullable DamageSource d) {
        if (d == null) return MUERDE;
        if (d.is(DamageTypeTags.IS_EXPLOSION)) return ESTALLA;
        if (d.is(DamageTypeTags.IS_PROJECTILE)) return FLECHA;
        if (d.is(DamageTypeTags.IS_FALL)) return CAE;
        if (d.is(DamageTypeTags.IS_FIRE)) return QUEMA;
        if (d.is(DamageTypeTags.WITCH_RESISTANT_TO)) return MAGIA;
        return d.getEntity() instanceof LivingEntity q && q.getBbWidth() > 1.2F ? EMBISTE : MUERDE;
    }

    private static int grietas(Portador j, int f) { return j.vivo.propio(GRIETAS) >> f * 2 & 3; }
    private static int todas(Portador j) {
        int n = 0;
        for (int f = 0; f < 7; f++) n += grietas(j, f);
        return n;
    }

    private static void agrieta(Portador j, int f) {
        if (grietas(j, f) < 3) j.vivo.propio(GRIETAS, j.vivo.propio(GRIETAS) + (1 << f * 2));
        // Las grietas son lo que pide: desde seis, está abierto.
        j.vivo.necesita(Math.min(100, todas(j) * 12) - j.vivo.necesidad());
    }

    private static boolean veta(Portador j, int f) {
        for (int i = 0; i < 3; i++) if ((j.vivo.propio(VETAS) >> i * 4 & 15) == f + 1) return true;
        return false;
    }

    /** La veta nueva entra primero; la más vieja de tres se duerme. */
    private static void despierta(Portador j, int f) {
        if (!veta(j, f)) j.vivo.propio(VETAS, (j.vivo.propio(VETAS) << 4 | f + 1) & 0xFFF);
    }

    private static void pinta(Portador j) { j.vivo.modo(Math.min(5, s(j).golpes)); }
    private static int caben(int rango) { return Math.min(5, 2 + rango); }

    private static void pies(Portador j, int cuanto) {
        AttributeInstance a = j.p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (a == null) return;
        a.removeModifier(PIES);
        if (cuanto > 0) a.addTransientModifier(new AttributeModifier(PIES, "codecinis firme", cuanto / 3.0, AttributeModifier.Operation.ADDITION));
    }

    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    private static Vec3 llano(Vec3 v) {
        Vec3 x = v.multiply(1, 0, 1);
        return x.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : x.normalize();
    }

    // ---------------------------------------------------------------- pelea

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case L2 -> switch (m) {
                case ENEMIGO -> s(j).golpes > 0;
                case ALIADO -> s(j).golpes > 0 && j.falta(E_DA) == 0;
                default -> true;
            };
            case ORDENA -> j.falta(E_RETA) == 0;
            default -> super.puede(j, b, m);
        };
    }

    /** Empellón corto: corre al enemigo un paso y lo acomoda delante. Con los pies firmes, pesa más. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.2);
        if (q == null) return j.enemigoEnMira(7) == null || falta(j, "cerca");
        j.hiere(q, j.n("golpe", 5) * (1 + .1F * s(j).firme));
        Vec3 v = Vec3.directionFromRotation(0, j.p.getYRot()), delante = j.p.position().add(v.scale(2.4)).subtract(q.position()).multiply(1, 0, 1);
        q.push(v.x * .25 + delante.x * .25, .08, v.z * .25 + delante.z * .25);
        q.hurtMarked = true;
        j.gesto(G_EMPUJA, q.position());
        j.suena(SoundEvents.SHIELD_BLOCK, .8F, .7F);
        return true;
    }

    /** Planta el escudo. Lo que llegue se guarda, y justo al plantarlo no entra nada. */
    @Override
    public boolean especial(Portador j) {
        Suyo s = s(j);
        s.plantado = true;
        s.desde = j.ahora();
        aguanta(j);
        j.gesto(G_PLANTA);
        j.suena(SoundEvents.ANVIL_PLACE, .35F, .7F);
        return true;
    }

    private static void aguanta(Portador j) {
        // Abierto bloquea menos.
        j.p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, j.vivo.animo() == ABIERTO ? 0 : 1, false, false));
        j.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 4, false, false));
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        if (!s(j).plantado) return;
        aguanta(j);
        if (ticks % 20 < 5) j.gesto(G_PLANTA);
    }

    @Override public void suelta(Portador j, int ticks) { s(j).plantado = false; }

    /** Lo suelta todo en una onda y deja quebrado lo que alcance. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (s.golpes == 0) return falta(j, "guardado");
        float d = (j.n("onda", 4) + s.carga * j.n("devuelve", 1)) * (j.vivo.animo() == ABIERTO ? 1.35F : 1);
        double radio = 3 + s.golpes * .8;
        Vec3 en = j.p.position().add(llano(q.position().subtract(j.p.position())).scale(1.5));
        com.codecinis.terreno.Impacto.golpea(j.mundo(), en, 1 + s.golpes, j.p, 0xFF5A2C);
        s.golpes = 0;
        s.carga = 0;
        pinta(j);
        j.gesto(G_ONDA, en);
        j.suena(SoundEvents.GENERIC_EXPLODE, .5F, 1.5F);
        j.suena(SoundEvents.BELL_BLOCK, .5F, .6F);
        for (LivingEntity x : j.enemigosCerca(en, radio)) {
            ya(j, x, d * (x == q ? 1 : .7F));
            j.deja(x, Estado.QUEBRADO, 100);
            Vec3 v = llano(x.position().subtract(j.p.position()));
            x.push(v.x * .8, .3, v.z * .8);
            x.hurtMarked = true;
            j.mundo().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, j.mundo().getBlockState(j.p.blockPosition().below())), x.getX(), x.getY() + .2, x.getZ(), 10, .3, .1, .3, .05);
        }
        dice(j, "solto");
        return true;
    }

    /** Le regala lo guardado como escudo. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (s.golpes == 0) return falta(j, "guardado");
        if (!j.lista(E_DA, 40)) return false;
        q.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, Math.min(3, s.golpes - 1), false, true));
        s.golpes = 0;
        s.carga = 0;
        pinta(j);
        j.gesto(G_DA, q.position());
        j.suena(SoundEvents.ARMOR_EQUIP_IRON, 1, .8F);
        dice(j, "regalo");
        return true;
    }

    /** Apoya el escudo en la pared: se ve de qué fue cada grieta. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        j.gesto(G_GRIETA);
        j.suena(st.getSoundType().getHitSound(), 1, .5F);
        int f = mayor(j);
        if (f < 0) dice(j, "sin_grietas"); else dice(j, "grieta." + f, todas(j));
        return true;
    }

    @Override
    public boolean alAire(Portador j) {
        j.gesto(G_PLANTA);
        j.suena(SoundEvents.SHIELD_BLOCK, .4F, 1.2F);
        if (j.vivo.animo() == ABIERTO) dice(j, "pide"); else dice(j, "lleva", s(j).golpes, caben(j.vivo.rango()));
        return true;
    }

    /** Se planta y todos vienen contra él. */
    @Override
    public boolean ordena(Portador j) {
        if (!j.lista(E_RETA, 160)) return false;
        List<LivingEntity> l = j.enemigosCerca(j.p.position(), 8);
        for (LivingEntity q : l) if (q instanceof Mob m) m.setTarget(j.p);
        j.gesto(G_PLANTA);
        j.suena(SoundEvents.BELL_BLOCK, .6F, .5F);
        dice(j, l.isEmpty() ? "nadie" : "aqui");
        return true;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        if (j.p.position().distanceTo(s.donde) > .6) {
            if (s.firme > 0) { s.firme = 0; pies(j, 0); }
            s.donde = j.p.position();
        }
        if (s.puntal == null) return;
        if (j.ahora() > s.puntalHasta) {
            suelta(s);
            j.suena(SoundEvents.WOOD_BREAK, .8F, .8F);
            return;
        }
        sostiene(j, s);
    }

    private static void sostiene(Portador j, Suyo s) {
        for (FallingBlockEntity x : j.mundo().getEntitiesOfClass(FallingBlockEntity.class, new net.minecraft.world.phys.AABB(s.puntal, s.puntal).inflate(6, 10, 6))) {
            if (s.sostiene.size() >= 24 || s.sostiene.contains(x)) continue;
            x.setNoGravity(true);
            x.setDeltaMovement(Vec3.ZERO);
            x.hurtMarked = true;
            s.sostiene.add(x);
        }
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo s = s(j);
        switch (h) {
            case RECIBE -> recibe(j, s, cuanto, con);
            case QUIETO -> {
                // Con los pies firmes, cada segundo pesa más. Moverse lo reinicia.
                if (s.firme < 3) { s.firme++; pies(j, s.firme); }
            }
            case MUERE -> { deja(j); s.golpes = 0; s.carga = 0; pinta(j); }
            default -> { }
        }
    }

    private void recibe(Portador j, Suyo s, int cuanto, @Nullable Object con) {
        int f = familia(j.p.getLastDamageSource());
        if (cuanto >= 6 && !s.plantado) {
            j.anima(SENTIDO, 6);
            agrieta(j, f);
            j.gesto(G_GRIETA);
            j.suena(SoundEvents.STONE_BREAK, .8F, 1.4F);
        }
        if (con instanceof LivingEntity q && j.enemigo(q)) {
            int que = EntityType.getKey(q.getType()).hashCode() | 1;
            if (j.p.getHealth() < 6 && j.vivo.propio(ROMPEDOR) == 0) j.vivo.propio(ROMPEDOR, que);
            else if (que == j.vivo.propio(ROMPEDOR) && j.vivo.animo() != ABIERTO) j.anima(TERCO, 8);
        }
        float vuelve = veta(j, f) ? .35F : 0;
        // Fragua: cada golpe con los pies firmes lo afirma más.
        if (j.vivo.rango() >= 2) vuelve += .05F * s.firme;
        if (s.plantado && f != CAE) {
            boolean justo = j.ahora() - s.desde <= 14;
            vuelve += justo ? 1 : .3F;
            if (s.golpes < caben(j.vivo.rango())) {
                s.golpes++;
                s.carga += Math.min(12, cuanto);
                pinta(j);
                agrieta(j, f);
                j.avisa(Hecho.PROPIO_A, 1, null);
            }
            j.gesto(G_GUARDA);
            // Se oye subir, como piedra que se tensa.
            j.suena(SoundEvents.SHIELD_BLOCK, 1, .6F + .2F * s.golpes);
            j.suena(SoundEvents.NOTE_BLOCK_BASS.value(), .8F, .6F + .2F * s.golpes);
            dice(j, s.golpes >= caben(j.vivo.rango()) ? "lleno" : justo ? "justo" : "guardo", s.golpes);
        }
        if (vuelve > 0) {
            float n = Math.min(1, vuelve) * cuanto;
            j.despues(1, () -> j.cura(j.p, n));
        }
    }

    /** Se planta ante quien ya lo quebró, aunque él quisiera irse. */
    @Override
    public boolean decide(Portador j) {
        for (LivingEntity q : j.enemigosCerca(j.p.position(), 8)) {
            if ((EntityType.getKey(q.getType()).hashCode() | 1) != j.vivo.propio(ROMPEDOR)) continue;
            j.anima(TERCO, 10);
            j.p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, false, false));
            j.gesto(G_PLANTA);
            j.suena(SoundEvents.ANVIL_PLACE, .3F, .6F);
            dice(j, "terco");
            return true;
        }
        j.gesto(G_GRIETA);
        j.suena(SoundEvents.STONE_HIT, .7F, .6F);
        if (j.vivo.animo() == ABIERTO) dice(j, "pide");
        return true;
    }

    // ---------------------------------------------------------------- dorar

    /** La grieta más honda; −1 si no hay. */
    private static int mayor(Portador j) {
        int m = -1;
        for (int f = 0; f < 7; f++) if (grietas(j, f) > 0 && (m < 0 || grietas(j, f) > grietas(j, m))) m = f;
        return m;
    }

    /** El oro cierra la grieta más honda y despierta su veta. Apurado, se mete también en otra. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        int f = mayor(j);
        if (f < 0) {
            falta(j, "grietas");
            return que;
        }
        j.vivo.propio(GRIETAS, j.vivo.propio(GRIETAS) & ~(3 << f * 2));
        despierta(j, f);
        dice(j, "veta." + f);
        if (calidad < 2) {
            int otra = mayor(j) >= 0 ? mayor(j) : (f + 1 + j.p.getRandom().nextInt(6)) % 7;
            j.vivo.propio(GRIETAS, j.vivo.propio(GRIETAS) & ~(3 << otra * 2));
            despierta(j, otra);
            j.despues(40, () -> dice(j, "rasgada", todas(j)));
        }
        j.vivo.necesita(todas(j) * 12 - j.vivo.necesidad());
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- conjuros

    private static void hondo(Portador j, Vec3 a, Vec3 v, int paso, int fuerza, List<LivingEntity> ya) {
        Vec3 en = a.add(v.scale(1.2 + paso * 1.3));
        BlockState s = j.mundo().getBlockState(BlockPos.containing(en.x, en.y - .3, en.z));
        if (!s.isAir()) j.mundo().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), en.x, en.y + .1, en.z, 14, .4, .05, .4, .05);
        j.suena(SoundEvents.DEEPSLATE_BREAK, .5F, .5F + .05F * paso);
        for (LivingEntity q : j.enemigosCerca(en, 1.2)) {
            if (ya.contains(q) || Math.abs(q.getY() - en.y) > 2) continue;
            ya.add(q);
            ya(j, q, 4 + 2 * fuerza);
            q.push(0, .75, 0);
            q.hurtMarked = true;
            j.deja(q, Estado.QUEBRADO, 100);
            j.gesto(G_HONDO, en);
        }
        if (paso < 7) j.despues(2, () -> hondo(j, a, v, paso + 1, fuerza, ya));
    }

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("hondo", 120, (j, fuerza) -> {
                LivingEntity q = j.enemigoEnMira(12);
                Vec3 v = q != null ? llano(q.position().subtract(j.p.position())) : Vec3.directionFromRotation(0, j.p.getYRot());
                j.gesto(G_EMPUJA);
                j.suena(SoundEvents.ANVIL_LAND, .4F, .5F);
                hondo(j, j.p.position(), v, 0, fuerza, new ArrayList<>(4));
                return true;
            }, j -> j.enemigoEnMira(12) != null),
            new Conjuro("puntal", 240, (j, fuerza) -> {
                Suyo s = s(j);
                suelta(s);
                s.puntal = j.p.position();
                s.puntalHasta = j.ahora() + 160 + 80L * fuerza;
                sostiene(j, s);
                for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(8), q -> q == j.p || q instanceof Player || q instanceof TamableAnimal t && t.isTame())) {
                    q.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160 + 80 * fuerza, 0, false, true));
                    q.resetFallDistance();
                }
                j.gesto(G_PUNTAL, j.p.position());
                j.suena(SoundEvents.WOOD_PLACE, 1, .6F);
                dice(j, "sostiene", 8 + 4 * fuerza);
                return true;
            }, null)
        };
    }
}
