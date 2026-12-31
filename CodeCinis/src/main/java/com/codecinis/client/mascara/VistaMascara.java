package com.codecinis.client.mascara;

import com.codecinis.hilo.Hilo;
import com.codecinis.mascara.Mascara;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** La máscara en la cara de quien la lleva con otra clase, y la pantalla donde se elige. Su propia clase la dibuja aparte. */
public final class VistaMascara extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final Int2IntOpenHashMap DE = new Int2IntOpenHashMap();
    /** Cuatro marcas y la grieta, por quien las lleva. */
    private static final java.util.Map<Integer, int[]> MARCAS = new java.util.HashMap<>();
    private static final ItemStack[] CARA = new ItemStack[8];
    private VistaMascara(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre) { super(padre); }
    public static void conecta() { MinecraftForge.EVENT_BUS.register(VistaMascara.class); MinecraftForge.EVENT_BUS.register(Abierta.class); Hilo.escucha("mascara_vista", t -> { if (t.getInt("p") > 0) DE.put(t.getInt("id"), 1 + t.getInt("r")); else DE.remove(t.getInt("id")); Abierta.pone(t.getInt("id"), t.getBoolean("ab")); int[] m = java.util.Arrays.copyOf(t.getIntArray("m"), 5); m[4] = t.getInt("g"); if (java.util.Arrays.stream(m).allMatch(k -> k == 0)) MARCAS.remove(t.getInt("id")); else MARCAS.put(t.getInt("id"), m); }); Hilo.escucha("mascara_ofrece", t -> Minecraft.getInstance().setScreen(new Elige())); }
    public static void capas(EntityRenderersEvent.AddLayers e) { for (String piel : e.getSkins()) if (e.getSkin(piel) instanceof PlayerRenderer r) r.addLayer(new VistaMascara(r)); }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); MARCAS.clear(); }

    @Override public void render(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, float paso, float cuanto, float parcial, float edad, float cabeza, float mira) {
        float abre = Abierta.cuanto(p.getId(), parcial); marcas(pila, b, luz, p, edad, abre); int r = DE.get(p.getId()) - 1; if (r < 0 || p.isInvisible() || p.isSpectator()) return; if (CARA[r] == null) { CARA[r] = new ItemStack(Mascara.SUELTA.get()); if (r > 0) CARA[r].getOrCreateTag().putInt("CustomModelData", r); }
        boolean casco = p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ArmorItem || com.codecinis.client.ingeniero.VistaIngeniero.escondida(p); pila.pushPose(); getParentModel().head.translateAndRotate(pila); b = Abierta.parte(pila, b, abre); pila.translate(0, -.25F, casco ? -.07F : 0); pila.mulPose(Axis.YP.rotationDegrees(180)); float g = casco ? .72F : .64F; pila.scale(g, -g, -g);
        Minecraft.getInstance().getItemRenderer().renderStatic(CARA[r], ItemDisplayContext.HEAD, luz, OverlayTexture.NO_OVERLAY, pila, b, p.level(), p.getId()); pila.popPose();
    }

    /** Lo tallado, encima del hierro. Con un traje de metal que la esconde no se dibuja. */
    private void marcas(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, float edad, float abre) {
        int[] m = MARCAS.get(p.getId()); if (m == null || p.isInvisible() || p.isSpectator()) return; boolean suya = !DE.containsKey(p.getId()), casco = p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ArmorItem || com.codecinis.client.ingeniero.VistaIngeniero.escondida(p);
        pila.pushPose(); getParentModel().head.translateAndRotate(pila); Relieve.dibuja(pila, Abierta.parte(pila, b, abre), luz, m, m[4], com.codecinis.client.armadura.CapaArmadura.clase(p), (suya ? -6.2F : casco ? -6.6F : -5.6F) + abre * .8F, edad); pila.popPose();
    }
    /** Agachado, con la mano vacía y mirando al cielo: se la abre o se la cierra. Mantener el botón cuenta una vez. */
    private static long ultimo;
    /** Se mira el boton antes que la clase, que tambien lo usa: al cielo y sin nada en las manos, el gesto es de la cara. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST) public static void alTocarla(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered e) {
        AbstractClientPlayer p = Minecraft.getInstance().player; var mira = Minecraft.getInstance().hitResult; if (!e.isUseItem() || p == null || !p.getMainHandItem().isEmpty() || !libre(p, mira) || com.codecinis.client.ClientBook.isActive() || !(p.isShiftKeyDown() || p.isCrouching()) || p.getXRot() > -60 || !p.getOffhandItem().isEmpty()) return; if (!DE.containsKey(p.getId()) && !com.codecinis.client.soberano.VistaSoberano.de(p).es()) return; e.setCanceled(true); e.setSwingHand(false); long h = p.level().getGameTime(), hace = h - ultimo; ultimo = h; if (hace > 12 || hace < 0) Hilo.pide("mascara_abre");
    }
    /** Un techo cerrado no estorba; una trampilla, un cofre o alguien arriba, si: eso se usa. */
    private static boolean libre(AbstractClientPlayer p, net.minecraft.world.phys.HitResult mira) {
        if (mira == null || mira.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return true;
        if (!(mira instanceof net.minecraft.world.phys.BlockHitResult b)) return false;
        var s = p.level().getBlockState(b.getBlockPos()); return !s.hasBlockEntity() && s.isCollisionShapeFullBlock(p.level(), b.getBlockPos());
    }
    /** En el libro: la cara de frente con lo que lleva puesto. */
    public static void enLibro(GuiGraphics g, int x, int y, int w, int h, int[] marcas, int grieta) {
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null) return; int r = Math.max(0, DE.get(mc.player.getId()) - 1), lado = Math.min(w, h) - 4; if (CARA[r] == null) { CARA[r] = new ItemStack(Mascara.SUELTA.get()); if (r > 0) CARA[r].getOrCreateTag().putInt("CustomModelData", r); }
        float u = lado / 13F; g.fill(x, y, x + w, y + h, 0x30402818); g.fill(Math.round(x + w / 2F - 5 * u), Math.round(y + h / 2F - 5 * u), Math.round(x + w / 2F + 5 * u), Math.round(y + h / 2F + 5 * u), 0xFF26242A); g.fill(Math.round(x + w / 2F - 3.6F * u), Math.round(y + h / 2F - 1.6F * u), Math.round(x + w / 2F - 1.2F * u), Math.round(y + h / 2F - .6F * u), 0xFFE8D8B0); g.fill(Math.round(x + w / 2F + 1.2F * u), Math.round(y + h / 2F - 1.6F * u), Math.round(x + w / 2F + 3.6F * u), Math.round(y + h / 2F - .6F * u), 0xFFE8D8B0);
        Relieve.plana(g, x + w / 2, y + h / 2, u, marcas, grieta, com.codecinis.client.armadura.CapaArmadura.clase(mc.player));
    }

    /** Dos botones y nada más. Cerrarla no decide: vuelve a preguntar al amanecer. */
    private static final class Elige extends Screen {
        Elige() { super(Component.translatable("codecinis.mascara.elige")); }
        @Override protected void init() { int x = width / 2; addRenderableWidget(Button.builder(Component.translatable("codecinis.mascara.par"), q -> manda(true)).bounds(x - 154, height / 2 + 24, 150, 20).build()); addRenderableWidget(Button.builder(Component.translatable("codecinis.mascara.manda"), q -> manda(false)).bounds(x + 4, height / 2 + 24, 150, 20).build()); }
        private void manda(boolean par) { CompoundTag t = new CompoundTag(); t.putBoolean("par", par); Hilo.pide("mascara_elige", t); onClose(); }
        @Override public void render(GuiGraphics g, int mx, int my, float parcial) { renderBackground(g); int x = width / 2, y = height / 2; g.pose().pushPose(); g.pose().translate(x - 32, y - 92, 100); g.pose().scale(4, 4, 1); int r = Math.max(0, DE.get(minecraft.player.getId()) - 1); if (CARA[r] != null) g.renderItem(CARA[r], 0, 0); g.pose().popPose(); g.drawCenteredString(font, title, x, y - 16, 0xFFE8E2D4); g.drawCenteredString(font, Component.translatable("codecinis.mascara.par.dice"), x, y, 0xFFB8B0A4); g.drawCenteredString(font, Component.translatable("codecinis.mascara.manda.dice"), x, y + 10, 0xFFB8B0A4); super.render(g, mx, my, parcial); }
        @Override public boolean isPauseScreen() { return false; }
    }
}
