package com.codecinis.viva;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares;
import com.codecinis.core.viva.Vivo;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.GameEventTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

/**
 * Quién lleva qué clase, y los avisos del mundo a esa clase y a ninguna otra. Sin nadie con una clase viva, cada aviso sale en
 * una comparación. Entrar y salir de una clase pasa siempre por {@link #revisa}.
 */
public final class Vivas {
    /** Apaga la base entera: ninguna de estas clases se puede elegir ni hace nada. Lo guardado queda. */
    public static final boolean ENCENDIDA = true;
    private static final String GUARDADO = "codecinis_vivas";
    /** Lo que puede pedir el cliente. El orden viaja por la red. */
    public enum Accion { GOLPE, ESPECIAL, SOSTIENE, SUELTA, USA, CAMBIA, ORDENA }
    /** Esperas de {@link Portador#lista} que usa la base; de 0 a 9 son de la clase. */
    static final int E_ESPECIAL = 10, E_NADA = 11, E_CONJURO = 12, E_DICE = 14;

    private static final Map<Integer, ClaseViva> CLASES = new HashMap<>();
    private static final Map<UUID, Portador> DE = new HashMap<>();
    /** Los mismos, para recorrerlos sin crear nada. */
    private static Portador[] todos = new Portador[0];

    private Vivas() { }

    // ---------------------------------------------------------------- qué clases hay

