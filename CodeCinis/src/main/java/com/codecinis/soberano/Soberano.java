package com.codecinis.soberano;

import com.codecinis.core.soberano.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/** La clase en el servidor: decide todo lo que pasa. El cliente solo pide y dibuja. Se registra en el bus de Forge. */
public final class Soberano {
    /** Lo que el jugador puede pedir. El orden viaja por la red. */
    public enum Accion { ATACA, ATACA_FUERTE, LLAMA, MAREA, RECOGE, CAMBIA_ESPECIE, PRESTA, LLAMA_ZOMBI, LLAMA_ESQUELETO, LLAMA_ARANA }

    private static final int PELEA = 200, MIRA = 10;
    private static final int LUNA = 8;
    /** Hasta dónde llega la materia cuando solo toca. */
    private static final double TOCA = 4.5;
    /** El coseno de nueve grados: lo ancho del cono con que se ayuda a apuntar. */
    private static final double CONO = .9877;

    static final class Estado {
        final Corte corte = new Corte();
        final Vinculo vinculo = new Vinculo();
        Especie especie = Especie.ZOMBI;
        long pelea = -PELEA, golpe, conjura;
        int visto = -1;
        /** Lo último que hizo el jugador con el cuerpo: 1 saltó, 2 se agachó. */
        int gesto;
        @Nullable LivingEntity blanco;
        /** Lo que tiene hundido, el último apretón junto al Pedestal y si su dueño ya sabe lo que hay. */
        Hundidas hundidas = new Hundidas();
        long uso = -PELEA;
        boolean contadas;
        /** Ya se intentó devolver y algo no se pudo: no se insiste hasta que vuelva a entrar. */
        boolean rendido;
        /** La pieza que empuña un corrupto, y cuál corrupto. */
        @Nullable Hundidas.Una prestada;
        int empuna;
        /** La Plomada: dónde cayó, cuántos tirones le quedan y cuándo es el próximo. */
        @Nullable Vec3 plomada;
        int tirones;
        long tira;
    }

    /** La grieta, para las marcas: crece y no se cierra. */
    public static int grieta(ServerPlayer p) { return enchufe == null ? 0 : enchufe.grieta(p); }
    public static void agrieta(ServerPlayer p, int cuanto) { if (enchufe == null) return; Estado e = de(p); e.vinculo.cargaGrieta(Math.max(e.vinculo.grieta(), enchufe.grieta(p))); e.vinculo.agrieta(cuanto); enchufe.guardaGrieta(p, e.vinculo.grieta()); }
    private static final Map<UUID, Estado> DE = new HashMap<>();
    private static Enchufe enchufe;

    private Soberano() { }

    public static void enchufa(Enchufe e) {
        enchufe = e;
        com.codecinis.cuerpos.Cuerpos.suma(new ArenaDelCuerpo(e));
    }

    static Estado de(ServerPlayer p) {
        return DE.computeIfAbsent(p.getUUID(), u -> {
            Estado e = new Estado();
            e.vinculo.cargaGrieta(enchufe.grieta(p));
            e.hundidas = Hundidas.lee(p);
            return e;
        });
    }

    /** Lo que pide la tablet al incrustar un trozo: 0 zombi, 1 esqueleto, 2 araña. Falso si no se puede. */
    public static boolean elige(ServerPlayer p, int especie) {
        if (!es(p) || !p.isAlive() || !enchufe.tieneLibro(p) || especie < 0 || especie >= Especie.values().length) return false;
        for (int k = 0; k < Especie.values().length && de(p).especie.ordinal() != especie; k++) pide(p, Accion.CAMBIA_ESPECIE);
        return de(p).especie.ordinal() == especie;
    }

    public static boolean es(ServerPlayer p) { return enchufe != null && enchufe.esSoberano(p); }

    // ---------------------------------------------------------------- lo que pide el jugador

