package com.codecinis.viva.clases;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Receta;
import com.codecinis.core.viva.Reglas;
import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Portador;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Caza de a dos, con una bestia que el jugador ya domesticó: nunca crea ninguna. Lo vivo es lo que se copian. Ella imita cómo él
 * se agacha y se detiene; él le enseña mañas ensayando contra un fardo de heno.
 */
public final class CazadorDeSombras extends ClaseViva {
    public static final boolean ENCENDIDA = true;
    private static final int A_LA_PAR = 0, ENSENA = 1, APRENDE = 2, DOLIDA = 3;
    private static final int E_MANA = 0, E_AVISO = 1, E_SOLA = 2, E_BUSCA = 3, E_RASTRO = 4, E_LLAMA = 5;
    private static final int G_GIRA = 1, G_ENREDA = 2, G_HUELLA = 3, G_SENALA = 4, G_LAZO = 5, G_SENA = 6;
    /** Lo que se guarda: 0, sus dos mañas y las que sabe; 1, la primera presa; 2, quién es la bestia. */
    private static final int MANAS = 0, PRESA = 1, QUIEN = 2;
    private static final String T = "codecinis.viva.cazador_de_sombras.";
    private static final UUID MORDIDA = UUID.fromString("5b0c3a52-6a0e-4c1f-9d0b-2f6e1a7c1414");

    /** Adónde va, qué deja. HERIDA no se ensaya: la inventa ella. */
    private enum Mana {
        PATAS, ESPALDA, ESPANTA, TRAE, RODEA, ESPERA, HERIDA;
        Component dice() { return Component.translatable(T + "mana." + name().toLowerCase(Locale.ROOT)); }
        static Mana de(int n) { return values()[Math.floorMod(n, values().length)]; }
    }

    private record Huella(Vec3 donde, EntityType<?> quien, long cuando) { }

    private static final class Suyo {
        @Nullable TamableAnimal bestia;
        boolean echada, retirada, vuelta, girando;
        long salto, pelea, avisa;
        int espaldas, juntos, trae;
        long hasta;
        @Nullable LivingEntity presa;
        /** Una ronda de las últimas 32 pisadas que oyó. Solo se anotan mientras lleva la clase. */
        final Huella[] huellas = new Huella[32];
        int van;
    }

    public CazadorDeSombras() { super(14, "cazador_de_sombras"); }

    @Override public boolean encendida() { return ENCENDIDA; }

    @Override
    protected Reglas comoEs() {
        // Pide comer y dormir juntos. PROPIO_B: una presa que cazaron los dos.
        return new Reglas().pide(12)
                .si(Hecho.VENCE, 2, A_LA_PAR, 0)
                .crece(1, Hecho.PROPIO_B, 5).crece(1, Hecho.HACE, 1)
                .crece(2, Hecho.PROPIO_B, 25).crece(2, Hecho.HACE, 3)
                .crece(3, Hecho.PROPIO_B, 70).crece(3, Hecho.HACE, 6)
                .crece(4, Hecho.PROPIO_B, 180).crece(4, Hecho.DUERME, 12)
                .oye(Hecho.RUIDO, Hecho.COME, Hecho.RECIBE, Hecho.GOLPEA);
    }

    @Override public Set<Estado> completaMejor() { return EnumSet.of(Estado.DISTRAIDO, Estado.SENALADO); }
    @Override public int modos() { return 2; }
    @Override public boolean taller(BlockState s) { return s.is(Blocks.HAY_BLOCK); }

