package com.arcanecontroller.client.config;

import com.arcanecontroller.ArcaneController;
import com.arcanecontroller.core.binding.BindingParser;
import com.arcanecontroller.core.binding.DefaultBindings;
import com.arcanecontroller.core.binding.Layer;
import com.arcanecontroller.core.binding.RetiredBindings;
import com.arcanecontroller.core.config.MotionSettings;
import com.arcanecontroller.core.config.Profile;
import com.arcanecontroller.core.config.ProfileSet;
import com.arcanecontroller.core.config.ScreenSettings;
import com.arcanecontroller.core.config.SettingsValidator;
import com.arcanecontroller.core.config.TuningSetting;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Configuración de cliente ({@code arcanecontroller-client.toml}): diagnóstico y compatibilidad (etapa 3, TD-007),
 * movimiento y cámara (etapa 4, TD-008), asignaciones de botones (etapa 5, TD-009), pantallas (etapa 6, TD-010) y perfiles (etapa 7, TD-011).
 * Forge la carga antes de {@code FMLClientSetupEvent} y la recarga al editar el archivo.
 */
public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue DUMP_STATE;
    private static final ForgeConfigSpec.BooleanValue FORCE_ENABLE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXTRA_MOD_IDS;
    private static final ForgeConfigSpec.BooleanValue SIMULATE_BACKEND_FAILURE;
    private static final ForgeConfigSpec.ConfigValue<Integer> ACTIVE_PROFILE;
    /** Un grupo de claves por perfil; el 1 son las secciones de la raíz (TD-011). */
    private static final List<ProfileKeys> PROFILES;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Diagnóstico del mando").push("diagnostics");
        DUMP_STATE = builder
                .comment("Escribe en el registro (latest.log) el estado de ejes y botones cada vez que cambia.",
                        "Solo para diagnosticar; se puede cambiar con el juego abierto.")
                .define("dumpState", false);
        builder.pop();

        builder.comment("Perfiles: cada uno tiene su sensibilidad, sus zonas muertas y sus botones.",
                "El perfil 1 son las secciones movement, camera, sticks, screen y bindings; los demás, profile2 y",
                "profile3. También se cambian en el juego: Mods > Arcane Controller > Config.").push("profiles");
        ACTIVE_PROFILE = builder
                .comment("Perfil activo: de 1 a " + ProfileSet.COUNT + ".")
                .define("active", ProfileSet.DEFAULT_ACTIVE,
                        value -> value instanceof Integer number && ProfileSet.isValidNumber(number));
        builder.pop();

        List<ProfileKeys> profiles = new ArrayList<>();
        profiles.add(new ProfileKeys(builder, List.of()));
        for (int number = 2; number <= ProfileSet.COUNT; number++) {
            String section = "profile" + number;
            builder.comment("Perfil " + number + ": las mismas opciones que el perfil 1").push(section);
            profiles.add(new ProfileKeys(builder, List.of(section)));
            builder.pop();
        }
        PROFILES = List.copyOf(profiles);

        builder.comment("Convivencia con otros mods de mando").push("compat");
        FORCE_ENABLE = builder
                .comment("Si hay otro mod de mando (Controllable, Controlify...), Arcane Controller no lee el mando.",
                        "true = leerlo igualmente (pueden actuar los dos a la vez). Requiere reiniciar el juego.")
                .define("forceEnable", false);
        EXTRA_MOD_IDS = builder
                .comment("Modid de otros mods de mando que deben detectarse, además de controllable y controlify.",
                        "Requiere reiniciar el juego.")
                .defineListAllowEmpty("extraControllerModIds", List.of(), value -> value instanceof String);
        builder.pop();

        builder.comment("Depuración: no actives estas opciones para jugar").push("debug");
        SIMULATE_BACKEND_FAILURE = builder
                .comment("true = simula un fallo de la lectura del mando: el mando se desactiva hasta reiniciar.")
                .define("simulateBackendFailure", false);
        builder.pop();
        SPEC = builder.build();
    }

    private static volatile ClientSettings current = ClientSettings.DEFAULTS;
    /** Archivo cargado por Forge; {@code null} hasta entonces. */
    private static volatile ModConfig loaded;
    private static volatile boolean lastSaveFailed;

    private ClientConfig() {
    }

    /** Valores actuales; antes de cargarse el archivo, los de por defecto. */
    public static ClientSettings current() {
        return current;
    }

    /** El último intento de guardar falló (aviso en la pantalla de configuración). */
    public static boolean lastSaveFailed() {
        return lastSaveFailed;
    }

    public static void register(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, SPEC);
        context.getModEventBus().addListener(ClientConfig::onLoading);
        context.getModEventBus().addListener(ClientConfig::onReloading);
    }

    private static void onLoading(ModConfigEvent.Loading event) {
        if (isOurs(event.getConfig())) {
            loaded = event.getConfig();
            publish();
        }
    }

    // Llega desde el hilo del vigilante de archivos: solo se publica un objeto inmutable.
    private static void onReloading(ModConfigEvent.Reloading event) {
        if (isOurs(event.getConfig())) {
            ClientSettings before = current;
            publish();
            // Al crear o corregir el archivo, Forge lo recarga varias veces sin cambios: solo se avisa si cambia.
            if (!current.equals(before)) {
                ArcaneController.LOGGER.info("Configuración de Arcane Controller recargada: {}", current);
            }
        }
    }

    private static boolean isOurs(ModConfig config) {
        return ArcaneController.MODID.equals(config.getModId()) && config.getType() == ModConfig.Type.CLIENT;
    }

    /**
     * Guarda los perfiles y los aplica (pantalla de configuración y cambio de perfil). Solo en el hilo principal.
     * <p>
     * Forge abre el archivo con guardado automático: un {@code ConfigValue#set} por valor escribiría el archivo cada
     * vez, y una recarga intermedia del vigilante podría perder cambios (TD-011). Por eso se escriben los valores en
     * las subsecciones, que no guardan solas, y el archivo se guarda una vez.
     *
     * @return {@code false} si no se pudo guardar; el juego sigue
     */
    public static boolean save(ProfileSet profiles) {
        boolean saved = write(profiles);
        lastSaveFailed = !saved;
        return saved;
    }

    /**
     * Cambia los botones que apuntan a Iron's Spells por los de Code Cinis, si el primero ya no está y el segundo sí
     * (TD-013). Antes copia el archivo; si la copia falla, no cambia nada.
     */
    public static void replaceRetiredBindings() {
        ModList mods = ModList.get();
        ModConfig config = loaded;
        if (config == null || !mods.isLoaded("codecinis") || mods.isLoaded("irons_spellbooks")) {
            return;
        }
        ProfileSet before = current.profiles();
        ProfileSet after = RetiredBindings.replace(before);
        if (after.equals(before)) {
            return;
        }
        Path file = config.getFullPath();
        Path copy = file.resolveSibling(file.getFileName() + ".antes-de-codecinis");
        try {
            if (Files.notExists(copy)) {
                Files.copy(file, copy);
            }
        } catch (IOException e) {
            ArcaneController.LOGGER.error("Mando: no se pudo respaldar {}; los botones quedan como estaban.", file, e);
            return;
        }
        if (save(after)) {
            ArcaneController.LOGGER.info("Mando: los botones de Iron's Spells pasan a Code Cinis en los perfiles que los "
                    + "tenían. Respaldo: {}", copy);
        }
    }

    private static boolean write(ProfileSet profiles) {
        ModConfig config = loaded;
        if (config == null || !SPEC.isLoaded()) {
            ArcaneController.LOGGER.warn("Mando: la configuración aún no está cargada; no se guardan los cambios.");
            return false;
        }
        ProfileSet before = current.profiles();
        if (profiles.equals(before)) {
            return true;
        }
        try {
            CommentedConfig data = config.getConfigData();
            put(data, ACTIVE_PROFILE.getPath(), profiles.active());
            for (int i = 0; i < PROFILES.size(); i++) {
                PROFILES.get(i).write(data, before.profiles().get(i), profiles.profiles().get(i));
            }
            SPEC.save();
            SPEC.afterReload();
            // Sin releer los valores: el vigilante puede estar recargando el archivo en su hilo. Al terminar, publica
            // lo leído, con sus avisos.
            ClientSettings old = current;
            current = new ClientSettings(old.dumpState(), old.simulateBackendFailure(), old.forceEnable(),
                    old.extraControllerModIds(), profiles, old.messages());
            ArcaneController.LOGGER.info("Mando: configuración guardada (perfil activo {}).", profiles.active());
            return true;
        } catch (RuntimeException e) {
            ArcaneController.LOGGER.error("Mando: no se pudo guardar arcanecontroller-client.toml.", e);
            return false;
        }
    }

    /** Escribe en la subsección, no en la raíz, para no disparar el guardado automático. */
    private static void put(CommentedConfig data, List<String> path, Object value) {
        Config section = data.get(path.subList(0, path.size() - 1));
        section.set(List.of(path.get(path.size() - 1)), value);
    }

    private static void publish() {
        List<String> messages = new ArrayList<>();
        List<Profile> profiles = new ArrayList<>();
        for (ProfileKeys keys : PROFILES) {
            profiles.add(keys.read(messages));
        }
        current = new ClientSettings(DUMP_STATE.get(), SIMULATE_BACKEND_FAILURE.get(), FORCE_ENABLE.get(),
                strings(EXTRA_MOD_IDS.get()), new ProfileSet(ACTIVE_PROFILE.get(), profiles), messages);
    }

    private static List<String> strings(List<? extends String> values) {
        List<String> result = new ArrayList<>();
        for (Object value : values) {
            result.add(String.valueOf(value));
        }
        return result;
    }

    /** Claves de un perfil en el archivo. */
    private static final class ProfileKeys {
        private final String label;
        private final Map<TuningSetting, ForgeConfigSpec.DoubleValue> tuning = new EnumMap<>(TuningSetting.class);
        private final ForgeConfigSpec.BooleanValue invertX;
        private final ForgeConfigSpec.BooleanValue invertY;
        private final ForgeConfigSpec.ConfigValue<List<? extends String>> gameBindings;
        private final ForgeConfigSpec.ConfigValue<List<? extends String>> screenBindings;

        /** El constructor de Forge ya está dentro de la sección {@code prefix}. */
        ProfileKeys(ForgeConfigSpec.Builder builder, List<String> prefix) {
            label = prefix.isEmpty() ? "" : String.join(".", prefix) + ".";

            builder.comment("Movimiento con el stick izquierdo. Los cambios se aplican sin reiniciar.")
                    .push("movement");
            define(builder, TuningSetting.MOVEMENT_DEADZONE,
                    "Zona muerta del stick izquierdo: por debajo de este valor no se mueve (evita la deriva).");
            builder.pop();

            builder.comment("Cámara con el stick derecho. Los cambios se aplican sin reiniciar.").push("camera");
            define(builder, TuningSetting.CAMERA_DEADZONE,
                    "Zona muerta del stick derecho: por debajo de este valor la cámara no gira.");
            define(builder, TuningSetting.HORIZONTAL_SPEED,
                    "Giro horizontal con el stick a fondo, en grados por segundo (sensibilidad).");
            define(builder, TuningSetting.VERTICAL_SPEED,
                    "Giro vertical con el stick a fondo, en grados por segundo (sensibilidad).");
            define(builder, TuningSetting.RESPONSE_EXPONENT,
                    "Curva de respuesta: 1 = lineal; más alto = más precisión con el stick poco inclinado.");
            invertX = builder
                    .comment("true = invertir el giro horizontal.")
                    .define("invertX", false);
            invertY = builder
                    .comment("true = invertir el giro vertical (empujar hacia arriba mira hacia abajo).")
                    .define("invertY", false);
            builder.pop();

            builder.comment("Ambos sticks").push("sticks");
            define(builder, TuningSetting.OUTER_DEADZONE,
                    "Zona exterior: desde este valor el stick cuenta como empujado a fondo.");
            builder.pop();

            builder.comment("Pantallas e inventarios: el stick izquierdo mueve el puntero y el derecho desplaza.",
                    "Los cambios se aplican sin reiniciar.").push("screen");
            define(builder, TuningSetting.POINTER_SPEED,
                    "Velocidad del puntero con el stick izquierdo a fondo, en píxeles de la interfaz por segundo.");
            define(builder, TuningSetting.SCROLL_RATE,
                    "Pasos de rueda por segundo con el stick derecho a fondo.");
            builder.pop();

            builder.comment("Asignación de botones (BOTÓN=acción). Los cambios se aplican sin reiniciar.",
                    "Botones: CROSS, CIRCLE, SQUARE, TRIANGLE, L1, R1, L2, R2, L3, R3, SHARE, OPTIONS, PS,",
                    "DPAD_UP, DPAD_DOWN, DPAD_LEFT, DPAD_RIGHT, TOUCHPAD (pulsar el panel táctil).",
                    "Acciones: el nombre de cualquier tecla del juego o de un mod (key.jump, key.attack...),",
                    "hotbar.next, hotbar.previous, pause, profile.next (siguiente perfil),",
                    "config.open (abrir la configuración del mando) o none.",
                    "En pantallas: close, mouse.left, mouse.right, quick_move (mover pila), scroll.up, scroll.down,",
                    "navigate.up, navigate.down, navigate.left, navigate.right (saltar entre ranuras o botones).")
                    .push("bindings");
            gameBindings = builder
                    .comment("En el juego (sin pantalla abierta).")
                    .defineListAllowEmpty("game", DefaultBindings.GAME, value -> value instanceof String);
            screenBindings = builder
                    .comment("Con una pantalla abierta (close equivale a Esc).")
                    .defineListAllowEmpty("screen", DefaultBindings.SCREEN, value -> value instanceof String);
            builder.pop();
        }

        private void define(ForgeConfigSpec.Builder builder, TuningSetting setting, String comment) {
            String name = setting.key().substring(setting.key().indexOf('.') + 1);
            tuning.put(setting, builder.comment(comment)
                    .defineInRange(name, setting.defaultValue(), setting.min(), setting.max()));
        }

        Profile read(List<String> messages) {
            BindingParser.Result bindings =
                    BindingParser.parse(strings(gameBindings.get()), strings(screenBindings.get()));
            bindings.errors().forEach(error -> messages.add(label + "bindings: " + error));
            MotionSettings base = MotionSettings.DEFAULTS;
            Profile profile = new Profile(new MotionSettings(base.movementDeadzone(), base.cameraDeadzone(),
                    base.outerDeadzone(), base.horizontalSpeed(), base.verticalSpeed(), base.responseExponent(),
                    invertX.get(), invertY.get()), ScreenSettings.DEFAULTS, bindings.bindings());
            for (Map.Entry<TuningSetting, ForgeConfigSpec.DoubleValue> entry : tuning.entrySet()) {
                profile = entry.getKey().with(profile, entry.getValue().get());
            }
            SettingsValidator.Result result = SettingsValidator.validate(profile);
            result.warnings().forEach(warning -> messages.add(label + warning));
            return result.profile();
        }

        /** Solo escribe lo que cambia: así se conservan las líneas del archivo que el usuario no tocó. */
        void write(CommentedConfig data, Profile before, Profile after) {
            if (after.equals(before)) {
                return;
            }
            tuning.forEach((setting, value) -> {
                if (setting.get(after) != setting.get(before)) {
                    put(data, value.getPath(), setting.get(after));
                }
            });
            if (after.motion().invertX() != before.motion().invertX()) {
                put(data, invertX.getPath(), after.motion().invertX());
            }
            if (after.motion().invertY() != before.motion().invertY()) {
                put(data, invertY.getPath(), after.motion().invertY());
            }
            writeBindings(data, gameBindings, Layer.GAME, before, after);
            writeBindings(data, screenBindings, Layer.SCREEN, before, after);
        }

        private static void writeBindings(CommentedConfig data, ForgeConfigSpec.ConfigValue<?> value, Layer layer,
                                          Profile before, Profile after) {
            if (!after.bindings().layer(layer).equals(before.bindings().layer(layer))) {
                put(data, value.getPath(), after.bindings().lines(layer));
            }
        }
    }
}