    public static void pide(ServerPlayer p, Accion a) {
        if (!es(p) || !p.isAlive() || p.isSpectator()) return;
        Estado e = de(p);
        long t = p.level().getGameTime();
        // Con otro cuerpo la materia no sale por la mano ni del suelo: pega el cuerpo. La corte sí se llama y se recoge.
        if (com.codecinis.cuerpos.Cuerpos.ocupado(p) && (a == Accion.ATACA || a == Accion.ATACA_FUERTE || a == Accion.PRESTA || a == Accion.MAREA)) return;
        switch (a) {
            case ATACA -> ataca(p, e, t);
            case ATACA_FUERTE -> fuerte(p, e, t);
            case LLAMA -> llama(p, e, t);
            case MAREA -> marea(p, e, t);
            case RECOGE -> recoge(p, e, t);
            case LLAMA_ZOMBI, LLAMA_ESQUELETO, LLAMA_ARANA -> {
                e.especie = Especie.de(a.ordinal() - Accion.LLAMA_ZOMBI.ordinal());
                llama(p, e, t);
            }
            case PRESTA -> {
                if (Hundidas.PRESTAR) presta(p, e, t); else ataca(p, e, t);
            }
            case CAMBIA_ESPECIE -> {
                e.especie = Especie.de(e.especie.ordinal() + 1);
                if (!com.codecinis.sonido.Sonidos.suena(p, "clase.soberano_de_la_sima.cambia")) suena(p, SoundEvents.SOUL_SAND_STEP, .6F, .8F);
            }
        }
        cuenta(p, e, t);
    }

    /** R2: la materia sale por la mano, toma la forma que hace falta y vuelve. Nada queda flotando. */
    private static void ataca(ServerPlayer p, Estado e, long t) {
        if (t < e.golpe) return;
        List<LivingEntity> junto = cerca(p, Forma.CERCA);
        junto.removeIf(q -> mirando(p, q) < 0 || !p.hasLineOfSight(q));
        LivingEntity visto = apuntado(p, Forma.LEJOS);
        Forma f = Forma.elige(junto.size(), visto != null);
        // Si hay una pieza hundida que sirva para esto, la materia la toma sola. Si no, la forma de siempre.
        Hundidas.Una u = e.hundidas.toma(Empunada.enfrente(f), t);
        int silueta = u == null ? 0 : u.silueta();
        e.golpe = t + (u == null ? f.cada() : Empunada.cada(f, Hundidas.rapidez(u.objeto)));
        switch (f) {
            case LATIGO -> {
                for (int i = 0; i < Math.min(Forma.VARIOS, junto.size()); i++) hiere(p, e, junto.get(i), f, u);
                e.blanco = junto.get(0);
                RedSoberano.sale(p, f, Brillo.ATACA, junto.get(0).getBoundingBox().getCenter(), silueta);
                if (!com.codecinis.sonido.Sonidos.suena(p, "clase.soberano_de_la_sima.golpe")) suena(p, SoundEvents.SAND_BREAK, .7F, .8F);
            }
            case GARRA, LANZA -> {
                LivingEntity q = f == Forma.LANZA || visto != null && junto.contains(visto) ? visto : junto.get(0);
                hiere(p, e, q, f, u);
                e.blanco = q;
                RedSoberano.sale(p, f, Brillo.ATACA, q.getBoundingBox().getCenter(), silueta);
                if (!com.codecinis.sonido.Sonidos.suena(p, f == Forma.LANZA ? "clase.soberano_de_la_sima.lanza" : "clase.soberano_de_la_sima.garra")) suena(p, f == Forma.LANZA ? SoundEvents.TRIDENT_THROW : SoundEvents.SAND_BREAK, .5F, f == Forma.LANZA ? .7F : 1.3F);
            }
            case TOQUE -> toca(p);
        }
    }