    @Override
    public boolean puede(Portador j, Boton b, Boton.Mira m) {
        return switch (b) {
            case ESPECIAL -> j.enemigoEnMira(14) != null;
            case OFICIO -> bestia(j) != null;
            case ORDENA -> bestia(j) != null || rastro(j) != null;
            case L2 -> switch (m) {
                case ENEMIGO -> lista(j) && j.falta(E_MANA) == 0;
                case ALIADO -> j.mira(5) instanceof EntityHitResult e && suya(j, e.getEntity());
                case BLOQUE -> j.mira(5) instanceof BlockHitResult h && huella(j, h.getLocation()) != null;
                case AIRE -> bestia(j) != null || rastro(j) != null;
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

    // ---------------------------------------------------------------- su bestia

    @Override
    public void entra(Portador j) {
        j.suyo = new Suyo();
        // Parte sabiendo dos: por las patas y por la espalda.
        if (j.vivo.propio(MANAS) == 0) j.vivo.propio(MANAS, Mana.PATAS.ordinal() | Mana.ESPALDA.ordinal() << 4 | 3 << 8);
        busca(j);
        j.cada("copia", 5, () -> copia(j));
    }

    @Override public void sale(Portador j) { suelta(j); }

    @Override
    public void muda(Portador j) {
        suelta(j);
        x(j).van = 0;
        java.util.Arrays.fill(x(j).huellas, null);
        j.cada("copia", 5, () -> copia(j));
    }

    /** La deja como estaba: de pie, con su mordida de siempre. */
    private static void suelta(Portador j) {
        Suyo x = x(j);
        if (x.bestia != null) {
            if (x.echada) x.bestia.setInSittingPose(x.bestia.isOrderedToSit());
            AttributeInstance a = x.bestia.getAttribute(Attributes.ATTACK_DAMAGE);
            if (a != null) a.removeModifier(MORDIDA);
        }
        x.echada = false;
        x.bestia = null;
        x.presa = null;
    }

    private static boolean suya(Portador j, @Nullable net.minecraft.world.entity.Entity e) { return e instanceof TamableAnimal t && t.isAlive() && t.isOwnedBy(j.p); }

    /** La que lleva, si sigue ahí. */
    @Nullable
    private static TamableAnimal bestia(Portador j) {
        TamableAnimal t = x(j).bestia;
        return t != null && t.isAlive() && !t.isRemoved() && t.level() == j.p.level() ? t : null;
    }

    private static boolean lista(Portador j) { return bestia(j) != null && !x(j).retirada; }

    private static void busca(Portador j) {
        TamableAnimal mejor = null;
        for (TamableAnimal t : j.mundo().getEntitiesOfClass(TamableAnimal.class, j.p.getBoundingBox().inflate(20), t -> suya(j, t) && !t.isBaby())) {
            if (t.getUUID().hashCode() == j.vivo.propio(QUIEN)) { mejor = t; break; }
            if (mejor == null || !t.isOrderedToSit() && mejor.isOrderedToSit()) mejor = t;
        }
        if (mejor != null) toma(j, mejor);
    }

    private static void toma(Portador j, TamableAnimal t) {
        if (x(j).bestia == t) return;
        suelta(j);
        Suyo x = x(j);
        x.bestia = t;
        x.retirada = false;
        j.vivo.propio(QUIEN, t.getUUID().hashCode());
        anota(j, t);
        // Su mordida la mandan los datos. El juego muerde cada 20 ticks: para que rinda cada «bestia_cada», cada mordida pesa menos.
        pesa(j, t);
    }

    @Override public void crece(Portador j, int rango) { if (bestia(j) != null) pesa(j, bestia(j)); }

    private static void pesa(Portador j, TamableAnimal t) {
        AttributeInstance a = t.getAttribute(Attributes.ATTACK_DAMAGE);
        if (a != null) {
            a.removeModifier(MORDIDA);
            a.addTransientModifier(new AttributeModifier(MORDIDA, "code cinis: caza de a dos", muerde(j) * 20 / Math.max(1, j.n("bestia_cada", 26)) - a.getValue(), AttributeModifier.Operation.ADDITION));
        }
    }

    private static float muerde(Portador j) { return j.n("bestia", 1); }

    /** Cada cuarto de segundo: si él se agacha y se queda, ella se echa y mira lo mismo. También ensaya. */
    private static boolean copia(Portador j) {
        Suyo x = x(j);
        TamableAnimal t = bestia(j);
        if (t == null) return true;
        if (j.trabaja() && j.receta() != null && j.paso() == 2) ensaya(j, t);
        Vec3 v = j.p.getDeltaMovement();
        boolean quieta = j.p.isShiftKeyDown() && v.horizontalDistanceSqr() < .002 && t.getTarget() == null && x.presa == null && !t.isOrderedToSit() && t.distanceToSqr(j.p) < 144 && j.vivo.animo() != DOLIDA;
        if (quieta) {
            t.getNavigation().stop();
            Vec3 a = j.p.getEyePosition().add(j.p.getViewVector(1).scale(12));
            t.getLookControl().setLookAt(a.x, a.y, a.z, 40, 40);
        }
        if (quieta != x.echada) {
            x.echada = quieta;
            t.setInSittingPose(quieta || t.isOrderedToSit());
        }
        return true;
    }

    @Override
    public void segundo(Portador j) {
        Suyo x = x(j);
        TamableAnimal t = bestia(j);
        if (t != null && j.lista(E_RASTRO, 60)) anota(j, t);
        if (t == null) {
            if (x.bestia != null) suelta(j);
            if (j.lista(E_BUSCA, 100)) busca(j);
            return;
        }
        boolean mal = t.getHealth() < t.getMaxHealth() * .35F;
        if (mal && !x.retirada) {
            // Herida, se retira sola: no muere por una orden suya.
            x.retirada = true;
            x.presa = null;
            t.setTarget(null);
            j.di(T + "retira");
            t.playSound(SoundEvents.WOLF_WHINE, 1, 1);
            if (j.vivo.rango() >= 2) jugadaDeEl(j, t);
        }
        if (x.retirada) {
            t.setTarget(null);
            efecto(t, MobEffects.DAMAGE_RESISTANCE, 40, 3);
            if (t.distanceToSqr(j.p) > 9) t.getNavigation().moveTo(j.p, 1.3);
            if (t.getHealth() > t.getMaxHealth() * .7F) { x.retirada = false; j.di(T + "vuelve"); }
        }
    }

    /** Fragua: si ella cae a poca vida, él hace la jugada sin pensarlo. */
    private static void jugadaDeEl(Portador j, TamableAnimal t) {
        LivingEntity q = null;
        for (LivingEntity o : j.enemigosCerca(t.position(), 6)) if (q == null || o.distanceToSqr(t) < q.distanceToSqr(t)) q = o;
        if (q != null) enreda(j, q, 1);
    }

    // ---------------------------------------------------------------- pelear

    private static boolean deEspaldas(LivingEntity q, Vec3 desde) {
        Vec3 v = desde.subtract(q.position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, q.yBodyRot).dot(v) < -.2;
    }

    /** Tajo corto. Por la espalda o a uno sujeto, corta el tendón. */
    @Override
    public boolean golpe(Portador j) {
        LivingEntity q = j.enemigoEnMira(3.3);
        if (q == null) return false;
        Suyo x = x(j);
        boolean espalda = deEspaldas(q, j.p.position()), tendon = espalda || Estados.de(q) == Estado.SUJETO || q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (!j.hiere(q, j.n("golpe", 3.5F) * (tendon ? j.n("tendon", 1.3F) : 1) * conocida(j, q))) return false;
        j.suena(tendon ? SoundEvents.SHEEP_SHEAR : SoundEvents.PLAYER_ATTACK_WEAK, .8F, tendon ? .7F : 1.2F);
        if (tendon) {
            efecto(q, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
            j.gesto(G_ENREDA, q.position());
        }
        // Lo que él repite tres veces, ella lo copia.
        if (espalda && ++x.espaldas % 3 == 0 && lista(j)) {
            j.anima(APRENDE, 12);
            j.di(T + "copia");
        }
        manda(j, q);
        return true;
    }

    /** La primera presa que cazaron juntos: a esa ya le saben. */
    private static float conocida(Portador j, LivingEntity q) { return j.vivo.propio(PRESA) == especie(q) ? 1.1F : 1; }
    private static int especie(LivingEntity q) { return EntityType.getKey(q.getType()).toString().hashCode(); }

    private static void manda(Portador j, LivingEntity q) {
        TamableAnimal t = bestia(j);
        if (t == null || x(j).retirada || t.isOrderedToSit() || t.getAttribute(Attributes.ATTACK_DAMAGE) == null || t.getTarget() != null) return;
        if (t.wantsToAttack(q, j.p)) t.setTarget(q);
        x(j).juntos = q.getId();
    }

    /** Empieza a girar la boleadora. Se oye, y lo descubren. */
    @Override
    public boolean especial(Portador j) {
        if (j.enemigoEnMira(14) == null) return no(j, "falta.enemigo");
        x(j).vuelta = false;
        x(j).girando = true;
        gira(j, 9);
        return true;
    }

    @Override public void sostiene(Portador j, int ticks) { if (x(j).girando) gira(j, ticks); }

    private static void gira(Portador j, int ticks) {
        j.gesto(G_GIRA);
        boolean llena = ticks >= vuelta(j);
        j.suena(SoundEvents.FISHING_BOBBER_THROW, .6F, Math.min(1.8F, .6F + ticks * .025F));
        if (llena && !x(j).vuelta) {
            x(j).vuelta = true;
            j.suena(SoundEvents.NOTE_BLOCK_HAT.value(), .8F, 1.6F);
            j.di(T + "vuelta");
        }
    }

    private static int vuelta(Portador j) { return (int) j.n("vuelta", 28); }

    @Override
    public void suelta(Portador j, int ticks) {
        // Si el especial no salió, la base igual avisa al seguir y al soltar: sin esto, se saltaba el descanso.
        if (!x(j).girando) return;
        x(j).girando = false;
        LivingEntity q = j.enemigoEnMira(14);
        if (q == null) { j.di(T + "falta.enemigo"); j.suena(SoundEvents.LEASH_KNOT_BREAK, .7F, .8F); return; }
        boolean llena = ticks >= vuelta(j);
        j.brazo();
        j.suena(SoundEvents.FISHING_BOBBER_THROW, 1, 1.4F);
        j.despues(Math.max(2, (int) (q.distanceTo(j.p) / 2)), () -> {
            if (!q.isAlive()) return;
            enreda(j, q, llena ? 1 : .5F);
            if (!llena) return;
            for (LivingEntity o : j.enemigosCerca(q.position(), 4)) if (o != q) { enreda(j, o, .7F); break; }
        });
    }

    /** La duración la pone el director: {@code sujeta}, en ticks. */
    private static void enreda(Portador j, LivingEntity q, float cuanto) {
        int ticks = Math.max(10, (int) (j.n("sujeta", 50) * cuanto));
        // El toque con que empieza a mantener no se come este golpe.
        q.invulnerableTime = 0;
        j.hiere(q, j.n("especial", 3.4F) * (cuanto < 1 ? .7F : 1) * conocida(j, q));
        efecto(q, MobEffects.MOVEMENT_SLOWDOWN, ticks, 4);
        j.deja(q, Estado.SUJETO, ticks + 40);
        j.gesto(G_ENREDA, q.position());
        j.suena(SoundEvents.LEASH_KNOT_PLACE, 1, .8F);
        manda(j, q);
    }

    // ---------------------------------------------------------------- las mañas

    private static Mana preparada(Portador j, int cual) { return Mana.de(j.vivo.propio(MANAS) >> 4 * cual & 15); }

    @Override
    public boolean cambia(Portador j) {
        j.vivo.modo(j.vivo.modo() == 0 ? 1 : 0);
        j.di(T + "preparada", preparada(j, j.vivo.modo()).dice());
        return true;
    }

    /** Se lo señala a ella, que hace la maña preparada. */
    @Override
    public boolean alEnemigo(Portador j, LivingEntity q) {
        Suyo x = x(j);
        TamableAnimal t = bestia(j);
        if (t == null) return no(j, "falta.bestia");
        if (x.retirada) return no(j, "falta.herida");
        if (t.distanceToSqr(j.p) > 24 * 24) return no(j, "falta.lejos");
        if (!j.lista(E_MANA, (int) j.n("mana_cada", 120))) return no(j, "falta.espera");
        t.setOrderedToSit(false);
        // A veces ella ve mejor: si hay otro viniéndole por la espalda, va por ese.
        LivingEntity otro = porDetras(j, q);
        if (otro != null) {
            j.di(T + "cambio");
            t.playSound(SoundEvents.WOLF_GROWL, 1, 1.2F);
            j.anima(ENSENA, 6);
            q = otro;
        } else {
            j.di(T + "va", preparada(j, j.vivo.modo()).dice());
        }
        j.gesto(G_SENA);
        j.gesto(G_SENALA, q.position().add(0, q.getBbHeight() + .4, 0));
        LivingEntity presa = q;
        int m = j.vivo.modo();
        // Dolida, tarda en partir.
        j.despues(j.vivo.animo() == DOLIDA ? 25 : 1, () -> parte(j, presa, preparada(j, m), j.vivo.rango() >= 3 ? preparada(j, 1 - m) : null));
        return true;
    }

    @Nullable
    private static LivingEntity porDetras(Portador j, LivingEntity q) {
        Vec3 v = j.p.getViewVector(1).multiply(1, 0, 1).normalize();
        for (LivingEntity o : j.enemigosCerca(j.p.position(), 5)) {
            if (o != q && o instanceof Mob m && m.getTarget() == j.p && o.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().dot(v) < -.2) return o;
        }
        return null;
    }

    private static void parte(Portador j, LivingEntity q, Mana m, @Nullable Mana despues) {
        TamableAnimal t = bestia(j);
        if (t == null || !q.isAlive()) return;
        Suyo x = x(j);
        x.presa = q;
        x.juntos = q.getId();
        if (x.echada) { x.echada = false; t.setInSittingPose(false); }
        if (m == Mana.ESPERA) {
            t.getNavigation().stop();
            t.setInSittingPose(true);
            x.echada = true;
        }
        if (m == Mana.HERIDA) {
            t.setInSittingPose(true);
            x.echada = true;
            t.playSound(SoundEvents.WOLF_WHINE, 1, .9F);
        }
        corre(j, q, m, despues, m == Mana.ESPERA ? 40 : 18);
    }

    /** Va hacia su puesto, y salta cuando llega. Se mira cada 5 ticks, y solo mientras dura la jugada. */
    private static void corre(Portador j, LivingEntity q, Mana m, @Nullable Mana despues, int quedan) {
        TamableAnimal t = bestia(j);
        Suyo x = x(j);
        if (t == null || x.presa != q) return;
        if (!q.isAlive() || x.retirada || quedan <= 0) {
            acaba(j, t);
            return;
        }
        Vec3 puesto = q.position();
        double llega = 2.6 + q.getBbWidth();
        if (m == Mana.ESPALDA || m == Mana.ESPANTA) puesto = puesto.add(q.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().scale(1.6));
        if (m == Mana.ESPERA) llega = 4;
        else if (m == Mana.HERIDA) llega = 9;
        else t.getNavigation().moveTo(puesto.x, puesto.y, puesto.z, 1.6);
        t.getLookControl().setLookAt(q, 40, 40);
        boolean ya = t.distanceToSqr(q) <= llega * llega && (m == Mana.ESPERA || m == Mana.HERIDA || t.position().distanceToSqr(puesto) < llega * llega);
        // Si no encuentra camino, salta igual desde donde está, si no es lejos: una orden nunca queda en nada.
        if (!ya && quedan <= 2 && m != Mana.ESPERA && t.distanceToSqr(q) < 100) ya = true;
        if (ya) salta(j, t, q, m, despues);
        else j.despues(5, () -> corre(j, q, m, despues, quedan - 1));
    }

    private static void salta(Portador j, TamableAnimal t, LivingEntity q, Mana m, @Nullable Mana despues) {
        Suyo x = x(j);
        Vec3 v = q.position().subtract(t.position());
        boolean carnada = q instanceof Mob k && k.getTarget() == j.p && deEspaldas(q, t.position());
        float dano = j.n("mana", 3) * (carnada ? 1.5F : 1) * (j.vivo.animo() == APRENDE ? 1.25F : 1) * conocida(j, q);
        efecto(t, MobEffects.DAMAGE_RESISTANCE, 40, 1);
        if (m != Mana.HERIDA) {
            t.setInSittingPose(false);
            x.echada = false;
            t.setDeltaMovement(v.multiply(.22, 0, .22).add(0, .35, 0));
            t.hurtMarked = true;
            t.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            t.playSound(SoundEvents.WOLF_GROWL, 1, 1);
        }
        int sujeta = (int) j.n("sujeta", 50);
        switch (m) {
            case PATAS -> { muerde(t, j, q, dano); efecto(q, MobEffects.MOVEMENT_SLOWDOWN, sujeta, 3); j.deja(q, Estado.SUJETO, sujeta + 40); }
            case ESPALDA -> { muerde(t, j, q, dano * 1.4F); atiende(q, t); j.deja(q, Estado.DISTRAIDO, 80); }
            case ESPANTA -> {
                muerde(t, j, q, dano * .5F);
                Vec3 a = j.p.position().subtract(q.position()).multiply(1, 0, 1).normalize().scale(.8);
                q.push(a.x, .25, a.z);
                q.hurtMarked = true;
                j.deja(q, Estado.DISTRAIDO, 80);
            }
            case TRAE -> {
                muerde(t, j, q, dano);
                j.deja(q, Estado.SUJETO, 60);
                // Lo que suelte esa presa, y nada más: ni ahora ni si cae un rato después.
                x.trae = q.getId();
                x.hasta = j.ahora() + 200;
                if (!q.isAlive()) j.despues(3, () -> trae(j, q.position()));
            }
            case RODEA -> { muerde(t, j, q, dano * .5F); atiende(q, t); j.deja(q, Estado.SENALADO, 120); }
            case ESPERA -> { muerde(t, j, q, dano * 1.6F); efecto(q, MobEffects.MOVEMENT_SLOWDOWN, sujeta * 3 / 2, 4); j.deja(q, Estado.SUJETO, sujeta * 3 / 2 + 40); }
            case HERIDA -> { atiende(q, t); j.deja(q, Estado.DISTRAIDO, 120); }
        }
        j.gesto(m == Mana.PATAS || m == Mana.ESPERA ? G_ENREDA : G_SENALA, q.position().add(0, m == Mana.PATAS || m == Mana.ESPERA ? 0 : q.getBbHeight() + .4, 0));
        if (!q.isAlive()) { juntos(j, q); acaba(j, t); return; }
        // Corona: la otra maña sale encadenada.
        if (despues != null) j.despues(12, () -> { if (x.presa == q) corre(j, q, despues, null, 12); });
        else j.despues(m == Mana.HERIDA ? 60 : 10, () -> { if (x.presa == q) acaba(j, t); });
    }

    /** Muerde ella, no él: así no completa lo que dejó un compañero. */
    private static void muerde(TamableAnimal t, Portador j, LivingEntity q, float dano) { if (j.enemigo(q)) q.hurt(t.damageSources().mobAttack(t), dano); }
    private static void atiende(LivingEntity q, TamableAnimal t) { if (q instanceof Mob m) m.setTarget(t); }

    private static void trae(Portador j, Vec3 donde) {
        // Si otro jugador acaba de caer cerca, lo del suelo puede ser suyo: no se toca nada.
        for (Player o : j.mundo().players()) if (o != j.p && o.isDeadOrDying() && o.position().distanceToSqr(donde) < 256) return;
        int n = 0;
        for (ItemEntity i : j.mundo().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(donde, donde).inflate(3), i -> i.isAlive() && i.getAge() <= 20 && i.getOwner() == null)) {
            if (n++ >= 8) break;
            i.teleportTo(j.p.getX(), j.p.getY() + .3, j.p.getZ());
        }
        if (n > 0) j.suena(SoundEvents.ITEM_PICKUP, .8F, .8F);
    }

    private static void acaba(Portador j, TamableAnimal t) {
        Suyo x = x(j);
        LivingEntity q = x.presa;
        x.presa = null;
        if (x.echada) { x.echada = false; t.setInSittingPose(t.isOrderedToSit()); }
        if (q != null && q.isAlive() && !x.retirada) manda(j, q);
    }

    /** Cayó una presa en la que los dos pusieron algo. */
    private static void juntos(Portador j, LivingEntity q) {
        if (q.getMaxHealth() < 10) return;
        if (j.vivo.propio(PRESA) == 0) {
            j.vivo.propio(PRESA, especie(q));
            j.di(T + "primera", q.getType().getDescription());
        }
        j.avisa(Hecho.PROPIO_B, 1, q);
    }

    // ---------------------------------------------------------------- lo demás de L2 y la cruceta

    /** Leer una huella: quién pasó, hace cuánto y hacia dónde. Ella va a mostrar el camino. */
    @Override
    public boolean alBloque(Portador j, BlockPos b, BlockState s, Direction cara) {
        Huella a = huella(j, b.getCenter());
        if (a == null) return no(j, "falta.huella");
        Huella ultima = a;
        int n = 0;
        for (Huella h : x(j).huellas) {
            if (h == null || h.quien != a.quien || h.cuando < a.cuando || j.ahora() - h.cuando > 1200) continue;
            if (h.cuando > ultima.cuando) ultima = h;
            if (n < 5) { int k = 4 * n++; Vec3 d = h.donde; j.despues(1 + k, () -> j.gesto(G_HUELLA, d)); }
        }
        Vec3 v = ultima.donde.subtract(a.donde);
        String hacia = v.horizontalDistance() < 1 ? "aqui" : Direction.getNearest(v.x, 0, v.z).getName();
        j.di(T + "huella", a.quien.getDescription(), (int) ((j.ahora() - a.cuando) / 20), Component.translatable(T + "hacia." + hacia));
        j.suena(SoundEvents.BRUSH_GENERIC, 1, 1);
        TamableAnimal t = bestia(j);
        if (t != null && !x(j).retirada && !t.isOrderedToSit()) t.getNavigation().moveTo(ultima.donde.x, ultima.donde.y, ultima.donde.z, 1.2);
        return true;
    }

    @Nullable
    private static Huella huella(Portador j, Vec3 donde) {
        Huella mejor = null;
        for (Huella h : x(j).huellas) if (h != null && j.ahora() - h.cuando < 1200 && h.donde.distanceToSqr(donde) < 12 && (mejor == null || h.cuando > mejor.cuando)) mejor = h;
        return mejor;
    }

    @Override
    public boolean alAliado(Portador j, LivingEntity q) {
        if (!suya(j, q)) return no(j, "falta.suya");
        toma(j, (TamableAnimal) q);
        q.playSound(SoundEvents.WOLF_PANT, 1, 1);
        j.gesto(G_HUELLA, q.position());
        j.di(T + "elegida", q.getDisplayName());
        return true;
    }

    /** Cómo está ella, y qué maña tiene lista. */
    @Override
    public boolean alAire(Portador j) {
        TamableAnimal t = bestia(j);
        if (lejos(j, t) && rastro(j) != null) return muestra(j);
        if (t == null) return no(j, "falta.bestia");
        j.gesto(G_SENA);
        j.di(T + "estado", t.getDisplayName(), Component.translatable(T + "animo." + (x(j).retirada ? "herida" : j.vivo.animo())), preparada(j, j.vivo.modo()).dice());
        t.getLookControl().setLookAt(j.p, 40, 40);
        t.playSound(SoundEvents.WOLF_AMBIENT, .7F, 1);
        return true;
    }

    /** Quédate, o ven. */
    @Override
    public boolean ordena(Portador j) {
        TamableAnimal t = bestia(j);
        if (lejos(j, t) && rastro(j) != null) return llama(j);
        if (t == null) return no(j, "falta.bestia");
        boolean queda = !t.isOrderedToSit() && t.distanceToSqr(j.p) < 64;
        if (queda) { t.setTarget(null); x(j).presa = null; }
        t.setOrderedToSit(queda);
        t.getNavigation().stop();
        if (!queda) t.getNavigation().moveTo(j.p, 1.4);
        j.gesto(G_SENA);
        j.suena(SoundEvents.NOTE_BLOCK_FLUTE.value(), .6F, queda ? .9F : 1.4F);
        j.di(T + (queda ? "queda" : "ven"));
        return true;
    }

    // ---------------------------------------------------------------- Ceniza Eterna: el rastro del otro

    /** Por dónde anda ella, para encontrarla aunque esté lejos o él haya salido del mundo. */
    private static void anota(Portador j, TamableAnimal t) {
        net.minecraft.nbt.CompoundTag g = j.aparte();
        g.putUUID("ella", t.getUUID());
        g.putLong("donde", t.blockPosition().asLong());
        g.putInt("mundo", j.aqui());
    }

    /** El último lugar que se le conoce en este mundo. Solo desde Ceniza Eterna. */
    @Nullable
    private static BlockPos rastro(Portador j) {
        if (j.vivo.rango() < 4) return null;
        net.minecraft.nbt.CompoundTag g = j.aparte();
        return g.hasUUID("ella") && g.getInt("mundo") == j.aqui() ? BlockPos.of(g.getLong("donde")) : null;
    }

    private static boolean lejos(Portador j, @Nullable TamableAnimal t) { return t == null || t.distanceToSqr(j.p) > 24 * 24; }

    /** Ve su rastro: cinco pisadas que salen de sus pies hacia ella, a cuántos bloques y hacia dónde. */
    private static boolean muestra(Portador j) {
        TamableAnimal t = bestia(j);
        Vec3 v = (t != null ? t.position() : rastro(j).getCenter()).subtract(j.p.position()), paso = v.multiply(1, 0, 1).normalize();
        for (int i = 1; i <= 5; i++) {
            Vec3 d = j.p.position().add(paso.scale(1.6 * i));
            j.despues(1 + 4 * i, () -> j.gesto(G_HUELLA, d));
        }
        j.suena(SoundEvents.BRUSH_GENERIC, 1, 1);
        j.di(T + "rastro", (int) v.length(), Component.translatable(T + "hacia." + Direction.getNearest(v.x, 0, v.z).getName()));
        return true;
    }

    /** Y ella el suyo: la llama, y viene siguiéndolo a él desde donde esté. Si ese pedazo del mundo duerme, se despierta un rato para que salga. */
    private static boolean llama(Portador j) {
        if (!j.lista(E_LLAMA, 200)) return no(j, "falta.espera");
        BlockPos b = rastro(j);
        java.util.UUID id = j.aparte().getUUID("ella");
        var mundo = j.mundo();
        j.gesto(G_SENA);
        j.suena(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1, 1.4F);
        j.di(T + "rastro.viene");
        if (mundo.getEntity(id) == null) {
            var c = new net.minecraft.world.level.ChunkPos(b);
            mundo.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, c, 3, b);
        }
        int[] van = {0};
        j.cada("rastro", 10, () -> {
            if (mundo.getEntity(id) instanceof TamableAnimal t && suya(j, t)) {
                // Tarda lo que se demora en venir: de uno a cinco segundos.
                if (++van[0] < 2 + Math.min(8, (int) Math.sqrt(t.distanceToSqr(j.p)) / 40)) return true;
                Vec3 v = junto(j, t);
                if (v != null) {
                    t.setOrderedToSit(false);
                    t.setInSittingPose(false);
                    t.setTarget(null);
                    t.getNavigation().stop();
                    t.teleportTo(v.x, v.y, v.z);
                    toma(j, t);
                    anota(j, t);
                    j.gesto(G_HUELLA, v);
                    t.playSound(SoundEvents.WOLF_PANT, 1, 1);
                    j.di(T + "rastro.llego", t.getDisplayName());
                    return false;
                }
            }
            if (++van[0] < 24) return true;
            j.di(T + "rastro.perdido");
            return false;
        });
        return true;
    }

    /** Un lugar firme y libre cerca de él, de preferencia a su espalda. */
    @Nullable
    private static Vec3 junto(Portador j, TamableAnimal t) {
        Vec3 atras = Vec3.directionFromRotation(0, j.p.getYRot()).scale(-2.5).add(j.p.position());
        for (int i = 0; i < 12; i++) {
            BlockPos b = BlockPos.containing(i == 0 ? atras : j.p.position().add(Math.cos(i * 2.1) * (1.5 + i * .2), 0, Math.sin(i * 2.1) * (1.5 + i * .2)));
            for (int y = 1; y >= -1; y--) {
                BlockPos c = b.above(y);
                Vec3 v = Vec3.atBottomCenterOf(c);
                if (j.mundo().getBlockState(c.below()).isFaceSturdy(j.mundo(), c.below(), Direction.UP) && j.mundo().getFluidState(c).isEmpty()
                        && j.mundo().noCollision(t, t.getType().getDimensions().makeBoundingBox(v))) return v;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- su oficio: ensayar con ella

    /** Gruñe, y medio segundo después salta al fardo. Hay que soltar la boleadora cuando va en el aire. */
    private static void ensaya(Portador j, TamableAnimal t) {
        Suyo x = x(j);
        long va = j.ahora() - x.avisa;
        Vec3 fardo = j.lugar().getCenter();
        if (va >= 70) {
            x.avisa = j.ahora();
            t.setOrderedToSit(false);
            t.getLookControl().setLookAt(fardo.x, fardo.y, fardo.z, 60, 60);
            if (t.position().distanceToSqr(fardo) > 16) t.getNavigation().moveTo(fardo.x, fardo.y, fardo.z, 1.4);
            t.playSound(SoundEvents.WOLF_GROWL, .8F, 1.4F);
        } else if (va >= 20 && x.salto < x.avisa) {
            x.salto = j.ahora();
            t.setInSittingPose(false);
            t.setDeltaMovement(fardo.subtract(t.position()).multiply(.15, 0, .15).add(0, .45, 0));
            t.hurtMarked = true;
            j.gesto(G_SENALA, fardo.add(0, .9, 0));
            j.suena(SoundEvents.NOTE_BLOCK_HAT.value(), .8F, 1.8F);
        }
    }

    @Override
    public boolean enOficio(Portador j, int boton, int ticks) {
        if (boton == 0) { j.gesto(G_GIRA); return true; }
        if (boton == 2) { j.di(T + "ensaya"); return true; }
        if (bestia(j) == null) return no(j, "falta.bestia");
        long hace = j.ahora() - x(j).salto;
        if (hace > j.n("ensayo_margen", 14)) return no(j, "falta.salto");
        // Otra vuelta: gruñe ahora y vuelve a saltar en un segundo.
        x(j).salto = 0;
        x(j).avisa = j.ahora();
        bestia(j).playSound(SoundEvents.WOLF_GROWL, .8F, 1.4F);
        j.gesto(G_ENREDA, j.lugar().getCenter().add(0, .5, 0));
        j.suena(SoundEvents.LEASH_KNOT_PLACE, 1, 1.2F);
        j.anima(APRENDE, 15);
        j.avisa(Hecho.PROPIO_A, 1, null);
        return true;
    }

    /** No sale un objeto: sale una maña, que queda en el lugar elegido con la cruceta. */
    @Override
    public ItemStack sale(Portador j, Receta r, int calidad, ItemStack que) {
        Mana m = que.is(net.minecraft.world.item.Items.NAME_TAG) ? Mana.HERIDA : Mana.valueOf(r.nombre.toUpperCase(Locale.ROOT));
        int v = j.vivo.propio(MANAS), aqui = j.vivo.modo();
        if (preparada(j, 1 - aqui) == m) aqui = 1 - aqui;
        v = v & ~(15 << 4 * aqui) | m.ordinal() << 4 * aqui | 1 << 8 + m.ordinal();
        j.vivo.propio(MANAS, v);
        j.despues(2, () -> j.di(T + (m == Mana.HERIDA ? "invento" : "aprendio"), m.dice()));
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- lo que pasa

    @Override
    public void hecho(Portador j, Hecho h, int cuanto, @Nullable Object con) {
        Suyo x = x(j);
        TamableAnimal t = bestia(j);
        switch (h) {
            case RUIDO -> {
                if (!(con instanceof LivingEntity q) || q == j.p || q == t) return;
                x.huellas[x.van++ & 31] = new Huella(q.position(), q.getType(), j.ahora());
                // Ella oyó algo que él no está mirando: se lo muestra con el cuerpo.
                if (t == null || x.retirada || x.presa != null || t.getTarget() != null || !j.enemigo(q)) return;
                if (q.position().subtract(j.p.getEyePosition()).normalize().dot(j.p.getViewVector(1)) > .6 || !j.lista(E_AVISO, 200)) return;
                t.getLookControl().setLookAt(q, 60, 60);
                t.playSound(SoundEvents.WOLF_GROWL, .7F, .8F);
                j.anima(ENSENA, 6);
                j.gesto(G_HUELLA, q.position());
                j.di(T + (especie(q) == j.vivo.propio(PRESA) ? "avisa.conocida" : "avisa"), q.getType().getDescription());
            }
            case COME -> {
                if (t == null || t.distanceToSqr(j.p) > 64) return;
                // Comparten: él come, y a ella le toca su parte.
                t.heal(4);
                j.vivo.necesita(-50);
                t.playSound(SoundEvents.GENERIC_EAT, 1, 1.1F);
                j.di(T + "comen");
            }
            case DUERME -> {
                if (t == null || t.distanceToSqr(j.p) > 144) return;
                t.heal(t.getMaxHealth());
                x.retirada = false;
                j.vivo.necesita(-70);
                j.di(T + "duermen");
            }
            case GOLPEA -> x.pelea = j.ahora();
            case VENCE -> {
                if (con instanceof LivingEntity q && q.getId() == x.trae && j.ahora() < x.hasta) { Vec3 v = q.position(); j.despues(3, () -> trae(j, v)); }
                if (con instanceof LivingEntity q && t != null && (x.juntos == q.getId() || t.getTarget() == q)) juntos(j, q);
            }
            case RECIBE -> {
                x.pelea = j.ahora();
                // Fragua: si él cae a poca vida, ella hace la jugada sola.
                if (j.vivo.rango() >= 2 && lista(j) && j.p.getHealth() - cuanto < 7 && con instanceof LivingEntity q && j.enemigo(q) && j.lista(E_SOLA, 1200)) {
                    j.di(T + "sola");
                    parte(j, q, preparada(j, j.vivo.modo()), null);
                }
            }
            default -> { }
        }
    }

    @Override
    public boolean decide(Portador j) {
        TamableAnimal t = bestia(j);
        if (t == null || t.getTarget() != null || x(j).presa != null || t.isOrderedToSit()) return false;
        if (j.vivo.animo() == DOLIDA) {
            // Le da la espalda y se aparta.
            Vec3 v = t.position().subtract(j.p.position()).multiply(1, 0, 1).normalize().scale(5).add(t.position());
            t.getNavigation().moveTo(v.x, v.y, v.z, 1);
            t.playSound(SoundEvents.WOLF_WHINE, .8F, 1);
            j.di(T + "dolida");
        } else {
            t.getNavigation().moveTo(j.p, 1.1);
            t.getLookControl().setLookAt(j.p, 40, 40);
            t.playSound(SoundEvents.WOLF_PANT, .8F, 1.1F);
        }
        return true;
    }

    // ---------------------------------------------------------------- conjuros

    @Override
    protected Conjuro[] conjuros() {
        return new Conjuro[] {
            new Conjuro("lazo", 160, (j, fuerza) -> {
                LivingEntity q = j.enemigoEnMira(16);
                if (q == null) return no(j, "falta.enemigo");
                // En lo oscuro, la sombra aprieta más.
                boolean oscuro = j.mundo().getMaxLocalRawBrightness(q.blockPosition()) <= 7;
                int ticks = (int) (j.n("lazo", 40) * (.6F + .4F * fuerza) * (oscuro ? 1.5F : 1));
                efecto(q, MobEffects.MOVEMENT_SLOWDOWN, ticks, 6);
                j.deja(q, Estado.SUJETO, ticks + 40);
                j.gesto(G_LAZO, q.position());
                j.suena(SoundEvents.ROOTED_DIRT_BREAK, 1, .6F);
                if (oscuro) j.di(T + "lazo.oscuro");
                return true;
            }, j -> j.enemigoEnMira(16) != null),
            new Conjuro("silbo", 200, CazadorDeSombras::silba, null)
        };
    }

    /** Los animales miran hacia el peligro más cercano, y él los sigue con la vista. */
    private static boolean silba(Portador j, int fuerza) {
        double r = 12 + 6 * fuerza;
        j.suena(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1, 1.6F);
        j.gesto(G_SENA);
        LivingEntity peligro = null;
        List<LivingEntity> todos = j.mundo().getEntitiesOfClass(LivingEntity.class, j.p.getBoundingBox().inflate(r), q -> q != j.p);
        for (LivingEntity q : todos) if (j.enemigo(q) && (peligro == null || q.distanceToSqr(j.p) < peligro.distanceToSqr(j.p))) peligro = q;
        int miran = 0;
        for (LivingEntity q : todos) {
            if (!(q instanceof Animal a) || miran++ > 15) continue;
            a.getNavigation().stop();
            a.getLookControl().setLookAt(peligro == null ? j.p : peligro, 60, 60);
        }
        if (peligro == null) {
            j.di(T + "silbo.nada");
            return true;
        }
        efecto(peligro, MobEffects.GLOWING, 60 + 40 * fuerza, 0);
        j.gesto(G_SENALA, peligro.position().add(0, peligro.getBbHeight() + .4, 0));
        Vec3 v = peligro.position().subtract(j.p.position());
        j.di(T + "silbo.peligro", peligro.getType().getDescription(), (int) v.length(), Component.translatable(T + "hacia." + Direction.getNearest(v.x, 0, v.z).getName()));
        return true;
    }
}
