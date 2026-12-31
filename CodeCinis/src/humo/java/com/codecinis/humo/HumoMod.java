package com.codecinis.humo;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

/** Prueba automática dentro del juego. No forma parte del JAR de Code Cinis. */
@Mod("codecinis_humo")
public final class HumoMod {
    public HumoMod() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientRun::start);
    }
}
