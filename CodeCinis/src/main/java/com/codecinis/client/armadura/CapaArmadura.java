package com.codecinis.client.armadura;

import com.codecinis.client.ingeniero.VistaIngeniero;
import com.codecinis.client.soberano.VistaSoberano;
import com.codecinis.client.story.ClientStory;
import com.codecinis.client.viva.VistaViva;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Encima de la armadura que lleve, sea del mod que sea: las vetas de su clase. Si un traje la tapa, sus placas. */
public final class CapaArmadura extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final EquipmentSlot[] LUGAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Apenas mas afuera que la armadura del juego, para que no parpadeen. */
    private final HumanoidModel<AbstractClientPlayer> fuera = modelo(1.03F), dentro = modelo(.53F);

    private CapaArmadura(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre) { super(padre); }
    private static HumanoidModel<AbstractClientPlayer> modelo(float mas) { return new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(mas), 0), 64, 32).bakeRoot()); }
    public static void capas(EntityRenderersEvent.AddLayers e) { com.codecinis.armadura.Traje.aparte = (p, i) -> VistaIngeniero.escondida(p) ? VistaIngeniero.guardada()[i] : ItemStack.EMPTY; Vetas.olvida(); Placas.olvida(); for (String piel : e.getSkins()) if (e.getSkin(piel) instanceof PlayerRenderer r) r.addLayer(new CapaArmadura(r)); }

    public static int clase(Player p) {
if (p.isLocalPlayer()) return ClientStory.archetype(); int v = VistaViva.clase(p.getId()); if (v >= 0) return v;
        return VistaSoberano.de(p).es() ? 42 : VistaIngeniero.es(p) ? 43 : com.codecinis.metal.client.VistaAzogue.lleva(p) ? 44 : -1;
    }

    /** En la descripción de cualquier armadura: qué hace con tu clase, cuándo y de qué modo. */
    public static void alLeer(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        int c = ClientStory.archetype(); if (e.getEntity() == null || !(e.getItemStack().getItem() instanceof ArmorItem a) || a.getEquipmentSlot().getType() != EquipmentSlot.Type.ARMOR) return; String m = a.getMaterial().getName(), k = "codecinis.armadura.como." + m;
        if (!Vetas.hay(c) && com.codecinis.armadura.Armaduras.pilar(e.getItemStack()) == null) return; if (Vetas.hay(c)) {
        String t = net.minecraft.network.chat.Component.translatable("codecinis.armadura.dice", net.minecraft.network.chat.Component.translatable("codecinis.armadura.cuando." + a.getEquipmentSlot().getName()), net.minecraft.network.chat.Component.translatable("codecinis.armadura.hace." + c)).getString();
        for (String x : renglones(t, 44)) e.getToolTip().add(net.minecraft.network.chat.Component.literal(x).withStyle(s -> s.withColor(Vetas.color(c, true)))); }
        e.getToolTip().add(net.minecraft.network.chat.Component.translatable(net.minecraft.client.resources.language.I18n.exists(k) ? k : "codecinis.armadura.como.otro").withStyle(net.minecraft.ChatFormatting.GRAY));
        int de = com.codecinis.armadura.Traje.de(e.getItemStack()); if (Vetas.hay(c) || de >= 0) for (String x : renglones(de >= 0 ? net.minecraft.client.resources.language.I18n.get(de == c ? "codecinis.traje.puesto" : "codecinis.traje.otro") : net.minecraft.network.chat.Component.translatable("codecinis.traje.como", com.codecinis.manos.Manos.suyo(c).getHoverName(), com.codecinis.armadura.Traje.material(c)).getString(), 44)) e.getToolTip().add(net.minecraft.network.chat.Component.literal(x).withStyle(de >= 0 ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.DARK_GRAY));
        com.codecinis.core.Pillar q = com.codecinis.armadura.Armaduras.pilar(e.getItemStack()); if (q != null) { boolean suyo = com.codecinis.armadura.Armaduras.suyo(c, q); if (suyo || !Vetas.hay(c)) for (String x : renglones(net.minecraft.client.resources.language.I18n.get(suyo ? "codecinis.armadura.pilar" : "codecinis.armadura.sola"), 44)) e.getToolTip().add(net.minecraft.network.chat.Component.literal(x).withStyle(net.minecraft.ChatFormatting.DARK_GRAY)); }
    }
    private static java.util.List<String> renglones(String t, int n) { java.util.List<String> l = new java.util.ArrayList<>(); StringBuilder b = new StringBuilder(); for (String w : t.split(" ")) { if (b.length() + w.length() > n) { l.add(b.toString().trim()); b.setLength(0); } b.append(w).append(' '); } l.add(b.toString().trim()); return l; }

    @Override public void render(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, float paso, float cuanto, float parcial, float edad, float cabeza, float mira) {
        if (p.isInvisible() || p.isSpectator()) return; Placas.adorna(pila, getParentModel(), p, b, luz); Minecraft m = Minecraft.getInstance(); if (p != m.player && m.gameRenderer.getMainCamera().getPosition().distanceToSqr(p.position()) > com.codecinis.client.calidad.Topes.lejos2(40)) return; int clase = clase(p); if (!Vetas.hay(clase)) return;
        if (VistaIngeniero.escondida(p)) Placas.pinta(pila, getParentModel(), VistaIngeniero.guardada(), b, luz, clase, edad, 1, true); if (clase < 42 || clase == 45 || clase == 43 && !VistaIngeniero.cubre(p)) Placas.traje(pila, getParentModel(), p, clase, b, luz);
        for (EquipmentSlot q : LUGAR) {
            ItemStack s = p.getItemBySlot(q); if (!(s.getItem() instanceof ArmorItem a) || a.getEquipmentSlot() != q) continue; boolean bajo = q == EquipmentSlot.LEGS; HumanoidModel<AbstractClientPlayer> w = bajo ? dentro : fuera; getParentModel().copyPropertiesTo(w); w.setAllVisible(false);
            switch (q) { case HEAD -> w.head.visible = w.hat.visible = true; case CHEST -> w.body.visible = w.rightArm.visible = w.leftArm.visible = true; case LEGS -> w.body.visible = w.rightLeg.visible = w.leftLeg.visible = true; default -> w.rightLeg.visible = w.leftLeg.visible = true; }
            w.renderToBuffer(pila, b.getBuffer(RenderType.entityCutoutNoCull(Vetas.textura(clase, bajo ? 1 : 0, edad))), Vetas.brilla(clase) ? LightTexture.FULL_BRIGHT : luz, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
