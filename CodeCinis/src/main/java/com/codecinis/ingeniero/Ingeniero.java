package com.codecinis.ingeniero;

import com.codecinis.book.BookSync;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.piel.Arma;
import com.codecinis.core.piel.Armadura;
import com.codecinis.core.piel.Calor;
import com.codecinis.core.piel.Especial;
import com.codecinis.core.piel.Piel;
import com.codecinis.core.piel.Surco;
import com.codecinis.soberano.ClaseDePrueba;
import com.codecinis.soberano.Soberano;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * El Ingeniero de lo Arcano en el servidor, en su primera prueba: la piel, que cubre o pega, y las armas que nacen del
 * brazo. Todo se decide aquí; el cliente pide y dibuja. La piel no se guarda: al entrar o al morir parte guardada. Nada
 * corre por tick: se consulta cuando algo ocurre y, para que se vea volver, en la revisión del jugador de cada segundo.
 */
public final class Ingeniero {
    /** Lo que el jugador puede pedir. El orden viaja por la red. */
    public enum Accion { CUBRE, ARMA, ARMADURA, ATACA, ESPECIAL, CIERRA }

    /** Lo que los demás ven hacer al arma. El orden viaja por la red. */
    public enum Gesto { ESTIRA, SUELO, DISPARA, PERFORA }

    /** Alcance de un golpe, del especial de la espada y de la ballesta, en bloques. */
    static final double CERCA = 3, ESTIRADA = 5, LEJOS = 16;
    /** Ticks de descanso después de un golpe que no alcanzó a nadie. */
    private static final int AL_AIRE = 4;
    /** Ticks entre un aviso de «ahora no» y el siguiente: apretar muy seguido no hace ruido de más. */
    private static final int ENTRE_AVISOS = 6;
    private static final Arma[] ARMAS = {Arma.ESPADA, Arma.MAZO, Arma.BALLESTA, Arma.TALADRO};

    static final class Estado {
        final Piel piel = new Piel();
        int guardado;
        long golpe, aviso;
        int visto = -1;
    }

    private static final Map<UUID, Estado> DE = new HashMap<>();
    /** Su nombre en los datos de los niveles. */
    public static final String NOMBRE = "ingeniero_de_lo_arcano";

    private Ingeniero() { }

    /** Lo que pega, con su nivel. Todavía no tiene rangos: queda en el primero. */
    private static float nivel(float dano) { return dano * com.codecinis.core.viva.Niveles.dano(NOMBRE, 0); }

    private static CodeCinisPlayerData datos(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElse(null); }

    public static boolean es(ServerPlayer p) {
        CodeCinisPlayerData d = datos(p);
        return d != null && d.archetype() == ClaseDePrueba.INGENIERO;
    }

    private static int brasa(ServerPlayer p) {
        CodeCinisPlayerData d = datos(p);
        return d == null ? 0 : d.emberAt(p.level().getGameTime());
    }

