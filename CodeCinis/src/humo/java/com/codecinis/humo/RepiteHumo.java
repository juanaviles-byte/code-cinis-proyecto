package com.codecinis.humo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Rotation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Repite las inestables muchas veces. Solo para buscar causas. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class RepiteHumo {
    @GameTestGenerator
    public static Collection<TestFunction> repite() {
        List<TestFunction> l = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            int k = i;
            l.add(new TestFunction("rep_e" + i, "rep_errante" + i, "codecinis_humo:sima", Rotation.NONE, 300, 0, true, AlquimistaErranteHumo::erranteSoplaVidrio));
            if (i < 6) l.add(new TestFunction("rep_v" + i / 3, "rep_vigia" + i, "codecinis_humo:sima", Rotation.NONE, 900, 0, true, VigiaHumo::vigiaEncumbra));
            if (i < 10) l.add(new TestFunction("rep_m" + i / 10, "rep_monarca" + i, "codecinis_humo:sima", Rotation.NONE, 200, 0, true, MonarcaHumo::monarcaEspecialPorCadaSilueta));
        }
        return l;
    }
}
