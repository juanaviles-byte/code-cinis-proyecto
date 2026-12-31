package com.codecinis.viva.clases;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Portador;
import com.codecinis.viva.clases.vigia_del_horizonte.Flecha;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Pega más mientras más lejos. La cuerda canta: sube con la distancia y calla si está encerrado o si algo se le viene encima. Los
 * vientos que baja con el volantín cambian el tiro.
 *
 * <p>Modo: 0 sin nudo, 1 a 3 el nudo puesto. Guarda: 0 los tres vientos, cuatro bits por uno; 1 el tiro más largo, en bloques.
 * Lugares: tipo 1, un hito; tipo 2, el volantín perdido.
 */
public final class VigiaDelHorizonte extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int TIRANTE = 1, MUDA = 2, DESTEMPLADA = 3;
    private static final int VIENTOS = 0, LARGO = 1;
    static final int MONTANA = 1, COSTA = 2, PANTANO = 3, DESIERTO = 4, NIEVE = 5, BOSQUE = 6;
    private static final int E_ANOTA = 0, E_DA = 1, E_MIRADO = 2, E_VIENTO = 3;
    private static final int G_CORTO = 1, G_TENSA = 2, G_JUSTO = 3, G_ANOTA = 4, G_CATALEJO = 5, G_VOLANTIN = 6, G_ONDA = 7, G_CABECEA = 8, G_HITO = 9;

    private static final class Suyo {
        @Nullable LivingEntity anotado;
        long anotadoHasta, hiloHasta;
        boolean primero, tensa, avisado;
        // Oficio: el volantín arriba.
        long cabecea, proximo;
        int fallas;
        boolean cortado;
    }

    public VigiaDelHorizonte() { super(6, "vigia_del_horizonte"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        return new Reglas()
                .pide(10)
                .si(Hecho.BIOMA, -60, 0, 1)
                .crece(1, Hecho.PROPIO_A, 5).crece(1, Hecho.VENCE, 6)
                .crece(2, Hecho.PROPIO_A, 30).crece(2, Hecho.HACE, 2)
                .crece(3, Hecho.VENCE, 110).crece(3, Hecho.HACE, 5)
                .crece(4, Hecho.PROPIO_A, 220).crece(4, Hecho.HACE, 10)
                .oye(Hecho.MUERE);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.DISTRAIDO, Estado.SUJETO); }
    @Override public int modos() { return 4; }
    @Override public boolean taller(BlockState s) { return s.is(CodeCinis.PEDESTAL.get()); }
    @Override public void entra(Portador j) { j.suyo = new Suyo(); }
    @Override public void sale(Portador j) { j.suyo = new Suyo(); }
    @Override public void muda(Portador j) { j.suyo = new Suyo(); }
    private static Suyo s(Portador j) { return (Suyo) j.suyo; }

    /** Lo preciso va un tick después: así queda sobre lo general que ya escribe la base. */
    private boolean falta(Portador j, String que) {
        j.despues(1, () -> dice(j, "no." + que));
        return false;
    }

    private void dice(Portador j, String que, Object... con) { j.di("codecinis.viva." + nombre + "." + que, con); }

    // ---------------------------------------------------------------- la cuerda

    private static boolean ya(Portador j, LivingEntity q, float dano) {
        q.invulnerableTime = 0;
        boolean dio = j.hiere(q, dano);
        q.invulnerableTime = Math.min(q.invulnerableTime, 10);
        return dio;
    }

    /** Hay techo cerca: la cuerda no canta. */
    private static boolean encerrado(Portador j) {
        if (j.mundo().canSeeSky(j.p.blockPosition().above())) return false;
        for (int y = 2; y <= 6; y++) if (!j.mundo().getBlockState(j.p.blockPosition().above(y)).isAir()) return true;
        return false;
    }

    private static boolean encima(Portador j) { return !j.enemigosCerca(j.p.position(), 1.5).isEmpty(); }
    private static int viento(Portador j) { int m = j.vivo.modo() & 3; return m == 0 ? 0 : j.vivo.propio(VIENTOS) >> (m - 1) * 4 & 15; }
    private static float templada(Portador j) { return j.vivo.animo() == DESTEMPLADA ? .75F : 1; }
    private static boolean anotado(Portador j, LivingEntity q) { return s(j).anotado == q && j.ahora() < s(j).anotadoHasta; }

    private static void aparta(Portador j, LivingEntity q, double k) {
        Vec3 v = q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize();
        q.push(v.x * k, .15, v.z * k);
        q.hurtMarked = true;
    }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case GOLPE -> j.enemigoEnMira(10) != null;
            case ESPECIAL -> !encima(j);
            case L2 -> switch (m) {
                case ENEMIGO -> j.falta(E_ANOTA) == 0;
                case ALIADO -> j.falta(E_DA) == 0;
                default -> true;
            };
            case CAMBIA -> j.vivo.propio(VIENTOS) != 0;
            default -> super.puede(j, b, m);
        };
    }

    /** Tiro corto, sin tensar: espanta y hace retroceder. Con algo encima solo queda empujar con el arco. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(10);
        if (q == null) return j.enemigoEnMira(24) == null || falta(j, "tensa");
        double lejos = q.distanceTo(j.p);
        if (lejos < 2.2) {
            j.hiere(q, j.n("golpe", 5) * .8F);
            aparta(j, q, .9);
            j.gesto(G_CORTO, q.position());
            j.suena(SoundEvents.PLAYER_ATTACK_KNOCKBACK, .8F, 1.1F);
            return true;
        }
        float d = j.n("golpe", 5) * templada(j) * (lejos > 6 ? 1.15F : 1);
        Vec3 a = j.p.getEyePosition().subtract(0, .2, 0), b = q.getBoundingBox().getCenter();
        for (int i = 1; i < 6; i++) { Vec3 v = a.lerp(b, i / 6.0); j.mundo().sendParticles(ParticleTypes.CRIT, v.x, v.y, v.z, 1, 0, 0, 0, 0); }
        j.hiere(q, d * hilo(j, q));
        aparta(j, q, .35);
        j.gesto(G_CORTO, q.position());
        j.suena(SoundEvents.ARROW_SHOOT, .7F, 1.5F);
        return true;
    }

    /** Hilo de vista: el próximo tiro al anotado entra más hondo. */
    private static float hilo(Portador j, LivingEntity q) {
        Suyo s = s(j);
        if (j.ahora() > s.hiloHasta || !anotado(j, q)) return 1;
        s.hiloHasta = 0;
        return 1.4F;
    }

    /** Cuánto hay que tensar para esa distancia. */
    static int justo(double lejos) { return (int) Mth.clamp(14 + lejos * 1.1, 16, 46); }

    /** Tensa: la nota sube. Se suelta en lo más fino. */
    @Override
    public boolean especial(Portador j) {
        if (encima(j)) return falta(j, "encima");
        s(j).tensa = true;
        s(j).avisado = false;
        j.gesto(G_TENSA);
        j.suena(SoundEvents.CROSSBOW_LOADING_MIDDLE, .6F, .8F);
        return true;
    }

    private static double lejosDelBlanco(Portador j) {
        LivingEntity q = j.enemigoEnMira(48);
        if (q != null) return q.distanceTo(j.p);
        HitResult h = j.p.pick(48, 1, false);
        return h.getType() == HitResult.Type.MISS ? 48 : h.getLocation().distanceTo(j.p.position());
    }

    @Override
    public void sostiene(Portador j, int ticks) {
        Suyo s = s(j);
        if (!s.tensa) return;
        j.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 1, false, false));
        int j0 = justo(lejosDelBlanco(j));
        boolean muda = j.vivo.animo() == MUDA;
        if (!muda) j.suena(SoundEvents.NOTE_BLOCK_HARP.value(), .5F, Math.min(1.9F, .6F + 1.2F * ticks / j0));
        if (ticks % 10 < 5) j.gesto(G_TENSA);
        if (!s.avisado && ticks >= j0) {
            // En el punto justo, canta y brilla la cuerda.
            s.avisado = true;
            if (!muda) j.suena(SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 2);
            j.gesto(G_JUSTO);
            dice(j, "suelta");
        }
    }

    @Override
    public void suelta(Portador j, int ticks) {
        Suyo s = s(j);
        if (!s.tensa) return;
        s.tensa = false;
        LivingEntity mira = j.enemigoEnMira(48);
        int pasado = Math.abs(ticks - justo(lejosDelBlanco(j)) - 3);
        boolean justo = pasado <= 6;
        float punteria = justo ? 1.25F : Math.max(.5F, 1 - pasado * .025F);
        int v = j.falta(E_VIENTO) == 0 ? viento(j) : 0;
        if (v != 0) j.lista(E_VIENTO, 100);
        boolean hilo = j.ahora() < s.hiloHasta && s.anotado != null && s.anotado.isAlive();
        LivingEntity sigue = hilo ? s.anotado : v == COSTA ? mira : null;
        float base = j.n("especial", 9) * punteria * templada(j);
        Vec3 desde = j.p.position(), rumbo = mira != null ? mira.getBoundingBox().getCenter().subtract(j.p.getEyePosition()).normalize().add(0, mira.distanceTo(j.p) * .003, 0) : j.p.getViewVector(1);
        if (v == MONTANA && mira != null) {
            // Sube y cae encima: no le importa lo que haya entremedio.
            LivingEntity q = mira;
            j.despues(16, () -> { if (q.isAlive()) { j.mundo().sendParticles(ParticleTypes.CLOUD, q.getX(), q.getY() + 4, q.getZ(), 8, .1, 1.5, .1, 0); acierta(j, q, base * 1.1F, desde, v, justo); } });
        } else {
            new Flecha(j.p, rumbo, 3.2F, sigue, j::enemigo, q -> acierta(j, q, base, desde, v, justo));
            if (v == BOSQUE) for (int lado = -1; lado <= 1; lado += 2) new Flecha(j.p, rumbo.yRot(lado * .12F), 3.2F, null, j::enemigo, q -> acierta(j, q, base * .45F, desde, 0, false));
        }
        j.gesto(justo ? G_JUSTO : G_CORTO);
        // La de pantano llega sin ruido.
        if (v != PANTANO) j.suena(SoundEvents.ARROW_SHOOT, 1, justo ? 1.2F : .9F);
        dice(j, justo ? "tiro_justo" : ticks < justo(lejosDelBlanco(j)) ? "flojo" : "pasado");
    }

    private void acierta(Portador j, LivingEntity q, float base, Vec3 desde, int v, boolean justo) {
        Suyo s = s(j);
        double lejos = q.position().distanceTo(desde);
        // Más lejos, más fuerte. El primer tiro al anotado cuenta toda la distancia.
        float d = base * (float) (1 + Math.min(.5, lejos / 60));
        if (anotado(j, q) && s.primero) {
            s.primero = false;
            d *= 1 + (float) Math.min(.6, lejos / 40);
        }
        d *= hilo(j, q);
        ya(j, q, d);
        switch (v) {
            case PANTANO -> { q.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, false, false)); if (q instanceof Mob m && q.getMaxHealth() < 100) m.setTarget(null); }
            case DESIERTO -> aparta(j, q, 1.6);
            case NIEVE -> q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2, false, false));
            default -> { }
        }
        j.gesto(G_ANOTA, q.position());
        j.suena(SoundEvents.ARROW_HIT_PLAYER, .6F, 1);
        if (lejos > j.vivo.propio(LARGO)) j.vivo.propio(LARGO, (int) lejos);
        if (justo && lejos >= 8) j.avisa(Hecho.PROPIO_A, (int) lejos, q);
    }

    /** Lo anota: queda señalado, y el primer tiro contra él pega según lo lejos que esté. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        if (!j.lista(E_ANOTA, 60)) return false;
        anota(j, q);
        return true;
    }

    private void anota(Portador j, LivingEntity q) {
        Suyo s = s(j);
        s.anotado = q;
        s.anotadoHasta = j.ahora() + 240;
        s.primero = true;
        j.deja(q, Estado.SENALADO, 240);
        q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0, false, false));
        j.gesto(G_ANOTA, q.position());
        j.suena(SoundEvents.SPYGLASS_USE, 1, 1);
        // Fragua: oye por la cuerda a cuántos bloques está.
        if (j.vivo.rango() >= 2) dice(j, "a_bloques", (int) q.distanceTo(j.p)); else dice(j, "anotado");
    }

    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (!j.lista(E_DA, 200)) return false;
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0, false, true));
        for (LivingEntity x : j.enemigosCerca(q.position(), 8)) x.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
        j.gesto(G_CATALEJO);
        j.suena(SoundEvents.SPYGLASS_USE, 1, 1.3F);
        return true;
    }

    /** Apoya la mano y lee el viento del lugar. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState st, Direction cara) {
        j.gesto(G_ONDA);
        j.suena(SoundEvents.NOTE_BLOCK_HARP.value(), .8F, .6F + .15F * delLugar(j));
        dice(j, encerrado(j) ? "sin_viento" : "sopla." + delLugar(j));
        return true;
    }

    /** El catalejo: marca lo que haya lejos, hasta 64 bloques, y dice a cuánto. */
    @Override
    public boolean alAire(Portador j) {
        j.gesto(G_CATALEJO);
        j.suena(SoundEvents.SPYGLASS_USE, 1, 1);
        LivingEntity q = j.enemigoEnMira(64);
        if (q != null) {
            if (j.lista(E_ANOTA, 60)) anota(j, q);
            dice(j, "a_bloques", (int) q.distanceTo(j.p));
            return true;
        }
        HitResult h = j.p.pick(160, 1, false);
        if (h.getType() == HitResult.Type.MISS) dice(j, j.vivo.animo() == DESTEMPLADA ? "pide" : "cielo"); else dice(j, "lejos", (int) h.getLocation().distanceTo(j.p.position()));
        return true;
    }

    @Override
    public boolean cambia(Portador j) {
        if (j.vivo.propio(VIENTOS) == 0) return falta(j, "vientos");
        int m = j.vivo.modo();
        do m = m + 1 & 3; while (m != 0 && (j.vivo.propio(VIENTOS) >> (m - 1) * 4 & 15) == 0);
        j.vivo.modo(m);
        dice(j, "viento." + viento(j));
        return true;
    }

    /** La cuerda apunta al volantín perdido o al hito más cercano. Agachado, deja un hito aquí. */
    @Override
    public boolean ordena(Portador j) {
        if (j.p.isShiftKeyDown()) {
            for (Lugares.Lugar l : j.lugares.de(1)) if (l.mundo() == j.aqui() && BlockPos.of(l.pos()).distSqr(j.p.blockPosition()) < 64) { j.lugares.quita(l); dice(j, "sin_hito"); return true; }
            if (j.lugares.de(1).size() >= 8 || !j.recuerda(j.p.blockPosition(), 1, 0)) return falta(j, "hitos");
            j.gesto(G_HITO, j.p.position());
            j.suena(SoundEvents.WOOL_PLACE, 1, 1.2F);
            dice(j, "hito");
            return true;
        }
        Lugares.Lugar l = null;
        for (int tipo = 2; tipo >= 1 && l == null; tipo--) for (Lugares.Lugar x : j.lugares.de(tipo))
            if (x.mundo() == j.aqui() && (l == null || BlockPos.of(x.pos()).distSqr(j.p.blockPosition()) < BlockPos.of(l.pos()).distSqr(j.p.blockPosition()))) l = x;
        if (l == null) return falta(j, "sin_hitos");
        BlockPos b = BlockPos.of(l.pos());
        Vec3 v = new Vec3(b.getX() + .5 - j.p.getX(), 0, b.getZ() + .5 - j.p.getZ());
        for (int i = 1; i <= 8; i++) { Vec3 x = j.p.position().add(v.normalize().scale(i * .6)); j.mundo().sendParticles(ParticleTypes.END_ROD, x.x, x.y + 1, x.z, 1, 0, 0, 0, 0); }
        j.suena(SoundEvents.NOTE_BLOCK_HARP.value(), 1, Mth.clamp(2 - (float) v.length() / 200, .6F, 2));
        dice(j, l.tipo() == 2 ? "volantin" : "a_hito", (int) v.length());
        return true;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void segundo(Portador j) {
        Suyo s = s(j);
        if (j.trabaja()) { vuela(j, s); return; }
        s.cortado = false;
        s.fallas = 0;
        s.proximo = 0;
        if (encerrado(j)) { if (j.vivo.animo() != MUDA) j.anima(MUDA, 4); }
        else if (j.lista(E_MIRADO, 100)) mirado(j);
        for (Lugares.Lugar l : j.lugares.de(2)) if (l.mundo() == j.aqui()) {
            BlockPos b = BlockPos.of(l.pos());
            if (Math.hypot(b.getX() - j.p.getX(), b.getZ() - j.p.getZ()) > 10) continue;
            // Lo encontró: trae el viento de donde cayó, y queda un hito.
            j.lugares.quita(l);
            guarda(j, delLugar(j));
            j.recuerda(j.p.blockPosition(), 1, 0);
            j.gesto(G_VOLANTIN, j.p.position().add(0, 4, 0));
            j.suena(SoundEvents.PLAYER_LEVELUP, .7F, 1.4F);
            dice(j, "encontro");
        }
    }

    /** Algo lo está mirando desde lejos. Una búsqueda cada cinco segundos. */
    private boolean mirado(Portador j) {
        for (Mob q : j.mundo().getEntitiesOfClass(Mob.class, j.p.getBoundingBox().inflate(24, 10, 24), q -> q.getTarget() == j.p && j.enemigo(q) && q.distanceTo(j.p) > 9)) {
            j.anima(TIRANTE, 5);
            Vec3 v = q.position().subtract(j.p.position()).normalize();
            for (int i = 2; i <= 6; i++) j.mundo().sendParticles(j.p, ParticleTypes.CRIT, true, j.p.getX() + v.x * i, j.p.getY() + 1.2, j.p.getZ() + v.z * i, 1, 0, 0, 0, 0);
            j.suena(SoundEvents.NOTE_BLOCK_HARP.value(), .7F, 1.8F);
            return true;
        }
        return false;
    }

    @Override public boolean decide(Portador j) {
        if (!mirado(j)) { j.gesto(G_ONDA); j.suena(SoundEvents.NOTE_BLOCK_HARP.value(), .5F, j.vivo.animo() == DESTEMPLADA ? .5F : 1.5F); if (j.vivo.animo() == DESTEMPLADA) dice(j, "pide"); }
        return true;
    }

    @Override public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        if (h == Hecho.MUERE) j.suyo = new Suyo();
        if (h == Hecho.BIOMA) dice(j, "afinada");
    }

    // ---------------------------------------------------------------- encumbrar

    /** El viento de aquí, por bioma y altura. */
    private static int delLugar(Portador j) {
        var b = j.mundo().getBiome(j.p.blockPosition());
        Biome x = b.value();
        String n = b.unwrapKey().map(k -> k.location().getPath()).orElse("");
        if (b.is(BiomeTags.IS_MOUNTAIN) || j.p.getY() > 120) return MONTANA;
        if (b.is(BiomeTags.IS_BEACH) || b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER)) return COSTA;
        if (n.contains("swamp")) return PANTANO;
        if (x.getBaseTemperature() < .2F) return NIEVE;
        if (x.getBaseTemperature() > 1.4F) return DESIERTO;
        return BOSQUE;
    }

    private static void guarda(Portador j, int v) {
        int t = j.vivo.propio(VIENTOS);
        for (int i = 0; i < 3; i++) if ((t >> i * 4 & 15) == v) { j.vivo.modo(i + 1); return; }
        j.vivo.propio(VIENTOS, (t << 4 | v) & 0xFFF);
        j.vivo.modo(1);
    }

    private static Vec3 arriba(Portador j) {
        Vec3 v = Vec3.atCenterOf(j.lugar()).subtract(j.p.position()).multiply(1, 0, 1);
        v = v.lengthSqr() < .01 ? new Vec3(0, 0, 1) : v.normalize();
        return Vec3.atCenterOf(j.lugar()).add(v.scale(12)).add(0, 14, 0);
    }

    /** El volantín, lejos y amarrado, solo mientras trabaja. De vez en cuando cabecea: ahí hay que recoger. */
    private void vuela(Portador j, Suyo s) {
        if (j.paso() < 2) return;
        if (j.mundo().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, j.lugar().getX(), j.lugar().getZ()) > j.lugar().getY() + 1) { dice(j, "no.cielo"); return; }
        long t = j.ahora();
        boolean cabecea = j.paso() == 3 && t < s.cabecea;
        j.gesto(cabecea ? G_CABECEA : G_VOLANTIN, arriba(j));
        if (j.paso() != 3 || cabecea) return;
        if (s.cabecea > 0 && t >= s.cabecea) {
            // Se le pasó: a la tercera, se corta el hilo.
            s.cabecea = 0;
            falla(j, s);
        }
        if (s.proximo == 0) s.proximo = t + 20 + j.p.getRandom().nextInt(40);
        if (t < s.proximo) return;
        s.proximo = 0;
        s.cabecea = t + 34;
        j.gesto(G_CABECEA, arriba(j));
        j.suena(SoundEvents.NOTE_BLOCK_HARP.value(), 1, 2);
        dice(j, "cabecea");
    }

    private void falla(Portador j, Suyo s) {
        j.suena(SoundEvents.WOOL_BREAK, 1, .8F);
        if (++s.fallas < 3 || s.cortado) return;
        s.cortado = true;
        j.suena(SoundEvents.LEASH_KNOT_BREAK, 1, .7F);
        dice(j, "se_corto");
    }

    @Override
    public boolean enOficio(Portador j, int boton, int ticks) {
        if (boton != 2) return true;
        Suyo s = s(j);
        if (j.ahora() >= s.cabecea) {
            if (!s.cortado) dice(j, "todavia");
            j.suena(SoundEvents.WOOL_STEP, 1, 1);
            return true;
        }
        s.cabecea = 0;
        s.proximo = 0;
        j.suena(SoundEvents.FISHING_BOBBER_RETRIEVE, .8F, 1.2F);
        j.avisa(Hecho.PROPIO_B, 1, null);
        return true;
    }

    /** Baja el nudo con el viento de aquí; si se cortó el hilo, el volantín se va lejos y la cuerda apunta hacia él. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Suyo s = s(j);
        if (s.cortado) {
            for (Lugares.Lugar l : j.lugares.de(2)) j.lugares.quita(l);
            double a = j.p.getRandom().nextDouble() * Math.PI * 2, d = 150 + j.p.getRandom().nextInt(250);
            j.recuerda(BlockPos.containing(j.p.getX() + Math.cos(a) * d, j.p.getY(), j.p.getZ() + Math.sin(a) * d), 2, 0);
            dice(j, "se_fue");
        } else {
            int v = delLugar(j);
            guarda(j, v);
            j.vivo.necesita(-60);
            dice(j, "viento." + v);
        }
        s.cortado = false;
        s.fallas = 0;
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("hilo_de_vista", 160, (j, fuerza) -> {
                Suyo s = s(j);
                LivingEntity q = j.enemigoEnMira(24);
                if (q == null && s.anotado != null && s.anotado.isAlive() && j.ahora() < s.anotadoHasta) q = s.anotado;
                if (q == null) return falta(j, "enemigo");
                anota(j, q);
                s.hiloHasta = j.ahora() + 160 + 80L * fuerza;
                ya(j, q, 2 + fuerza);
                Vec3 a = j.p.getEyePosition().subtract(0, .3, 0), b = q.getBoundingBox().getCenter();
                for (int i = 1; i <= 14; i++) { Vec3 v = a.lerp(b, i / 14.0); j.mundo().sendParticles(ParticleTypes.END_ROD, v.x, v.y, v.z, 1, 0, 0, 0, 0); }
                dice(j, "hilo");
                return true;
            }, j -> j.enemigoEnMira(24) != null),
            new Conjuro("resonar", 160, (j, fuerza) -> {
                Vec3 ojo = j.p.getEyePosition();
                double suma = 0;
                j.gesto(G_ONDA);
                j.suena(SoundEvents.BELL_RESONATE, .8F, 1.6F);
                // Ocho rumbos y el techo: toca la forma del lugar, no lo que hay dentro de la piedra.
                for (int i = 0; i < 9; i++) {
                    Vec3 v = i == 8 ? new Vec3(0, 1, 0) : new Vec3(Math.cos(i * Math.PI / 4), -.08, Math.sin(i * Math.PI / 4));
                    BlockHitResult h = j.mundo().clip(new net.minecraft.world.level.ClipContext(ojo, ojo.add(v.scale(32)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, j.p));
                    Vec3 x = h.getLocation();
                    double d = x.distanceTo(ojo);
                    suma += d;
                    if (h.getType() == HitResult.Type.MISS) continue;
                    j.despues(1 + (int) (d / 3), () -> { j.mundo().sendParticles(ParticleTypes.END_ROD, x.x, x.y, x.z, 5, .25, .25, .25, 0); j.suena(SoundEvents.NOTE_BLOCK_CHIME.value(), .35F, (float) Mth.clamp(2 - d / 24, .6, 2)); });
                }
                int n = 0;
                double r = 16 + 6 * fuerza;
                for (LivingEntity q : j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(r), j::enemigo)) {
                    if (++n > 12) break;
                    q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                }
                double media = suma / 9;
                dice(j, n > 0 ? "eco.alguien" : media > 20 ? "eco.abierto" : media > 8 ? "eco.grande" : "eco.chico", n);
                return true;
            }, null)
        };
    }
}
