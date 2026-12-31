package com.codecinis.maestro;

import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.core.micelio.Vivero;
import com.codecinis.soberano.Corrupto;
import com.codecinis.soberano.Soberano;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/**
 * La clase en el servidor, en su primera prueba. Aquí se decide todo: el cliente pide y dibuja.
 *
 * <p>Lo que vale de un esbirro es su {@link Ficha}, dentro de la {@link Colonia} del jugador. Su cuerpo es prestado: una vez
 * por segundo se revisa que cada ficha tenga el suyo, uno solo, cerca de su jugador.
 */
public final class Maestro {
    /**
     * Apaga la clase entera. Con {@code false} no se puede entrar, ningún esbirro sale y la Cama es un bloque quieto. Nada de lo
     * guardado se borra: al encenderla otra vez, todo sigue donde estaba.
     */
    public static final boolean ENCENDIDA = true;
    /** El número fijo de la clase, el de la bitácora. */
    public static final int NUMERO = 41;
    /** Solo para las pruebas: hace como si la constante estuviera en falso. */
    static boolean apagadaEnPrueba;

    /** Lo que el jugador puede pedir. El orden viaja por la red. */
    public enum Accion { ATACA, ORDENA, LEVANTA, SIGUEME, CUIDA, BUSCA, VUELVE }

    /** El golpe del jugador con la mano vacía: 4 de daño cada 0,63 segundos. */
    static final float DANO = 4;
    public static final int CADA = 13;
    private static final double ALCANCE = 3.3, MANDA = 16, LEVANTA_A = 4;
    /** Esporas que caben sobre un enemigo, los ticks que duran y lo menos que pasa entre una y otra. */
    static final int ESPORAS = 6, DURAN = 200, ENTRE = 10;
    /** Sin golpes por este rato, la pelea terminó. */
    static final int PELEA = 200;
    /** Escondido: lo menos que se queda después del último golpe, y lo más. */
    private static final int ESCONDITE = 60, ESCONDITE_TOPE = 300;
    /** Con cuánta vida se levanta, y de cada cuántos enemigos con esporas encima cae una espora. */
    private static final float LEVANTADO = .25F;
    private static final int UNA_DE = 8;
    private static final double CUIDA_A = 8;

    /** Las esporas que lleva encima un enemigo y quiénes le pegaron. */
    private static final class Marca {
        final UUID de;
        int esporas;
        long hasta, ultima;
        boolean jugador;
        final Set<Integer> esbirros = new HashSet<>(4);
        Marca(UUID de) { this.de = de; }
    }

    private static final class Estado {
        final Colonia colonia;
        final Map<Integer, Esbirro> cuerpos = new HashMap<>(4);
        @Nullable LivingEntity manda, blanco, agresor;
        /** Su último golpe, su último pulso al levantar, y cuándo empezó a contar cada blanco. */
        long golpe = -100, pulso = -100, pelea = -PELEA, desdeBlanco, desdeAgresor;
        int levantando, levanta;
        String contado = "";
        @Nullable BlockPos cama;
        @Nullable net.minecraft.resources.ResourceKey<Level> camaEn;
        Estado(Colonia c) { colonia = c; }
    }

    private static final Map<UUID, Estado> DE = new HashMap<>();
    private static final Map<LivingEntity, Marca> MARCAS = new WeakHashMap<>();

    private Maestro() { }

    // ---------------------------------------------------------------- quién es y qué tiene

    public static boolean encendida() { return ENCENDIDA && !apagadaEnPrueba; }

    @Nullable
    private static CodeCinisPlayerData datos(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElse(null); }

    public static boolean lleva(ServerPlayer p) {
        CodeCinisPlayerData d = datos(p);
        return d != null && d.archetype() == NUMERO;
    }

    public static boolean es(ServerPlayer p) { return encendida() && lleva(p); }

