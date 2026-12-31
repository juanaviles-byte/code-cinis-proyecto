package com.codecinis.client.aldeas;

import com.codecinis.client.memoria.VistaMemoria;
import com.codecinis.core.aldeas.*;
import com.codecinis.hilo.Hilo;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Lo que se ve de la gente de una aldea: una prenda por rol, del mismo pixel que el resto, puesta sobre el cuerpo que tenga, sea el de
 * Minecraft o el de otro mod. La banda del alcalde, el delantal de quien cocina, el morral de quien viaja.
 */
public final class VistaAldeas {
    private record Es(Rol rol, Tipo tipo) { } private static final Map<Integer, Es> SON = new HashMap<>(); private static final ResourceLocation BLANCO = new ResourceLocation("textures/misc/white.png"); public static long nanos, cuantas;
    private VistaAldeas() { }
    public static void conecta() {
        Hilo.escucha("gente", VistaAldeas::llega); MinecraftForge.EVENT_BUS.register(VistaAldeas.class); Object[] l = {"aldea", Items.BELL, "ayuda", Items.GOLDEN_SHOVEL, "agua", Items.WATER_BUCKET, "cocina", Items.CAMPFIRE, "siembra", Items.WHEAT_SEEDS, "cria", Items.WHEAT, "pesca", Items.FISHING_ROD, "taller", Items.SMITHING_TABLE, "obra", Items.BRICKS, "ronda", Items.TORCH, "cura", Items.HONEY_BOTTLE, "copia", Items.WRITTEN_BOOK, "brinda", Items.GLASS_BOTTLE, "camino", Items.COMPASS, "musica", Items.NOTE_BLOCK, "relato", Items.CLOCK, "juega", Items.WHITE_WOOL, "yo", Items.PLAYER_HEAD, "disculpa", Items.WHITE_TULIP, "regala", Items.CORNFLOWER, "da", Items.CHEST, "ahora_no", Items.BARRIER, "basta", Items.BARRIER, "mesa", Items.BOWL}; for (int i = 0; i < l.length; i += 2) VistaMemoria.icono((String) l[i], (Item) l[i + 1]);
    }
    private static void llega(CompoundTag t) { int r = t.getInt("rol"), k = t.getInt("tipo"); if (r < 0 || r >= Rol.values().length || k < 0 || k >= Tipo.values().length) return; if (SON.size() > 256) SON.clear(); SON.put(t.getInt("ser"), new Es(Rol.values()[r], Tipo.values()[k])); if (t.contains("mano") && Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(t.getInt("ser")) instanceof Villager v) v.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, t.getString("mano").isEmpty() ? ItemStack.EMPTY : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new ResourceLocation(t.getString("mano"))))); }
    /** Que hace esa persona, si se sabe. */ public static Rol rol(Villager v) { Es e = SON.get(v.getId()); return e == null ? null : e.rol; }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { SON.clear(); }

    // ------------------------------------------------------------------ la prenda

    private static int tono(Tipo t) { return switch (t) { case LLANURA -> 0xC8973E; case DESIERTO -> 0x3E8E92; case SABANA -> 0xB4552F; case NIEVE -> 0x7FA6BE; case TAIGA -> 0x4F7048; case COPAS -> 0xD9A53A; case ISLAS -> 0xDCE3E6; case HONGAL -> 0x9C4A3C; case HERREROS -> 0x6E6A66; case PALAFITOS -> 0x5E8C6A; case CALETA -> 0x4A7FA5; case CERRO -> 0xC96A78; case SOCAVON -> 0xA97B45; case CASCADA -> 0x5AA3A0; }; }
    @SubscribeEvent public static void alDibujar(RenderLivingEvent.Post<?, ?> e) {
        if (!(e.getEntity() instanceof Villager v) || v.isBaby() || v.isInvisible() || v.getPose() == Pose.SLEEPING) return; Es s = SON.get(v.getId()); if (s == null || s.rol == Rol.NINO) return; var m = Minecraft.getInstance(); if (m.gameRenderer.getMainCamera().getPosition().distanceToSqr(v.position()) > 40 * 40) return; long de = System.nanoTime();
        // Otro mod les pone cuerpo de persona, que es mas delgado y mas alto de pecho que el de Minecraft.
        boolean otro = v.getClass() != Villager.class; float a = Mth.rotLerp(e.getPartialTick(), v.yBodyRotO, v.yBodyRot), an = otro ? .27F : .28F, f = otro ? .152F : .215F, alto = otro ? 1.40F : 1.42F, bajo = otro ? .72F : .78F, sienta = v.isPassenger() ? .02F : 0; PoseStack p = e.getPoseStack(); p.pushPose(); p.mulPose(Axis.YP.rotationDegrees(180 - a)); p.translate(0, sienta, 0); if (otro) p.scale(.9375F, .9375F, .9375F); VertexConsumer c = e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(BLANCO)); int luz = e.getPackedLight(), t = tono(s.tipo);
        switch (s.rol) {
            case ALCALDE -> { banda(p, c, an, f, alto, bajo, 0xC9A227, luz); caja(p, c, an * .55F, bajo - .02F, -f - .02F, .055F, .055F, .02F, 0xF2D675, luz); }
            case COCINA, TABERNA -> { caja(p, c, 0, (alto + bajo) / 2 - .16F, -f - .008F, an * .78F, (alto - bajo) / 2 + .02F, .006F, s.rol == Rol.COCINA ? 0xE8E0CC : 0x7A5636, luz); caja(p, c, 0, bajo + .06F, 0, an + .012F, .025F, f + .012F, oscuro(t), luz); }
            case TALLER, CONSTRUYE -> { caja(p, c, 0, (alto + bajo) / 2 - .2F, -f - .008F, an * .72F, (alto - bajo) / 2 - .06F, .006F, s.rol == Rol.TALLER ? 0x5B3F2A : t, luz); caja(p, c, an * .5F, bajo + .02F, -f - .02F, .05F, .08F, .015F, 0x8A8F94, luz); caja(p, c, 0, bajo + .08F, 0, an + .012F, .03F, f + .012F, 0x3B2A1D, luz); }
            case VIAJA, PESCA, ESCRIBE -> { banda(p, c, an, f, alto, bajo, 0x5B4632, luz); caja(p, c, -an - .06F, bajo - .02F, .02F, .06F, .12F, .11F, s.rol == Rol.PESCA ? 0xB79B62 : s.rol == Rol.ESCRIBE ? 0x7C3B33 : t, luz); }
            case GUARDIA -> { caja(p, c, 0, alto - .06F, 0, an + .05F, .05F, f + .02F, 0x74787C, luz); caja(p, c, 0, bajo + .06F, 0, an + .012F, .035F, f + .012F, 0x3B2A1D, luz); caja(p, c, 0, bajo + .06F, -f - .02F, .04F, .04F, .01F, t, luz); }
            case CURA -> { caja(p, c, 0, (alto + bajo) / 2, -f - .01F, an * .35F, (alto - bajo) / 2, .006F, 0xE9E4D6, luz); caja(p, c, 0, (alto + bajo) / 2 + .08F, -f - .02F, .035F, .09F, .006F, 0x5C9A57, luz); caja(p, c, 0, (alto + bajo) / 2 + .08F, -f - .02F, .09F, .035F, .006F, 0x5C9A57, luz); }
            case MUSICA -> { caja(p, c, 0, alto - .02F, 0, an + .02F, .035F, f + .02F, 0xB5443B, luz); caja(p, c, an * .4F, alto - .14F, -f - .02F, .04F, .12F, .008F, 0xB5443B, luz); }
            case ABUELO -> { caja(p, c, 0, alto - .07F, 0, an + .04F, .09F, f + .03F, t, luz); caja(p, c, 0, alto - .15F, 0, an + .045F, .012F, f + .035F, claro(t), luz); }
            case AGUADOR, SIEMBRA, CRIA -> { caja(p, c, 0, alto - .02F, 0, an + .02F, .03F, f + .02F, s.rol == Rol.AGUADOR ? 0x4F88B0 : s.rol == Rol.SIEMBRA ? 0x6E9A4C : 0xD8D2C2, luz); caja(p, c, 0, bajo + .06F, 0, an + .012F, .025F, f + .012F, 0x5B4632, luz); }
            default -> { }
        } p.popPose(); nanos += System.nanoTime() - de; cuantas++;
    }
    private static int oscuro(int c) { return (c >> 1) & 0x7F7F7F; } private static int claro(int c) { return 0xFF000000 | Math.min(255, (c >> 16 & 255) + 50) << 16 | Math.min(255, (c >> 8 & 255) + 50) << 8 | Math.min(255, (c & 255) + 50); }
    /** De un hombro a la cadera del otro lado, por delante y por detras, en escalones de un pixel. */
    private static void banda(PoseStack p, VertexConsumer c, float an, float f, float alto, float bajo, int col, int luz) { int n = 9; for (int i = 0; i < n; i++) { float k = (i + .5F) / n, x = Mth.lerp(k, -an + .06F, an - .06F), y = Mth.lerp(k, alto - .05F, bajo + .02F); caja(p, c, x, y, -f - .012F, .055F, .05F, .008F, col, luz); caja(p, c, x, y, f + .012F, .055F, .05F, .008F, oscuro(col) + 0x202010, luz); } caja(p, c, -an + .04F, alto + .015F, 0, .05F, .012F, f + .014F, col, luz); caja(p, c, an + .008F, bajo + .02F, 0, .008F, .05F, f + .014F, col, luz); }
    /** Una caja centrada ahi. El frente de la persona es z negativo. */
    private static void caja(PoseStack p, VertexConsumer c, float x, float y, float z, float a, float b, float d, int col, int luz) {
        float x0 = x - a, x1 = x + a, y0 = y - b, y1 = y + b, z0 = z - d, z1 = z + d; cara(p, c, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1, col, 1, luz); cara(p, c, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1, col, .86F, luz); cara(p, c, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0, col, .74F, luz); cara(p, c, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0, col, .74F, luz); cara(p, c, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, col, 1, luz); cara(p, c, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, col, .6F, luz);
    }
    private static void cara(PoseStack p, VertexConsumer c, float a, float b, float d, float e, float f, float g, float h, float i, float j, float k, float l, float m, float nx, float ny, float nz, int col, float k1, int luz) { int R = (int) ((col >> 16 & 255) * k1), G = (int) ((col >> 8 & 255) * k1), B = (int) ((col & 255) * k1); var q = p.last(); float[][] v = {{a, b, d}, {e, f, g}, {h, i, j}, {k, l, m}}; for (int n = 0; n < 4; n++) c.vertex(q.pose(), v[n][0], v[n][1], v[n][2]).color(R, G, B, 255).uv(n == 1 || n == 2 ? 1 : 0, n > 1 ? 1 : 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(luz).normal(q.normal(), nx, ny, nz).endVertex(); }
}
