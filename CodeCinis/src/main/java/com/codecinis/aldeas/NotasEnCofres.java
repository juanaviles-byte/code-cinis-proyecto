package com.codecinis.aldeas;

import com.codecinis.CodeCinis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Las notas de los biomas oscuros pueden aparecer en dos cofres de Minecraft: el del calabozo y el de la mina abandonada.
 * Se suma una tirada al cargar esas tablas, sin reemplazarlas: lo que otros mods les agreguen sigue ahí. La tabla de las
 * notas trae sus propias condiciones (el bioma y la suerte).
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class NotasEnCofres {
    private static final ResourceLocation NOTAS = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "notas/biomas");

    private NotasEnCofres() {
    }

    @SubscribeEvent
    public static void alCargarTabla(LootTableLoadEvent event) {
        ResourceLocation tabla = event.getName();
        if (!"minecraft".equals(tabla.getNamespace())) {
            return;
        }
        String ruta = tabla.getPath();
        if (ruta.equals("chests/simple_dungeon") || ruta.equals("chests/abandoned_mineshaft")) {
            event.getTable().addPool(LootPool.lootPool().name("codecinis_notas").add(LootTableReference.lootTableReference(NOTAS)).build());
        }
    }
}