    /** Con una pieza es un golpe de arma: la armadura del enemigo cuenta, y lleva sus encantamientos y su gasto. */
    private static void hiere(ServerPlayer p, Estado e, LivingEntity q, Forma f, @Nullable Hundidas.Una u) {
        com.codecinis.aprende.Aprende.hizo(p, "hiere");
        if (u == null || u.gastada || u.objeto.isEmpty()) {
            q.hurt(p.damageSources().indirectMagic(p, p), f.dano());
            return;
        }
        saqueo = u.objeto.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.MOB_LOOTING);
        try {
            if (q.hurt(p.damageSources().playerAttack(p), Hundidas.dano(u, f, q.getMobType()))) e.hundidas.golpeo(p, u, q);
        } finally {
            saqueo = 0;
        }
    }

    /** El Botín de la pieza, solo mientras dura el golpe: Minecraft lo busca en la mano, que está vacía. */
    private static int saqueo;

    @SubscribeEvent
    public static void alBotin(net.minecraftforge.event.entity.living.LootingLevelEvent ev) {
        if (saqueo > ev.getLootingLevel() && ev.getDamageSource() != null && ev.getDamageSource().getEntity() instanceof ServerPlayer) ev.setLootingLevel(saqueo);
    }

    /** Nada que herir: la materia se acerca, toca lo que hay y vuelve. Suena según el material. No hiere ni gasta Brasa. */
    private static void toca(ServerPlayer p) {
        Vec3 a = p.getEyePosition(), v = p.getViewVector(1);
        HitResult b = p.pick(TOCA, 1, false);
        Entity ser = miraA(p, TOCA, q -> q instanceof LivingEntity s && s.isAlive() && !q.isSpectator());
        if (ser != null) {
            suena(ser, SoundEvents.WOOL_HIT, .5F, 1.2F);
            RedSoberano.sale(p, Forma.TOQUE, Brillo.PROPIO, ser.getBoundingBox().getCenter(), 0);
        } else if (b instanceof BlockHitResult h && b.getType() == HitResult.Type.BLOCK) {
            net.minecraft.world.level.block.state.BlockState s = p.level().getBlockState(h.getBlockPos());
            net.minecraft.world.level.block.SoundType st = s.getSoundType(p.level(), h.getBlockPos(), p);
            p.level().playSound(null, h.getBlockPos(), st.getHitSound(), SoundSource.PLAYERS, (st.getVolume() + 1) / 4, st.getPitch() * .8F);
            RedSoberano.sale(p, Forma.TOQUE, Brillo.PROPIO, h.getLocation(), Sorpresas.trae(s));
        } else {
            RedSoberano.sale(p, Forma.TOQUE, Brillo.PROPIO, a.add(v.scale(2.2)), 0);
        }
    }

    /** Mantener: toda la corte va a quien se mira. */
    private static void fuerte(ServerPlayer p, Estado e, long t) {
        LivingEntity q = apuntado(p, Forma.LEJOS + 4);
        if (q == null) return;
        e.blanco = q;
        if (e.corte.cuantos() > 0) com.codecinis.aprende.Aprende.hizo(p, "fuerte");
        ServerLevel l = (ServerLevel) p.level();
        for (int id : e.corte.todos()) if (l.getEntity(id) instanceof Corrupto c) c.ordena(q);
        if (!com.codecinis.sonido.Sonidos.suena(p, "clase.soberano_de_la_sima.l2")) suena(p, SoundEvents.BELL_RESONATE, .35F, 1.6F);
    }

    /** Un conjuro propio alcanzó a ese enemigo: la corte lo toma por blanco y empieza la pelea. */
    static void apunta(ServerPlayer p, LivingEntity q) {
        Estado e = de(p);
        e.blanco = q;
        e.pelea = p.level().getGameTime();
    }

    private static void llama(ServerPlayer p, Estado e, long t) {
        if (!enchufe.tieneLibro(p)) return;
        int rango = enchufe.rango(p);
        Corte.Respuesta puede = e.corte.puede(e.especie, rango, enchufe.brasa(p), t);
        if (puede != Corte.Respuesta.SALE) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("codecinis.claro.corte." + puede.name().toLowerCase(java.util.Locale.ROOT)), true);
            if (!com.codecinis.sonido.Sonidos.solo(p, "clase.soberano_de_la_sima.espera")) suena(p, SoundEvents.SOUL_ESCAPE, .5F, .5F);
            return;
        }
        boolean acorde = e.vinculo.gastaAcorde();
        do {
            Corrupto c = Corrupto.de(p, e.especie, e.vinculo.fuerza());
            if (c == null) break;
            if (e.gesto != 0 && Sorpresas.copiaUnaDe() > 0 && p.getRandom().nextInt(Sorpresas.copiaUnaDe()) == 0) c.copia(e.gesto);
            com.codecinis.aprende.Aprende.hizo(p, "corrupto");
            enchufe.gastaBrasa(p, Corte.BRASA);
            e.corte.sale(c.getId(), e.especie, t, acorde);
            if (e.blanco != null) c.ordena(e.blanco);
        } while (acorde && e.corte.puede(e.especie, rango, enchufe.brasa(p), t) == Corte.Respuesta.SALE);
        e.conjura = t + 14;
    }

    /**
     * Agachado y R2: la pieza se clava en el suelo y sale un corrupto empuñándola, del puesto que le toca a esa pieza. Cuesta
     * lo de siempre. Si no se puede, es un golpe común.
     */
    private static void presta(ServerPlayer p, Estado e, long t) {
        Hundidas.Una u = e.prestada != null || !enchufe.tieneLibro(p) ? null : e.hundidas.paraPrestar(cerca(p, Forma.CERCA).size() > 1 ? Sima.VARIOS : Sima.CERCA, t);
        Especie es = u == null ? null : switch (Sima.puesto(u.clase)) {
            case 0 -> Especie.ZOMBI;
            case 2 -> Especie.ESQUELETO;
            default -> Especie.ARANA;
        };
        if (u == null || e.corte.puede(es, enchufe.rango(p), enchufe.brasa(p), t) != Corte.Respuesta.SALE) {
            ataca(p, e, t);
            return;
        }
        Corrupto c = Corrupto.de(p, es, e.vinculo.fuerza());
        if (c == null) return;
        c.empuna(e.hundidas.presta(u, t), u.silueta());
        e.prestada = u;
        e.empuna = c.getId();
        enchufe.gastaBrasa(p, Corte.BRASA);
        e.corte.sale(c.getId(), es, t, false);
        if (e.blanco != null) c.ordena(e.blanco);
        e.conjura = t + 14;
        e.golpe = t + Forma.GARRA.cada();
        e.hundidas.manda(p);
        RedSoberano.brota(p.serverLevel(), c.position(), Brote.HUNDE, -1, u.silueta());
    }

    /** El corrupto que la empuñaba ya no está: la pieza descansa y después sirve otra vez. */
    private static void termina(ServerPlayer p, Estado e, long t) {
        for (int id : e.corte.todos()) if (id == e.empuna) return;
        e.hundidas.vuelve(e.prestada, t);
        e.prestada = null;
        e.hundidas.manda(p);
    }

    private static void marea(ServerPlayer p, Estado e, long t) {
        if (!enchufe.tieneLibro(p) || !p.onGround() || !e.corte.puedeMarea(enchufe.brasa(p), t)) {
            if (!com.codecinis.sonido.Sonidos.solo(p, "clase.soberano_de_la_sima.brasa")) suena(p, SoundEvents.SOUL_ESCAPE, .5F, .5F);
            return;
        }
        enchufe.gastaBrasa(p, Corte.BRASA_MAREA);
        e.corte.saleMarea(t);
        com.codecinis.aprende.Aprende.hizo(p, "marea");
        e.conjura = t + 24;
        p.level().addFreshEntity(new Marea(p));
        if (!com.codecinis.sonido.Sonidos.suena(p, "clase.soberano_de_la_sima.especial")) suena(p, SoundEvents.WARDEN_EMERGE, .35F, 1.5F);
    }

    private static void recoge(ServerPlayer p, Estado e, long t) {
        int[] van = e.corte.todos();
        if (!e.corte.recoge(t)) return;
        com.codecinis.aprende.Aprende.hizo(p, "recoge");
        ServerLevel l = (ServerLevel) p.level();
        for (int id : van) if (l.getEntity(id) instanceof Corrupto c) c.deshace(p.position());
        for (LivingEntity q : cerca(p, 3.5)) {
            Vec3 v = q.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            q.push(v.x * .9, .25, v.z * .9);
            q.hurtMarked = true;
        }
        if (!com.codecinis.sonido.Sonidos.suena(p, "clase.soberano_de_la_sima.recoge")) suena(p, SoundEvents.SAND_BREAK, 1, .5F);
    }

    // ---------------------------------------------------------------- lo que pasa solo

    @SubscribeEvent
    public static void alPasar(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p)) return;
        if (!es(p)) {
            // Quien ya no lleva la clase, por el camino que sea, recibe lo que tenía hundido.
            if (p.tickCount % 20 == 0 && p.isAlive() && !p.isSpectator() && Hundidas.quedan(p) && p.getCapability(com.codecinis.core.PlayerDataEvents.DATA).isPresent()) {
                Estado queda = DE.get(p.getUUID());
                if (queda == null || !queda.rendido) deja(p);
            }
            return;
        }
        long t = p.level().getGameTime();
        Estado e = de(p);
        if (!e.contadas) {
            e.contadas = true;
            e.hundidas.manda(p);
        }
        if (e.tirones > 0 && t >= e.tira) Conjuros.tira(p, e, t);
        if (p.isCrouching()) e.gesto = 2;
        int antes = e.vinculo.grieta();
        ServerLevel l = (ServerLevel) p.level();
        for (int id : e.corte.cumplidos(t)) {
            if (l.getEntity(id) instanceof Corrupto c) c.deshace(null);
            e.corte.vuelve(id);
        }
        if (t % 10 == 0) {
            for (int id : e.corte.todos()) if (!(l.getEntity(id) instanceof Corrupto c && c.isAlive())) e.corte.vuelve(id);
            if (t - e.pelea > PELEA && e.pelea > 0) {
                e.pelea = -PELEA;
                e.blanco = null;
                e.corte.sueltaManto();
                e.vinculo.terminaPelea();
            }
            if (enchufe.tieneLibro(p)) avisa(p, e, t);
            if (e.prestada != null) termina(p, e, t);
        }
        if (e.vinculo.peligro() >= 0 && t % 2 == 0) {
            Entity q = l.getEntity(e.vinculo.peligro());
            if (q == null || !q.isAlive() || mirando(p, q) > .75) e.vinculo.caso(t);
        }
        e.vinculo.pasa(t);
        if (e.vinculo.grieta() != antes) enchufe.guardaGrieta(p, e.vinculo.grieta());
        cuenta(p, e, t);
    }

    /** El libro nota a quien viene por el jugador sin que lo vea. */
    private static void avisa(ServerPlayer p, Estado e, long t) {
        if (e.vinculo.peligro() >= 0) return;
        for (LivingEntity q : cerca(p, MIRA)) {
            if (q instanceof Mob m && m.getTarget() == p && (mirando(p, q) < .2 || !p.hasLineOfSight(q)) && e.vinculo.avisa(q.getId(), t)) return;
        }
    }

    private static double mirando(ServerPlayer p, Entity q) {
        Vec3 v = q.position().subtract(p.position()).multiply(1, 0, 1), m = p.getViewVector(1).multiply(1, 0, 1);
        return v.lengthSqr() < .01 ? 1 : v.normalize().dot(m.normalize());
    }

    /** La vista solo viaja si cambió. */
    private static void cuenta(ServerPlayer p, Estado e, long t) {
        int n = vista(p, e, t).junta();
        if (n != e.visto) {
            e.visto = n;
            RedSoberano.vista(p, n);
        }
    }

    static Vista vista(ServerPlayer p, Estado e, long t) {
        Entity q = e.vinculo.peligro() < 0 ? null : p.level().getEntity(e.vinculo.peligro());
        return new Vista(true, e.corte.prestados(), Gesto.de(p.getHealth(), p.getMaxHealth(), t - e.pelea <= PELEA, t < e.conjura), Vinculo.tamano(e.vinculo.grieta()),
                e.especie, enchufe.tieneLibro(p) ? e.vinculo.momento() : Vinculo.Momento.NADA, q == null ? 0 : Vista.rumbo(q.getX() - p.getX(), q.getZ() - p.getZ()), e.vinculo.hayAcorde());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void alHerir(LivingHurtEvent ev) {
        Entity quien = ev.getSource().getEntity();
        // Un enemigo con costra pega menos, a quien sea.
        if (Conjuros.conCostra(quien, ev.getEntity().level().getGameTime())) ev.setAmount(Propios.pega(ev.getAmount(), true));
        if (ev.getEntity() instanceof ServerPlayer p && es(p)) {
            Estado e = de(p);
            long t = p.level().getGameTime();
            if (quien instanceof LivingEntity q && q != p) {
                e.pelea = t;
                e.vinculo.golpe(q.getId(), t);
                if (e.blanco == null || !e.blanco.isAlive()) e.blanco = q;
            }
            if (!ev.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) ev.setAmount(e.corte.recibe(ev.getAmount() * e.vinculo.quiebre()));
        } else if (quien instanceof ServerPlayer p && es(p) && ev.getEntity() instanceof Enemy) {
            de(p).pelea = p.level().getGameTime();
        }
    }

    @SubscribeEvent
    public static void alSaltar(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer p && es(p)) de(p).gesto = 1;
    }

    /** Una vez por luna, uno de los suyos cae en su lugar. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void alMorir(LivingDeathEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !es(p) || ev.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Estado e = de(p);
        int[] van = e.corte.todos();
        int hoy = com.codecinis.memoria.Memoria.dia(p.server), ultimo = enchufe.diaDelEngano(p);
        if (van.length == 0 || ultimo >= 0 && hoy - ultimo < LUNA) return;
        enchufe.guardaDiaDelEngano(p, hoy);
        ev.setCanceled(true);
        p.setHealth(4);
        if (p.level().getEntity(van[0]) instanceof Corrupto c) c.deshace(p.position());
        e.corte.vuelve(van[0]);
        e.vinculo.agrieta(10);
        enchufe.guardaGrieta(p, e.vinculo.grieta());
        suena(p, SoundEvents.TOTEM_USE, .5F, .6F);
    }

    /** Un corrupto cayó antes de tiempo. */
    static void cayo(@Nullable UUID dueno, int id) {
        Estado e = dueno == null ? null : DE.get(dueno);
        if (e != null) e.corte.vuelve(id);
    }

    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        olvida(ev.getEntity().getUUID());
        if (ev.getEntity() instanceof ServerPlayer p) ClaseDePrueba.alDia(p);
    }
    @SubscribeEvent
    public static void alRenacer(PlayerEvent.PlayerRespawnEvent ev) { reinicia(ev.getEntity()); }
    @SubscribeEvent
    public static void alMudar(PlayerEvent.PlayerChangedDimensionEvent ev) { reinicia(ev.getEntity()); }
    @SubscribeEvent
    public static void alSalir(PlayerEvent.PlayerLoggedOutEvent ev) { reinicia(ev.getEntity()); olvida(ev.getEntity().getUUID()); }

    /** A quien empieza a ver a otro jugador hay que contarle cómo está. */
    @SubscribeEvent
    public static void alVer(PlayerEvent.StartTracking ev) {
        if (ev.getTarget() instanceof ServerPlayer p && ev.getEntity() instanceof ServerPlayer ve && es(p)) RedSoberano.vistaA(ve, p, de(p).visto);
    }

    private static void olvida(UUID u) { DE.remove(u); }

    /** Deja la clase: lo hundido vuelve a sus manos y su juego deja de contar con ello. Lo llama quien le quita la clase. */
    public static void deja(ServerPlayer p) {
        if (enchufe == null) return;
        com.codecinis.cuerpos.Cuerpos.corta(p);
        Estado e = de(p);
        // Muerto no se le devuelve nada: se perdería con el inventario ya soltado. Lo recibe al renacer.
        if (p.isAlive()) {
            e.hundidas.devuelve(p);
            e.rendido = Hundidas.quedan(p);
        }
        e.prestada = null;
        e.tirones = 0;
        e.contadas = false;
        RedSoberano.hundidas(p, false, List.of());
    }

    // ---------------------------------------------------------------- las piezas hundidas

    /** Junto al Pedestal, agachado: hunde lo que lleva en la mano o, con la mano vacía, lo recibe. De pie, el Pedestal es el de siempre. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void alUsarPedestal(PlayerInteractEvent.RightClickBlock ev) {
        net.minecraft.world.entity.player.Player q = ev.getEntity();
        if (!q.isSecondaryUseActive() || ev.getHand() != InteractionHand.MAIN_HAND || !Hundidas.pedestal(ev.getLevel().getBlockState(ev.getPos()))) return;
        ItemStack mano = q.getMainHandItem();
        if (!com.codecinis.manos.Manos.libre(mano) && Hundidas.clase(mano) < 0 && !Hundidas.deOtraClase(mano)) return;
        if (q instanceof ServerPlayer p) {
            if (!es(p)) return;
            Estado e = de(p);
            long t = p.level().getGameTime();
            boolean sigue = Empunada.sigue(e.uso, t);
            e.uso = t;
            if (!sigue && p.isAlive() && !p.isSpectator()) e.hundidas.usa(p, Vec3.atBottomCenterOf(ev.getPos()).add(0, .9, 0));
        } else if (!q.isLocalPlayer() || Hundidas.mias == null) {
            return;
        }
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.CONSUME);
    }

    /** Al empezar a picar un bloque con una herramienta hundida, los demás ven la materia tomar su forma. Él lo ve en su juego. */
    @SubscribeEvent
    public static void alEmpezarAPicar(PlayerInteractEvent.LeftClickBlock ev) {
        if (ev.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !(ev.getEntity() instanceof ServerPlayer p) || p.isCreative()) return;
        Hundidas.Una u = Hundidas.paraPicar(p, p.level().getBlockState(ev.getPos()));
        if (u != null) RedSoberano.saleParaOtros(p, Forma.TOQUE, Brillo.TRANSFORMA, Vec3.atCenterOf(ev.getPos()), u.silueta());
    }

    /** Los dos que siguen corren en el servidor y en el juego de quien pica, y tienen que dar lo mismo. */
    @SubscribeEvent
    public static void alPicar(PlayerEvent.BreakSpeed ev) {
        Hundidas.Una u = Hundidas.paraPicar(ev.getEntity(), ev.getState());
        if (u != null) ev.setNewSpeed(ev.getNewSpeed() * Hundidas.pica(u, ev.getState()));
    }

    @SubscribeEvent
    public static void alCosechar(PlayerEvent.HarvestCheck ev) {
        if (ev.canHarvest()) return;
        Hundidas.Una u = Hundidas.paraPicar(ev.getEntity(), ev.getTargetBlock());
        if (u != null && u.objeto.isCorrectToolForDrops(ev.getTargetBlock())) ev.setCanHarvest(true);
    }

    /**
     * El bloque se rompe con la herramienta hundida, no con la mano: Fortuna, Toque de seda y su gasto. Va al final, cuando
     * nadie más lo impidió; por eso anula el paso de Minecraft y hace los mismos con la pieza.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alRomper(net.minecraftforge.event.level.BlockEvent.BreakEvent ev) {
        if (!(ev.getPlayer() instanceof ServerPlayer p) || p.isCreative() || p.level() != ev.getLevel()) return;
        ServerLevel l = p.serverLevel();
        BlockPos en = ev.getPos();
        BlockState b = ev.getState();
        Hundidas.Una u = Hundidas.paraPicar(p, b);
        if (u == null || b.getBlock() instanceof net.minecraft.world.level.block.GameMasterBlock || p.blockActionRestricted(l, en, p.gameMode.getGameModeForPlayer())) return;
        ev.setCanceled(true);
        ItemStack antes = u.objeto.copy();
        net.minecraft.world.level.block.entity.BlockEntity dentro = l.getBlockEntity(en);
        boolean suelta = b.canHarvestBlock(l, en, p);
        int xp = suelta ? b.getExpDrop(l, l.random, en, antes.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.BLOCK_FORTUNE),
                antes.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH)) : 0;
        u.objeto.mineBlock(l, b, en, p);
        if (b.onDestroyedByPlayer(l, en, p, suelta, l.getFluidState(en))) {
            b.getBlock().destroy(l, en, b);
            if (suelta) b.getBlock().playerDestroy(l, p, en, b, dentro, antes);
            if (xp > 0) b.getBlock().popExperience(l, en, xp);
        }
        de(p).hundidas.gasto(p, u, antes);
    }

    /** La corte se va; la grieta y lo elegido quedan. */
    private static void reinicia(Entity x) {
        Estado e = DE.get(x.getUUID());
        if (e == null || !(x instanceof ServerPlayer p)) return;
        for (ServerLevel l : p.server.getAllLevels()) for (int id : e.corte.todos()) if (l.getEntity(id) instanceof Corrupto c && x.getUUID().equals(c.dueno())) c.discard();
        for (int id : e.corte.todos()) e.corte.vuelve(id);
        if (e.prestada != null) e.hundidas.vuelve(e.prestada, p.level().getGameTime());
        e.prestada = null;
        e.tirones = 0;
        e.contadas = false;
        e.corte.sueltaManto();
        e.vinculo.terminaPelea();
        e.blanco = null;
        e.pelea = -PELEA;
        e.visto = -1;
    }

    // ---------------------------------------------------------------- ayudas

    /** A quién puede herir la clase: enemigos, y lo que venga por el jugador. Nunca otros jugadores, aldeanos ni la corte. */
    public static boolean enemigo(@Nullable Entity q, @Nullable Entity dueno) {
        Boolean duelo = com.codecinis.grimorios.Combate.rival(q, dueno); if (duelo != null) return duelo;
        return q instanceof LivingEntity v && v.isAlive() && q != dueno && !(q instanceof Corrupto) && !(q instanceof net.minecraft.world.entity.player.Player)
                && !(q instanceof net.minecraft.world.entity.npc.AbstractVillager) && !(q instanceof OwnableEntity o && o.getOwnerUUID() != null)
                && (q instanceof Enemy || com.codecinis.canciller.Tropa.contra(q) || q instanceof Mob m && m.getTarget() == dueno && dueno != null);
    }

    static List<LivingEntity> cerca(Entity p, double r) {
        List<LivingEntity> l = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r, 4, r), q -> enemigo(q, p) && q.distanceToSqr(p) < r * r);
        l.sort(Comparator.comparingDouble(q -> q.distanceToSqr(p)));
        return l;
    }

    @Nullable
    static LivingEntity mira(ServerPlayer p, double alcance) { return (LivingEntity) miraA(p, alcance, q -> enemigo(q, p)); }

    /**
     * A quién se apunta: el enemigo en la mira o, si no hay ninguno justo ahí, el que quede más cerca de ella dentro de un
     * cono angosto y a la vista. Con el mando, apuntar justo a alguien lejano cuesta. Se mira una vez, al apretar el botón.
     */
    @Nullable
    public static LivingEntity apuntado(ServerPlayer p, double alcance) {
        LivingEntity q = mira(p, alcance);
        if (q != null) return q;
        Vec3 a = p.getEyePosition(), v = p.getViewVector(1);
        double mejor = CONO;
        for (LivingEntity o : cerca(p, alcance)) {
            double c = o.getBoundingBox().getCenter().subtract(a).normalize().dot(v);
            if (c > mejor && p.hasLineOfSight(o)) {
                mejor = c;
                q = o;
            }
        }
        return q;
    }

    /** El primero de esos que está en la mira, sin un bloque por delante. */
    @Nullable
    static Entity miraA(ServerPlayer p, double alcance, java.util.function.Predicate<Entity> cual) {
        Vec3 a = p.getEyePosition(), v = p.getViewVector(1);
        HitResult b = p.pick(alcance, 1, false);
        double r = b.getType() == HitResult.Type.MISS ? alcance : b.getLocation().distanceTo(a);
        EntityHitResult h = ProjectileUtil.getEntityHitResult(p.level(), p, a, a.add(v.scale(r)), p.getBoundingBox().expandTowards(v.scale(r)).inflate(1), cual, .4F);
        return h == null ? null : h.getEntity();
    }

    static void suena(Entity p, net.minecraft.sounds.SoundEvent s, float vol, float tono) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, vol, tono); }

    /** El juego limita a 40 partículas por efecto. Cuando se conecte, esto pasa a ser un dibujo de arena de {@code Fx}. */
    static void granos(ServerLevel l, Vec3 c, double ancho, double alto, int n) {
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACK_CONCRETE_POWDER.defaultBlockState()), c.x, c.y + alto / 2, c.z, Math.min(30, n), ancho / 3, alto / 3, ancho / 3, .05);
        l.sendParticles(ParticleTypes.WITCH, c.x, c.y + alto / 2, c.z, Math.min(8, n / 4), ancho / 3, alto / 3, ancho / 3, 0);
    }

    /** Un lugar firme cerca de ese punto, o nulo. */
    @Nullable
    static BlockPos piso(ServerLevel l, Vec3 c, EntityDimensions caja) {
        for (int dy : new int[] {0, 1, -1, 2, -2, -3}) {
            BlockPos b = BlockPos.containing(c).above(dy);
            if (!l.getBlockState(b.below()).getCollisionShape(l, b.below()).isEmpty() && l.noCollision(caja.makeBoundingBox(b.getX() + .5, b.getY() + .01, b.getZ() + .5))) return b;
        }
        return null;
    }
}
