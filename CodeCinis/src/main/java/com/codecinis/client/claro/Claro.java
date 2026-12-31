package com.codecinis.client.claro;

import com.codecinis.CodeCinis;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.client.BookClient;
import com.codecinis.client.BookLine;
import com.codecinis.client.ClientBook;
import com.codecinis.client.story.ClientStory;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.data.PageDef;
import com.codecinis.magic.Spells;
import com.codecinis.net.BookState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que la ayuda sabe: qué hacen los dos conjuros del par, si se puede ahora, qué falta, si salió y qué pista toca. Solo
 * mira; no cambia ninguna regla. Con el libro guardado y las pistas aprendidas casi no trabaja.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Claro {
    /** Cada cuántos ticks se vuelve a mirar si se puede. */
    private static final int CADA = 4;
    /** Seis segundos sin golpes: ya no es pelea. Es lo mismo que espera la marca de apuntar. */
    private static final int CALMA = 120;
    private static final int MANTIENE = 9;
    /** Lo que dura a la vista una pista, y lo que espera para volver a salir. */
    private static final int SE_VE = 160, ESPERA = 500;
    static final int ROJO = 44, RECIEN = 90;

    /** Uno de los dos conjuros del par. */
    static final class Fila {
        int pagina = CodeCinisPlayerData.NO_PAGE;
        /** El nombre de la página completo, para su dibujo, y corto, para su ficha. */
        String dibujo = "", id = "";
        Component nombre = Component.empty();
        String hace = "", boton = "";
        /** Lo que falta, o nulo. {@code apagado}: así no sale. Falso con algo que falta: sale débil. */
        @Nullable String falta, como;
        boolean apagado, sabido;
        long lista;
        int descansa;
        int usos;
    }

    static final Fila IZQUIERDA = new Fila(), DERECHA = new Fila();
    static int ticks;
    private static int pelea = -CALMA, pedido = -1000, cambio = -1000, fallo = -1000, salio = -1000, par = -1, clase = Integer.MIN_VALUE;
    /** Cuándo vuelve a estar lista cada página, en la hora del mundo. Lo dice el servidor al lanzar o al negarse. */
    private static final Map<Integer, Long> LISTA = new HashMap<>();
    private static boolean activo, lleva;

    /** La pista a la vista: su texto con botones y desde cuándo. */
    @Nullable static List<String> pista;
    @Nullable private static Fichas.Boton pistaDe;
    static int pistaDesde, pistaHasta;
    private static final Map<String, Integer> NO_ANTES = new HashMap<>();

    /** Los botones que se están apretando y lo que cada uno podía hacer al apretarlo. */
    private static final String[] MIRADOS = {"R2", "L2", "izquierda", "derecha", "abajo", "panel"};
    private static final int[] BAJO = new int[MIRADOS.length];
    @SuppressWarnings("unchecked")
    private static final List<Fichas.Boton>[] PODIA = new List[MIRADOS.length];

    private Claro() { }

    public static boolean enPelea() { return ticks - pelea <= CALMA; }
    /** El par se acaba de abrir o de cambiar: se lee qué hace aunque ya se sepa. */
    static boolean recien() { return ticks - cambio < RECIEN; }
    static int desdeFallo() { return ticks - fallo; }
    static int desdeSalio() { return ticks - salio; }
    /** Hace poco lanzó algo quien juega: lo que llegue ahora es suyo, y no de otro. */
    static boolean esMio() { return ticks - pedido < 70; }

    /** Mientras una lección habla, las pistas esperan. */
    public static void calla() { pista = null; pistaDe = null; }

    /** Va a lanzar: por el botón o al arrancar una página. */
    public static void pide() { pedido = ticks; }

    // ---------------------------------------------------------------- lo que contesta el servidor

    /** Ese conjuro salió. */
    public static void lanzo(int pagina) {
        if (!Ajustes.ENCENDIDA) return;
        salio = ticks;
        fallo = -1000;
        Spells.page(pagina).ifPresent(p -> {
            espera(pagina, Spells.descansa(p));
            Ajustes.hizo("conjuro." + p.id().getPath());
        });
        mira(Minecraft.getInstance().player);
    }

    /**
     * No salió. {@code porque}: 0 ya debe demasiado, 1 no había a quién o dónde, 2 descansa todavía, y {@code quedan} dice
     * cuántos ticks, 3 la página está rota.
     */
    public static void fallo(int pagina, int porque, int quedan) {
        Minecraft m = Minecraft.getInstance();
        if (!Ajustes.ENCENDIDA || m.player == null) return;
        if (porque == 2) espera(pagina, quedan);
        fallo = ticks;
        mira(m.player);
        if (IZQUIERDA.pagina == pagina && IZQUIERDA.falta == null) IZQUIERDA.falta = porque == 0 ? "Sin Brasa: espera" : porque == 3 ? "Página rota" : pagina == 6 ? "Aquí no hay suelo donde brotar" : pagina == 7 ? "Ningún animal te oyó" : "Aquí no se puede";
        // Un golpe seco y bajo: no se confunde con ningún conjuro que sí salió.
        m.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.DISPENSER_FAIL, porque == 2 ? 1.5F : .8F, porque == 2 ? .35F : .7F));
        if (!Ajustes.linea()) {
            if (IZQUIERDA.falta != null) BookLine.say(Component.literal(IZQUIERDA.falta));
        } else if (IZQUIERDA.como != null && porque == 1 && !enPelea()) {
            di(IZQUIERDA.como, 100);
        }
    }

    private static void espera(int pagina, int cuanto) {
        if (cuanto > 0 && Minecraft.getInstance().level != null) LISTA.put(pagina, Minecraft.getInstance().level.getGameTime() + cuanto);
    }

    // ---------------------------------------------------------------- los dos conjuros del par

    private static void mira(@Nullable LocalPlayer p) {
        if (p == null) return;
        BookState e = ClientBook.state();
        int a = e.openPair(), izq = e.bookmark(a, false), der = e.bookmark(a, true);
        llena(IZQUIERDA, p, e, izq, "L2");
        IZQUIERDA.usos = e.uses(a, false);
        llena(DERECHA, p, e, der, der == CodeCinisPlayerData.NO_PAGE || der == izq ? "" : dondeSale(e, a, der));
        DERECHA.usos = e.uses(a, true);
    }

    /** El botón que deja a esa página a la izquierda, que es la que se lanza: R1 o L1 si es el par de al lado; si no, la rueda. */
    private static String dondeSale(BookState e, int abierto, int pagina) {
        int[] pares = e.usablePairs();
        int en = -1;
        for (int i = 0; i < pares.length; i++) if (pares[i] == abierto) en = i;
        if (en < 0) return "";
        if (e.bookmark(pares[(en + 1) % pares.length], false) == pagina) return "R1";
        if (e.bookmark(pares[Math.floorMod(en - 1, pares.length)], false) == pagina) return "L1";
        for (int x : pares) if (e.bookmark(x, false) == pagina) return "izquierda";
        return "";
    }

    private static void llena(Fila f, LocalPlayer p, BookState e, int pagina, String boton) {
        f.boton = boton;
        if (f.pagina != pagina || f.id.isEmpty()) {
            f.pagina = pagina;
            f.id = f.dibujo = "";
            Spells.page(pagina).ifPresent(d -> {
                f.id = d.id().getPath();
                f.dibujo = d.id().toString();
                f.nombre = Component.translatable("codecinis.page." + f.id);
                f.hace = hace(f.id);
                f.descansa = Spells.descansa(d);
            });
        }
        if (f.id.isEmpty()) return;
        f.sabido = Ajustes.sabe("conjuro." + f.id);
        PageDef d = Spells.page(pagina).orElse(null);
        String[] que = new String[2];
        f.apagado = falta(p, e, pagina, d, que);
        f.falta = que[0];
        f.como = que[1];
        f.lista = LISTA.getOrDefault(pagina, 0L);
    }

    /** Qué hace, en ocho palabras. Sin ficha, el texto de su página. */
    public static String hace(String id) {
        Fichas.Conjuro c = Fichas.conjuro(id);
        if (c != null) return c.hace();
        String s = Vivas.dice("codecinis.page." + id + ".hace");
        return s.isEmpty() ? Vivas.dice("codecinis.page." + id + ".text") : s;
    }

    /** Pone en {@code que} lo que falta y cómo se consigue. Devuelve si así no sale; con poca Brasa sale, pero débil. */
    private static boolean falta(LocalPlayer p, BookState e, int pagina, @Nullable PageDef d, String[] que) {
        long ahora = p.level().getGameTime();
        if (d == null) return true;
        if (e.torn().get(pagina)) {
            que[0] = "Página rota";
            que[1] = "Se arregla en el libro {panel}, con carbón vegetal y tinta";
            return true;
        }
        Fichas.Conjuro c = Fichas.conjuro(d.id().getPath());
        String no = c == null ? null : Condicion.falta(p, c.pide(), c.alcance());
        if (no != null) {
            Fichas.Falta f = Fichas.falta(no);
            que[0] = f == null ? "Aquí no se puede" : f.dice();
            que[1] = f == null || f.como().isEmpty() ? null : f.como();
            return true;
        }
        Vivas.Accion v = c != null ? null : Vivas.conjuro(d.id().getPath());
        if (v != null && v.puede() == 3) {
            que[0] = Vivas.dice(v.clave() + ".falta");
            if (que[0].isEmpty()) que[0] = "Aquí no se puede";
            return true;
        }
        long queda = LISTA.getOrDefault(pagina, 0L) - ahora;
        if (queda > 0 && queda < 20 * 60) {
            que[0] = "Lista en " + (queda + 19) / 20;
            return true;
        }
        if (Spells.gastable(e.emberAt(ahora), ClientStory.archetype(), d) < d.cost()) que[0] = "Falta Brasa";
        return false;
    }

    /** Lo que le falta a esa página ahora, para la rueda. Nulo si está lista. */
    @Nullable
    public static String falta(int pagina) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !Ajustes.ENCENDIDA) return null;
        String[] que = new String[2];
        falta(p, ClientBook.state(), pagina, Spells.page(pagina).orElse(null), que);
        return que[0];
    }

    // ---------------------------------------------------------------- cada tick

    @SubscribeEvent
    public static void alPasarClaro(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance();
        LocalPlayer p = m.player;
        if (e.phase != TickEvent.Phase.END || p == null || !Ajustes.ENCENDIDA || m.isPaused()) return;
        ticks++;
        // Con otro cuerpo los botones hacen otra cosa, y su anillo ya lo dice.
        if (com.codecinis.client.cuerpos.VistaCuerpos.mia() != null) {
            quita();
            return;
        }
        if (p.hurtTime > 0) pelea = ticks;
        if (ticks % 10 == 1) {
            Botones.refresca();
            lleva = CodeCinisItem.isCarriedBy(p);
        }
        boolean antes = activo;
        aprieta(p, antes);
        activo = ClientBook.isActive();
        if (activo && (!antes || ClientBook.state().openPair() != par)) {
            if (antes && par >= 0) hizo(p, "R1", true);
            par = ClientBook.state().openPair();
            cambio = ticks;
            fallo = -1000;
            mira(p);
        } else if (activo && ticks % CADA == 0 && Ajustes.linea()) {
            mira(p);
        }
        if (clase != ClientStory.archetype()) {
            boolean primera = clase == Integer.MIN_VALUE;
            clase = ClientStory.archetype();
            if (!primera && lleva && Ajustes.pistas() && Condicion.falta(p, "sin_clase", 0) != null) di("Clase nueva. {panel} Mira qué puedes hacer", 200);
        }
        if (pista != null && (ticks >= pistaHasta || m.screen != null || pistaDe != null && Mira.dice(pistaDe))) quita();
        if (ticks % CADA == 2 && pista == null && m.screen == null && lleva && Ajustes.pistas() && !(activo && (enPelea() || recien())) && !BookLine.busy()) busca(p);
    }

    /** Los botones de la clase puesta: los de su ficha o los que cuenta la base. */
    static Fichas.Clase suya() {
        Fichas.Clase v = Vivas.clase();
        return v == null ? Fichas.clase(ClientStory.archetype()) : v;
    }

    private static boolean vale(LocalPlayer p, Fichas.Boton b) {
        return b.cuando().startsWith("viva:") ? Vivas.sirve(b) : Condicion.falta(p, b.cuando(), 16) == null;
    }

    /** La primera pista de la clase que sirva ahora y no se sepa. */
    private static void busca(LocalPlayer p) {
        Fichas.Clase c = suya(), t = Fichas.comun();
        if (!busca(p, activo ? c.abierto : c.cerrado) && c != t) busca(p, activo ? t.abierto : t.cerrado);
    }

    private static boolean busca(LocalPlayer p, List<Fichas.Boton> l) {
        for (Fichas.Boton b : l) {
            if (!b.pista() || Ajustes.sabe(b.id()) || ticks < NO_ANTES.getOrDefault(b.id(), 0) || !vale(p, b) || Mira.dice(b)) continue;
            di((b.agachado() ? "{agachado} + " : "") + "{" + b.nombre() + "} " + Botones.dice(b), SE_VE);
            pistaDe = b;
            NO_ANTES.put(b.id(), ticks + SE_VE + ESPERA);
            return true;
        }
        return false;
    }

    /** Una línea corta al centro, con botones dibujados. */
    static void di(String texto, int cuanto) {
        pista = Botones.parte(texto);
        pistaDe = null;
        pistaDesde = ticks;
        pistaHasta = ticks + cuanto;
    }

    private static void quita() {
        pista = null;
        pistaDe = null;
    }

    // ---------------------------------------------------------------- lo que ya hizo

    private static void aprieta(LocalPlayer p, boolean conLibro) {
        for (int i = 0; i < MIRADOS.length; i++) {
            KeyMapping k = Botones.tecla(MIRADOS[i]);
            boolean baja = k != null && k.isDown();
            if (baja && BAJO[i] == 0) PODIA[i] = puede(p, MIRADOS[i], conLibro);
            if (baja && ++BAJO[i] == MANTIENE) anota(PODIA[i], true);
            if (!baja) {
                if (BAJO[i] > 0 && BAJO[i] < MANTIENE) anota(PODIA[i], false);
                BAJO[i] = 0;
            }
        }
    }

    /** Lo que ese botón podía hacer en ese momento y todavía no se sabe. */
    private static List<Fichas.Boton> puede(LocalPlayer p, String nombre, boolean conLibro) {
        Fichas.Clase c = suya(), t = Fichas.comun();
        List<Fichas.Boton> r = List.of();
        for (Fichas.Clase x : c == t ? new Fichas.Clase[] {t} : new Fichas.Clase[] {c, t}) {
            for (Fichas.Boton b : conLibro ? x.abierto : x.cerrado) {
                if (!b.nombre().equals(nombre) || b.agachado() != p.isCrouching() || Ajustes.sabe(b.id()) || !vale(p, b)) continue;
                if (r.isEmpty()) r = new ArrayList<>();
                r.add(b);
            }
        }
        return r;
    }

    private static void anota(@Nullable List<Fichas.Boton> l, boolean mantuvo) {
        if (l == null) return;
        for (Fichas.Boton b : l) if (b.mantiene() == mantuvo) {
            Ajustes.hizo(b.id());
            if (pistaDe != null && pistaDe.id().equals(b.id())) pistaHasta = Math.min(pistaHasta, ticks + 12);
        }
    }

    private static void hizo(LocalPlayer p, String nombre, boolean conLibro) { anota(puede(p, nombre, conLibro), false); }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void alUsarClaro(InputEvent.InteractionKeyMappingTriggered e) {
        if (e.isUseItem() && ClientBook.isActive() && !BookClient.isUsable(Minecraft.getInstance().hitResult)) pide();
    }

    @SubscribeEvent
    public static void alPegarClaro(AttackEntityEvent e) { if (e.getEntity() == Minecraft.getInstance().player) pelea = ticks; }

    @SubscribeEvent
    public static void alSalirClaro(ClientPlayerNetworkEvent.LoggingOut e) {
        LISTA.clear();
        NO_ANTES.clear();
        Marca.olvida();
        quita();
        activo = lleva = false;
        par = -1;
        clase = Integer.MIN_VALUE;
        IZQUIERDA.id = DERECHA.id = "";
    }
}
