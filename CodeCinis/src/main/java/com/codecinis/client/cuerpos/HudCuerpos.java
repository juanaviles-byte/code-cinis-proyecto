package com.codecinis.client.cuerpos;

import static com.codecinis.client.cuerpos.Trazos.*;

import com.codecinis.CodeCinis;
import com.codecinis.client.ArcaneBridge;
import com.codecinis.client.ClientPrefs;
import com.codecinis.core.cuerpos.Cambio.Fase;
import com.codecinis.cuerpos.RedCuerpos;
import java.util.function.IntSupplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Un anillo alrededor de la mira. A la izquierda, la arena: lo libre, lo que usa el cuerpo y lo que falta. A la derecha, la
 * costra. En calma no se ve: aparece con otro cuerpo o con arena prestada.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class HudCuerpos {
    /** Puñados libres del jugador, o −1 si no lleva una clase que tome cuerpos. Lo pone la clase. */
    public static IntSupplier libres = () -> -1;
    private static final int PUNADOS = 10, RADIO = 25;
    private static float mira, miraAntes, sale, saleAntes;
    private static LivingEntity blanco;

    private HudCuerpos() { }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null) return;
        VistaCuerpos.V v = VistaCuerpos.mia();
        int n = libres.getAsInt();
        saleAntes = sale;
        sale = Mth.clamp(sale + (v != null || n >= 0 && n < PUNADOS ? .15F : -.08F), 0, 1);
        miraAntes = mira;
        LivingEntity q = v != null && v.fase == Fase.DENTRO && mc.hitResult instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity l && l.isAlive() ? l : null;
        if (q != null) blanco = q;
        mira = Mth.clamp(mira + (q != null ? .2F : -.12F), 0, 1);
        if (mira == 0) blanco = null;
    }

    /** L2 es lo propio de cada cuerpo, salvo frente a algo que se abre. Va antes que el libro. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void alTocar(InputEvent.InteractionKeyMappingTriggered e) {
        VistaCuerpos.V v = VistaCuerpos.mia();
        Minecraft mc = Minecraft.getInstance();
        if (v == null || !e.isUseItem() || mc.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && seAbre(mc, h)) return;
        e.setCanceled(true);
        e.setSwingHand(false);
        if (v.fase == Fase.DENTRO && e.getHand() == InteractionHand.MAIN_HAND) RedCuerpos.pide(RedCuerpos.ESPECIAL);
    }

    private static boolean seAbre(Minecraft mc, BlockHitResult h) {
        BlockState s = mc.level.getBlockState(h.getBlockPos());
        Block b = s.getBlock();
        return b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock || b instanceof ButtonBlock || b instanceof LeverBlock || s.getMenuProvider(mc.level, h.getBlockPos()) != null;
    }

    /** El botón del mando que hace eso o, sin mando, la tecla. */
    static String boton(KeyMapping k) {
        String b = ArcaneBridge.controllerLive() ? ArcaneBridge.boton(k.getName()) : null;
        return b != null ? b : k.getTranslatedKeyMessage().getString();
    }

    @SubscribeEvent
    public static void alPintar(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        float a = Mth.lerp(e.getPartialTick(), saleAntes, sale);
        if (a <= .02F || mc.player == null || mc.options.hideGui || mc.screen != null || mc.player.isSpectator()) return;
        GuiGraphics g = e.getGuiGraphics();
        VistaCuerpos.V v = VistaCuerpos.mia();
        boolean dentro = v != null && v.fase == Fase.DENTRO;
        int luz = dentro ? 0xFF000000 | v.cuerpo.brillo : VIOLETA;
        if (mc.options.getCameraType().isFirstPerson()) anillo(g, mc, v, dentro, luz, a, e.getPartialTick());
        if (!dentro) return;
        float k = ClientPrefs.television() ? 1.4F : 1;
        g.pose().pushPose();
        g.pose().translate(4, g.guiHeight() - 100 * k, 0);
        g.pose().scale(k, k, 1);
        String id = "codecinis.cuerpos." + v.cuerpo.id();
        g.drawString(mc.font, Component.translatable(id), 10, 0, CLARO, true);
        placa(g, 4, 12, boton(mc.options.keyAttack), Component.translatable(id + ".r2"), luz);
        placa(g, 0, 29, boton(mc.options.keyUse), Component.translatable(id + ".l2"), luz);
        g.pose().popPose();
    }

    private static void anillo(GuiGraphics g, Minecraft mc, VistaCuerpos.V v, boolean dentro, int luz, float a, float parcial) {
        float t = mc.player.tickCount + parcial, x = g.guiWidth() / 2F, y = g.guiHeight() / 2F, r = RADIO + 6 * (1 - a);
        int libre = Math.max(0, libres.getAsInt()), cuerpo = v == null ? 0 : v.tomados;
        // De abajo hacia arriba: lo que usa el cuerpo, lo libre y, apagado, lo que tiene la corte.
        for (int i = 0; i < PUNADOS; i++) {
            float d = -2.55F + i * .20F;
            arco(g, x, y, r, r + 2, d, d + .15F, i < cuerpo ? luz : i < cuerpo + libre ? 0xFFDECEA8 : APAGADO);
        }
        if (dentro) {
            // Lo que le queda a la costra. Roja: el próximo golpe puede echarlo.
            float k = Mth.clamp(mc.player.getAbsorptionAmount() / v.cuerpo.costra, 0, 1);
            arco(g, x, y, r, r + 2, .58F, 2.55F, APAGADO);
            if (k > 0) arco(g, x, y, r, r + 2, 2.55F - 1.97F * k, 2.55F, k < .3F ? ROJO : CLARO);
            int suave = 0x80000000 | luz & 0xFFFFFF;
            arco(g, x, y, r + 4, r + 4.6F, t * .01F, t * .01F + 1.2F, suave);
            arco(g, x, y, r + 4, r + 4.6F, t * .01F + Mth.PI, t * .01F + Mth.PI + 1.2F, suave);
            runas(g, x, y, r + 8, t * .006F, 8, "cinisarc", 0xA0000000 | luz & 0xFFFFFF);
        }
        float q = Mth.lerp(parcial, miraAntes, mira);
        if (q > .02F && blanco != null) blanco(g, mc.font, x, y, q);
    }

    /** Una línea que sale del anillo hasta el nombre y la vida de quien se mira. */
    private static void blanco(GuiGraphics g, Font f, float x, float y, float q) {
        float x1 = x + RADIO * .72F + 6, y1 = y - RADIO * .72F - 6, x2 = x1 + 14 * q, y2 = y1 - 12 * q;
        int c = (int) (q * 255) << 24 | 0xB8F0FF;
        Component n = blanco.getDisplayName();
        int w = Math.max(64, f.width(n) + 8);
        raya(g, x1, y1, x2, y2, .9F, c);
        raya(g, x2, y2, x2 + w * q, y2, .9F, c);
        if (q <= .8F) return;
        float k = Mth.clamp(blanco.getHealth() / blanco.getMaxHealth(), 0, 1);
        g.drawString(f, n, (int) x2 + 3, (int) y2 - 10, 0xFFF4ECFF, true);
        for (int i = 0; i < 12; i++) g.fill((int) x2 + 3 + i * 5, (int) y2 + 3, (int) x2 + 7 + i * 5, (int) y2 + 6, i < Math.round(k * 12) ? k < .34F ? AMBAR : CIAN : 0x70201830);
    }
}
