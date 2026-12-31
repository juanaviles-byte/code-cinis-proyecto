package com.codecinis;

import com.mojang.logging.LogUtils;
import cpw.mods.modlauncher.Launcher;
import cpw.mods.modlauncher.api.TypesafeMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.jetbrains.annotations.Nullable;

/**
 * Cómo habla el mod con {@code codecinis-cargador.jar}: solo textos, por el tablón de ModLauncher. Sin cargador (en
 * desarrollo, o con el mod puesto a mano en «mods») todo contesta vacío y el juego anda igual, sin actualizaciones.
 */
public final class PuenteCargador {
    @Nullable
    private static final Function<Map<String, String>, Map<String, String>> CARGADOR = busca();

    private PuenteCargador() { }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Nullable
    private static Function<Map<String, String>, Map<String, String>> busca() {
        try {
            TypesafeMap t = Launcher.INSTANCE.blackboard();
            return (Function<Map<String, String>, Map<String, String>>) t.get((TypesafeMap.Key) TypesafeMap.Key.getOrCreate(t, "codecinis.cargador", Function.class)).orElse(null);
        } catch (RuntimeException | LinkageError e) {
            LogUtils.getLogger().warn("Code Cinis: sin cargador; las versiones se cambian a mano.", e);
            return null;
        }
    }

    public static boolean hay() { return CARGADOR != null; }

    /** {@code pide("siempre", "valor", "si")}. Devuelve cómo quedó todo; si algo falló, trae «error». */
    public static Map<String, String> pide(String que, String... mas) {
        if (CARGADOR == null) return Map.of();
        Map<String, String> m = new HashMap<>();
        m.put("pide", que);
        for (int i = 0; i + 1 < mas.length; i += 2) m.put(mas[i], mas[i + 1]);
        try {
            return CARGADOR.apply(m);
        } catch (RuntimeException | LinkageError e) {
            return Map.of("error", String.valueOf(e.getMessage()));
        }
    }
}
