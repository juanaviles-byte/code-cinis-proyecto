package com.codecinis.humo;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.data.Definitions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Lo que debe funcionar en un servidor, donde no existen las clases gráficas. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class ServerChecks {
    @GameTest(template = "vacio")
    public static void elModCargaSinClasesGraficas(GameTestHelper helper) {
        helper.assertFalse(new ItemStack(CodeCinis.BOOK.get()).isEmpty(), "El libro no está registrado");
        Definitions.ALL.forEach(loader ->
                helper.assertFalse(loader.all().isEmpty(), "Sin datos en " + loader.folder()));
        // La prueba trae a propósito dos páginas con el mismo index y una con un campo de más (src/humo/resources).
        helper.assertTrue(Definitions.PAGES.get(page("humo_repetida_a")) == null
                && Definitions.PAGES.get(page("humo_repetida_b")) == null, "Las páginas repetidas no se rechazaron");
        helper.assertTrue(Definitions.PAGES.get(page("humo_campo_de_mas")) != null
                && Definitions.PAGES.get(page("chispa")) != null, "Se perdió una página válida");
        Player player = helper.makeMockPlayer();
        helper.assertTrue(player.getCapability(PlayerDataEvents.DATA).isPresent(), "El jugador no tiene datos");
        CodeCinisColecciones.get(helper.getLevel().getServer()).of(player.getUUID()).sew(0);
        helper.succeed();
    }

    private static ResourceLocation page(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, name);
    }
}
