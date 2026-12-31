package com.codecinis.objetos;

import com.codecinis.CodeCinis;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/**
 * Las vetas, los minerales y lo que se fabrica con ellos. Donde estan, que sueltan y con que recetas se usan lo dicen los datos, que
 * salen de tools/objetos/hornea.py. Lo que hace cada mineral en un arma ya estaba escrito en la herreria.
 */
public final class Minas {
    private static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, CodeCinis.ID); private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    /** Los seis minerales, por el nombre que ya tienen en la herreria. */
    public static final List<String> MINERALES = List.of("cinisita", "vigilita", "umbrio", "ambar_de_raiz", "glosita", "lunaria");
    public static final List<String> PIEZAS = List.of("barra_templada", "vidrio_de_vigilia", "pano_umbrio", "resina_cocida", "peon_de_glosita", "tinta_de_luna", "cordel_de_fibra", "fieltro", "chapa_de_retazo");
    static {
        for (String n : MINERALES) {
            Properties p = switch (n) {
                case "cinisita" -> Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5F, 3).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().lightLevel(s -> 3);
                case "umbrio" -> Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5F, 3).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops();
                case "ambar_de_raiz" -> Properties.of().mapColor(MapColor.DIRT).strength(.8F).sound(SoundType.ROOTED_DIRT);
                case "lunaria" -> Properties.of().mapColor(MapColor.STONE).strength(3, 3).sound(SoundType.STONE).requiresCorrectToolForDrops().lightLevel(s -> 2);
                default -> Properties.of().mapColor(MapColor.STONE).strength(3, 3).sound(SoundType.STONE).requiresCorrectToolForDrops();
            };
            RegistryObject<Block> b = BLOQUES.register("veta_de_" + n, () -> new DropExperienceBlock(p, UniformInt.of(1, 4))); OBJETOS.register("veta_de_" + n, () -> new BlockItem(b.get(), new Item.Properties())); OBJETOS.register(n, () -> new Item(new Item.Properties()));
        }
        for (String n : PIEZAS) OBJETOS.register(n, () -> new Item(new Item.Properties())); OBJETOS.register("mesa_de_viaje", () -> new MesaDeViaje(new Item.Properties().stacksTo(1)));
    }
    private Minas() { }
    public static void conecta(IEventBus bus) { BLOQUES.register(bus); OBJETOS.register(bus); }

    /** Una mesa de trabajo que se lleva en la mano. */
    private static final class MesaDeViaje extends Item {
        MesaDeViaje(Item.Properties p) { super(p); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand m) {
            if (p instanceof ServerPlayer s) { s.openMenu(new SimpleMenuProvider((id, inv, q) -> new CraftingMenu(id, inv, ContainerLevelAccess.create(l, s.blockPosition())) { @Override public boolean stillValid(Player x) { return x.isAlive() && (x.getMainHandItem().getItem() instanceof MesaDeViaje || x.getOffhandItem().getItem() instanceof MesaDeViaje); } }, Component.translatable("item.codecinis.mesa_de_viaje"))); l.playSound(null, s.blockPosition(), net.minecraft.sounds.SoundEvents.WOOD_PLACE, net.minecraft.sounds.SoundSource.PLAYERS, .6F, 1.3F); }
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(m), l.isClientSide);
        }
    }
}
