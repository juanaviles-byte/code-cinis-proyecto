package com.codecinis.client.granos;

import com.codecinis.CodeCinis;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Cuantos granos se dibujan. Los mueve la tarjeta grafica con dos programas chicos: es la unica excepcion a «sin
 * sombreadores», aprobada por el autor. Si los programas no cargan, todo vuelve a cajas: nunca los mueve el procesador.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Granos {
    /** PODERES: el cuerpo y la armadura van de cajas con sus pixeles; las particulas quedan para lo que hace. Es el de siempre. */
    public enum Cuantos { PODERES, MUCHOS, POCOS, CAJAS }

    /** A mas de estos bloques bastan las cajas. Con mas calidad llega mas lejos. */
    public static final double CERCA = 16;
    private static Cuantos cuantos;
    private static boolean fallo;

    private Granos() { }

    @SubscribeEvent
    public static void programas(RegisterShadersEvent e) {
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "grano"), DefaultVertexFormat.NEW_ENTITY), p -> Nube.programa = p);
            e.registerShader(new ShaderInstance(e.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "suelto"), DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP), p -> Nube.sueltos = p);
        } catch (IOException | RuntimeException x) {
            fallo = true;
            LogUtils.getLogger().error("Code Cinis: sin el programa de granos; todo vuelve a cajas", x);
        }
    }

    /** La grafica puede dibujarlos y el jugador los quiere. */
    public static boolean hay() { return !fallo && Nube.programa != null && Nube.sueltos != null && cuantos() != Cuantos.CAJAS; }

    /** El jugador quiere tambien el cuerpo hecho de granos. */
    public static boolean cuerpos() { return hay() && cuantos() != Cuantos.PODERES; }

    /** Lo mismo, para alguien que esta a la vista: lejos bastan las cajas. */
    public static boolean para(Entity e) { return hay() && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(e.position()) < com.codecinis.client.calidad.Topes.lejos2(CERCA); }

    public static boolean pocos() { return cuantos() == Cuantos.POCOS; }
    static float paso() { return pocos() ? 1.45F : 1; }

    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-granos.properties"); }

    public static Cuantos cuantos() {
        if (cuantos != null) return cuantos;
        cuantos = Cuantos.PODERES;
        if (Files.exists(archivo())) try (Reader r = Files.newBufferedReader(archivo())) {
            Properties p = new Properties();
            p.load(r);
            cuantos = Cuantos.valueOf(p.getProperty("cuerpo", "poderes").trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IOException | RuntimeException e) { LogUtils.getLogger().warn("Code Cinis: no se pudo leer cuantos granos; van solo los poderes.", e); }
        return cuantos;
    }

    public static void pon(Cuantos c) {
        cuantos = c;
        Properties p = new Properties();
        p.setProperty("cuerpo", c.name().toLowerCase(java.util.Locale.ROOT));
        try (Writer w = Files.newBufferedWriter(archivo())) { p.store(w, "Code Cinis: granos muchos, pocos o cajas"); } catch (IOException e) { LogUtils.getLogger().warn("Code Cinis: no se pudo guardar cuantos granos.", e); }
    }

    public static void siguiente() { pon(Cuantos.values()[(cuantos().ordinal() + 1) % Cuantos.values().length]); }
}