    private static Estado de(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> new Estado(Colonia.lee(p))); }

    /** Solo para mirar: no cambiar nada desde afuera. */
    public static Colonia colonia(ServerPlayer p) { return de(p).colonia; }

    @Nullable
    static Esbirro cuerpo(ServerPlayer p, int ficha) {
        Estado e = DE.get(p.getUUID());
        Esbirro c = e == null ? null : e.cuerpos.get(ficha);
        return c == null || c.isRemoved() ? null : c;
    }

    @Nullable
    static Ficha ficha(Esbirro c) {
        Estado e = c.dueno() == null ? null : DE.get(c.dueno());
        return e == null ? null : e.colonia.busca(c.ficha());
    }

    /** Este cuerpo es el de su ficha, y su jugador está en este mundo y sigue en la clase. */
    static boolean reconoce(Esbirro c) {
        Estado e = c.dueno() == null ? null : DE.get(c.dueno());
        if (e == null || e.cuerpos.get(c.ficha()) != c) return false;
        ServerPlayer p = c.amo();
        return p != null && p.level() == c.level() && es(p);
    }

    // ---------------------------------------------------------------- entrar y salir de la clase

    /** Al entrar a la clase. El primero es uno solo y al azar, siempre el mismo para ese jugador en ese mundo. */
    public static void entra(ServerPlayer p) {
        if (!encendida()) return;
        Estado e = de(p);
        int[] quien = Vivero.primero(((ServerLevel) p.level()).getSeed(), p.getUUID().getMostSignificantBits() ^ p.getUUID().getLeastSignificantBits(), Hongo.CUANTOS, Hongo.CARACTERES);
        if (!e.colonia.primero) {
            int[] n = Vivero.nace(Vivero.CAMA);
            if (e.colonia.suma(quien[0], quien[1], n[0], n[1]) != null) e.colonia.primero = true;
        }
        if (!e.colonia.cama) {
            // Para la prueba: su Cama y una espora del otro hongo. Una sola vez.
            e.colonia.cama = true;
            p.getInventory().placeItemBackInInventory(new ItemStack(RegistroMaestro.CAMA_OBJETO.get()));
            p.getInventory().placeItemBackInInventory(HongoItem.de(RegistroMaestro.ESPORA, (quien[0] + 1) % Hongo.CUANTOS));
        }
        e.colonia.guarda(p);
        revisaTodo(p, e, p.level().getGameTime());
    }

    /** Al dejarla. Los suyos se guardan como estaban y esperan. */
    public static void deja(ServerPlayer p) {
        recogeYOlvida(p);
        RedMaestro.colonia(p, "");
    }

    private static void recogeYOlvida(ServerPlayer p) {
        Estado e = DE.get(p.getUUID());
        if (e == null) return;
        recoge(p, e);
        DE.remove(p.getUUID());
    }

    /** Guarda cómo está cada uno y retira todos los cuerpos. */
    private static void recoge(ServerPlayer p, Estado e) {
        for (Ficha f : e.colonia.todos()) {
            Esbirro c = e.cuerpos.remove(f.id);
            if (c == null) continue;
            anota(f, c);
            c.discard();
        }
        e.cuerpos.clear();
        e.manda = e.blanco = e.agresor = null;
        e.colonia.guarda(p);
    }

    private static void anota(Ficha f, Esbirro c) {
        if (!f.caido() && c.getHealth() > 0) f.vida = Math.min(f.vidaEntera(), c.getHealth());
    }

    /** Uno que brotó en la Cama empieza a andar con su jugador. Falso si ya andan todos los que pueden. */
    static boolean nace(ServerPlayer p, int hongo, int otro, int caracter) {
        if (!es(p)) return false;
        Estado e = de(p);
        int[] n = Vivero.nace(Vivero.CAMA);
        Ficha f = e.colonia.suma(hongo, caracter, n[0], n[1]);
        if (f == null) return false;
        f.otro = otro;
        e.colonia.guarda(p);
        revisaTodo(p, e, p.level().getGameTime());
        if (cuerpo(p, f.id) != null) granos((ServerLevel) p.level(), cuerpo(p, f.id).position());
        return true;
    }

    // ---------------------------------------------------------------- lo que pide el jugador

    public static void pide(ServerPlayer p, Accion a) {
        if (!es(p) || !p.isAlive() || p.isSpectator()) return;
        Estado e = de(p);
        long t = p.level().getGameTime();
        switch (a) {
            case ATACA -> ataca(p, e, t);
            case ORDENA -> ordena(p, e);
            case LEVANTA -> levanta(p, e, t);
            case SIGUEME -> manda(p, e, Ficha.SIGUE, "sigue");
            case CUIDA -> manda(p, e, Ficha.CUIDA, "cuida");
            case BUSCA -> manda(p, e, Ficha.BUSCA, "busca");
            case VUELVE -> {
                manda(p, e, Ficha.SIGUE, "vuelve");
                for (Esbirro c : e.cuerpos.values()) if (c.estado() == Esbirro.DE_PIE) alLado(p, c);
            }
        }
    }

    /** Sin nada que pegue más que un puño: la mano vacía, o con lo que acaba de recoger, como carne o tierra. */
    public static boolean desarmado(ItemStack s) {
        return s.isEmpty() || s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).isEmpty();
    }

    /** R2 sin arma en la mano. Con un arma, el golpe es el de Minecraft; en los dos casos la espora la deja {@link #alHerir}. */
    private static void ataca(ServerPlayer p, Estado e, long t) {
        // Un tick de gracia: el pedido puede llegar apenas antes de tiempo por la red.
        if (t < e.golpe + CADA - 1 || !desarmado(p.getMainHandItem())) return;
        LivingEntity q = apuntado(p, ALCANCE);
        if (q == null) return;
        e.golpe = t;
        q.hurt(p.damageSources().playerAttack(p), DANO);
        if (!com.codecinis.sonido.Sonidos.suena(q, "clase.maestro_fungico.golpe")) p.level().playSound(null, q.blockPosition(), SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, .7F, .9F);
    }

    /** L2: mirando a un enemigo, van por él; mirando el suelo, esperan ahí. */
    private static void ordena(ServerPlayer p, Estado e) {
        LivingEntity q = apuntado(p, MANDA);
        if (q != null) {
            e.manda = q;
            com.codecinis.aprende.Aprende.hizo(p, "manda");
            for (Esbirro c : e.cuerpos.values()) {
                c.puesto = null;
                c.olvidaLoInalcanzable();
            }
            for (Ficha f : e.colonia.todos()) if (f.orden == Ficha.ESPERA || f.orden == Ficha.BUSCA) { f.orden = Ficha.SIGUE; f.puesto = null; }
            if (!com.codecinis.sonido.Sonidos.suena(p, "clase.maestro_fungico.l2")) suena(p, SoundEvents.FUNGUS_HIT, .8F, 1.7F);
            return;
        }
        if (!com.codecinis.manos.Manos.libre(p) || !(p.pick(MANDA, 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK || h.getDirection() != Direction.UP) return;
        BlockState s = p.level().getBlockState(h.getBlockPos());
        // Un cofre, una mesa o una puerta se usan; no son un lugar para esperar.
        if (s.hasBlockEntity() || s.getMenuProvider(p.level(), h.getBlockPos()) != null || !s.isFaceSturdy(p.level(), h.getBlockPos(), Direction.UP)) return;
        if (e.colonia.cuantos() == 0) return;
        manda(p, e, Ficha.ESPERA, "espera");
        int i = 0;
        for (Esbirro c : e.cuerpos.values()) {
            c.puesto = h.getBlockPos().above().east(i == 1 ? 1 : 0).south(i++ == 2 ? 1 : 0);
            Ficha f = ficha(c);
            if (f != null) { f.puesto = c.puesto; f.puestoEn = mundo(p.level()); }
        }
    }

    private static void manda(ServerPlayer p, Estado e, int orden, String que) {
        e.manda = e.blanco = null;
        for (Ficha f : e.colonia.todos()) { f.orden = orden; f.puesto = null; }
        for (Esbirro c : e.cuerpos.values()) {
            c.puesto = null;
            c.olvidaLoInalcanzable();
            c.setTarget(null);
        }
        if (e.colonia.cuantos() == 0) que = "ninguno";
        p.displayClientMessage(Component.translatable("codecinis.maestro.orden." + que), true);
        if (!com.codecinis.sonido.Sonidos.suena(p, "clase.maestro_fungico.cambia")) suena(p, SoundEvents.FUNGUS_HIT, .8F, 1.4F);
    }

    /** L2 mantenido junto al caído: un segundo y medio seguidos. Mientras lo levanta, el tiempo no corre. */
    private static void levanta(ServerPlayer p, Estado e, long t) {
        Ficha f = null;
        double mejor = LEVANTA_A * LEVANTA_A;
        for (Ficha x : e.colonia.todos()) {
            Esbirro c = e.cuerpos.get(x.id);
            if (x.caido() && c != null && !c.isRemoved() && c.distanceToSqr(p) < mejor) {
                mejor = c.distanceToSqr(p);
                f = x;
            }
        }
        if (f == null) return;
        long pasaron = t - e.pulso;
        if (e.levanta != f.id || pasaron > 10) {
            e.levanta = f.id;
            e.levantando = 0;
        } else {
            e.levantando += (int) pasaron;
        }
        e.pulso = t;
        if (Vivero.caido(Vivero.CAIDO + 20 - f.queda, e.levantando) != 1) return;
        e.levantando = 0;
        e.levanta = 0;
        f.queda = 0;
        f.vida = f.vidaEntera() * LEVANTADO;
        Esbirro c = e.cuerpos.get(f.id);
        c.setHealth(f.vida);
        c.estado(Esbirro.DE_PIE);
        c.yaSeEscondio = true;
        c.pelea = t;
        e.colonia.guarda(p);
        if (!com.codecinis.sonido.Sonidos.suena(c, "clase.maestro_fungico.planta")) suena(c, SoundEvents.FUNGUS_PLACE, 1, 1.3F);
        p.displayClientMessage(Component.translatable("codecinis.maestro.de_pie"), true);
    }

    // ---------------------------------------------------------------- a quién se le pega

    /**
     * A quién pueden herir él y los suyos. Nunca otros jugadores, aldeanos, gólems, mascotas de nadie ni otros esbirros. Fuera de
     * los monstruos, solo a quien viene por el jugador.
     */
    public static boolean enemigo(@Nullable Entity q, @Nullable Entity dueno) {
        Boolean duelo = com.codecinis.grimorios.Combate.rival(q, dueno); if (duelo != null) return duelo;
        return q instanceof LivingEntity v && v.isAlive() && q != dueno && !(q instanceof Player) && !(q instanceof Esbirro) && !(q instanceof Corrupto)
                && !(q instanceof AbstractVillager) && !(q instanceof IronGolem) && !(q instanceof SnowGolem)
                && !(q instanceof OwnableEntity o && o.getOwnerUUID() != null) && !(dueno != null && q.isAlliedTo(dueno))
                && (q instanceof Enemy || com.codecinis.canciller.Tropa.contra(q) || q instanceof Mob m && dueno != null && m.getTarget() == dueno);
    }

    /** Los que solo pelean si los molestan, como un enderman: los esbirros no empiezan. */
    private static boolean tranquilo(LivingEntity q) { return q instanceof NeutralMob && q instanceof Mob m && m.getTarget() == null; }

    @Nullable
    private static LivingEntity apuntado(ServerPlayer p, double alcance) {
        LivingEntity q = Soberano.apuntado(p, alcance);
        return enemigo(q, p) ? q : null;
    }

    /** A quién va ese esbirro ahora: el que le mandaron, el que golpea su jugador, el que lo ataca o, si cuida, el que se acerca. */
    @Nullable
    static LivingEntity objetivo(ServerPlayer p, Esbirro c) {
        Estado e = DE.get(p.getUUID());
        Ficha f = ficha(c);
        if (e == null || f == null || !p.isAlive()) return null;
        if (!vale(p, c, e.manda)) e.manda = null;
        if (!vale(p, c, e.blanco)) e.blanco = null;
        if (!vale(p, c, e.agresor)) e.agresor = null;
        if (e.manda != null) return e.manda;
        if (f.orden == Ficha.BUSCA) return e.agresor != null && e.agresor == c.getLastHurtByMob() ? e.agresor : null;
        if (f.orden != Ficha.ESPERA && e.blanco != null) return e.blanco;
        if (e.agresor != null && (f.orden != Ficha.ESPERA || e.agresor.distanceToSqr(c) < CUIDA_A * CUIDA_A)) return e.agresor;
        if (f.orden != Ficha.CUIDA) return null;
        if (vale(p, c, c.getTarget()) && c.getTarget().distanceToSqr(p) < CUIDA_A * CUIDA_A * 2) return c.getTarget();
        if ((c.tickCount + c.getId()) % 20 >= 10) return null;
        LivingEntity mejor = null;
        for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(CUIDA_A, 4, CUIDA_A), q -> enemigo(q, p) && !tranquilo(q))) {
            if ((mejor == null || q.distanceToSqr(p) < mejor.distanceToSqr(p)) && c.getSensing().hasLineOfSight(q)) mejor = q;
        }
        return mejor;
    }

    private static boolean vale(ServerPlayer p, Esbirro c, @Nullable LivingEntity q) {
        return q != null && !q.isRemoved() && q.level() == c.level() && q.distanceToSqr(p) < Esbirro.LEJOS * Esbirro.LEJOS && enemigo(q, p);
    }

    // ---------------------------------------------------------------- las esporas

    private static Marca marca(LivingEntity q, UUID de) {
        Marca m = MARCAS.get(q);
        if (m == null || !m.de.equals(de)) MARCAS.put(q, m = new Marca(de));
        return m;
    }

    /** El golpe directo de un jugador de la clase deja una espora sobre su enemigo, hasta seis. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void alHerir(LivingHurtEvent ev) {
        if (DE.isEmpty() || ev.getEntity().level().isClientSide) return;
        LivingEntity q = ev.getEntity();
        Entity quien = ev.getSource().getEntity();
        long t = q.level().getGameTime();
        if (quien instanceof ServerPlayer p && es(p) && enemigo(q, p)) {
            Estado e = de(p);
            e.blanco = q;
            e.desdeBlanco = e.pelea = t;
            ev.setAmount(ev.getAmount() * (1 + .08F * esporas(q)));
            if (ev.getSource().getDirectEntity() != p && !(ev.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile)) return;
            Marca m = marca(q, p.getUUID());
            m.jugador = true;
            m.hasta = t + DURAN;
            if (t - m.ultima < ENTRE && m.ultima > 0) return;
            m.ultima = t;
            if (m.esporas < ESPORAS) {
                m.esporas++;
                RedMaestro.esporas(q, m.esporas, colorDe(e));
                com.codecinis.aprende.Aprende.hizo(p, "espora");
            }
        } else if (quien instanceof LivingEntity malo) {
            if (q instanceof ServerPlayer p && es(p) && enemigo(malo, p)) {
                Estado e = de(p);
                e.agresor = malo;
                e.desdeAgresor = e.pelea = t;
            } else if (q instanceof Esbirro c) {
                ServerPlayer p = c.amo();
                if (p == null || !enemigo(malo, p)) return;
                Estado e = de(p);
                e.agresor = malo;
                e.desdeAgresor = t;
            }
        }
    }

    private static int colorDe(Estado e) { return e.colonia.cuantos() == 0 ? 0 : 1 + e.colonia.todos().get(0).hongo; }

    /** Se come una espora de encima de ese enemigo. Falso si no había. */
    static boolean come(ServerPlayer p, Esbirro c, LivingEntity q) {
        Marca m = MARCAS.get(q);
        if (m == null || m.esporas <= 0 || !m.de.equals(p.getUUID()) || m.hasta < q.level().getGameTime()) return false;
        m.esporas--;
        RedMaestro.esporas(q, m.esporas, colorDe(de(p)));
        return true;
    }

    static void pego(ServerPlayer p, Esbirro c, LivingEntity q) {
        if (q.isAlive()) marca(q, p.getUUID()).esbirros.add(c.ficha());
        else vencido(p, q, c.ficha());
    }

    /** Deja esporas de una vez sobre un enemigo: lo usa la nube. */
    static void llena(ServerPlayer p, LivingEntity q, int n) {
        Marca m = marca(q, p.getUUID());
        m.jugador = true;
        m.hasta = q.level().getGameTime() + DURAN;
        m.esporas = Math.min(ESPORAS, m.esporas + n);
        RedMaestro.esporas(q, m.esporas, colorDe(de(p)));
    }
    /** Lo que falta para el proximo rango: cuantos de los suyos ya son Jovenes, y como va cada uno. */
    public static net.minecraft.nbt.ListTag avance(ServerPlayer p) {
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag(); int r = p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0), j = jovenes(p);
        if (r < 3) l.add(paso("JOVENES", Math.min(j, r + 1), r + 1)); if (de(p).colonia.cuantos() < Ramas.PROPIOS) l.add(paso("SIEMBRA_HONGO", de(p).colonia.cuantos(), Ramas.PROPIOS));
        for (Ficha f : de(p).colonia.todos()) if (f.etapa < Ramas.JOVEN) l.add(paso("LECCION", f.lecciones, Ramas.LECCIONES[f.etapa])); return l;
    }
    private static net.minecraft.nbt.CompoundTag paso(String h, int van, int piden) { net.minecraft.nbt.CompoundTag c = new net.minecraft.nbt.CompoundTag(); c.putString("h", h); c.putInt("van", van); c.putInt("de", piden); return c; }
    private static int jovenes(ServerPlayer p) { int n = 0; for (Ficha f : de(p).colonia.todos()) if (f.etapa >= Ramas.JOVEN) n++; return n; }
    /** Sube de rango cuando crecen los suyos: uno, dos y tres Jovenes. Nunca baja. */
    private static void crece(ServerPlayer p) {
        int n = Math.min(3, jovenes(p)); p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { if (d.archetype() == NUMERO && d.tier() < n) { d.setTier(n); com.codecinis.core.CodeCinisColecciones c = com.codecinis.core.CodeCinisColecciones.get(p.server); c.of(p.getUUID()).reachRank(NUMERO, n); c.setDirty(); suena(p, SoundEvents.PLAYER_LEVELUP, .8F, .9F); p.displayClientMessage(Component.translatable("codecinis.viva.crece." + n), true); com.codecinis.story.StoryNetwork.sendClass(p); com.codecinis.book.BookSync.send(p); } });
    }
    /** Cada rango suma un decimo a lo que pega la colonia. */
    static float fuerza(ServerPlayer p) { return 1 + .1F * p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0); }
    static java.util.List<Ficha> fichas(ServerPlayer p) { return java.util.List.copyOf(de(p).colonia.todos()); }
    /** Deja de andar porque echo raices. Su ficha ya quedo guardada en otra parte. */
    static void sale(ServerPlayer p, Ficha f) { Estado e = de(p); if (!e.colonia.quita(f)) return; Esbirro c = e.cuerpos.remove(f.id); if (c != null) c.discard(); e.colonia.guarda(p); }
    /** Vuelve a andar el que tenia raices. Falso si ya andan todos los que pueden. */
    static boolean entraFicha(ServerPlayer p, net.minecraft.nbt.CompoundTag t) { if (!es(p)) return false; Ficha f = Ficha.lee(t); if (f != null) { f.queda = 0; f.orden = Ficha.SIGUE; f.puesto = null; } if (!de(p).colonia.vuelve(f)) return false; de(p).colonia.guarda(p); return true; }
    static void anotaTodo(ServerPlayer p) { de(p).colonia.guarda(p); }

    static int esporas(LivingEntity q) {
        Marca m = MARCAS.get(q);
        return m == null ? 0 : m.esporas;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alMorir(LivingDeathEvent ev) {
        if (DE.isEmpty() || ev.isCanceled() || ev.getEntity().level().isClientSide) return;
        Marca m = MARCAS.get(ev.getEntity());
        if (m == null || !(ev.getEntity().level() instanceof ServerLevel l)) return;
        ServerPlayer p = l.getServer().getPlayerList().getPlayer(m.de);
        // El que dio el último golpe lo suma el esbirro mismo, en pego.
        if (p != null && es(p) && !(ev.getSource().getEntity() instanceof Esbirro)) vencido(p, ev.getEntity(), 0);
    }

    /** Un enemigo con esporas encima suelta una espora, una vez de cada ocho. Y a quien le pegó junto a su jugador le queda una lección. */
    private static void vencido(ServerPlayer p, LivingEntity q, int ultimo) {
        Marca m = MARCAS.remove(q);
        if (m == null || !m.de.equals(p.getUUID())) return;
        if (ultimo > 0) m.esbirros.add(ultimo);
        Estado e = de(p);
        if (m.esporas > 0 && p.getRandom().nextInt(UNA_DE) == 0) q.spawnAtLocation(HongoItem.de(RegistroMaestro.ESPORA, p.getRandom().nextInt(Hongo.CUANTOS)));
        if (!m.jugador) return;
        int hoy = com.codecinis.memoria.Memoria.dia(p.server);
        for (int id : m.esbirros) {
            Ficha f = e.colonia.busca(id);
            Esbirro c = e.cuerpos.get(id);
            if (f == null || c == null || c.isRemoved() || f.caido()) continue;
            int que = f.aprende(hoy);
            if (que == 0) continue;
            if (que == 2) {
                c.crece(f);
                c.setHealth(f.vida);
                suena(c, SoundEvents.FUNGUS_PLACE, 1, .8F);
                p.displayClientMessage(Component.translatable("codecinis.maestro.crece"), true); crece(p);
            } else {
                p.displayClientMessage(Component.translatable("codecinis.maestro.leccion", f.lecciones, Ramas.LECCIONES[f.etapa]), true);
            }
            e.colonia.guarda(p);
        }
    }

    // ---------------------------------------------------------------- esconderse, caer, morir

    /** Se esconde una vez por pelea, cuando un golpe lo dejaría con el 15 % o menos. El golpe no lo pasa de ahí. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alGolpear(LivingDamageEvent ev) {
        if (!(ev.getEntity() instanceof Esbirro c) || c.level().isClientSide) return;
        long t = c.level().getGameTime();
        c.pelea = t;
        float piso = c.getMaxHealth() * Vivero.ESCONDE, queda = c.getHealth() - ev.getAmount();
        if (queda > piso || c.yaSeEscondio || c.estado() != Esbirro.DE_PIE || ev.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        ev.setAmount(Math.max(0, c.getHealth() - piso));
        c.yaSeEscondio = true;
        c.escondidoDesde = t;
        c.estado(Esbirro.ESCONDIDO);
        suelta(c);
        suena(c, SoundEvents.ROOTED_DIRT_BREAK, .8F, 1.4F);
    }

    /** Los que iban por él lo pierden de vista. Pasa una vez, al esconderse o caer. */
    private static void suelta(Esbirro c) {
        for (Mob m : c.level().getEntitiesOfClass(Mob.class, c.getBoundingBox().inflate(16, 6, 16), m -> m.getTarget() == c)) m.setTarget(null);
    }

    /** Nadie elige como blanco a uno escondido o caído. */
    @SubscribeEvent
    public static void alElegir(LivingChangeTargetEvent ev) {
        if (ev.getNewTarget() instanceof Esbirro c && c.estado() != Esbirro.DE_PIE) ev.setCanceled(true);
    }

    /** Se quedó sin vida, por un golpe o por otro mod: cae y espera. */
    static void cae(Esbirro c) {
        Ficha f = ficha(c);
        ServerPlayer p = c.amo();
        if (f == null || p == null || !reconoce(c)) {
            c.discard();
            return;
        }
        c.setHealth(1);
        c.clearFire();
        c.removeAllEffects();
        if (f.caido()) return;
        // Veinte segundos completos: la revisión pasa una vez por segundo.
        f.queda = Vivero.CAIDO + 20;
        f.vida = f.vidaEntera() * LEVANTADO;
        f.cayo = c.blockPosition();
        f.mundo = mundo(c.level());
        c.estado(Esbirro.CAIDO);
        suelta(c);
        de(p).colonia.guarda(p);
        suena(c, SoundEvents.FUNGUS_BREAK, 1, .6F);
        p.displayClientMessage(Component.translatable("codecinis.maestro.cayo", Vivero.CAIDO / 20), true);
    }

    /** Se fue por debajo del mundo: vuelve con su jugador, esté como esté. */
    static void alVacio(Esbirro c) {
        Ficha f = ficha(c);
        ServerPlayer p = c.amo();
        if (f == null || p == null) {
            c.discard();
            return;
        }
        if (p.getY() <= p.level().getMinBuildHeight()) return;
        c.moveTo(p.getX(), p.getY(), p.getZ(), c.getYRot(), 0);
        c.setDeltaMovement(Vec3.ZERO);
        if (f.caido()) f.cayo = c.blockPosition();
    }

    /** Nadie llegó. Sale de la lista y en el mismo momento deja su sombrero y su espora, una vez. */
    private static void muere(ServerPlayer p, Estado e, Ficha f) {
        if (!e.colonia.quita(f)) return;
        Esbirro c = e.cuerpos.remove(f.id);
        ServerLevel l = null;
        for (ServerLevel x : p.server.getAllLevels()) if (mundo(x) == f.mundo) l = x;
        Vec3 donde = c != null && !c.isRemoved() ? c.position() : Vec3.atBottomCenterOf(f.cayo);
        if (l == null || !l.isPositionEntityTicking(BlockPos.containing(donde))) {
            // Quedó en un lugar que ya no está cargado: lo suyo aparece a los pies de su jugador, para que no se pierda.
            l = (ServerLevel) p.level();
            donde = p.position();
        }
        if (c != null) c.discard();
        e.colonia.guarda(p);
        granos(l, donde);
        deja(l, donde, HongoItem.de(RegistroMaestro.SOMBRERO, f.hongo, f.otro));
        deja(l, donde, HongoItem.de(RegistroMaestro.ESPORA, f.hongo, f.otro));
        if (!com.codecinis.sonido.Sonidos.suena(l, donde, "clase.maestro_fungico.revienta", 1, 1)) l.playSound(null, BlockPos.containing(donde), SoundEvents.FUNGUS_BREAK, SoundSource.NEUTRAL, 1, .5F);
        p.displayClientMessage(Component.translatable("codecinis.maestro.murio"), true);
    }

    /** Se deshace en granos, o brota de ellos. Una vez, y se van solos. */
    private static void granos(ServerLevel l, Vec3 v) {
        l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.WARPED_WART_BLOCK.defaultBlockState()), v.x, v.y + .3, v.z, 16, .2, .2, .2, .05);
    }

    private static void deja(ServerLevel l, Vec3 v, ItemStack s) {
        ItemEntity x = new ItemEntity(l, v.x, v.y + .2, v.z, s, 0, .1, 0);
        x.setDefaultPickUpDelay();
        x.setInvulnerable(true);
        l.addFreshEntity(x);
    }

    private static int mundo(Level l) { return l.dimension().location().toString().hashCode(); }

    // ---------------------------------------------------------------- la revisión de cada segundo

    @SubscribeEvent
    public static void alPasar(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ev.player.tickCount % 20 != 0 || !(ev.player instanceof ServerPlayer p)) return;
        if (!es(p)) {
            // Dejó la clase por otro camino, o se apagó: los suyos se guardan.
            if (DE.containsKey(p.getUUID())) deja(p);
            return;
        }
        revisaTodo(p, de(p), p.level().getGameTime());
    }

    private static void revisaTodo(ServerPlayer p, Estado e, long t) {
        for (Ficha f : e.colonia.todos()) {
            Esbirro c = e.cuerpos.get(f.id);
            if (c != null && (c.isRemoved() || c.level() != p.level())) {
                if (!c.isRemoved()) c.discard();
                e.cuerpos.remove(f.id);
                c = null;
            }
            if (f.caido()) {
                if (c == null) c = pone(p, e, f);
                // Mientras lo levantan el tiempo no corre.
                if (e.levanta == f.id && t - e.pulso <= 10) continue;
                f.queda = Math.max(1, f.queda - 20);
                if (Vivero.caido(Vivero.CAIDO + 1 - f.queda, 0) == 2) muere(p, e, f);
                continue;
            }
            if (c == null) {
                pone(p, e, f);
                continue;
            }
            anota(f, c);
            // La pelea es la de los dos: si su jugador sigue en ella, él también.
            long calma = t - Math.max(c.pelea, e.pelea);
            boolean pelea = calma < PELEA;
            if (!pelea) c.yaSeEscondio = false;
            if (c.estado() == Esbirro.ESCONDIDO && (calma > ESCONDITE || t - c.escondidoDesde > ESCONDITE_TOPE)) {
                c.estado(Esbirro.DE_PIE);
                suena(c, SoundEvents.ROOTED_DIRT_PLACE, .7F, 1.5F);
            }
            if (!pelea && c.getHealth() < c.getMaxHealth()) {
                c.heal(Vivero.sana(c.getMaxHealth(), false, 0) / 60);
                anota(f, c);
            }
            // Quien se queda, se queda: ni la distancia ni nada lo trae de vuelta hasta que lo llamen.
            boolean espera = f.orden == Ficha.ESPERA && c.puesto != null;
            if (espera) continue;
            double lejos = espera ? Esbirro.LEJOS_ESPERANDO : Esbirro.LEJOS;
            if (p.isAlive() && c.distanceToSqr(p) > lejos * lejos && alLado(p, c)) {
                if (f.orden == Ficha.ESPERA) f.orden = Ficha.SIGUE;
                c.puesto = null;
            }
        }
        if (t - e.desdeAgresor > PELEA) e.agresor = null;
        if (t - e.desdeBlanco > PELEA) e.blanco = null;
        for (Iterator<Map.Entry<LivingEntity, Marca>> i = MARCAS.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<LivingEntity, Marca> x = i.next();
            if (!x.getValue().de.equals(p.getUUID()) || x.getValue().hasta >= x.getKey().level().getGameTime() && !x.getKey().isRemoved()) continue;
            if (x.getValue().esporas > 0 && !x.getKey().isRemoved()) RedMaestro.esporas(x.getKey(), 0, 0);
            i.remove();
        }
        e.colonia.guarda(p);
        cuenta(p, e, t);
    }

    /** Le da cuerpo a una ficha que no lo tiene. Al caído, donde cayó; a los demás, junto a su jugador. Nulo si por ahora no se puede. */
    @Nullable
    private static Esbirro pone(ServerPlayer p, Estado e, Ficha f) {
        if (cuerpo(p, f.id) != null) return cuerpo(p, f.id);
        ServerLevel l = (ServerLevel) p.level();
        Vec3 donde;
        if (f.caido()) {
            if (f.mundo != mundo(l) || !l.isPositionEntityTicking(f.cayo)) return null;
            donde = Vec3.atBottomCenterOf(f.cayo);
        } else {
            if (!p.isAlive() || p.isSpectator()) return null;
            boolean alli = f.orden == Ficha.ESPERA && f.puesto != null;
            // Sigue en su puesto. Si ese lugar no esta cargado, espera ahi sin cuerpo.
            if (alli && (f.puestoEn != mundo(l) || !l.isPositionEntityTicking(f.puesto))) return null;
            donde = alli ? Vec3.atBottomCenterOf(f.puesto) : lugar(p, f);
            if (donde == null) return null;
        }
        Esbirro c = RegistroMaestro.ESBIRRO.get().create(l);
        if (c == null) return null;
        c.viste(p, f);
        if (f.orden == Ficha.ESPERA) c.puesto = f.puesto;
        c.moveTo(donde.x, donde.y, donde.z, p.getYRot(), 0);
        c.yBodyRot = c.yHeadRot = p.getYRot();
        // Primero se anota: así el mundo nunca ve un cuerpo que su Maestro no reconoce.
        e.cuerpos.put(f.id, c);
        if (!l.addFreshEntity(c)) {
            e.cuerpos.remove(f.id);
            return null;
        }
        return c;
    }

    static boolean alLado(ServerPlayer p, Esbirro c) {
        Ficha f = ficha(c);
        Vec3 v = f == null ? null : lugar(p, f);
        if (v == null) return false;
        c.moveTo(v.x, v.y, v.z, c.getYRot(), 0);
        c.getNavigation().stop();
        c.setTarget(null);
        return true;
    }

    private static final int[][] CERCA = {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}, {-2, 0}, {2, 0}, {0, -2}, {0, 2}, {0, 0}};

    /** Un lugar firme cerca del jugador donde quepa, o nulo. En el agua, junto a él. */
    @Nullable
    private static Vec3 lugar(ServerPlayer p, Ficha f) {
        ServerLevel l = (ServerLevel) p.level();
        float alto = Ramas.ALTO[f.etapa];
        EntityDimensions caja = HongosGrandes.cuerpo(f.etapa, f.porte);
        for (int i = 0; i < CERCA.length; i++) {
            int[] d = CERCA[(i + f.id) % CERCA.length];
            for (int dy : new int[] {0, 1, -1, -2, -3}) {
                BlockPos b = p.blockPosition().offset(d[0], dy, d[1]);
                if (!com.codecinis.mas.Cargado.esta(l, b)) continue;
                double piso = l.getBlockFloorHeight(b);
                if (Double.isInfinite(piso) || piso >= 1) continue;
                Vec3 v = new Vec3(b.getX() + .5, b.getY() + piso, b.getZ() + .5);
                if (l.getFluidState(b).is(net.minecraft.tags.FluidTags.LAVA) || !l.noCollision(caja.makeBoundingBox(v.x, v.y + .01, v.z))) continue;
                return v;
            }
        }
        return p.isInWater() || p.onGround() ? p.position() : null;
    }

    /** La Cama que tocó por última vez: solo para contarle cómo va. */
    static void miraCama(ServerPlayer p, BlockPos b) {
        Estado e = de(p);
        e.cama = b.immutable();
        e.camaEn = p.level().dimension();
    }

    /** Lo que su propio juego sabe de la colonia. Solo viaja si cambió. */
    private static void cuenta(ServerPlayer p, Estado e, long t) {
        StringBuilder s = new StringBuilder();
        int n = 0;
        for (Ficha f : e.colonia.todos()) s.append("etapa-").append(n++).append('=').append(f.etapa).append(';').append(f.lecciones).append(';').append(f.rama).append('\n').append("hongo-").append(n - 1).append('=').append(f.hongo).append(';').append(Math.round(100 * f.vida / Math.max(1, f.vidaEntera()))).append(';').append(f.caido() ? 1 : 0).append(';').append(f.etapa < Ramas.LECCIONES.length ? Ramas.LECCIONES[f.etapa] : 0).append(';').append(f.orden).append('\n');
        if (e.cama != null && p.level().dimension() == e.camaEn && com.codecinis.mas.Cargado.esta(p.level(), e.cama) && p.level().getBlockEntity(e.cama) instanceof CamaBlockEntity cama) {
            cama.alDia(t);
            s.append("vivero=0;0\n");
            for (int i = 0; i < CamaBlockEntity.LUGARES; i++) if (cama.minutos(i) >= 0) s.append("siembra-").append(i).append('=').append(cama.minutos(i)).append('\n');
        }
        if (e.contado.contentEquals(s)) return;
        e.contado = s.toString();
        RedMaestro.colonia(p, e.contado);
    }

    // ---------------------------------------------------------------- entrar, salir, morir y cambiar de mundo

    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        DE.remove(p.getUUID());
        // Apagada, quien la llevaba vuelve a lo que era. Lo suyo queda guardado.
        if (!encendida() && lleva(p)) com.codecinis.soberano.ClaseDePrueba.cambia(p, NUMERO);
    }

    @SubscribeEvent
    public static void alSalir(PlayerEvent.PlayerLoggedOutEvent ev) { if (ev.getEntity() instanceof ServerPlayer p) recogeYOlvida(p); }

    /** Murió y volvió, o volvió del Fin: es otro jugador para Minecraft. Los cuerpos se recogen y salen junto a él. */
    @SubscribeEvent
    public static void alRenacer(PlayerEvent.PlayerRespawnEvent ev) { if (ev.getEntity() instanceof ServerPlayer p) sigue(p); }

    @SubscribeEvent
    public static void alMudar(PlayerEvent.PlayerChangedDimensionEvent ev) { if (ev.getEntity() instanceof ServerPlayer p) sigue(p); }

    private static void sigue(ServerPlayer p) {
        Estado e = DE.get(p.getUUID());
        if (e == null) return;
        recoge(p, e);
        for (Ficha f : e.colonia.todos()) if (f.orden == Ficha.ESPERA && f.puesto == null) f.orden = Ficha.SIGUE;
        e.contado = "";
    }

    /** El servidor se cierra: la memoria no pasa al próximo mundo. */
    @SubscribeEvent
    public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent ev) {
        DE.clear();
        MARCAS.clear();
    }

    private static void suena(Entity x, SoundEvent s, float vol, float tono) { x.level().playSound(null, x.blockPosition(), s, SoundSource.PLAYERS, vol, tono); }
}
