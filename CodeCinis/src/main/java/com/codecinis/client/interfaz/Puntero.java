package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El puntero con el signo de la clase. El punto del centro no se mueve nunca: es donde se apunta. Lo que lo rodea se cierra sobre un
 * enemigo, se pone verde sobre lo que se usa y se vuelve una carta cuando lo mirado se puede atrapar.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Puntero {
    private static final ResourceLocation ICONOS = new ResourceLocation("textures/gui/icons.png"); private static final Map<Integer, Optional<ResourceLocation>> HOJA = new HashMap<>();
    private Puntero() { }
    static void recarga() { HOJA.clear(); }
    private static ResourceLocation hoja(int c) { return HOJA.computeIfAbsent(c, n -> { ResourceLocation r = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, String.format(Locale.ROOT, "textures/gui/mira/n%02d.png", n)); return n >= 0 && Minecraft.getInstance().getResourceManager().getResource(r).isPresent() ? Optional.of(r) : Optional.empty(); }).orElse(null); }

    /** 0 quieto, 1 enemigo, 2 se puede usar, 3 se puede atrapar. */
    private static int que(Minecraft m, LocalPlayer p) {
        HitResult h = m.hitResult; if (h instanceof EntityHitResult x && x.getEntity() instanceof LivingEntity q) { if (com.codecinis.mas.Cartas.alAlcance(p, q)) return 3; return com.codecinis.client.claro.Condicion.enemigo(q) ? 1 : 2; }
        LivingEntity lejos = com.codecinis.client.claro.Condicion.apuntado(p, 16); if (lejos != null && com.codecinis.client.claro.Condicion.enemigo(lejos)) return 1;
        return h instanceof BlockHitResult && h.getType() == HitResult.Type.BLOCK && com.codecinis.client.BookClient.isUsable(h) ? 2 : 0;
    }

    @SubscribeEvent public static void alDibujar(RenderGuiOverlayEvent.Pre e) {
        if (e.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type() || !Gustos.barra()) return; Minecraft m = Minecraft.getInstance(); LocalPlayer p = m.player; Options o = m.options;
        if (p == null || o.hideGui || !o.getCameraType().isFirstPerson() || m.gameMode == null || m.gameMode.getPlayerMode() == GameType.SPECTATOR || o.renderDebug && !p.isReducedDebugInfo() && !o.reducedDebugInfo().get()) return; ResourceLocation r = hoja(Estado.clase()); if (r == null) return;
        e.setCanceled(true); ((ForgeGui) m.gui).setupOverlayRenderState(true, false); GuiGraphics g = e.getGuiGraphics(); int x = (e.getWindow().getGuiScaledWidth() - 15) / 2, y = (e.getWindow().getGuiScaledHeight() - 15) / 2;
        RenderSystem.enableBlend(); g.blit(r, x, y, que(m, p) * 16, 0, 15, 15, 64, 16);
        if (o.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR) {
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO); float f = p.getAttackStrengthScale(0); int j = y + 7 - 7 + 18, k = x - 1;
            if (m.crosshairPickEntity instanceof LivingEntity q && f >= 1 && p.getCurrentItemAttackStrengthDelay() > 5 && q.isAlive()) g.blit(ICONOS, k, j, 68, 94, 16, 16); else if (f < 1) { g.blit(ICONOS, k, j, 36, 94, 16, 4); g.blit(ICONOS, k, j, 52, 94, (int) (f * 17), 4); }
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.disableBlend();
    }
}
