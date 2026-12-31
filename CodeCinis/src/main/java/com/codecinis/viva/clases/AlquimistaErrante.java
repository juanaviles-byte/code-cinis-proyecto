package com.codecinis.viva.clases;

import java.util.ArrayList;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Recoge del camino. Bebe el líquido del lugar que pisa y lo lanza: cada bioma hace otra cosa. Sus frascos extrañan el sitio
 * donde nacieron, y mientras más lejos de su casa, más fuerte revientan. Los sopla él mismo, caminando.
 */
public final class AlquimistaErrante extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final String T = "codecinis.viva.alquimista_errante.";
    private static final int DE_VIAJE = 1, CONVERSANDO = 2, ANORANDO = 3;
    private static final int G_CHORRO = 1, G_BEBE = 2, G_REVIENTA = 3, G_AROMA = 4, G_MEZCLA = 5;
    private static final int E_REVIENTA = 0, E_OBSEQUIO = 1, E_SECO = 2, E_LUGAR = 3;
    /** Las ocho familias de lugar. */
    private static final int PRADERA = 0, PANTANO = 1, DESIERTO = 2, NIEVE = 3, MAR = 4, SELVA = 5, MONTANA = 6, FUEGO = 7;
    private static final int FRASCOS = 4, TRAGOS = 8;
    /** Lo que se guarda además, en {@code aparte()}: el aroma del segundo conjuro. */
    private static final String AROMA = "aroma";

    /** Un frasco: de dónde es el vidrio y qué lleva adentro. */
    private static final class Frasco {
        boolean hay;
        int casa, lleva, tragos, mundo, mezcla = -1, burbuja;
        long pos, hora;
    }

    private static final class Suyo {
        final Frasco[] f = new Frasco[FRASCOS];
        int sonido;
    }

    public AlquimistaErrante() { super(17, "alquimista_errante"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .crece(1, Hecho.PROPIO_B, 4)                                    // PROPIO_B: bebió de una familia de lugar que no llevaba
                .crece(2, Hecho.PROPIO_B, 12).crece(2, Hecho.HACE, 3)
                .crece(3, Hecho.VENCE, 150).crece(3, Hecho.HACE, 8)
                .crece(4, Hecho.PROPIO_B, 40).crece(4, Hecho.HACE, 14)
                .oye(Hecho.RUIDO, Hecho.DUERME);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.SENALADO, Estado.SUJETO); }
    @Override public int modos() { return FRASCOS; }
    @Override public boolean taller(BlockState s) { return CampfireBlock.isLitCampfire(s); }

    @Override
    public void entra(Portador j) {
        Suyo s = new Suyo();
        CompoundTag t = j.aparte();
        for (int i = 0; i < FRASCOS; i++) {
            Frasco f = s.f[i] = new Frasco();
            int[] v = t.getIntArray("f" + i);
            if (v.length != 8) continue;
            f.hay = v[0] == 1;
            f.casa = v[1] & 7;
            f.lleva = v[2] & 7;
            f.tragos = Math.max(0, Math.min(TRAGOS, v[3]));
            f.mundo = v[4];
            f.mezcla = v[5];
            f.burbuja = v[6];
            f.hora = v[7] * 20L;
            f.pos = t.getLong("p" + i);
        }
        j.suyo = s;
        if (!s.f[0].hay) sopla(j, 0);
    }

    @Override public void sale(Portador j) { guarda(j); j.suyo = null; }
    @Override public void muda(Portador j) { guarda(j); }

    private static Suyo s(Portador j) { return (Suyo) j.suyo; }
    private static Frasco mano(Portador j) { return s(j).f[j.vivo.modo() % FRASCOS]; }

    private static void guarda(Portador j) {
        if (j.suyo == null) return;
        CompoundTag t = j.aparte();
        for (int i = 0; i < FRASCOS; i++) {
            Frasco f = s(j).f[i];
            t.putIntArray("f" + i, new int[] {f.hay ? 1 : 0, f.casa, f.lleva, f.tragos, f.mundo, f.mezcla, f.burbuja, (int) (f.hora / 20)});
            t.putLong("p" + i, f.pos);
        }
    }

    /** Un frasco nace aquí y ahora, lleno de lo de aquí. */
    private static void sopla(Portador j, int cual) {
        Frasco f = s(j).f[cual];
        f.hay = true;
        f.casa = f.lleva = familia(j);
        f.tragos = TRAGOS;
        f.mezcla = -1;
        f.pos = j.p.blockPosition().asLong();
        f.mundo = j.aqui();
        f.hora = j.ahora();
        f.burbuja = s(j).sonido;
        s(j).sonido = 0;
        guarda(j);
    }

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

    // ---------------------------------------------------------------- los lugares

    private static int familia(Portador j) {
        Holder<Biome> b = j.mundo().getBiome(j.p.blockPosition());
        if (b.is(BiomeTags.IS_NETHER)) return FUEGO;
        if (b.is(BiomeTags.HAS_SWAMP_HUT) || b.is(net.minecraftforge.common.Tags.Biomes.IS_SWAMP)) return PANTANO;
        if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_BEACH) || b.is(BiomeTags.IS_RIVER)) return MAR;
        if (b.is(BiomeTags.IS_JUNGLE)) return SELVA;
        if (b.value().getBaseTemperature() <= .3F) return NIEVE;
        if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(BiomeTags.IS_HILL) || b.is(BiomeTags.IS_END)) return MONTANA;
        if (b.is(BiomeTags.IS_BADLANDS) || b.value().getBaseTemperature() >= 1.5F) return DESIERTO;
        return PRADERA;
    }

    private static ParticleOptions gota(int familia) {
        return switch (familia) {
            case PANTANO -> ParticleTypes.ITEM_SLIME;
            case DESIERTO -> ParticleTypes.FALLING_HONEY;
            case NIEVE -> ParticleTypes.SNOWFLAKE;
            case MAR -> ParticleTypes.SPLASH;
            case SELVA -> ParticleTypes.COMPOSTER;
            case MONTANA -> ParticleTypes.CLOUD;
            case FUEGO -> ParticleTypes.FLAME;
            default -> ParticleTypes.HAPPY_VILLAGER;
        };
    }

    /** Lo que hace cada lugar. {@code fuerte}: del frasco entero. */
    private static void efecto(Portador j, LivingEntity q, int familia, boolean fuerte) {
        int k = fuerte ? 2 : 1;
        Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize();
        switch (familia) {
            case PANTANO -> q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 * k, k, false, false));
            case DESIERTO -> { q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80 * k, 0, false, false)); q.setSecondsOnFire(2 * k); }
            case NIEVE -> { q.setTicksFrozen(Math.min(300, q.getTicksFrozen() + 90 * k)); q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30 * k, 3, false, false)); }
            case MAR -> { q.clearFire(); q.knockback(.55 * k, -v.x, -v.z); }
            case SELVA -> q.addEffect(new MobEffectInstance(q.isInvertedHealAndHarm() ? MobEffects.WEAKNESS : MobEffects.POISON, 80 * k, 0, false, false));
            case MONTANA -> { q.push(0, .32 * k, 0); q.hurtMarked = true; }
            case FUEGO -> q.setSecondsOnFire(4 * k);
            default -> j.p.heal(k);
        }
    }

    /** Cuánto extraña su casa, de 0 a 1: la distancia pesa más que los días. */
    private static float nostalgia(Portador j, Frasco f) {
        if (f.mundo != j.aqui()) return 1;
        double lejos = Math.sqrt(BlockPos.of(f.pos).distSqr(j.p.blockPosition()));
        return (float) Math.min(1, lejos / 1200 + (lejos < 64 ? 0 : (j.ahora() - f.hora) / 24000. * .08));
    }

    // ---------------------------------------------------------------- pelear

    /** Un chorro del frasco que lleva a mano. Vacío, queda el golpe del sifón. */
    @Override
    public boolean golpe(Portador j) {
        Frasco f = mano(j);
        boolean lleno = f.hay && f.tragos > 0;
        LivingEntity q = j.enemigoEnMira(lleno ? 7 : 3.3);
        if (q == null) {
            suena(j, SoundEvents.PLAYER_ATTACK_WEAK, .5F, 1.1F);
            return true;
        }
        if (!lleno) {
            if (!j.hiere(q, j.n("golpe", 6) * .6F)) return false;
            if (j.lista(E_SECO, 60)) j.di(T + (f.hay ? "vacio" : "sin_frasco"));
            suena(j, SoundEvents.GLASS_HIT, 1, .7F);
            return true;
        }
        float n = nostalgia(j, f);
        if (!j.hiere(q, j.n("golpe", 6) * (1 + .15F * n * (j.vivo.rango() >= 2 ? 2 : 1)))) return false;
        // Desde Fragua los que añoran pegan más, y a veces no obedecen: sale lo de su casa.
        int que = j.vivo.rango() >= 2 && n > .6F && j.p.getRandom().nextInt(6) == 0 ? f.casa : f.lleva;
        efecto(j, q, que, false);
        if (f.mezcla >= 0) efecto(j, q, f.mezcla, false);
        j.deja(q, Estado.IMPREGNADO, 80);
        f.tragos--;
        chorro(j, q.getBoundingBox().getCenter(), que);
        j.gesto(G_CHORRO, q.position());
        suena(j, SoundEvents.BOTTLE_EMPTY, 1, .8F + .08F * f.tragos);
        guarda(j);
        return true;
    }

    private static void chorro(Portador j, Vec3 a, int familia) {
        Vec3 de = j.p.getEyePosition().add(0, -.4, 0);
        for (int i = 1; i <= 8; i++) {
            Vec3 v = de.lerp(a, i / 8.);
            j.mundo().sendParticles(gota(familia), v.x, v.y, v.z, 2, .06, .06, .06, 0);
        }
        j.mundo().sendParticles(gota(familia), a.x, a.y, a.z, 10, .3, .3, .3, .02);
    }

    /** Hunde el sifón y bebe del suelo que pisa. */
    @Override
    public boolean especial(Portador j) {
        Frasco f = mano(j);
        if (!f.hay) return false;
        bebe(j, f, 3);
        return true;
    }

    @Override public void sostiene(Portador j, int ticks) { if (mano(j).hay) bebe(j, mano(j), 1); }

    private void bebe(Portador j, Frasco f, int cuanto) {
        int aqui = familia(j);
        if (f.lleva == aqui && f.tragos >= TRAGOS) return;
        if (f.lleva != aqui) {
            f.lleva = aqui;
            f.tragos = 0;
            int ya = j.vivo.propio(0);
            if ((ya & 1 << aqui) == 0 || j.p.getRandom().nextInt(4) == 0) j.avisa(Hecho.PROPIO_B, 1, null);
            j.vivo.propio(0, ya | 1 << aqui);
        }
        // El vidrio de ese mismo lugar recoge mejor.
        f.tragos = Math.min(TRAGOS, f.tragos + cuanto + (f.casa == aqui ? 1 : 0));
        j.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 2, false, false, false));
        j.mundo().sendParticles(gota(aqui), j.p.getX(), j.p.getY() + .1, j.p.getZ(), 6, .5, .05, .5, 0);
        j.gesto(G_BEBE);
        suena(j, SoundEvents.BOTTLE_FILL, .8F, .6F + .1F * f.tragos);
        j.di(T + "lleva." + f.lleva, f.tragos);
        guarda(j);
    }

    /** Le revienta el frasco entero. Más fuerte mientras más lejos esté de su casa. El hueco queda en la correa. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Frasco f = mano(j);
        if (!f.hay || f.tragos == 0) return false;
        if (!j.lista(E_REVIENTA, (int) j.n("revienta_cada", 60))) return no(j, "espera");
        float n = nostalgia(j, f), d = j.n("especial", 9) * (.5F + .5F * f.tragos / TRAGOS) * (1 + n);
        Vec3 v = q.position();
        chorro(j, q.getBoundingBox().getCenter(), f.lleva);
        for (LivingEntity o : j.enemigosCerca(v, 2.5)) {
            entero(j, o, o == q ? d : d * .5F);
            efecto(j, o, f.lleva, true);
            if (f.mezcla >= 0) efecto(j, o, f.mezcla, true);
        }
        j.deja(q, Estado.IMPREGNADO, 140);
        j.mundo().sendParticles(gota(f.lleva), v.x, v.y + 1, v.z, 30, .9, .5, .9, .05);
        j.gesto(G_REVIENTA, v);
        suena(j, SoundEvents.GLASS_BREAK, 1, .8F);
        if (f.burbuja > 0) suelta(j, f);
        f.tragos = 0;
        // El primero no se pierde: tiene una rajadura con tela, y no lo cambia.
        if (j.vivo.modo() % FRASCOS != 0) f.hay = false;
        j.di(T + (f.hay ? "se_vacio" : "se_rompio"));
        guarda(j);
        return true;
    }

    // ---------------------------------------------------------------- lo demás

    /** A un animal o aldeano le convida: se repone, y si es del lugar del frasco, más. */
    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        Frasco f = mano(j);
        if (!f.hay || f.tragos == 0) return no(j, "vacio");
        if (q.getHealth() >= q.getMaxHealth()) return false;
        if (!j.lista(E_OBSEQUIO, 60)) return no(j, "espera");
        f.tragos--;
        j.cura(q, f.lleva == PRADERA ? 5 : 3);
        chorro(j, q.getBoundingBox().getCenter(), PRADERA);
        suena(j, SoundEvents.GENERIC_DRINK, .8F, 1.1F);
        guarda(j);
        return true;
    }

    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        if (taller(s) && j.p.isShiftKeyDown()) return no(j, "oficio.pide");
        return alAire(j);
    }

    /** Mira su frasco contra la luz: qué lleva, y hacia dónde queda su casa. Si guarda una burbuja, suena. */
    @Override
    public boolean alAire(Portador j) {
        Frasco f = mano(j);
        if (!f.hay) return no(j, "sin_frasco");
        if (f.mundo == j.aqui()) {
            Vec3 v = Vec3.atCenterOf(BlockPos.of(f.pos)).subtract(j.p.position());
            int lejos = (int) v.horizontalDistance();
            if (lejos < 48) j.di(T + "casa_cerca", Component.translatable(T + "familia." + f.lleva), f.tragos);
            else j.di(T + "casa", Component.translatable(T + "familia." + f.lleva), f.tragos, Component.translatable("codecinis.rumbo." + Direction.getNearest(v.x, 0, v.z).getName()), lejos);
        } else j.di(T + "casa_otra", Component.translatable(T + "familia." + f.lleva), f.tragos);
        if (f.burbuja > 0) suelta(j, f);
        else suena(j, SoundEvents.GLASS_HIT, 1, 1.5F);
        return true;
    }

    /** Las cosas que un frasco pudo oír mientras lo soplaba. */
    private static final SoundEvent[] BURBUJAS = {SoundEvents.WOLF_AMBIENT, SoundEvents.COW_AMBIENT, SoundEvents.CAT_AMBIENT, SoundEvents.VILLAGER_AMBIENT, SoundEvents.CHICKEN_AMBIENT, SoundEvents.SHEEP_AMBIENT, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundEvents.BELL_BLOCK};

    private static void suelta(Portador j, Frasco f) { suena(j, BURBUJAS[Math.min(BURBUJAS.length, f.burbuja) - 1], .7F, 1.1F); }

    /** Pasa al frasco siguiente que tenga. */
    @Override
    public boolean cambia(Portador j) {
        for (int i = 1; i < FRASCOS; i++) {
            int k = (j.vivo.modo() + i) % FRASCOS;
            if (!s(j).f[k].hay) continue;
            j.vivo.modo(k);
            j.di(T + "lleva." + mano(j).lleva, mano(j).tragos);
            return true;
        }
        return no(j, "cambia.falta");
    }

    /** Desde Corona, une dos a propósito: el de la mano se lleva lo del siguiente. */
    @Override
    public boolean ordena(Portador j) {
        if (j.vivo.rango() < 3) return no(j, "ordena.falta");
        Frasco a = mano(j);
        for (int i = 1; i < FRASCOS; i++) {
            Frasco b = s(j).f[(j.vivo.modo() + i) % FRASCOS];
            if (!a.hay || !b.hay || b.tragos == 0 || b.lleva == a.lleva) continue;
            mezcla(j, a, b);
            return true;
        }
        return no(j, "ordena.nada");
    }

    private static void mezcla(Portador j, Frasco a, Frasco b) {
        a.mezcla = b.lleva;
        a.tragos = Math.max(a.tragos, b.tragos);
        b.tragos = 0;
        j.anima(CONVERSANDO, 30);
        j.gesto(G_MEZCLA);
        suena(j, SoundEvents.BREWING_STAND_BREW, 1, 1.3F);
        j.di(T + "mezclo", Component.translatable(T + "familia." + a.lleva), Component.translatable(T + "familia." + a.mezcla));
        guarda(j);
    }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        Frasco f = mano(j);
        boolean lleno = f.hay && f.tragos > 0;
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(lleno ? 7 : 3.3) != null;
            case ESPECIAL -> f.hay;
            case CAMBIA -> { int n = 0; for (Frasco x : s(j).f) if (x.hay) n++; yield n > 1; }
            case ORDENA -> j.vivo.rango() >= 3;
            case L2 -> switch (m) {
                case ENEMIGO -> lleno && j.falta(E_REVIENTA) == 0;
                case ALIADO -> lleno && j.mira(5) instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() instanceof LivingEntity q && q.getHealth() < q.getMaxHealth();
                default -> f.hay;
            };
            default -> super.puede(j, b, m);
        };
    }

    // ---------------------------------------------------------------- vivir

    @Override
    public void segundo(Portador j) {
        if (!j.lista(E_LUGAR, 100) || j.vivo.animo() == CONVERSANDO) return;
        // El ánimo de la correa es el del que más lejos está de su casa.
        float n = 0;
        for (Frasco f : s(j).f) if (f.hay) n = Math.max(n, nostalgia(j, f));
        if (n > .6F) {
            j.vivo.necesita(Reglas.PIDE - j.vivo.necesidad());
            return;
        }
        j.vivo.necesita(-100);
        if (n > .06F) j.anima(DE_VIAJE, 6);
    }

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h == Hecho.RUIDO && j.trabaja()) {
            // Lo que se oiga mientras sopla queda en el vidrio.
            String q = con instanceof net.minecraft.world.entity.Entity e ? net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath() : "";
            int b = List.of("wolf", "cow", "cat", "villager", "chicken", "sheep").indexOf(q);
            if (b >= 0) s(j).sonido = b + 1;
            else if (j.mundo().isThundering()) s(j).sonido = 7;
        }
        if (h == Hecho.DUERME && j.p.getRandom().nextInt(4) == 0) {
            // Dos que viajaron mucho juntos amanecen mezclados. El de la mano, nunca.
            Frasco a = null;
            for (Frasco f : s(j).f) {
                if (!f.hay || f.tragos == 0 || f.mezcla >= 0 || f == mano(j) || j.ahora() - f.hora < 72000) continue;
                if (a != null && a.lleva != f.lleva) {
                    mezcla(j, a, f);
                    return;
                }
                a = f;
            }
        }
    }

    @Override
    public boolean decide(Portador j) {
        int n = 0;
        for (Frasco f : s(j).f) if (f.hay) n++;
        if (n < 2) return false;
        j.anima(CONVERSANDO, 6);
        suena(j, SoundEvents.GLASS_HIT, .8F, 1.7F);
        return true;
    }

    // ---------------------------------------------------------------- soplar vidrio

    /** El frasco nace en la correa: en el primer hueco, o en el lugar del que lleva a mano. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        int donde = -1;
        for (int i = 1; i < FRASCOS && donde < 0; i++) if (!s(j).f[i].hay) donde = i;
        if (donde < 0) donde = Math.max(1, j.vivo.modo() % FRASCOS);
        sopla(j, donde);
        // Chueco, le cabe menos.
        s(j).f[donde].tragos = calidad == 2 ? TRAGOS : 5;
        j.vivo.modo(donde);
        guarda(j);
        suena(j, SoundEvents.GLASS_PLACE, 1, 1.3F);
        j.di(T + (s(j).f[donde].burbuja > 0 ? "nacio_burbuja" : "nacio"), Component.translatable(T + "familia." + s(j).f[donde].casa));
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- sus dos conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("sorbo", 100, this::sorbo, j -> j.enemigoEnMira(16) != null),
            new Conjuro("olor_de_lugar", 160, this::olor, null)
        };
    }

    /** Lo del suelo que pisa, sin gastar frasco. */
    private boolean sorbo(Portador j, int fuerza) {
        LivingEntity q = j.enemigoEnMira(16);
        if (q == null) return false;
        int aqui = familia(j);
        entero(j, q, j.n("sorbo", 5) + 2 * fuerza);
        efecto(j, q, aqui, fuerza == 2);
        j.deja(q, Estado.IMPREGNADO, 100);
        chorro(j, q.getBoundingBox().getCenter(), aqui);
        j.gesto(G_CHORRO, q.position());
        suena(j, SoundEvents.GENERIC_SPLASH, .8F, 1.2F);
        return true;
    }

    /** Los animales cercanos vienen al aroma, y los aldeanos se acercan a oler. */
    private boolean olor(Portador j, int fuerza) {
        int n = 0;
        List<net.minecraft.world.entity.PathfinderMob> vienen = new ArrayList<>(12);
        for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(16 + 4 * fuerza, 6, 16 + 4 * fuerza), q -> q instanceof Animal || q instanceof AbstractVillager)) {
            if (n++ >= 12) break;
            vienen.add((net.minecraft.world.entity.PathfinderMob) q);
            vienen.get(vienen.size() - 1).getNavigation().moveTo(j.p, 1.15);
            j.mundo().sendParticles(gota(familia(j)), q.getX(), q.getY() + q.getBbHeight(), q.getZ(), 5, .3, .2, .3, 0);
        }
        if (n == 0) return false;
        // El aroma dura tres segundos: si el animal se distrae con su propio paseo, lo vuelve a sentir.
        int[] van = {6};
        j.cada("olor", 10, () -> {
            for (var q : vienen) if (q.isAlive() && q.level() == j.p.level() && q.distanceToSqr(j.p) > 4) q.getNavigation().moveTo(j.p, 1.15);
            return --van[0] > 0;
        });
        j.gesto(G_AROMA);
        suena(j, SoundEvents.BOTTLE_EMPTY, 1, .6F);
        j.di(T + "vienen", n);
        return true;
    }
}
