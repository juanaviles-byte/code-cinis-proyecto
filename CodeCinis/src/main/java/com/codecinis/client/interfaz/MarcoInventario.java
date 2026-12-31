package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El inventario de quien juega: tapa por fuera y papel por dentro, sobre el de Minecraft y con sus mismas casillas. Solo ese:
 * los demás menús, de Minecraft o de otros mods, no se tocan. El retrato es el de siempre: el papel tiene ahí un hueco.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class MarcoInventario {
    public static long nanos;
    public static int cuadros;

    private MarcoInventario() { }

    @SubscribeEvent
    public static void alDibujar(ContainerScreenEvent.Render.Background e) {
        if (e.getContainerScreen().getClass() != InventoryScreen.class || !Gustos.inventario()) return;
        long t = BarraClase.mide ? System.nanoTime() : 0;
        InventoryScreen s = (InventoryScreen) e.getContainerScreen();
        Hoja h = Hoja.de(Estado.clase());
        if (h == null) return;
        h.inventario(Estado.ahora());
        // Con el libro de recetas abierto, el lomo le taparía el borde: se queda adentro.
        int corte = s.getRecipeBookComponent().isVisible() ? Hoja.IX : 0;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        BarraClase.cuadro(b, e.getGuiGraphics().pose().last().pose(), s.getGuiLeft() - Hoja.IX + corte, s.getGuiTop() - Hoja.IY, Hoja.INV_W - corte, Hoja.INV_H,
                corte, Hoja.INV_Y, false);
        BarraClase.manda(b, h);
        RenderSystem.disableBlend();
        if (BarraClase.mide) { nanos += System.nanoTime() - t; cuadros++; }
    }
}
