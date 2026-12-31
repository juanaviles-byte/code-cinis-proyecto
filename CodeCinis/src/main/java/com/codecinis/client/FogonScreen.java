package com.codecinis.client;

import com.codecinis.client.herreria.Metales;
import com.codecinis.core.herreria.Aleacion;
import com.codecinis.core.herreria.Forjada;
import com.codecinis.core.herreria.Hoja;
import com.codecinis.core.herreria.Martillo;
import com.codecinis.core.herreria.Moldes;
import com.codecinis.herreria.Fogon;
import com.codecinis.herreria.RedHerreria;
import com.codecinis.soberano.Sorpresas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nexo.materia.Materia;
import nexo.materia.Materiales;
import org.lwjgl.glfw.GLFW;

/**
 * El Fogón: elegir el molde y el metal de cada parte, verter, martillar hasta doce golpes y templar. Todo con el mando.
 *
 * <p>Nada de lo que pasa aquí gasta metal: se cobra recién al templar, en el servidor. Antes de eso se puede volver atrás
 * las veces que haga falta. El metal al rojo es materia viva: al verterlo corre con la misma simulación que el resto del
 * mod ({@code nexo.materia}), y al templarlo queda sólido. La forma se rehace solo cuando cae un golpe, nunca por cuadro.
 */
public final class FogonScreen extends Screen implements ArcaneBridge.RoleScreen {
    private enum Paso { MOLDE, VIERTE, MARTILLO, TEMPLE, LISTA }

    private static final int INK = 0xFFE8DCC0, DIM = 0xFF8C8270, EMBER = 0xFFF09A3A, MAL = 0xFFE8323C, FONDO = 0xE014100E, MOLDE = 0xFF2A2622, AGUA = 0xA03F76E4;
    private static final String[] MODOS = {"ancha", "larga", "curva"};
    private static final ItemStack[] ESTACIONES = {new ItemStack(Items.BLAST_FURNACE), new ItemStack(Items.ANVIL), new ItemStack(Items.CAULDRON)};
    /** Cuánto tarda en verterse, y cuántos granos entran por tick. */
    private static final int VIERTE = 52, POR_TICK = 12;
    private static final int CHISPAS = 48;

    private final BlockPos pedestal;
    private int hay;
    private final int[] tengo = new int[Forjada.METALES];
    private Paso paso = Paso.MOLDE;
    private int fila, ticks, pasoTicks, falta;
    private final int[] molde = new int[3], metal = new int[3];
    private Hoja hoja;
    private Martillo martillo;
    private Forjada.Numeros numeros;
    private int cx = 16, cy = 12, modo;
    private String sostenido;
    private int sostenidoTicks;
    private boolean controller;
    // El vertido: la simulación de siempre, con el molde como pared.
    private Materia sim;
    private byte liquido;
    private int vertidos;
    private final int[] px = new int[Moldes.N];
    // Chispas del martillo: lugar, rapidez y vida de cada una.
    private final float[] chispa = new float[CHISPAS * 5];
    private int otra;
    private final int[] ultimos = new int[4];
    private int seguidos;
    // El temple.
    private Forjada lista;
    private boolean primera, rechazo;

    private FogonScreen(BlockPos pedestal, int hay, int hierro, int cobre, int oro) {
        super(Component.translatable("codecinis.fogon"));
        this.pedestal = pedestal;
        pone(hay, hierro, cobre, oro);
        rehace();
    }

    private void pone(int hay, int hierro, int cobre, int oro) {
        this.hay = hay;
        tengo[0] = hierro;
        tengo[1] = cobre;
        tengo[2] = oro;
    }

