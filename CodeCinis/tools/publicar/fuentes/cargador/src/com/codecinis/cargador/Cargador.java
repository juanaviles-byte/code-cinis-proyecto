package com.codecinis.cargador;

import com.mojang.logging.LogUtils;
import cpw.mods.modlauncher.Launcher;
import cpw.mods.modlauncher.api.TypesafeMap;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraftforge.fml.loading.EarlyLoadingException;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;
import org.slf4j.Logger;

/**
 * Lo único que va en {@code mods}. Antes de que Forge busque mods, elige la versión de Code Cinis guardada en
 * {@code codecinis/versiones}, la revisa y la entrega. Deja a mano, en el tablón de ModLauncher, con quién habla la ventana.
 */
public final class Cargador extends AbstractJarFileModLocator {
    /** Nombre con que el mod lo encuentra. No cambiar: el cargador no se vuelve a instalar. */
    public static final String TABLON = "codecinis.cargador";
    private static final Logger LOG = LogUtils.getLogger();

    @Override
    public String name() { return "codecinis cargador"; }

    @Override
    public void initArguments(Map<String, ?> a) { }

    @Override
    public Stream<Path> scanCandidates() {
        Path juego = FMLPaths.GAMEDIR.get();
        Sueltos.Suelto s = Sueltos.busca(juego.resolve("mods"));
        Ficha f = null;
        try {
            Properties p = new Properties();
            try (InputStream in = Cargador.class.getResourceAsStream("/cargador.properties")) { p.load(new InputStreamReader(in, StandardCharsets.UTF_8)); }
            Deposito d = new Deposito(juego.resolve("codecinis").resolve("versiones"), Firma.llaves(p.getProperty("llaves", "")));
            // El que está en «mods» manda solo si es igual o más nuevo; así nunca hay dos.
            String activa = d.dato("siguiente").isEmpty() ? d.dato("activa") : d.dato("siguiente");
            boolean mandaElSuelto = s != null && !activa.isEmpty() && Version.compara(s.version(), activa) >= 0;
            if (!mandaElSuelto) {
                f = d.elige();
                mandaElSuelto = f == null && s != null || f != null && s != null && Version.compara(s.version(), f.version) >= 0;
            }
            Map<String, String> extra = new HashMap<>();
            if (s != null) {
                extra.put("suelto", s.archivo());
                extra.put("suelto.version", s.version());
                extra.put("suelto.manda", mandaElSuelto ? "si" : "no");
            }
            if (mandaElSuelto) f = null;
            Red red = null;
            try {
                red = new Red(p.getProperty("direccion", ""));
            } catch (IOException e) {
                LOG.warn("Code Cinis: sin actualizaciones, {}", e.getMessage());
            }
            publica(new Actualizador(d, red, p.getProperty("canal", "pruebas"), f, extra));
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            LOG.error("Code Cinis: el cargador no pudo leer sus versiones", e);
        }
        if (s != null) LOG.warn("Code Cinis: queda un JAR en «mods» ({}, versión {}). Sácalo: ya no va ahí.", s.archivo(), s.version());
        if (f != null) {
            LOG.info("Code Cinis: se usa la versión {}", f.version);
            return Stream.of(juego.resolve("codecinis").resolve("versiones").resolve(f.archivo));
        }
        if (s != null) return Stream.empty();
        // Abrir un mundo sin el mod le borraría lo suyo: mejor no partir y decir qué hacer.
        throw new EarlyLoadingException("Code Cinis: no hay ninguna versión que sirva", null, List.of(new EarlyLoadingException.ExceptionData(
                "Falta Code Cinis. Copia otra vez la carpeta «codecinis» del paquete junto a la carpeta «mods». Tus mundos no se tocaron.")));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void publica(Function<Map<String, String>, Map<String, String>> a) {
        TypesafeMap t = Launcher.INSTANCE.blackboard();
        t.computeIfAbsent((TypesafeMap.Key) TypesafeMap.Key.getOrCreate(t, TABLON, Function.class), k -> a);
    }
}
