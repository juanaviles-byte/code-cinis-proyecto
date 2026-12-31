package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/**
 * La vida y la comida con las piezas de la clase, en el lugar y con las cuentas de Minecraft: aqui no cambia cuanta hay. Al pasar de
 * una clase a otra no saltan todas juntas: la pieza que se pierde vuelve con la forma nueva, y lo que falte cambia durante un dia.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Vida {
    private static final int VENENO = 1, MARCHITO = 2, FRIO = 3, EXTRA = 4, DESTELLO = 5, GASTADO = 6, NACE = 7, SENDA = 8, DIA = 24000, RECIEN = 600;
    /** Las clases con piezas dibujadas. Las demas ven las de Minecraft. */
    private static final Map<Integer, Optional<ResourceLocation>> HOJA = new HashMap<>();
    /** De que clase es cada pieza y cuando nacio. Diez corazones, diez comidas. */
    private static final int[] CORAZON = new int[10], COMIDA = new int[10]; private static final long[] NACIO = new long[20];
    private static int mia = -2, tics, vidaAntes, vidaVieja, comidaAntes; private static long cambio, brilla, baja; private static final RandomSource AZAR = RandomSource.create();
    private Vida() { }

    private static ResourceLocation hoja(int clase) {
        return HOJA.computeIfAbsent(clase, c -> { ResourceLocation r = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/gui/vida/" + (c < 0 ? "sin" : String.format(Locale.ROOT, "n%02d", c)) + ".png"); return Minecraft.getInstance().getResourceManager().getResource(r).isPresent() ? Optional.of(r) : Optional.empty(); }).orElse(null);
    }
    static void recarga() { HOJA.clear(); }
    private static boolean puesta() { return Gustos.barra() && mia != -2 && hoja(mia) != null; }

    @SubscribeEvent public static void alTic(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); LocalPlayer p = m.player; if (e.phase != TickEvent.Phase.END || p == null || m.isPaused()) return; tics++; int c = com.codecinis.client.story.ClientStory.archetype();
        int v = Mth.ceil(p.getHealth()), k = p.getFoodData().getFoodLevel();
        if (mia == -2) { if (tics < 60) return; mia = c; Arrays.fill(CORAZON, c); Arrays.fill(COMIDA, c); vidaAntes = vidaVieja = v; comidaAntes = k; }
        if (c != mia) { mia = c; cambio = tics; }
        // Lo que vuelve, vuelve de la clase de ahora.
        for (int i = 0; i < 10; i++) { if (vidaAntes <= i * 2 && v > i * 2) nace(CORAZON, i, 0); if (comidaAntes <= i * 2 && k > i * 2) nace(COMIDA, i, 10); }
        if (tics % 20 == 0) { int van = (int) ((tics - cambio) * 10L / DIA); for (int i = 0; i < 10; i++) { if (i < van) { nace(CORAZON, 9 - i, 0); nace(COMIDA, 9 - i, 10); } } }
        if (v < vidaAntes) { brilla = tics + 20; baja = tics; vidaVieja = Math.max(vidaVieja, vidaAntes); } else if (v > vidaAntes) { brilla = tics + 10; baja = tics; } if (tics - baja > 20) vidaVieja = v; vidaAntes = v; comidaAntes = k;
    }
    private static void nace(int[] de, int i, int mas) { if (de[i] == mia) return; de[i] = mia; NACIO[i + mas] = tics; }
    /** Que aspecto lleva la pieza: gastada si le toca cambiar pronto, apagada recien nacida. */
    private static int aspecto(int[] de, int i, int mas) { if (de[i] != mia) return (tics - cambio) * 10L / DIA >= 8 - i ? GASTADO : 0; return NACIO[i + mas] > 0 && tics - NACIO[i + mas] < RECIEN ? NACE : 0; }

    @SubscribeEvent(priority = EventPriority.LOW) public static void alDibujar(RenderGuiOverlayEvent.Pre e) {
        boolean vida = e.getOverlay() == VanillaGuiOverlay.PLAYER_HEALTH.type(), comida = e.getOverlay() == VanillaGuiOverlay.FOOD_LEVEL.type(); if (!vida && !comida || e.isCanceled()) return;
        Minecraft m = Minecraft.getInstance(); if (!(m.gui instanceof ForgeGui g) || m.options.hideGui || !g.shouldDrawSurvivalElements() || !(m.getCameraEntity() instanceof LocalPlayer p) || !puesta()) return;
        if (comida && p.getVehicle() instanceof net.minecraft.world.entity.LivingEntity) return; e.setCanceled(true); g.setupOverlayRenderState(true, false); int ancho = e.getWindow().getGuiScaledWidth(), alto = e.getWindow().getGuiScaledHeight();
        RenderSystem.enableBlend(); if (vida) corazones(g, e.getGuiGraphics(), p, ancho, alto); else comidas(g, e.getGuiGraphics(), p, ancho, alto); RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.disableBlend();
        // Lo que otros dibujan despues de la vida, los prestados del pulso y otros mods, sigue saliendo.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new RenderGuiOverlayEvent.Post(e.getWindow(), e.getGuiGraphics(), e.getPartialTick(), e.getOverlay()));
    }
    private static void pinta(GuiGraphics g, int de, int x, int y, int col, int fila) { ResourceLocation h = hoja(de); if (h == null) h = hoja(-1); g.blit(h, x, y, col * 9, fila * 9, 9, 9, 64, 96); }
    /** Mas viva mientras mas alto el rango. Nunca tan apagada que parezca vacia. */
    private static void luz(boolean si) { float l = si ? .86F + .035F * Estado.rango(Estado.ahora()) : 1; RenderSystem.setShaderColor(l, l, l, 1); }

    private static void corazones(ForgeGui gui, GuiGraphics g, LocalPlayer p, int ancho, int alto) {
        int v = Mth.ceil(p.getHealth()), max = Mth.ceil(Math.max(p.getMaxHealth(), Math.max(vidaVieja, v))), extra = Mth.ceil(p.getAbsorptionAmount()), filas = Mth.ceil((max + extra) / 20F), paso = Math.max(10 - (filas - 2), 3), x0 = ancho / 2 - 91, y0 = alto - gui.leftHeight;
        gui.leftHeight += filas * paso; if (paso != 10) gui.leftHeight += 10 - paso;
        boolean luce = brilla > tics && (brilla - tics) / 3 % 2 == 1; int salta = p.hasEffect(MobEffects.REGENERATION) ? tics % Mth.ceil(p.getMaxHealth() + 5) : -1; AZAR.setSeed(tics * 312871L);
        int mal = p.hasEffect(MobEffects.POISON) ? VENENO : p.hasEffect(MobEffects.WITHER) ? MARCHITO : p.isFullyFrozen() ? FRIO : 0, son = Mth.ceil(max / 2F), mas = Mth.ceil(extra / 2F); boolean senda = Estado.senda(Estado.ahora());
        for (int i = son + mas - 1; i >= 0; i--) {
            int x = x0 + i % 10 * 8, y = y0 - i / 10 * paso; if (v + extra <= 4) y += AZAR.nextInt(2); if (i < son && i == salta) y -= 2; int de = i < 10 ? CORAZON[i] : mia, a = i < 10 ? aspecto(CORAZON, i, 0) : 0;
            luz(false); pinta(g, de, x, y, 2, luce ? DESTELLO : 0);
            if (i >= son) { int q = extra - (i - son) * 2; luz(true); pinta(g, mia, x, y, q == 1 ? 1 : 0, mal == MARCHITO ? MARCHITO : EXTRA); continue; }
            int h = i * 2; if (luce && h < vidaVieja) pinta(g, de, x, y, h + 1 == vidaVieja ? 1 : 0, DESTELLO); if (h < v) { luz(true); pinta(g, de, x, y, h + 1 == v ? 1 : 0, mal != 0 ? mal : a != 0 ? a : senda ? SENDA : 0); }
        }
    }
    private static void comidas(ForgeGui gui, GuiGraphics g, LocalPlayer p, int ancho, int alto) {
        FoodData f = p.getFoodData(); int n = f.getFoodLevel(), x0 = ancho / 2 + 91, y0 = alto - gui.rightHeight; gui.rightHeight += 10; boolean mal = p.hasEffect(MobEffects.HUNGER); AZAR.setSeed(tics * 312871L);
        for (int i = 0; i < 10; i++) {
            int x = x0 - i * 8 - 9, y = y0; if (f.getSaturationLevel() <= 0 && tics % (n * 3 + 1) == 0) y += AZAR.nextInt(3) - 1; int a = aspecto(COMIDA, i, 10), h = i * 2;
            pinta(g, COMIDA[i], x, y, 5, 0); if (h < n) pinta(g, COMIDA[i], x, y, h + 1 == n ? 4 : 3, mal ? VENENO : a);
        }
    }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { mia = -2; tics = 0; brilla = baja = cambio = 0; Arrays.fill(NACIO, 0); }
}
