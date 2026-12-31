package com.codecinis.humo;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

/** Prueba automática dentro del juego. No forma parte del JAR de Code Cinis. */
@Mod("codecinis_humo")
public final class HumoMod {
    public HumoMod() {
        // Las pruebas del servidor comparan con los números de antes de los niveles: se apagan, que para eso está el interruptor.
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == Dist.DEDICATED_SERVER) com.codecinis.core.viva.Niveles.enciende(false);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientRun::start);
    }
}
