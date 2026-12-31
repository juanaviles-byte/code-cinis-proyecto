package com.codecinis.client.carga;

import com.codecinis.carga.*;
import com.codecinis.client.viva.DibujoVivo;
import com.codecinis.hilo.Hilo;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.*;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Lo que se ve de la carga: una pieza en el cuerpo, la tecla que la abre y su pantalla. */
public final class VistaCarga extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final KeyMapping ABRE = new KeyMapping("key.codecinis.carga", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_N, "key.categories.codecinis");
    private static final Int2IntOpenHashMap DE = new Int2IntOpenHashMap();
    private static final RenderType TELA = RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/veta.png"));
    static { DE.defaultReturnValue(-2); }
    private VistaCarga(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre) { super(padre); }

    public static void conecta(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(ABRE)); bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> MenuScreens.register(Cargas.MENU.get(), PantallaCarga::new)));
        Hilo.escucha("carga_vista", t -> { if (Minecraft.getInstance().player != null && t.getInt("id") == Minecraft.getInstance().player.getId()) mia = t.getInt("mia") + ":" + (t.getBoolean("si") ? 1 : 0) + ":" + t.getInt("van"); if (t.getBoolean("v")) DE.put(t.getInt("id"), t.getInt("c")); else DE.remove(t.getInt("id")); }); MinecraftForge.EVENT_BUS.register(VistaCarga.class);
    }
    public static void capas(EntityRenderersEvent.AddLayers e) { for (String piel : e.getSkins()) if (e.getSkin(piel) instanceof PlayerRenderer r) r.addLayer(new VistaCarga(r)); }

    // ------------------------------------------------------------------ la tecla

    private static KeyMapping mochila; private static boolean busque, antes; private static int espera = -1;
    /** Donde estaba la tecla de la mochila antigua también sirve: si no se abrió ninguna mochila, se abre la carga. */
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); if (m.player == null) { espera = -1; return; } while (ABRE.consumeClick()) if (m.screen == null) pide();
        if (!busque) { busque = true; for (KeyMapping k : m.options.keyMappings) if (k.getName().equals("key.sophisticatedbackpacks.open_backpack")) mochila = k; } if (mochila == null) return; boolean ya = mochila.isDown() && m.screen == null; if (ya && !antes) espera = 6; antes = ya; if (espera >= 0) { if (m.screen != null) espera = -1; else if (espera-- == 0) pide(); }
    }
    /** La carga propia, para la tableta: clase, si ya tomó forma y cuánto va. */
    public static String mia = "";
    public static void pide() { Minecraft m = Minecraft.getInstance(); CompoundTag t = new CompoundTag(); t.putInt("a", m.player.isShiftKeyDown() ? 1 : 0); Hilo.pide("carga", t); }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); mia = ""; }

    // ------------------------------------------------------------------ en el cuerpo

    @Override public void render(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, float paso, float cuanto, float parcial, float edad, float cabeza, float mira) {
        int c = DE.get(p.getId()); if (c == -2 || p.isInvisible() || p.isSpectator()) return; if (Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(p.position()) > com.codecinis.client.calidad.Topes.lejos2(32)) return; var d = Datos.de(c); if (d.cajas().isEmpty()) return;
        boolean peto = !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), alas = p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) || p.isCapeLoaded() && p.getCloakTextureLocation() != null && p.isModelPartShown(PlayerModelPart.CAPE), tapado = com.codecinis.client.ingeniero.VistaIngeniero.escondida(p); VertexConsumer vc = b.getBuffer(TELA); pila.pushPose(); getParentModel().body.translateAndRotate(pila); pila.scale(1 / 16F, 1 / 16F, 1 / 16F); float[] q = new float[6];
        boolean ocupada = c >= 0 && DibujoVivo.espalda(c);
        for (var x : d.cajas()) {
            System.arraycopy(x.c(), 0, q, 0, 6); float cx = q[0] + q[3] / 2, cz = q[2] + q[5] / 2; if (c < 0 || ocupada && cz > 2 || !com.codecinis.armadura.Traje.lleva(p, q[1] > 8.4F ? EquipmentSlot.LEGS : EquipmentSlot.CHEST, c)) continue;
            // Con élitros o capa, lo de la espalda baja y se achica, junto a la cintura.
            if (alas && cz > 2) { for (int i = 0; i < 6; i++) q[i] *= i == 2 ? 1 : .5F; q[1] += 7.5F; q[0] += 2.2F; }
            if (peto || tapado) { if (cz > 2) q[2] += 1.05F; else if (cz < -2.4F) q[2] -= 1.05F; if (cx > 3.8F) q[0] += 1.05F; else if (cx < -3.8F && q[3] < 6) q[0] -= 1.05F; if (q[3] > 8.5F && q[5] > 4.5F) { q[0] -= .55F; q[3] += 1.1F; q[2] -= .55F; q[5] += 1.1F; } }
            DibujoVivo.caja(vc, pila.last().pose(), pila.last().normal(), q, 0xFF000000 | x.color(), x.brilla() ? LightTexture.FULL_BRIGHT : luz);
        }
        pila.popPose();
    }
}
