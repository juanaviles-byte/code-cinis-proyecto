package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import com.codecinis.client.ClientBook;
import com.codecinis.client.LiveBook;
import com.codecinis.client.story.ClientStory;
import com.codecinis.core.CodeCinisPlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lo que la interfaz cuenta de quien juega, junto en un solo número: si no cambia, no se vuelve a pintar nada. Todo sale de
 * datos que el mod ya guarda. También avisa los hechos que sueltan partículas.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Estado {
    /** Poca vida es menos de tres corazones. */
    private static final float POCA_VIDA = 6;
    private static final int ESPERA_AL_ENTRAR = 100, LATIDO = 5, GASTO = 3;
    static final int DEL_INVENTARIO = 7 | 3 << 3;

    private static int rango, antes = -1, clase = -1, junto, latido, brasa = -1, raros = -1, elegida = -1, dentro;
    /** Cuántas cosas raras había en cada casilla de la barra: así se sabe dónde cayó la nueva. */
    private static final int[] CASILLAS = new int[9];
    private static boolean poca;
    /** Solo para pruebas y capturas: obliga a mostrar ese estado. −1 es lo de verdad. */
    private static int prueba = -1;

    private Estado() { }

    static int rango(int e) { return e & 7; }
    static int apagada(int e) { return e >> 3 & 3; }
    static int deuda(int e) { return e >> 5 & 7; }
    static boolean senda(int e) { return (e >> 8 & 1) != 0; }
    static int vida(int e) { return e >> 9 & 3; }
    static int antes(int e) { return (e >> 11 & 255) - 1; }

    public static int junta(int rango, int apagada, int deuda, boolean senda, int vida, int antes) {
        return rango | apagada << 3 | deuda << 5 | (senda ? 1 << 8 : 0) | vida << 9 | antes + 1 << 11;
    }

    static int ahora() { return prueba >= 0 ? prueba : junto; }
    public static int clase() { return clase; }

    /** Para pruebas y capturas. Negativo vuelve a lo de verdad. */
    public static void prueba(int e) { prueba = e; }

    /** Lo dice el servidor. */
    public static void llega(int r, int a) {
        r = Math.max(0, Math.min(4, r));
        if (dentro > ESPERA_AL_ENTRAR && clase == ClientStory.archetype() && r > rango) Chispas.sube();
        rango = r;
        antes = a;
    }

    @SubscribeEvent
    public static void alTic(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance();
        LocalPlayer p = m.player;
        if (e.phase != TickEvent.Phase.END || p == null || !Gustos.ENCENDIDA || m.isPaused()) return;
        long t = BarraClase.mide ? System.nanoTime() : 0;
        dentro++;
        int c = ClientStory.archetype();
        if (c != clase) { clase = c; if (c >= 0) Gustos.propia(c); }
        // Dejó la clase: el menú tampoco la muestra más. Al entrar se espera a que el servidor diga cuál lleva.
        if (dentro == ESPERA_AL_ENTRAR && c < 0) Gustos.propia(-1);

        var s = ClientBook.state();
        int b = c < 0 ? CodeCinisPlayerData.MAX_EMBER : s.emberAt(p.level().getGameTime());
        if (brasa >= 0 && brasa - b >= GASTO && Gustos.barra()) Chispas.gasta(brasa - b);
        brasa = b;
        int apagada = b >= 30 ? 0 : b >= 20 ? 1 : b >= 10 ? 2 : 3;
        int deuda = c < 0 || s.debt() < 25 ? 0 : Math.min(4, 1 + (s.debt() - 25) / 20);

        boolean ya = p.getHealth() < POCA_VIDA && p.isAlive();
        if (ya && !poca) latido = LATIDO;
        else if (latido > 0) latido--;
        poca = ya;
        junto = junta(c < 0 ? 0 : rango, apagada, deuda, LiveBook.ACTOR.veinBad, ya ? latido > 0 ? 2 : 1 : 0, c < 0 ? -1 : antes);

        int sel = p.getInventory().selected;
        if (elegida >= 0 && sel != elegida && m.screen == null) Chispas.elige(sel);
        elegida = sel;
        if (dentro % 5 == 0) raros(m, p);
        Chispas.tic();
        if (BarraClase.mide) BarraClase.nanosTic += System.nanoTime() - t;
    }

    /** Recogió algo raro: hay más cosas raras que hace un momento y no hay ningún menú abierto. */
    private static void raros(Minecraft m, LocalPlayer p) {
        int n = 0, donde = -1;
        var todo = p.getInventory().items;
        for (int i = 0; i < todo.size(); i++) {
            ItemStack s = todo.get(i);
            int k = s.isEmpty() || s.getRarity() == Rarity.COMMON ? 0 : s.getCount();
            n += k;
            if (i >= 9) continue;
            if (k > CASILLAS[i]) donde = i;
            CASILLAS[i] = k;
        }
        if (raros >= 0 && n > raros && m.screen == null) Chispas.raro(donde);
        raros = n;
    }

    @SubscribeEvent
    public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) {
        rango = dentro = latido = junto = 0;
        antes = clase = brasa = raros = elegida = -1;
        poca = false;
        Chispas.olvida();
        MenuClase.olvida();
    }
}