    /** Llega del servidor: abre el Fogón o, si ya está abierto, pone al día lo que hay cerca y los lingotes. */
    public static void abre(BlockPos pedestal, int hay, int hierro, int cobre, int oro) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FogonScreen f && f.pedestal.equals(pedestal)) f.pone(hay, hierro, cobre, oro);
        else mc.setScreen(new FogonScreen(pedestal, hay, hierro, cobre, oro));
    }

    /** Llega del servidor: el arma quedó hecha, o no se pudo y no se cobró nada. */
    public static void templada(boolean primera, byte[] pieza) {
        if (!(Minecraft.getInstance().screen instanceof FogonScreen f)) return;
        f.lista = pieza.length == 0 ? null : Forjada.lee(pieza);
        f.rechazo = f.lista == null;
        f.primera = primera && Sorpresas.primerTemple() && Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL;
        if (f.lista != null) for (int parte = 0; parte < 3; parte++) f.tengo[f.lista.metal(parte)] -= Forjada.LINGOTES[parte];
    }

    @Override
    protected void init() {
        ArcaneBridge.focus(this);
        controller = ArcaneBridge.controllerLive();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** La forma que dan los moldes elegidos, antes de cualquier golpe. */
    private void rehace() {
        martillo = null;
        hoja = Moldes.llena(Moldes.ARMA, molde[0], molde[1], molde[2], Forjada.GRANOS);
        numeros = Forjada.numeros(hoja, metal, 0);
    }

    /** Los lingotes alcanzan para las tres partes con los metales elegidos. */
    private boolean alcanza() {
        int[] pide = new int[Forjada.METALES];
        for (int parte = 0; parte < 3; parte++) pide[metal[parte]] += Forjada.LINGOTES[parte];
        for (int i = 0; i < pide.length; i++) if (pide[i] > tengo[i]) return false;
        return true;
    }

    // ---------------------------------------------------------------- los pasos

    private void vierte() {
        paso = Paso.VIERTE;
        pasoTicks = vertidos = 0;
        Materiales tabla = new Materiales("material metal liquido color=ff9632,ffc46a,e8781e,ff9632 densidad=3 reparte=4");
        liquido = tabla.de("metal");
        sim = new Materia(Moldes.ANCHO, Moldes.ALTO, tabla);
        sim.abierta = false;
        for (int y = 0; y < Moldes.ALTO; y++) for (int x = 0; x < Moldes.ANCHO; x++) if (!hoja.hay(x, y)) sim.poner(x, y, Materiales.PARED);
        suena(SoundEvents.BUCKET_EMPTY_LAVA, 1, .6F);
    }

    private void martilla() {
        paso = Paso.MARTILLO;
        pasoTicks = seguidos = 0;
        sim = null;
        martillo = new Martillo(molde[0], molde[1], molde[2], Forjada.GRANOS);
        hoja = martillo.hoja();
        cx = 16;
        cy = 12;
    }

    private void golpea() {
        if (!martillo.golpea(cx, cy, modo)) {
            // Fuera de la punta, sin golpes o la cortaría: el metal no cede.
            suena(SoundEvents.ANVIL_LAND, .6F, .25F);
            return;
        }
        hoja = martillo.hoja();
        numeros = Forjada.numeros(hoja, metal, Martillo.TOPE - martillo.quedan());
        suena(SoundEvents.ANVIL_USE, 1.1F + .05F * (Martillo.TOPE - martillo.quedan()), .5F);
        for (int i = 0; i < 8; i++) suelta(cx + .5F, cy + .5F, (i * 2.4F + ticks) % Mth.TWO_PI, .5F + (i % 3) * .2F);
        System.arraycopy(ultimos, 1, ultimos, 0, 3);
        ultimos[3] = ticks;
        if (++seguidos >= 4 && Sorpresas.yunqueConRitmo() && Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
            int a = ultimos[1] - ultimos[0], b = ultimos[2] - ultimos[1], c = ultimos[3] - ultimos[2];
            if (Math.max(a, Math.max(b, c)) - Math.min(a, Math.min(b, c)) <= 2 && a >= 5 && a <= 30) {
                // Cuatro golpes parejos: suena un acorde y las chispas salen en anillo.
                seguidos = 0;
                for (float tono : new float[] {1, 1.26F, 1.5F}) suena(SoundEvents.NOTE_BLOCK_CHIME.value(), tono, .7F);
                for (int i = 0; i < 24; i++) suelta(cx + .5F, cy + .5F, i * Mth.TWO_PI / 24, 1.1F);
            }
        }
    }

    private void deshace() {
        byte[] g = martillo.golpes();
        if (g.length == 0) return;
        Martillo antes = Martillo.desde(molde[0], molde[1], molde[2], Forjada.GRANOS, java.util.Arrays.copyOf(g, g.length - 2));
        if (antes == null) return;
        martillo = antes;
        hoja = martillo.hoja();
        numeros = Forjada.numeros(hoja, metal, Martillo.TOPE - martillo.quedan());
        seguidos = 0;
        suena(SoundEvents.ANVIL_LAND, 1.4F, .15F);
    }

    private void templa() {
        Forjada f = Forjada.de(molde[0], molde[1], molde[2], metal[0], metal[1], metal[2], martillo.golpes());
        if (f == null) return;
        paso = Paso.TEMPLE;
        pasoTicks = 0;
        lista = null;
        rechazo = false;
        RedHerreria.pideTemple(pedestal, f.bytes());
    }

    private void suelta(float x, float y, float hacia, float rapidez) {
        int i = otra++ % CHISPAS * 5;
        chispa[i] = x;
        chispa[i + 1] = y;
        chispa[i + 2] = Mth.cos(hacia) * rapidez;
        chispa[i + 3] = Mth.sin(hacia) * rapidez - .4F;
        chispa[i + 4] = 10;
    }

    private static void suena(SoundEvent s, float tono, float volumen) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, tono, volumen));
    }

    @Override
    public void tick() {
        ticks++;
        pasoTicks++;
        if (ticks % 10 == 0) controller = ArcaneBridge.controllerLive();
        if (falta > 0) falta--;
        for (int i = 0; i < chispa.length; i += 5) {
            if (chispa[i + 4] <= 0) continue;
            chispa[i] += chispa[i + 2];
            chispa[i + 1] += chispa[i + 3];
            chispa[i + 3] += .12F;
            chispa[i + 4]--;
        }
        switch (paso) {
            case VIERTE -> {
                // Entra por lo más alto del molde, como un hilo, y corre sola hacia abajo.
                int arriba = 0;
                while (arriba < Moldes.ALTO && fila(arriba) == 0) arriba++;
                for (int x = 0, n = 0; x < Moldes.ANCHO && n < POR_TICK && vertidos < hoja.granos(); x++) {
                    int en = (x * 7 + ticks * 3) % Moldes.ANCHO;
                    if (hoja.hay(en, arriba) && sim.echar(en, arriba, liquido)) {
                        vertidos++;
                        n++;
                    }
                }
                sim.paso();
                sim.paso();
                if (pasoTicks >= VIERTE) martilla();
            }
            case MARTILLO -> {
                // Con el mando, mantener la cruceta sigue moviendo.
                if (sostenido != null && ++sostenidoTicks > 6 && sostenidoTicks % 2 == 0) mueve(sostenido);
            }
            case TEMPLE -> {
                if (rechazo) {
                    // Algo cambió mientras forjaba. No se cobró nada: vuelve a los moldes, que muestran qué falta.
                    rechazo = false;
                    paso = Paso.MOLDE;
                    falta = 40;
                    rehace();
                    suena(SoundEvents.ANVIL_LAND, .6F, .25F);
                } else if (pasoTicks == 12) {
                    suena(SoundEvents.FIRE_EXTINGUISH, 1, .5F);
                } else if (pasoTicks > 46 && lista != null) {
                    paso = Paso.LISTA;
                    hoja = lista.hoja();
                    numeros = lista.numeros();
                }
            }
            default -> { }
        }
    }

    private int fila(int y) {
        int n = 0;
        for (int x = 0; x < Moldes.ANCHO; x++) if (hoja.hay(x, y)) n++;
        return n;
    }

    private void mueve(String hacia) {
        switch (hacia) {
            case "arriba" -> cy = Math.max(0, cy - 1);
            case "abajo" -> cy = Math.min(30, cy + 1);
            case "izquierda" -> cx = Math.max(0, cx - 1);
            default -> cx = Math.min(Moldes.ANCHO - 1, cx + 1);
        }
    }

    // ---------------------------------------------------------------- los botones

    @Override
    public void pressRole(String role) {
        boolean lado = role.equals("arriba") || role.equals("abajo") || role.equals("izquierda") || role.equals("derecha");
        switch (paso) {
            case MOLDE -> {
                switch (role) {
                    case "arriba" -> fila = Math.floorMod(fila - 1, 6);
                    case "abajo" -> fila = Math.floorMod(fila + 1, 6);
                    case "izquierda", "derecha" -> {
                        int parte = fila / 2, d = role.equals("derecha") ? 1 : -1;
                        if (fila % 2 == 0) molde[parte] = Math.floorMod(molde[parte] + d, parte == 0 ? Forjada.PUNTAS : parte == 1 ? Forjada.CRUCES : Forjada.MANGOS);
                        else metal[parte] = Math.floorMod(metal[parte] + d, Forjada.METALES);
                        rehace();
                    }
                    case "aceptar" -> {
                        if (hay == Fogon.TODO && alcanza()) vierte();
                        else {
                            falta = 40;
                            suena(SoundEvents.ANVIL_LAND, .6F, .25F);
                        }
                    }
                    case "volver", "abrir" -> onClose();
                    default -> { }
                }
            }
            case VIERTE -> {
                if (role.equals("aceptar")) martilla();
                else if (role.equals("volver")) {
                    paso = Paso.MOLDE;
                    rehace();
                }
            }
            case MARTILLO -> {
                if (lado) {
                    mueve(role);
                    sostenido = role;
                    sostenidoTicks = 0;
                    return;
                }
                switch (role) {
                    case "cinta_anterior", "anterior" -> modo = Math.floorMod(modo - 1, 3);
                    case "cinta_siguiente", "siguiente" -> modo = Math.floorMod(modo + 1, 3);
                    case "aceptar" -> golpea();
                    case "secundaria" -> deshace();
                    case "principal" -> templa();
                    case "volver" -> {
                        // Antes de templar se puede volver atrás: no se pierde metal.
                        paso = Paso.MOLDE;
                        rehace();
                    }
                    case "abrir" -> onClose();
                    default -> { }
                }
            }
            case LISTA -> {
                if (role.equals("aceptar") || role.equals("volver") || role.equals("abrir")) onClose();
            }
            default -> { }
        }
    }

    @Override
    public void releaseRole(String role) {
        if (role.equals(sostenido)) sostenido = null;
    }

    @Override
    public void resetRoles() {
        sostenido = null;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        String role = switch (keyCode) {
            case GLFW.GLFW_KEY_Q -> "cinta_anterior";
            case GLFW.GLFW_KEY_E -> "cinta_siguiente";
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba";
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo";
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda";
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha";
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> "aceptar";
            case GLFW.GLFW_KEY_G -> "secundaria";
            case GLFW.GLFW_KEY_O -> "principal";
            case GLFW.GLFW_KEY_BACKSPACE -> "volver";
            default -> null;
        };
        if (role != null) {
            pressRole(role);
            // El teclado repite solo al mantener: no hace falta recordar la tecla.
            sostenido = null;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ---------------------------------------------------------------- el dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, FONDO);
        int lado = Math.max(2, Math.min(5, (height - 54) / Moldes.ALTO));
        int x0 = Math.max(12, width * 30 / 100 - Moldes.ANCHO * lado / 2), y0 = Math.max(24, (height - Moldes.ALTO * lado) / 2);
        g.drawString(font, title, 12, 8, EMBER, false);
        estaciones(g, width - 12 - 3 * 22, 6);
        g.fill(x0 - 4, y0 - 4, x0 + Moldes.ANCHO * lado + 4, y0 + Moldes.ALTO * lado + 4, MOLDE);
        switch (paso) {
            case MOLDE -> pieza(g, x0, y0, lado, 0, false, false);
            case VIERTE -> {
                // Lo que ya corrió dentro del molde. Lo que la simulación no alcanza a llenar se asienta al final.
                sim.pintar(px);
                for (int y = 0; y < Moldes.ALTO; y++) for (int x = 0; x < Moldes.ANCHO; x++) {
                    if (!hoja.hay(x, y)) continue;
                    int c = sim.que(x, y) == liquido ? px[y * Moldes.ANCHO + x] : 0xFF14100E;
                    g.fill(x0 + x * lado, y0 + y * lado, x0 + x * lado + lado, y0 + y * lado + lado, 0xFF000000 | c);
                }
            }
            case MARTILLO -> {
                pieza(g, x0, y0, lado, 0, true, false);
                // La mira del martillo: un marco sobre el punto que va a recibir el golpe.
                int mx = x0 + cx * lado, my = y0 + cy * lado, c = cy <= 30 ? 0xFFFFFFFF : MAL;
                g.fill(mx - lado, my - 1, mx + 2 * lado, my, c);
                g.fill(mx - lado, my + lado, mx + 2 * lado, my + lado + 1, c);
                g.fill(mx - 1, my - lado, mx, my + 2 * lado, c);
                g.fill(mx + lado, my - lado, mx + lado + 1, my + 2 * lado, c);
            }
            case TEMPLE -> {
                // Baja al agua y se enfría desde la punta que entra primero. El vapor sube.
                int baja = Math.round(Mth.clamp(pasoTicks / 30F, 0, 1) * 4 * lado);
                int orilla = y0 + Moldes.ALTO * lado * 2 / 3;
                pieza(g, x0, y0 + baja, lado, orilla, true, true);
                g.fill(x0 - 4, orilla, x0 + Moldes.ANCHO * lado + 4, y0 + Moldes.ALTO * lado + 4, AGUA);
                vapor(g, x0, y0 + baja, lado, orilla);
            }
            case LISTA -> pieza(g, x0, y0, lado, 0, false, false);
        }
        for (int i = 0; i < chispa.length; i += 5) {
            if (chispa[i + 4] <= 0) continue;
            int sx = x0 + Math.round(chispa[i] * lado), sy = y0 + Math.round(chispa[i + 1] * lado);
            g.fill(sx, sy, sx + Math.max(1, lado / 2), sy + Math.max(1, lado / 2), 0xFF000000 | (chispa[i + 4] > 5 ? 0xFFC46A : 0xFF9632));
        }
        panel(g, Math.max(x0 + Moldes.ANCHO * lado + 16, width * 55 / 100), y0);
        g.drawString(font, ayuda(), 12, height - 14, DIM, false);
        super.render(g, mouseX, mouseY, partial);
    }

    /** La pieza, grano por grano: al rojo mientras se trabaja y fría cuando ya es sólida. Bajo la orilla del agua ya se enfrió. */
    private void pieza(GuiGraphics g, int x0, int y0, int lado, int orilla, boolean alRojo, boolean seEnfria) {
        for (int y = 0; y < Moldes.ALTO; y++) for (int x = 0; x < Moldes.ANCHO; x++) {
            if (!hoja.hay(x, y)) continue;
            int py = y0 + y * lado;
            boolean roja = alRojo && !(seEnfria && py + lado > orilla + (46 - pasoTicks) * lado / 6);
            int c = roja ? Metales.alRojo(hoja, metal, x, y, ticks) : Metales.frio(hoja, metal, x, y);
            g.fill(x0 + x * lado, py, x0 + x * lado + lado, py + lado, 0xFF000000 | c);
        }
    }

    /** El vapor del temple. La primera vez que se templa cada punta, por un momento toma su silueta. */
    private void vapor(GuiGraphics g, int x0, int y0, int lado, int orilla) {
        if (pasoTicks < 10) return;
        if (primera && pasoTicks > 18) {
            int sube = (pasoTicks - 18) * lado / 2, velo = Mth.clamp(200 - (pasoTicks - 18) * 7, 0, 200) << 24;
            for (int y = 0; y < Moldes.ALTO; y += 2) for (int x = 0; x < Moldes.ANCHO; x += 2) {
                if (hoja.hay(x, y) && (x + y + pasoTicks) % 3 != 0) g.fill(x0 + x * lado, y0 + y * lado - sube, x0 + x * lado + lado, y0 + y * lado - sube + lado, velo | 0xE8F0F4);
            }
            return;
        }
        for (int i = 0; i < 18; i++) {
            int edad = (pasoTicks * 2 + i * 7) % 40;
            int x = x0 + ((i * 11 + 5) % Moldes.ANCHO) * lado, y = orilla - edad * lado / 2;
            g.fill(x, y, x + lado, y + lado, Mth.clamp(160 - edad * 4, 0, 160) << 24 | 0xE8F0F4);
        }
    }

    /** Lo que hay cerca del Pedestal: alto horno, yunque y caldero con agua. Lo que falta se ve apagado y, si se insiste, en rojo. */
    private void estaciones(GuiGraphics g, int x, int y) {
        for (int i = 0; i < 3; i++) {
            boolean esta = (hay >> i & 1) != 0;
            g.renderItem(ESTACIONES[i], x + i * 22, y);
            if (!esta) g.fill(x + i * 22, y, x + i * 22 + 16, y + 16, falta > 0 && falta / 5 % 2 == 0 ? 0xA0E8323C : 0xC014100E);
        }
    }

    private String palabra(String clave) {
        return Component.translatable("codecinis.fogon." + clave).getString();
    }

    private void panel(GuiGraphics g, int x, int y) {
        int paso16 = 13;
        if (paso == Paso.MOLDE) {
            String[] parte = {"punta", "cruz", "mango"};
            for (int i = 0; i < 6; i++) {
                int p = i / 2;
                boolean elegida = i == fila;
                String texto;
                int color = elegida ? EMBER : INK;
                if (i % 2 == 0) texto = palabra(parte[p]) + ": " + palabra(parte[p] + "." + Moldes.PARTES[Moldes.ARMA][p][molde[p]]);
                else {
                    // Cuántos lingotes pide esa parte y cuántos hay de ese metal.
                    texto = "  " + palabra("metal." + Aleacion.MATERIAL[metal[p]]) + "  " + Forjada.LINGOTES[p] + " / " + tengo[metal[p]];
                    if (!alcanza() && falta > 0 && falta / 5 % 2 == 0) color = MAL;
                    g.fill(x - 8, y + i * paso16 + 1, x - 2, y + i * paso16 + 7, 0xFF000000 | Metales.claro(metal[p]));
                }
                g.drawString(font, elegida ? "◄ " + texto.trim() + " ►" : texto, x, y + i * paso16, color, false);
            }
            y += 6 * paso16 + 8;
        } else if (paso == Paso.MARTILLO) {
            g.drawString(font, palabra("martillo") + ": " + palabra("martillo." + MODOS[modo]), x, y, EMBER, false);
            // Los doce golpes: los que quedan, encendidos.
            for (int i = 0; i < Martillo.TOPE; i++) g.fill(x + i * 7, y + paso16, x + i * 7 + 5, y + paso16 + 5, i < martillo.quedan() ? 0xFFFF9632 : 0xFF3A3028);
            y += 2 * paso16 + 4;
        } else if (paso == Paso.LISTA && lista != null) {
            g.drawString(font, Component.translatable("item.codecinis.arma_forjada." + Moldes.PARTES[Moldes.ARMA][0][lista.punta],
                    Component.translatable("codecinis.metal." + Aleacion.MATERIAL[lista.metal(0)])), x, y, EMBER, false);
            y += paso16 + 4;
        }
        if (numeros == null) return;
        // Los números de la pieza tal como está ahora: cambian con el molde, el metal y cada golpe.
        String[] nombre = {"dano", "rapidez", "alcance"};
        float[] valor = {numeros.dano(), numeros.rapidez(), numeros.alcance()};
        float[] tope = {10.2F, 2.2F, 4};
        for (int i = 0; i < 3; i++) {
            g.drawString(font, palabra(nombre[i]), x, y + i * paso16, DIM, false);
            g.fill(x + 56, y + i * paso16 + 2, x + 56 + 60, y + i * paso16 + 6, 0xFF3A3028);
            g.fill(x + 56, y + i * paso16 + 2, x + 56 + Math.round(60 * Math.min(1, valor[i] / tope[i])), y + i * paso16 + 6, 0xFFE8DCC0);
            g.drawString(font, String.format(java.util.Locale.ROOT, "%.1f", valor[i]), x + 122, y + i * paso16, INK, false);
        }
    }

    /** Los botones del paso en que se está. Con el mando, sus símbolos; con el teclado, sus teclas. */
    private String ayuda() {
        return switch (paso) {
            case MOLDE -> controller ? "✚ elegir y cambiar   ✕ verter   ○ salir" : "flechas elegir y cambiar   Enter verter   Esc salir";
            case VIERTE -> controller ? "✕ seguir   ○ volver" : "Enter seguir   Retroceso volver";
            case MARTILLO -> controller ? "✚ mover   ✕ golpear   L1 R1 martillo   □ deshacer   △ templar   ○ volver"
                    : "flechas mover   Enter golpear   Q E martillo   G deshacer   O templar   Retroceso volver";
            case TEMPLE -> "";
            case LISTA -> controller ? "✕ listo" : "Enter listo";
        };
    }
}
