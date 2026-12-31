package com.codecinis.client.ingeniero;

import com.codecinis.client.piel.VistaPiel;
import com.codecinis.core.piel.Arma;
import com.codecinis.core.piel.Armadura;
import com.codecinis.ingeniero.Ingeniero.Gesto;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lo que este juego sabe de la piel de cada Ingeniero a la vista. El arma sale del brazo en unos seis ticks: eso lo anima cada cliente. */
public final class VistaIngeniero {
    private static final class Uno {
        int vista;
        float crece, creceAntes;
        Gesto gesto;
        long desde = Long.MIN_VALUE / 2;
    }

    /** Cuántos ticks dura el estirón de la espada, y cuántas veces su largo alcanza la hoja: llega a los cinco bloques. */
    private static final int ESTIRON = 8;
    private static final float HOJA = 4.4F;

    private static final Map<Integer, Uno> DE = new HashMap<>();

    private VistaIngeniero() { }

    public static void recibe(int jugador, int n) {
        Uno era = DE.get(jugador);
        VistaTraje.piel(jugador, era == null ? 0 : era.vista >> 2 & 31, (n & 1) == 0 ? 0 : n >> 2 & 31);
        if ((n & 1) == 0) {
            DE.remove(jugador);
            return;
        }
        Uno u = DE.computeIfAbsent(jugador, k -> new Uno());
        if ((u.vista >> 7 & 15) != (n >> 7 & 15)) u.crece = u.creceAntes = 0;
        u.vista = n;
    }

    static boolean cubre(int id) { Uno u = DE.get(id); return u != null && (u.vista >> 2 & 31) > 0; }

    public static boolean es(Entity p) { return DE.containsKey(p.getId()); }

    /** Tiene la piel puesta. */
    public static boolean cubre(Entity p) {
        Uno u = DE.get(p.getId());
        return u != null && (u.vista >> 2 & 31) > 0;
    }

    /** Tiene un arma en el brazo. */
    public static boolean armado(Entity p) {
        Uno u = DE.get(p.getId());
        return u != null && (u.vista >> 7 & 15) > 0;
    }

    static void hace(int jugador, Gesto g, long ahora) {
        Uno u = DE.get(jugador);
        if (u == null) return;
        u.gesto = g;
        u.desde = ahora;
    }

    static String nombreArma(Entity p) { Arma a = arma(p); return a == null ? "" : a.name().toLowerCase(java.util.Locale.ROOT); }
    static String nombreArmadura(Entity p) { Uno u = DE.get(p.getId()); return u == null ? "" : Armadura.values()[u.vista >> 1 & 1].name().toLowerCase(java.util.Locale.ROOT); }

    /** El arma que lleva en el brazo, o nulo. */
    public static Arma arma(Entity p) {
        Uno u = DE.get(p.getId());
        int n = u == null ? 0 : u.vista >> 7 & 15;
        return n == 0 ? null : Arma.values()[n - 1];
    }

    public static boolean conTaladro(Player p) { return arma(p) == Arma.TALADRO; }

    /** Cuántas veces su largo mide ahora la hoja: uno, salvo mientras se estira. */
    private static float estira(Uno u, float edad) { return u.gesto != Gesto.ESTIRA || edad < 0 || edad > ESTIRON ? 1 : 1 + (HOJA - 1) * net.minecraft.util.Mth.sin(net.minecraft.util.Mth.PI * edad / ESTIRON); }

    public static VistaPiel piel(Player p) {
        Uno u = DE.get(p.getId());
        if (u == null) return VistaPiel.NADA;
        int arma = u.vista >> 7 & 15;
        float parcial = Minecraft.getInstance().getFrameTime(), edad = p.level().getGameTime() - u.desde + parcial;
        // El taladro gira mientras muerde a alguien y mientras el brazo pica.
        boolean gira = arma == Arma.TALADRO.ordinal() + 1 && (p.swinging || u.gesto == Gesto.PERFORA && edad >= 0 && edad < 8);
        return new VistaPiel(Armadura.values()[u.vista >> 1 & 1], (u.vista >> 2 & 31) / 16F, arma == 0 ? null : Arma.values()[arma - 1],
                net.minecraft.util.Mth.lerp(parcial, u.creceAntes, u.crece), (u.vista >> 11 & 1) != 0, estira(u, edad), gira ? (p.tickCount + parcial) * 1.3F : 0);
    }

    // ---------------------------------------------------------------- la piel cubre la armadura de Minecraft

    private static final net.minecraft.world.item.ItemStack[] GUARDADA = new net.minecraft.world.item.ItemStack[4];
    private static Player oculto;
    /** Si a ese jugador se le está dibujando sin su armadura, y cuál es: sus placas van en su lugar. */
    public static boolean escondida(Player p) { return oculto == p; }
    public static net.minecraft.world.item.ItemStack[] guardada() { return GUARDADA; }

    /**
     * Con la piel cubriendo al menos la mitad, la armadura de Minecraft que lleve debajo no se dibuja: la piel la cubre. La
     * armadura sigue puesta y sigue protegiendo. Solo se aparta de la vista mientras se dibuja a ese jugador, y vuelve en
     * cuanto termina.
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void alDibujarConPiel(net.minecraftforge.client.event.RenderPlayerEvent.Pre e) {
        devuelve();
        Player p = e.getEntity();
        Uno u = DE.get(p.getId());
        boolean piel = u != null && (u.vista >> 2 & 31) >= 8, tela = com.codecinis.client.soberano.VistaSoberano.de(p).es() && com.codecinis.client.cuerpos.VistaCuerpos.de(p.getId()) == null;
        if (!piel && !tela) return;
        net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> armadura = p.getInventory().armor;
        boolean lleva = false;
        for (net.minecraft.world.item.ItemStack pieza : armadura) lleva |= !pieza.isEmpty();
        if (!lleva) return;
        // Solo se aparta lo que el traje cubre: las piezas vestidas para esa clase, y el casco bajo la máscara.
        boolean alguna = false;
        for (int i = 0; i < GUARDADA.length; i++) {
            net.minecraft.world.item.ItemStack s = armadura.get(i);
            boolean cubre = !s.isEmpty() && (com.codecinis.armadura.Traje.de(s) == (tela ? 42 : 43) || tela && i == 3);
            GUARDADA[i] = cubre ? s : net.minecraft.world.item.ItemStack.EMPTY;
            if (cubre) { armadura.set(i, net.minecraft.world.item.ItemStack.EMPTY); alguna = true; }
        }
        if (alguna) oculto = p;
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void alTerminarConPiel(net.minecraftforge.client.event.RenderPlayerEvent.Post e) { devuelve(); }

    private static void devuelve() {
        if (oculto == null) return;
        for (int i = 0; i < GUARDADA.length; i++) if (!GUARDADA[i].isEmpty()) oculto.getInventory().armor.set(i, GUARDADA[i]);
        oculto = null;
    }

    @SubscribeEvent
    public static void alPasarVistaIngeniero(TickEvent.ClientTickEvent e) {
        // Por si alguien cortó el dibujo a la mitad: la armadura nunca queda apartada más de un tick.
        devuelve();
        if (e.phase != TickEvent.Phase.END || DE.isEmpty() || Minecraft.getInstance().isPaused()) return;
        for (Uno u : DE.values()) {
            u.creceAntes = u.crece;
            u.crece = (u.vista >> 7 & 15) == 0 ? 0 : Math.min(1, u.crece + 1 / 6F);
        }
    }

    @SubscribeEvent
    public static void alSalirVistaIngeniero(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); }
}
