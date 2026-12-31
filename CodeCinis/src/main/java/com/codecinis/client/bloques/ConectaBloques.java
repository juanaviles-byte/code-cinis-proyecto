package com.codecinis.client.bloques;

import com.codecinis.CodeCinis;
import com.codecinis.hilo.Hilo;
import com.codecinis.net.BookFx;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.extensions.common.IClientBlockExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.resource.PathPackResources;

/** Los bloques vivos: sus dibujos, lo que sienten, como se deshacen y la veta que enciende la magia. */
public final class ConectaBloques {
    private ConectaBloques() { }
    public static void conecta(IEventBus bus) {
        bus.addListener(ConectaBloques::dibujos);
        bus.addListener((RegisterShadersEvent e) -> { try { e.registerShader(new ShaderInstance(e.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "veta"), com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR), p -> Venas.programa = p); } catch (java.io.IOException x) { com.mojang.logging.LogUtils.getLogger().error("Code Cinis: sin la veta del mundo", x); } });
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) m -> { Venas.olvida(); Vida.olvida(); }));
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(ConectaBloques::rompen));
        MinecraftForge.EVENT_BUS.register(Vida.class); MinecraftForge.EVENT_BUS.register(Venas.class); MinecraftForge.EVENT_BUS.register(Huellas.class);
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> cuenta());
        Hilo.escucha("recoge", t -> { if (Minecraft.getInstance().level != null) Vida.recoge(BlockPos.of(t.getLong("p")), t.getInt("q")); });
    }

    /** Dos juegos de dibujos dentro del mod. El normal va siempre; el HD se suma en Opciones, en el equipo que lo aguante. */
    private static void dibujos(AddPackFindersEvent e) {
        if (e.getPackType() != PackType.CLIENT_RESOURCES) return; var f = ModList.get().getModFileById(CodeCinis.ID).getFile();
        for (String q : new String[] {"normal", "hd"}) {
            String id = "codecinis_" + q; Pack p = Pack.readMetaAndCreate(id, Component.translatable("codecinis.dibujos." + q), q.equals("normal"), n -> new PathPackResources(n, true, f.findResource("dibujos", q)), PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
            if (p != null) e.addRepositorySource(c -> c.accept(p));
        }
    }

    /** Los bloques dejan de soltar las sesenta y cuatro astillas de siempre. Los que ya traen las suyas, de otros mods, no se tocan. */
    private static void rompen() {
        IClientBlockExtensions mia = new IClientBlockExtensions() { @Override public boolean addDestroyEffects(BlockState s, Level l, BlockPos p, ParticleEngine e) { if (!Gusto.BLOQUES.si()) return false; Minecraft m = Minecraft.getInstance(); if (m.gameRenderer.getMainCamera().getPosition().distanceToSqr(Vec3.atCenterOf(p)) < com.codecinis.client.calidad.Topes.lejos2(24)) Vida.rompe(p.immutable(), s); return true; } };
        try { Field f = Block.class.getDeclaredField("renderProperties"); f.setAccessible(true); for (Block b : ForgeRegistries.BLOCKS) if (f.get(b) == null) f.set(b, mia); } catch (ReflectiveOperationException | RuntimeException x) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: los bloques se rompen como siempre", x); }
    }

    static void cuenta() { if (Minecraft.getInstance().getConnection() == null) return; CompoundTag t = new CompoundTag(); t.putBoolean("si", Gusto.RECOGE.si()); Hilo.pide("recoge", t); }

    /** Los colores dicen la accion: rojo ataca, verde cura, celeste sujeta, blanco revela. */
    public static void efecto(BookFx x) {
        int c = switch (x.kind()) { case SPARK_HIT, EMBER_BREATH -> 0xFF5A2C; case DEW, SPROUT -> 0x46E16E; case ROOT_HOLD, MIST -> 0x78D2FF; case CANDLE_LIT -> 0xFFF6DC; default -> 0; };
        if (c != 0) { Vec3 p = new Vec3(x.x(), x.y(), x.z()); Venas.pulso(p, c); com.codecinis.client.luces.Luces.accion(p, c); }
    }
}