    private static Estado de(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> new Estado()); }

    // ---------------------------------------------------------------- lo que pide el jugador

    public static void pide(ServerPlayer p, Accion a) {
        if (!es(p) || !p.isAlive() || p.isSpectator()) return;
        Estado e = de(p);
        long t = p.level().getGameTime();
        int brasa = brasa(p);
        switch (a) {
            case CUBRE -> {
                // La piel sale del libro: sin él no hay de dónde.
                if (!e.piel.cubre() && !CodeCinisItem.isCarriedBy(p)) {
                    niega(p, e, t, false);
                    return;
                }
                e.piel.cambia(t);
                if (!com.codecinis.sonido.Sonidos.suena(p, "clase.ingeniero_de_lo_arcano.especial")) suena(p, e.piel.cubre() ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_CHAIN, .8F, e.piel.cubre() ? .8F : 1.2F);
            }
            case ARMA -> {
                if (!e.piel.cubre()) {
                    niega(p, e, t, false);
                    return;
                }
                int ahora = e.piel.arma() == null ? -1 : java.util.Arrays.asList(ARMAS).indexOf(e.piel.arma());
                if (e.piel.saca(t, ARMAS[(ahora + 1) % ARMAS.length], brasa)) {
                    if (!com.codecinis.sonido.Sonidos.suena(p, "clase.ingeniero_de_lo_arcano.l2")) suena(p, SoundEvents.ARMOR_EQUIP_IRON, .7F, 1.4F);
                }
                else niega(p, e, t, e.piel.calor.recogida(t));
            }
            case ARMADURA -> {
                if (!e.piel.cubre()) {
                    niega(p, e, t, false);
                    return;
                }
                e.piel.viste(t, e.piel.armadura() == Armadura.CENIDA ? Armadura.CAPARAZON : Armadura.CENIDA, brasa);
                if (!com.codecinis.sonido.Sonidos.suena(p, "clase.ingeniero_de_lo_arcano.cambia")) suena(p, SoundEvents.ARMOR_EQUIP_NETHERITE, .8F, e.piel.armadura() == Armadura.CAPARAZON ? .6F : 1);
            }
            case ATACA -> ataca(p, e, t, brasa, false);
            case ESPECIAL -> ataca(p, e, t, brasa, true);
            case CIERRA -> cierra(p, e, t, brasa);
        }
        cobra(p, e);
        cuenta(p, e, t);
    }

    /**
     * Un golpe con el arma del brazo, o su especial. Siempre se ve y se oye algo, aunque no haya a quién pegarle: el botón
     * nunca queda mudo.
     */
    private static void ataca(ServerPlayer p, Estado e, long t, int brasa, boolean especial) {
        Arma arma = e.piel.arma();
        if (arma == null || t < e.golpe) {
            // El especial se pide solo mientras se mantiene el botón: ese no avisa. Un toque, sí.
            if (!especial) niega(p, e, t, e.piel.calor.recogida(t));
            return;
        }
        // Un especial apagado repite el golpe corriente.
        especial &= Especial.encendido(arma);
        if (arma == Arma.BALLESTA && Especial.CON_BALLESTA) dispara(p, e, t, brasa, especial);
        else if (especial && arma == Arma.MAZO) levanta(p, e, t, brasa);
        else if (especial && arma == Arma.TALADRO) perfora(p, e, t, brasa);
        else golpea(p, e, t, brasa, arma, especial);
        if (e.piel.arma() == null) sePaso(p);
    }

    /**
     * A quién le pega. Alguien pegado al jugador tiene los ojos de este casi adentro, y desde adentro la línea de la mira no lo
     * encuentra: por eso se busca primero. Si no hay nadie así, el apuntado de siempre.
     */
    private static LivingEntity apunta(ServerPlayer p, double alcance) {
        Vec3 ojos = p.getEyePosition(), v = Vec3.directionFromRotation(0, p.getYRot());
        LivingEntity mejor = null;
        for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(.5), q -> Soberano.enemigo(q, p) && q.getBoundingBox().inflate(.4).contains(ojos))) {
            if (q.position().subtract(p.position()).dot(v) > 0 && (mejor == null || q.distanceToSqr(p) < mejor.distanceToSqr(p))) mejor = q;
        }
        return mejor != null ? mejor : Soberano.apuntado(p, alcance);
    }

    /** El golpe corriente de cerca y el tajo de la espada, que se estira. */
    private static void golpea(ServerPlayer p, Estado e, long t, int brasa, Arma arma, boolean estira) {
        if (estira) {
            p.swing(InteractionHand.MAIN_HAND, true);
            RedIngeniero.hace(p, Gesto.ESTIRA, p.position(), p.getYRot(), 0);
        }
        LivingEntity q = apunta(p, estira ? ESTIRADA : arma.deLejos ? LEJOS : CERCA);
        if (q == null) {
            // Un golpe al aire descansa poco: así el especial, que llega más lejos, puede salir enseguida.
            e.golpe = t + (estira ? Especial.ESPADA.cada : AL_AIRE);
            suena(p, SoundEvents.PLAYER_ATTACK_WEAK, .6F, estira ? .8F : 1);
            return;
        }
        if (estira) {
            e.golpe = t + Especial.ESPADA.cada;
            q.hurt(p.damageSources().playerAttack(p), nivel(e.piel.golpea(t, brasa, Especial.ESPADA)));
            suena(p, SoundEvents.PLAYER_ATTACK_SWEEP, .8F, .9F);
            return;
        }
        e.golpe = t + arma.cada;
        float dano = nivel(e.piel.golpea(t, brasa));
        if (dano <= 0) return;
        q.hurt(p.damageSources().playerAttack(p), dano);
        if (!com.codecinis.sonido.Sonidos.suena(p, arma == Arma.MAZO ? "clase.ingeniero_de_lo_arcano.mazo" : "clase.ingeniero_de_lo_arcano.golpe")) suena(p, arma == Arma.MAZO ? SoundEvents.ANVIL_LAND : SoundEvents.PLAYER_ATTACK_STRONG, arma == Arma.MAZO ? .3F : .8F, arma == Arma.MAZO ? .7F : 1);
    }

    /** El mazo levanta el suelo en línea: hiere, alza y aturde a los primeros. No cambia ningún bloque. */
    private static void levanta(ServerPlayer p, Estado e, long t, int brasa) {
        Especial s = Especial.MAZO;
        e.golpe = t + s.cada;
        p.swing(InteractionHand.MAIN_HAND, true);
        // Va hacia el enemigo apuntado, si hay uno: con el mando cuesta alinear justo.
        LivingEntity visto = apunta(p, s.alcance + 1);
        Vec3 v = visto == null ? Vec3.ZERO : visto.position().subtract(p.position()).multiply(1, 0, 1);
        v = v.lengthSqr() < .01 ? Vec3.directionFromRotation(0, p.getYRot()) : v.normalize();
        Surco surco = surco(p.level(), p.getX(), p.getY(), p.getZ(), v.x, v.z);
        RedIngeniero.hace(p, Gesto.SUELO, p.position(), (float) Math.toDegrees(Math.atan2(-v.x, v.z)), surco.largo());
        suena(p, SoundEvents.ANVIL_LAND, surco.largo() == 0 ? .15F : .35F, .6F);
        AABB caja = p.getBoundingBox().expandTowards(v.scale(s.alcance + .5)).inflate(1.5, 2, 1.5);
        List<LivingEntity> van = p.level().getEntitiesOfClass(LivingEntity.class, caja, q -> Soberano.enemigo(q, p) && surco.toca(q.getX(), q.getY(), q.getZ(), q.getBbWidth() / 2));
        if (van.isEmpty()) return;
        van.sort(Comparator.comparingDouble(q -> q.distanceToSqr(p)));
        float dano = nivel(e.piel.golpea(t, brasa, s));
        for (LivingEntity q : van.subList(0, Math.min(s.varios, van.size()))) {
            if (q.hurt(p.damageSources().playerAttack(p), dano) && q.isAlive()) Marcas.levanta(q, v, t);
        }
    }

    /** Por dónde corre el suelo levantado. Lo calculan igual el servidor, para herir, y cada juego, para dibujarlo. */
    public static Surco surco(BlockGetter l, double x, double y, double z, double dx, double dz) {
        net.minecraft.core.BlockPos.MutableBlockPos b = new net.minecraft.core.BlockPos.MutableBlockPos();
        return Surco.traza((bx, by, bz) -> {
            net.minecraft.world.phys.shapes.VoxelShape f = l.getBlockState(b.set(bx, by, bz)).getCollisionShape(l, b);
            return f.isEmpty() ? 0 : f.max(net.minecraft.core.Direction.Axis.Y);
        }, x, y, z, dx, dz, Especial.MAZO.alcance);
    }

    /** Un virote, o tres en abanico. Salen siempre, haya o no a quién; calientan solo si aciertan. */
    private static void dispara(ServerPlayer p, Estado e, long t, int brasa, boolean tres) {
        Especial s = Especial.BALLESTA;
        Arma arma = Arma.BALLESTA;
        e.golpe = t + (tres ? s.cada : arma.cada);
        if (tres) p.swing(InteractionHand.MAIN_HAND, true);
        LivingEntity q = apunta(p, LEJOS);
        Vec3 a = p.getEyePosition().subtract(0, .15, 0), hacia = p.getViewVector(1);
        if (q != null) {
            // Apunta adonde va a estar, no adonde está.
            Vec3 c = q.getBoundingBox().getCenter(), anda = new Vec3(q.getX() - q.xo, 0, q.getZ() - q.zo);
            hacia = c.add(anda.scale(c.distanceTo(a) / Virote.RAPIDEZ)).subtract(a);
        }
        float dano = nivel(arma.dano * e.piel.calor.fuerza(t) * (tres ? s.fuerza : 1));
        Virote.Andanada van = tres ? new Virote.Andanada(s.cada, s.calienta) : new Virote.Andanada(arma.cada, arma.calienta);
        int lado = tres ? 1 : 0;
        for (int i = -lado; i <= lado; i++) Virote.sale(p, a, hacia.yRot((float) Math.toRadians(i * Especial.ABANICO)), dano, van);
        if (tres) e.piel.abre(t, brasa, s.abre);
        RedIngeniero.hace(p, Gesto.DISPARA, a, p.getYRot(), tres ? 3 : 1);
        if (!com.codecinis.sonido.Sonidos.suena(p, "clase.ingeniero_de_lo_arcano.virote")) suena(p, SoundEvents.CROSSBOW_SHOOT, .7F, tres ? .8F : 1.2F);
    }

    /** El primero de esos virotes acertó: recién ahí se calienta el metal. */
    static void llego(ServerPlayer p, Virote.Andanada van) {
        Estado e = DE.get(p.getUUID());
        if (e == null || !es(p)) return;
        long t = p.level().getGameTime();
        if (e.piel.acierta(t, brasa(p), van.cada, van.calienta)) sePaso(p);
        cobra(p, e);
        cuenta(p, e, t);
    }

    /** El taladro sobre un enemigo: golpes cortos y seguidos que abren su guardia y no lo empujan. */
    private static void perfora(ServerPlayer p, Estado e, long t, int brasa) {
        Especial s = Especial.TALADRO;
        // Un tick de menos: el juego pide cada cinco, y así un pedido que llega justo no se pierde.
        e.golpe = t + s.cada - 1;
        LivingEntity q = apunta(p, s.alcance);
        // Las chispas salen del lado por donde entra la punta.
        Vec3 c = q == null ? p.position() : q.getBoundingBox().getCenter();
        if (q != null) c = c.add(p.getEyePosition().subtract(c).normalize().scale(q.getBbWidth() * .6));
        RedIngeniero.hace(p, Gesto.PERFORA, c, p.getYRot(), q == null ? 0 : 1);
        if (t / s.cada % 2 == 0 && !com.codecinis.sonido.Sonidos.suena(p, "clase.ingeniero_de_lo_arcano.taladro")) suena(p, SoundEvents.GRINDSTONE_USE, .25F, q == null ? 1.8F : 1.4F);
        if (q == null) return;
        Vec3 iba = q.getDeltaMovement();
        // Sin esto el juego descarta los golpes que llegan antes de medio segundo.
        q.invulnerableTime = 0;
        if (q.hurt(p.damageSources().playerAttack(p), nivel(e.piel.golpea(t, brasa, s)))) Marcas.abre(q, t);
        q.setDeltaMovement(iba);
    }

    /** El arma se recogió de tan caliente: que se note, porque hasta sacar otra no hay con qué pegar. */
    private static void sePaso(ServerPlayer p) {
        if (!com.codecinis.sonido.Sonidos.suena(p, "clase.ingeniero_de_lo_arcano.enfria")) suena(p, SoundEvents.FIRE_EXTINGUISH, .6F, 1.3F);
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 1, p.getZ(), 8, .3, .3, .3, .02);
    }

    /** Ahora no se puede: un gesto corto del brazo y un clic seco o, si fue por calor, un soplido con humo. Sin mensajes. */
    private static void niega(ServerPlayer p, Estado e, long t, boolean porCalor) {
        if (t < e.aviso) return;
        e.aviso = t + ENTRE_AVISOS;
        p.swing(InteractionHand.MAIN_HAND, true);
        if (!com.codecinis.sonido.Sonidos.solo(p, porCalor ? "clase.ingeniero_de_lo_arcano.espera" : "clase.ingeniero_de_lo_arcano.objeto")) suena(p, porCalor ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.DISPENSER_FAIL, porCalor ? .25F : .35F, porCalor ? 1.8F : 1.3F);
        if (porCalor) p.serverLevel().sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 1, p.getZ(), 4, .2, .2, .2, .01);
    }

    static boolean conTaladro(ServerPlayer p) {
        Estado e = DE.get(p.getUUID());
        return e != null && e.piel.arma() == Arma.TALADRO;
    }

    /** L2 mantenido: el arma se recoge y, si estaba al rojo, el calor sale en vapor: hiere y frena a los de cerca. */
    private static void cierra(ServerPlayer p, Estado e, long t, int brasa) {
        if (!e.piel.cubre()) return;
        Calor.Vapor v = e.piel.cierra(t, brasa);
        suena(p, SoundEvents.ARMOR_EQUIP_CHAIN, .8F, .7F);
        if (v.dano() <= 0) return;
        ServerLevel l = (ServerLevel) p.level();
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 24, .8, .5, .8, .04);
        suena(p, SoundEvents.FIRE_EXTINGUISH, .8F, .8F);
        for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(3), q -> q instanceof Enemy && q.isAlive())) {
            q.hurt(p.damageSources().playerAttack(p), v.dano());
            q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, v.empuje(), 6, false, false, false));
        }
    }

    // ---------------------------------------------------------------- para el traje

    /** La piel esta puesta y cubre al menos tres cuartos. */
    public static boolean cubierto(ServerPlayer p) {
        Estado e = DE.get(p.getUUID());
        return e != null && e.piel.cubre() && e.piel.puesta(p.level().getGameTime(), brasa(p)) >= e.piel.armadura().completa * .75F;
    }

    static boolean puedeCubrir(ServerPlayer p) { return !de(p).piel.cubre() && CodeCinisItem.isCarriedBy(p); }

    /** La cuna la entrega completa. */
    static void cubreDeUna(ServerPlayer p) {
        Estado e = de(p);
        long t = p.level().getGameTime();
        if (!e.piel.cubre()) e.piel.cambia(t - 400);
        cuenta(p, e, t);
    }

    // ---------------------------------------------------------------- lo que pasa solo

    /** Los golpes abren la piel. La armadura de Minecraft, si la lleva debajo, sigue protegiendo después. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void alHerirIngeniero(LivingHurtEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || DE.isEmpty() || !es(p)) return;
        Estado e = de(p);
        if (!e.piel.cubre() || ev.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) return;
        long t = p.level().getGameTime();
        ev.setAmount(e.piel.recibe(t, ev.getAmount(), brasa(p)));
        cobra(p, e);
        cuenta(p, e, t);
    }

    /** Dentro de la revisión del jugador de cada segundo: la piel vuelve sola, y hay que verla volver. */
    public static void revisa(ServerPlayer p) {
        Estado e = DE.get(p.getUUID());
        if (e == null) {
            // Recién entró a la clase: su juego tiene que saberlo para que respondan los botones.
            if (es(p)) {
                vuelve(p);
                cuenta(p, de(p), p.level().getGameTime());
            }
            return;
        }
        if (!es(p)) {
            // Dejó la clase: la piel se guarda y los demás dejan de verla.
            DE.remove(p.getUUID());
            RedIngeniero.vista(p, 0);
            return;
        }
        e.piel.puesta(p.level().getGameTime(), brasa(p));
        cobra(p, e);
        cuenta(p, e, p.level().getGameTime());
        recuerda(p, e);
    }

    /** Con piel o sin ella, y cual armadura: queda guardado y vuelve igual al entrar, al renacer y al cruzar de mundo. */
    private static void recuerda(ServerPlayer p, Estado e) {
        int n = (e.piel.cubre() ? 1 : 0) | e.piel.armadura().ordinal() << 1;
        if (n == e.guardado) return;
        e.guardado = n;
        net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
        t.putInt("n", n);
        com.codecinis.hilo.Hilo.guarda(p, "piel", t);
    }

    private static void vuelve(ServerPlayer p) {
        int n = com.codecinis.hilo.Hilo.lee(p, "piel").getInt("n");
        if ((n & 1) == 0 || !CodeCinisItem.isCarriedBy(p)) return;
        Estado e = de(p);
        long t = p.level().getGameTime();
        e.piel.cambia(t - 400);
        Armadura a = Armadura.values()[Math.min(n >> 1, Armadura.values().length - 1)];
        if (a != e.piel.armadura()) e.piel.viste(t - 400, a, brasa(p));
        e.guardado = n;
    }

    /** La piel que volvió gasta Brasa: diez partes, un punto. */
    private static void cobra(ServerPlayer p, Estado e) {
        int puntos = e.piel.cobra();
        CodeCinisPlayerData d = datos(p);
        if (puntos > 0 && d != null) {
            d.spendEmber(puntos, p.level().getGameTime());
            BookSync.send(p);
        }
    }

    /** Cómo se ve, en un número: solo viaja si cambió. */
    private static void cuenta(ServerPlayer p, Estado e, long t) {
        int n = junta(e.piel.armadura(), e.piel.cubre() ? e.piel.puesta(t, brasa(p)) : 0, e.piel.arma(), e.piel.calor.alRojo(t));
        if (n != e.visto) {
            e.visto = n;
            RedIngeniero.vista(p, n);
        }
    }

    /** La piel en dieciseisavos de la armadura completa, que son los dibujos que existen. */
    public static int junta(Armadura armadura, float puesta, Arma arma, boolean alRojo) {
        int pasos = puesta <= 0 ? 0 : Math.max(1, Math.min(16, Math.round(puesta / armadura.completa * 16)));
        return 1 | armadura.ordinal() << 1 | pasos << 2 | (arma == null ? 0 : arma.ordinal() + 1) << 7 | (alRojo ? 1 : 0) << 11;
    }

    @SubscribeEvent
    public static void alEntrarIngeniero(PlayerEvent.PlayerLoggedInEvent ev) { DE.remove(ev.getEntity().getUUID()); }
    @SubscribeEvent
    public static void alRenacerIngeniero(PlayerEvent.PlayerRespawnEvent ev) { guarda(ev.getEntity()); }
    @SubscribeEvent
    public static void alSalirIngeniero(PlayerEvent.PlayerLoggedOutEvent ev) { DE.remove(ev.getEntity().getUUID()); }

    /** A quien empieza a ver a otro jugador hay que contarle cómo está. */
    @SubscribeEvent
    public static void alVerIngeniero(PlayerEvent.StartTracking ev) {
        if (DE.isEmpty() || !(ev.getTarget() instanceof ServerPlayer p) || !(ev.getEntity() instanceof ServerPlayer ve)) return;
        Estado e = DE.get(p.getUUID());
        if (e != null && e.visto > 0) RedIngeniero.vistaA(ve, p, e.visto);
    }

    private static void guarda(net.minecraft.world.entity.Entity x) {
        if (DE.remove(x.getUUID()) != null && x instanceof ServerPlayer p) RedIngeniero.vista(p, 0);
    }

    private static void suena(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float vol, float tono) {
        p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, vol, tono);
    }
}
