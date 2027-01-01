package com.codecinis.client.aspecto;

import com.codecinis.aspecto.Aspectos;
import com.codecinis.hilo.Hilo;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * El aspecto que trae el mod para cada uno. Cual toca lo decide el equipo, igual que la clase. Se pone donde Minecraft guarda la piel
 * de cada jugador, asi que sale tambien en primera persona, en el inventario y en la lista. Se puede volver al de la cuenta.
 */
public final class Aspecto {
    private static final Map<UUID, Integer> DE = new HashMap<>(); private static Boolean propio; private static boolean sirve = true;
    private static final ResourceLocation[] PIEL = {null, ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/aspecto/1.png"), ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/aspecto/2.png")};
    private static Field texturas, pedidas, modelo;
    private Aspecto() { }

    public static void conecta() {
        try { texturas = ObfuscationReflectionHelper.findField(PlayerInfo.class, "f_105299_"); pedidas = ObfuscationReflectionHelper.findField(PlayerInfo.class, "f_105302_"); modelo = ObfuscationReflectionHelper.findField(PlayerInfo.class, "f_105303_"); }
        catch (RuntimeException e) { sirve = false; LogUtils.getLogger().warn("Code Cinis: los aspectos propios no se pueden poner en esta version", e); }
        Hilo.escucha(Aspectos.QUE, t -> { UUID u = t.getUUID("quien"); int antes = DE.getOrDefault(u, 0), n = t.getInt("n"); DE.put(u, n); if (antes > 0 && n == 0) vuelve(u); pone(); });
        MinecraftForge.EVENT_BUS.register(Aspecto.class);
    }
    /** El que toca en este equipo. */ private static int suyo() { return com.codecinis.core.Edicion.hay() ? 0 : Files.exists(Path.of(System.getProperty("user.home", "."), ".nexoarcano", "edicion-del-autor")) ? 1 : 2; }

    @SubscribeEvent public static void alEntrar(ClientPlayerNetworkEvent.LoggingIn e) { manda(); }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); }
    /** La piel de la cuenta llega cuando quiere: se revisa cada tanto. */
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) { if (e.phase == TickEvent.Phase.END && !DE.isEmpty() && Minecraft.getInstance().player != null && Minecraft.getInstance().player.tickCount % 10 == 0) pone(); }

    @SuppressWarnings("unchecked") private static Map<MinecraftProfileTexture.Type, ResourceLocation> de(PlayerInfo i) throws IllegalAccessException { return (Map<MinecraftProfileTexture.Type, ResourceLocation>) texturas.get(i); }
    private static void pone() {
        var c = Minecraft.getInstance().getConnection(); if (c == null || !sirve) return;
        try { for (var x : DE.entrySet()) { PlayerInfo i = c.getPlayerInfo(x.getKey()); ResourceLocation r = PIEL[x.getValue()]; if (i == null || r == null || r.equals(de(i).get(MinecraftProfileTexture.Type.SKIN)) && "default".equals(modelo.get(i))) continue; pedidas.setBoolean(i, true); de(i).put(MinecraftProfileTexture.Type.SKIN, r); modelo.set(i, "default"); } }
        catch (IllegalAccessException | RuntimeException e) { sirve = false; LogUtils.getLogger().warn("Code Cinis: no se pudo poner el aspecto", e); }
    }
    /** Que Minecraft pida otra vez la de su cuenta. */
    private static void vuelve(UUID u) { var c = Minecraft.getInstance().getConnection(); PlayerInfo i = c == null ? null : c.getPlayerInfo(u); if (i == null || !sirve) return; try { de(i).remove(MinecraftProfileTexture.Type.SKIN); modelo.set(i, null); pedidas.setBoolean(i, false); } catch (IllegalAccessException e) { sirve = false; } }

    // ------------------------------------------------------------------ la eleccion, que se recuerda

    private static Path nota() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-aspecto.properties"); }
    public static boolean propio() { if (propio == null) { propio = true; try (Reader r = Files.newBufferedReader(nota())) { Properties p = new Properties(); p.load(r); propio = !"no".equals(p.getProperty("propio")); } catch (IOException e) { /* todavia no hay nota: el que trae el mod */ } } return propio; }
    public static void cambia() { propio = !propio(); Properties p = new Properties(); p.setProperty("propio", propio ? "si" : "no"); try (Writer w = Files.newBufferedWriter(nota())) { p.store(w, "Code Cinis: si, el aspecto que trae el mod; no, el de la cuenta"); } catch (IOException e) { LogUtils.getLogger().warn("Code Cinis: no se guardo la eleccion de aspecto", e); } manda(); }
    private static void manda() { Hilo.pide(Aspectos.QUE, "n", propio() ? suyo() : 0); }
}