    /** Una sola línea en el constructor del mod. */
    public static void conecta(IEventBus modBus) {
        for (Lista l : Lista.values()) {
            try {
                Class<?> c = Class.forName("com.codecinis.viva.clases." + l.junto());
                suma((ClaseViva) c.getDeclaredConstructor().newInstance(), modBus);
            } catch (ClassNotFoundException e) {
                // Todavía no está hecha.
            } catch (ReflectiveOperationException | RuntimeException e) {
                LogUtils.getLogger().error("Code Cinis: la clase {} no se pudo cargar", l.titulo, e);
            }
        }
        RedViva.registra();
        MinecraftForge.EVENT_BUS.register(Vivas.class);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.viva.ConectaViva.conecta(modBus));
    }

    /** Solo para {@link #conecta} y las pruebas. */
    public static void suma(ClaseViva c, IEventBus modBus) {
        c.registra(modBus);
        CLASES.put(c.numero, c);
        Conjuro[] k = c.suyos();
        for (int i = 0; i < k.length; i++) com.codecinis.magic.ConjurosVivos.suma(c, k[i], i);
    }

    /** La clase con ese número, si existe y está encendida. */
    @Nullable
    public static ClaseViva clase(int numero) {
        ClaseViva c = ENCENDIDA ? CLASES.get(numero) : null;
        return c != null && c.encendida() ? c : null;
    }

    /** Ese número es de una clase de esta base, exista ya o no. */
    public static boolean deBase(int numero) { return Lista.de(numero) != null || CLASES.containsKey(numero); }

    public static int pilares(int numero) { return Lista.de(numero) == null ? 0 : Lista.de(numero).pilares; }

    /** Las que se pueden elegir, en orden. */
    public static List<Lista> elegibles() {
        List<Lista> l = new ArrayList<>();
        for (Lista x : Lista.values()) if (clase(x.numero) != null) l.add(x);
        return l;
    }

    /** Quién es ese jugador, o nulo si no lleva una clase viva. */
    @Nullable
    public static Portador de(ServerPlayer p) { return todos.length == 0 ? null : DE.get(p.getUUID()); }

    // ---------------------------------------------------------------- entrar y salir

    /** Mira qué clase lleva y se pone al día. Se puede llamar las veces que sea. */
    public static void revisa(ServerPlayer p) {
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null);
        ClaseViva c = d == null ? null : clase(d.archetype());
        Portador j = DE.get(p.getUUID());
        if (j != null && j.clase == c) {
            j.p = p;
            return;
        }
        if (j != null) saca(j, d);
        if (c == null) return;
        j = new Portador(p, c, Vivo.lee(guardado(p).getByteArray(c.nombre)), Lugares.lee(guardado(p).getByteArray(c.nombre + ".lugares")));
        DE.put(p.getUUID(), j);
        todos = DE.values().toArray(new Portador[0]);
        // Quien ya era de la clase puede venir con un rango mayor: nunca se le baja.
        if (d.tier() < j.vivo.rango()) d.setTier(j.vivo.rango());
        cose(j, d);
        ubica(j);
        c.entra(j);
        alDia(j);
    }

    private static void saca(Portador j, @Nullable CodeCinisPlayerData d) {
        termina(j);
        if (d != null) descose(j, d);
        RedViva.vista(j, true);
    }

    /** Deja de atenderlo. Lo suyo queda guardado en el jugador. */
    private static void termina(Portador j) {
        Oficio.deja(j);
        j.olvidaTareas();
        try {
            j.clase.sale(j);
        } finally {
            guarda(j);
            DE.remove(j.p.getUUID());
            todos = DE.values().toArray(new Portador[0]);
        }
    }

    private static CompoundTag guardado(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        if (!t.contains(Player.PERSISTED_NBT_TAG)) t.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        t = t.getCompound(Player.PERSISTED_NBT_TAG);
        if (!t.contains(GUARDADO)) t.put(GUARDADO, new CompoundTag());
        return t.getCompound(GUARDADO);
    }

    private static void guarda(Portador j) {
        guardado(j.p).putByteArray(j.clase.nombre, j.vivo.escribe());
        if (!j.lugares.vacio()) guardado(j.p).putByteArray(j.clase.nombre + ".lugares", j.lugares.escribe());
        else guardado(j.p).remove(j.clase.nombre + ".lugares");
    }

    static CompoundTag aparte(Portador j) {
        CompoundTag t = guardado(j.p);
        String k = j.clase.nombre + ".aparte";
        if (!t.contains(k)) t.put(k, new CompoundTag());
        return t.getCompound(k);
    }

    /** Después de cada cosa: guarda si cambió y avisa a quienes lo ven si se nota. */
    static void alDia(Portador j) {
        if (j.vivo.sucio() | j.lugares.sucio()) guarda(j);
        RedViva.vista(j, false);
    }

    static void crecio(Portador j) {
        int r = j.vivo.rango();
        j.p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { if (d.tier() < r) d.setTier(r); });
        if (!com.codecinis.sonido.Momentos.rango(j, r)) j.suena(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .8F + .15F * r);
        j.di("codecinis.viva.crece." + r);
        com.codecinis.book.BookSync.send(j.p);
        j.clase.crece(j, r);
    }

    // ---------------------------------------------------------------- sus dos páginas

    static int pagina(ClaseViva c, int cual) { return 800 + 2 * c.numero + cual; }

    /** Sus dos conjuros quedan en los dos primeros pares, en los dos órdenes; los que había se corren. */
    private static void cose(Portador j, CodeCinisPlayerData d) {
        if (j.clase.suyos().length != 2) return;
        CodeCinisColecciones todas = CodeCinisColecciones.get(j.p.server);
        CodeCinisColecciones.Entry libro = todas.of(j.p.getUUID());
        int a = pagina(j.clase, 0), b = pagina(j.clase, 1);
        if (!(libro.sew(a) | libro.sew(b))) return;
        todas.setDirty();
        for (int par = CodeCinisPlayerData.BOOKMARK_PAIRS - 1; par >= 2; par--) {
            d.setBookmark(par, false, d.bookmark(par - 2, false));
            d.setBookmark(par, true, d.bookmark(par - 2, true));
        }
        d.setBookmark(0, false, a);
        d.setBookmark(0, true, b);
        d.setBookmark(1, false, b);
        d.setBookmark(1, true, a);
        d.setOpenPair(0);
    }

    private static void descose(Portador j, CodeCinisPlayerData d) {
        if (j.clase.suyos().length != 2) return;
        CodeCinisColecciones todas = CodeCinisColecciones.get(j.p.server);
        CodeCinisColecciones.Entry libro = todas.of(j.p.getUUID());
        int a = pagina(j.clase, 0), b = pagina(j.clase, 1);
        if (libro.unsew(a) | libro.unsew(b)) todas.setDirty();
        for (int par = 0; par < CodeCinisPlayerData.BOOKMARK_PAIRS; par++) {
            for (boolean der : new boolean[] {false, true}) if (d.bookmark(par, der) == a || d.bookmark(par, der) == b) d.setBookmark(par, der, CodeCinisPlayerData.NO_PAGE);
        }
    }

    // ---------------------------------------------------------------- los botones

    /** Lo que llega de un botón. Las pruebas lo llaman igual que la red. */
    public static void pide(ServerPlayer p, Accion a) {
        Portador j = de(p);
        if (j == null || !p.isAlive() || p.isSpectator()) return;
        long t = j.ahora();
        boolean hizo = true;
        switch (a) {
            case GOLPE -> {
                j.aprieta = t;
                j.mantiene = false;
                if (j.trabajo != null) {
                    // En su oficio, el toque es del oficio; si el paso no es de golpear, puede ser el comienzo de mantener.
                    j.brazo();
                    if (Oficio.esDeLaClase(j)) j.clase.enOficio(j, 0, 0);
                    else Oficio.golpea(j);
                    alDia(j);
                    return;
                }
                if (t < j.golpe) return;
                j.golpe = t + (int) j.n("cada", 12);
                j.brazo();
                hizo = com.codecinis.sonido.Momentos.de(j, "golpe", () -> j.clase.golpe(j));
            }
            case ESPECIAL -> {
                if (j.trabajo != null || j.mantiene || j.aprieta == 0) return;
                j.mantiene = true;
                hizo = j.falta(E_ESPECIAL) == 0 && com.codecinis.sonido.Momentos.de(j, "especial", () -> j.clase.especial(j));
                j.salio = hizo;
                if (hizo) j.lista(E_ESPECIAL, (int) j.n("descansa", 60));
            }
            case SOSTIENE -> {
                if (j.trabajo == null && j.mantiene && j.salio) j.clase.sostiene(j, aguanto(j, t));
            }
            case SUELTA -> {
                int van = aguanto(j, t);
                // Solo suelta lo que empezó: si el especial descansaba o no se pudo, no hay nada que soltar.
                boolean mantenia = j.mantiene && j.salio;
                j.mantiene = j.salio = false;
                j.aprieta = 0;
                if (j.trabajo != null) hizo = (Oficio.esDeLaClase(j) ? j.clase.enOficio(j, 1, van) : Oficio.suelta(j, van)) | van < 9;
                else if (mantenia) j.clase.suelta(j, van);
            }
            case USA -> hizo = usa(j);
            case CAMBIA -> {
                hizo = j.clase.cambia(j);
                if (hizo && !com.codecinis.sonido.Momentos.suyo(j, "cambia")) j.suena(SoundEvents.UI_BUTTON_CLICK.value(), .3F, 1.4F + .1F * j.vivo.modo());
            }
            case ORDENA -> {
                hizo = j.clase.ordena(j);
                if (hizo) com.codecinis.sonido.Sonidos.solo(j.p, "barra.ordena");
            }
        }
        if (!hizo) nada(j, a == Accion.ESPECIAL ? Boton.ESPECIAL : a == Accion.USA ? Boton.L2 : null);
        alDia(j);
    }

    private static int aguanto(Portador j, long t) { return j.aprieta == 0 ? 0 : (int) Math.min(1200, t - j.aprieta); }

    /** Si con eso en la mano empezaría algo de su oficio. En los dos lados: lo pregunta el botón antes de quitarle L2 a Minecraft. */
    public static boolean empiezaOficio(ClaseViva c, int modo, net.minecraft.world.item.ItemStack mano) { return Oficio.cual(c, modo, mano) != null; }

    private static boolean usa(Portador j) {
        if (j.trabajo != null && Oficio.esDeLaClase(j)) {
            j.brazo();
            return j.clase.enOficio(j, 2, 0);
        }
        HitResult h = j.mira(16);
        // Con algo a medias manda el taller: un animal o un amigo que se cruza no le quita la mano. Un enemigo, sí.
        if (j.trabajo != null && h instanceof EntityHitResult e && !j.enemigo(e.getEntity()) && j.p.pick(5, 1, false) instanceof BlockHitResult b && b.getBlockPos().equals(j.taller)) h = b;
        double lejos = h.getLocation().distanceToSqr(j.p.getEyePosition());
        if (h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK && lejos <= 25) {
            BlockState s = j.p.level().getBlockState(b.getBlockPos());
            boolean toca = j.trabajo != null && j.trabajo.ahora().gesto == com.codecinis.core.viva.Receta.Gesto.TOCA;
            if (j.trabajo != null ? toca || b.getBlockPos().equals(j.taller) : j.p.isShiftKeyDown() && j.clase.taller(s)) {
                if (Oficio.usa(j, b.getBlockPos()) || j.trabajo != null) return true;
            }
            j.brazo();
            j.avisa(Hecho.TOCA, 1, s);
            return j.clase.alBloque(j, b.getBlockPos(), s, b.getDirection());
        }
        j.brazo();
        if (h instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity q) {
            if (j.enemigo(q)) return com.codecinis.sonido.Momentos.de(j, "l2", () -> j.clase.alEnemigo(j, q));
            if (lejos <= 25) return j.clase.alAliado(j, q);
        }
        LivingEntity q = j.enemigoEnMira(16);
        return q != null ? com.codecinis.sonido.Momentos.de(j, "l2", () -> j.clase.alEnemigo(j, q)) : j.clase.alAire(j);
    }

    /** No se pudo: gesto del brazo y un sonido seco. Como mucho tres por segundo. */
    static void nada(Portador j, @Nullable Boton b) {
        if (b != null && j.lista(E_DICE, 40)) dice(j, b);
        if (!j.lista(E_NADA, 7)) return;
        j.brazo();
        com.codecinis.sonido.Momentos.falta(j, b, b == null ? null : puede(j, b, queMira(j)));
    }

    /** Un conjuro propio no pudo salir: también contesta. */
    public static void noSalio(Portador j, int cual) { nada(j, cual == 0 ? Boton.CONJURO_A : Boton.CONJURO_B); }

    /** Un conjuro propio salió: empieza su espera, para poder contarla en pantalla. */
    public static void salio(Portador j, int cual, int descansa) { 
        if (descansa <= 0) return;
        j.lista(E_CONJURO + cual, descansa);
        j.despues(descansa, () -> com.codecinis.sonido.Sonidos.solo(j.p, "conjuro.listo"));
    }

    private static void dice(Portador j, Boton b) {
        Boton.Mira m = queMira(j);
        switch (puede(j, b, m)) {
            case ESPERA -> j.di("codecinis.viva.falta.espera");
            case BRASA -> j.di("codecinis.viva.falta.brasa");
            default -> j.di(b.clave(j.clase, m) + ".falta");
        }
    }

    // ---------------------------------------------------------------- ¿puedo ahora?

    /** Lo mismo que hará L2: enemigo, aliado, bloque o aire. */
    private static Boton.Mira queMira(Portador j) {
        HitResult h = j.mira(16);
        double lejos = h.getLocation().distanceToSqr(j.p.getEyePosition());
        if (h instanceof BlockHitResult && h.getType() == HitResult.Type.BLOCK && lejos <= 25) return Boton.Mira.BLOQUE;
        if (h instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity q) {
            if (j.enemigo(q)) return Boton.Mira.ENEMIGO;
            if (lejos <= 25) return Boton.Mira.ALIADO;
        }
        return j.enemigoEnMira(16) != null ? Boton.Mira.ENEMIGO : Boton.Mira.AIRE;
    }

    private static Boton.Puede puede(Portador j, Boton b, Boton.Mira m) {
        switch (b) {
            case ESPECIAL -> { if (j.falta(E_ESPECIAL) > 0) return Boton.Puede.ESPERA; }
            case OFICIO -> {
                if (j.trabajo != null) return Boton.Puede.SI;
                if (m != Boton.Mira.BLOQUE || !(j.p.pick(5, 1, false) instanceof BlockHitResult h) || !j.clase.taller(j.p.level().getBlockState(h.getBlockPos()))
                        || Oficio.cual(j, j.p.getMainHandItem()) == null) return Boton.Puede.FALTA;
            }
            case CONJURO_A, CONJURO_B -> {
                int i = b.ordinal() - Boton.CONJURO_A.ordinal();
                if (i >= j.clase.suyos().length) return Boton.Puede.FALTA;
                if (j.falta(E_CONJURO + i) > 0) return Boton.Puede.ESPERA;
                CodeCinisPlayerData d = j.p.getCapability(PlayerDataEvents.DATA).orElse(null);
                int cuesta = com.codecinis.magic.Spells.page(pagina(j.clase, i)).map(com.codecinis.core.data.PageDef::cost).orElse(0);
                if (d != null && d.emberAt(j.p.level().getGameTime()) < cuesta) return Boton.Puede.BRASA;
            }
            default -> { }
        }
        return j.clase.puede(j, b, m) ? Boton.Puede.SI : Boton.Puede.FALTA;
    }

    private static final Boton[] BOTONES = Boton.values();

    /** Todo junto, en un número. Las pruebas lo leen con {@link Boton#puede(int)}. */
    public static int puede(Portador j) {
        Boton.Mira m = queMira(j);
        Boton.Puede[] p = new Boton.Puede[BOTONES.length];
        for (int i = 0; i < p.length; i++) p[i] = puede(j, BOTONES[i], m);
        return Boton.junta(p, m);
    }

    // ---------------------------------------------------------------- el reloj

    @SubscribeEvent
    public static void alPasar(TickEvent.ServerTickEvent e) {
        if (todos.length == 0 || e.phase != TickEvent.Phase.END) return;
        long t = e.getServer().overworld().getGameTime();
        for (Portador j : todos) {
            j.tick();
            if ((t + j.p.getId()) % 5 == 0 && j.p.isAlive()) RedViva.puede(j, puede(j));
            if ((t + j.p.getId()) % 20 == 0) segundo(j);
        }
    }

    private static void segundo(Portador j) {
        ServerPlayer p = j.p;
        if (p.isRemoved() || !p.isAlive()) return;
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (d == null || clase(d.archetype()) != j.clase) {
            revisa(p);
            return;
        }
        if (j.trabajo != null) Oficio.revisa(j);
        int animo = j.vivo.animo();
        j.vivo.segundo(j.clase.reglas());
        if (animo != 3 && j.vivo.animo() == 3) com.codecinis.sonido.Momentos.aviso(j, "pide");
        mira(j);
        j.clase.segundo(j);
        if (j.vivo.decide(p.getRandom().nextInt(100))) j.clase.decide(j);
        alDia(j);
    }

    private static void ubica(Portador j) {
        j.x = j.p.getX();
        j.y = j.p.getY();
        j.z = j.p.getZ();
        j.corre = j.quieto = 0;
        j.mundo = j.p.level().dimension();
        j.bioma = null;
        j.clima = -1;
    }

    /** Lo que Minecraft no avisa y hay que mirar: bioma, hora, lluvia, si corre o está quieto. */
    private static void mira(Portador j) {
        ServerPlayer p = j.p;
        if (j.trabajo != null) Oficio.camina(j, Math.min(12, Math.hypot(p.getX() - j.x, p.getZ() - j.z)));
        boolean movio = Math.abs(p.getX() - j.x) + Math.abs(p.getY() - j.y) + Math.abs(p.getZ() - j.z) > .1;
        j.x = p.getX();
        j.y = p.getY();
        j.z = p.getZ();
        j.quieto = movio ? 0 : j.quieto + 1;
        j.corre = p.isSprinting() ? j.corre + 1 : 0;
        if (j.quieto >= 3) j.avisa(Hecho.QUIETO, j.quieto, null);
        if (j.corre > 0) j.avisa(Hecho.CORRE, j.corre, null);
        if (j.clase.reglas().quiere(Hecho.BIOMA)) {
            Object b = p.level().getBiome(p.blockPosition()).unwrapKey().orElse(null);
            if (j.bioma != null && b != null && !b.equals(j.bioma)) j.avisa(Hecho.BIOMA, 1, ((net.minecraft.resources.ResourceKey<?>) b).location());
            if (b != null) j.bioma = b;
        }
        int c = (p.level().isNight() ? 1 : 0) | (p.level().isRaining() ? 2 : 0);
        if (j.clima >= 0 && c != j.clima) {
            if ((c & 1) != (j.clima & 1)) j.avisa((c & 1) != 0 ? Hecho.ANOCHECE : Hecho.AMANECE, 1, null);
            if ((c & 2) != (j.clima & 2)) j.avisa((c & 2) != 0 ? Hecho.LLUEVE : Hecho.ESCAMPA, 1, null);
        }
        j.clima = c;
    }

    // ---------------------------------------------------------------- los avisos del mundo

    private static Portador quien(@Nullable Object o) { return o instanceof ServerPlayer p ? DE.get(p.getUUID()) : null; }

    @SubscribeEvent
    public static void alHerir(LivingHurtEvent e) {
        if (todos.length != 0 && e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p) e.setAmount(Estados.alHerir(p, e.getEntity(), e.getAmount()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alGolpear(LivingDamageEvent e) {
        if (todos.length == 0 || e.getAmount() <= 0) return;
        int n = Math.max(1, Math.round(e.getAmount()));
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.RECIBE, n, e.getSource().getEntity());
        j = quien(e.getSource().getEntity());
        if (j != null && j.enemigo(e.getEntity())) j.avisa(Hecho.GOLPEA, n, e.getEntity());
    }

    @SubscribeEvent
    public static void alParar(ShieldBlockEvent e) {
        if (todos.length == 0) return;
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.BLOQUEA, Math.round(e.getBlockedDamage()), e.getDamageSource().getEntity());
    }

    /** Antes que nadie: si una clase lo levanta, no murió y nadie más se entera. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void antesDeMorir(LivingDeathEvent e) {
        LivingEntity q = e.getEntity();
        if (todos.length == 0 || q.level().isClientSide || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        for (Portador j : todos) {
            if (j.p == q || !j.p.isAlive() || j.p.level() != q.level() || j.p.distanceToSqr(q) > 576 || !j.clase.salva(j, q)) continue;
            e.setCanceled(true);
            return;
        }
    }

    @SubscribeEvent
    public static void alQuebrarse(net.minecraftforge.event.entity.player.PlayerDestroyItemEvent e) {
        if (todos.length == 0 || !e.getOriginal().isDamageableItem()) return;
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.QUIEBRA, 1, e.getOriginal().copy());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alMorir(LivingDeathEvent e) {
        if (todos.length == 0) return;
        Portador j = quien(e.getEntity());
        if (j != null) {
            Oficio.deja(j);
            j.olvidaTareas();
            j.avisa(Hecho.MUERE, 1, e.getSource().getEntity());
        }
        j = quien(e.getSource().getEntity());
        // Ya está muerto: «enemigo» no sirve aquí. Basta con que no sea un jugador ni una mascota.
        if (j != null && e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) j.avisa(Hecho.VENCE, 1, e.getEntity());
    }

    @SubscribeEvent
    public static void alCaer(LivingFallEvent e) {
        if (todos.length == 0 || e.getDistance() <= 3) return;
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.CAE, (int) e.getDistance(), null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alSanar(LivingHealEvent e) {
        if (todos.length == 0) return;
        Portador j = quien(e.getEntity());
        if (j != null && j.p.getHealth() < j.p.getMaxHealth()) j.avisa(Hecho.CURA, Math.max(1, Math.round(e.getAmount())), j.p);
    }

    @SubscribeEvent
    public static void alComer(LivingEntityUseItemEvent.Finish e) {
        if (todos.length == 0 || !e.getItem().isEdible()) return;
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.COME, 1, e.getItem());
    }

    @SubscribeEvent
    public static void alDespertar(PlayerWakeUpEvent e) {
        // Los dos en falso: despertó porque amaneció, no porque se levantó antes.
        if (todos.length == 0 || e.wakeImmediately() || e.updateLevel()) return;
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.DUERME, 1, null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alRomper(BlockEvent.BreakEvent e) {
        if (todos.length == 0) return;
        Portador j = quien(e.getPlayer());
        if (j != null) j.avisa(Hecho.ROMPE, 1, e.getState());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alPoner(BlockEvent.EntityPlaceEvent e) {
        if (todos.length == 0) return;
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.PONE, 1, e.getPlacedBlock());
    }

    @SubscribeEvent
    public static void alSonar(VanillaGameEvent e) {
        if (todos.length == 0) return;
        for (Portador j : todos) {
            if (!j.clase.reglas().quiere(Hecho.RUIDO) || j.p.level() != e.getLevel()) continue;
            long t = j.ahora();
            if (t < j.ruido || j.p.distanceToSqr(e.getEventPosition()) > 256 || !e.getVanillaEvent().is(GameEventTags.VIBRATIONS)) continue;
            net.minecraft.world.entity.Entity q = e.getCause();
            if (q != null && q.isSteppingCarefully() && e.getVanillaEvent().is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING)) continue;
            j.ruido = t + 10;
            j.avisa(Hecho.RUIDO, 1, q);
        }
    }

    // ---------------------------------------------------------------- entrar, renacer, mudarse y salir

    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (DE.remove(p.getUUID()) != null) todos = DE.values().toArray(new Portador[0]);
        revisa(p);
    }

    @SubscribeEvent
    public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) {
        Portador j = quien(e.getEntity());
        if (j != null) termina(j);
    }

    @SubscribeEvent
    public static void alRenacer(PlayerEvent.PlayerRespawnEvent e) { muda(e.getEntity()); }

    @SubscribeEvent
    public static void alMudar(PlayerEvent.PlayerChangedDimensionEvent e) {
        muda(e.getEntity());
        Portador j = quien(e.getEntity());
        if (j != null) j.avisa(Hecho.MUNDO, 1, null);
    }

    private static void muda(Player quien) {
        Portador j = quien(quien);
        if (j == null) return;
        j.p = (ServerPlayer) quien;
        Oficio.deja(j);
        j.olvidaTareas();
        j.mantiene = j.salio = false;
        j.aprieta = 0;
        ubica(j);
        guarda(j);
        j.clase.muda(j);
        j.vista = -1;
        j.puede = -1;
        alDia(j);
    }

    @SubscribeEvent
    public static void alVer(PlayerEvent.StartTracking e) {
        if (todos.length == 0) return;
        Portador j = quien(e.getTarget());
        if (j != null && e.getEntity() instanceof ServerPlayer p) RedViva.vistaPara(j, p);
    }

    /** La memoria no pasa al próximo mundo. */
    @SubscribeEvent
    public static void alCerrar(ServerStoppedEvent e) {
        DE.clear();
        todos = new Portador[0];
        Estados.olvida();
    }
}
