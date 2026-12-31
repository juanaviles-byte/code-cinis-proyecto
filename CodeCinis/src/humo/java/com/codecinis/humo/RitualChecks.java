package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.CodeCinis;
import com.codecinis.alchemy.GrandAlchemist;
import com.codecinis.ritual.PedestalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** El Pedestal de Resonancia y el Alambique de Campo: el camino a Gran Alquimista, jugando. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class RitualChecks {
    private static void use(TestPlayer test, BlockPos pedestal) {
        use(test, pedestal, InteractionHand.MAIN_HAND);
    }

    private static void use(TestPlayer test, BlockPos pedestal, InteractionHand hand) {
        test.level.getBlockState(pedestal).use(test.level, test.player, hand,
                new BlockHitResult(Vec3.atCenterOf(pedestal), Direction.UP, pedestal, false));
    }

    @GameTest(template = "vacio")
    public static void elAlambiqueCompletoVuelveGranAlquimistaYNadaSePierdeSiFalta(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            // Lejos del suelo de la prueba, para que nada de alrededor cuente.
            BlockPos pedestal = helper.absolutePos(new BlockPos(1, 2, 1)).offset(0, 20, -30);
            test.level.setBlockAndUpdate(pedestal.below(), Blocks.STONE.defaultBlockState());
            test.level.setBlockAndUpdate(pedestal, CodeCinis.PEDESTAL.get().defaultBlockState());
            test.level.setBlockAndUpdate(pedestal.offset(0, 0, 2), Blocks.CAULDRON.defaultBlockState());
            test.level.setBlockAndUpdate(pedestal.offset(0, -1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
            check(test.level.getBlockEntity(pedestal) instanceof PedestalBlockEntity, "El Pedestal no guarda nada: le falta su contenido");
            PedestalBlockEntity entity = (PedestalBlockEntity) test.level.getBlockEntity(pedestal);

            // Falta el pararrayos y la fogata está apagada: recibe el frasco, no cumple nada, y al usarlo otra vez lo devuelve.
            test.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            use(test, pedestal);
            check(entity.item().is(Items.GLASS_BOTTLE) && test.player.getMainHandItem().isEmpty(), "El Pedestal no recibió el frasco");
            check(!GrandAlchemist.is(test.player), "Cumplió el ritual sin estar completo");
            use(test, pedestal);
            check(entity.item().isEmpty() && test.player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "El frasco no volvió al jugador");

            // Completo, girado un cuarto respecto del plano escrito: lo cumple, gasta el frasco y entrega el matraz.
            test.level.setBlockAndUpdate(pedestal.offset(0, -1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            test.level.setBlockAndUpdate(pedestal.offset(0, 0, -2), Blocks.LIGHTNING_ROD.defaultBlockState());
            test.player.getInventory().clearContent();
            test.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            use(test, pedestal);
            check(GrandAlchemist.is(test.player), "El Alambique completo no lo volvió Gran Alquimista");
            check(test.player.getInventory().contains(new ItemStack(CodeCinis.FLASK.get())), "No recibió el matraz");
            check(entity.item().isEmpty() && test.player.getInventory().countItem(Items.GLASS_BOTTLE) == 0, "El frasco no se gastó");

            // Otra vez, ya siendo Gran Alquimista y con su matraz: no gasta el frasco ni entrega otro matraz.
            entity.rest(0);
            test.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS_BOTTLE));
            use(test, pedestal, InteractionHand.OFF_HAND);
            check(entity.item().is(Items.GLASS_BOTTLE), "El Pedestal no recibió el segundo frasco");
            use(test, pedestal, InteractionHand.OFF_HAND);
            check(test.player.getInventory().countItem(CodeCinis.FLASK.get()) == 1, "Recibió un segundo matraz");
            check(test.player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "Perdió el frasco sin motivo");
            test.rejoin();
            check(GrandAlchemist.is(test.player), "Perdió la clase al volver a entrar");
        }
        helper.succeed();
    }
}
