package com.codecinis.core.data;

import com.codecinis.core.FixedNumbers;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

/**
 * Todo el contenido en JSON de Code Cinis, leído y revisado de una sola vez. El juego y las pruebas usan el mismo
 * camino: {@link #load}. Lo que no pasa la revisión queda fuera con un mensaje que nombra el archivo.
 */
public final class Catalog extends SimplePreparableReloadListener<Map<String, Map<ResourceLocation, JsonElement>>> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();

    public final DefinitionLoader<VocabularyDef> vocabulary = new DefinitionLoader<>("vocabulary", VocabularyDef.CODEC, null);
    public final DefinitionLoader<PageDef> pages = new DefinitionLoader<>("pages", PageDef.CODEC, PageDef::id);
    public final DefinitionLoader<MissionDef> missions =
            new DefinitionLoader<>("missions", MissionDef.CODEC, MissionDef::id);
    public final DefinitionLoader<MeaningDef> meanings =
            new DefinitionLoader<>("mind/meanings", MeaningDef.CODEC, MeaningDef::id);
    public final DefinitionLoader<LinesDef> lines = new DefinitionLoader<>("mind/lines", LinesDef.CODEC, LinesDef::id);
    public final DefinitionLoader<ArchetypeDef> archetypes =
            new DefinitionLoader<>("archetypes", ArchetypeDef.CODEC, ArchetypeDef::id);
    public final DefinitionLoader<RitualDef> rituals = new DefinitionLoader<>("rituals", RitualDef.CODEC, RitualDef::id);
    public final DefinitionLoader<DialogueDef> dialogues =
            new DefinitionLoader<>("dialogue", DialogueDef.CODEC, DialogueDef::id);
    /** Las siete carpetas de contenido, sin el vocabulario. */
    public final List<DefinitionLoader<?>> content =
            List.of(pages, missions, meanings, lines, archetypes, rituals, dialogues);

    private Vocabulary words = new Vocabulary(List.of());

    public Vocabulary words() {
        return words;
    }

    @Override
    protected Map<String, Map<ResourceLocation, JsonElement>> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Map<ResourceLocation, JsonElement>> found = new HashMap<>();
        folders().forEach(folder -> {
            Map<ResourceLocation, JsonElement> files = new HashMap<>();
            SimpleJsonResourceReloadListener.scanDirectory(manager, folder, GSON, files);
            found.put(folder, files);
        });
        return found;
    }

    @Override
    protected void apply(Map<String, Map<ResourceLocation, JsonElement>> found, ResourceManager manager,
            ProfilerFiller profiler) {
        try {
            load(found::get).log(LOGGER);
            LOGGER.info("Code Cinis: {}", content.stream()
                    .map(loader -> loader.all().size() + " en " + loader.folder()).collect(Collectors.joining(", ")));
        } catch (RuntimeException e) {
            // Un fallo de la revisión no debe cerrar el juego: se sigue con lo que haya quedado leído.
            LOGGER.error("Code Cinis: la revisión de los JSON falló", e);
        }
    }

    private List<String> folders() {
        List<String> folders = new ArrayList<>(List.of(vocabulary.folder()));
        content.forEach(loader -> folders.add(loader.folder()));
        return folders;
    }

    /** Lee todas las carpetas desde {@code source} (carpeta → archivos) y las revisa. */
    public Report load(Function<String, Map<ResourceLocation, JsonElement>> source) {
        Report report = new Report();
        vocabulary.read(filesOf(source, vocabulary), report);
        content.forEach(loader -> loader.read(filesOf(source, loader), report));
        words = new Vocabulary(vocabulary.all());
        review(report);
        return report;
    }

    private static Map<ResourceLocation, JsonElement> filesOf(Function<String, Map<ResourceLocation, JsonElement>> source,
            DefinitionLoader<?> loader) {
        Map<ResourceLocation, JsonElement> files = source.apply(loader.folder());
        return files == null ? Map.of() : files;
    }

    /** El orden importa: primero lo que otros citan. Así un archivo rechazado arrastra a quien dependía de él. */
    private void review(Report report) {
        rejectRepeated(pages, PageDef::index, "el index", report);
        rejectRepeated(archetypes, ArchetypeDef::number, "el number", report);
        keep(meanings, report, (def, faults) -> {
            fact(def.fact(), "fact", faults);
            when(def.when(), "when", faults);
        });
        keep(archetypes, report, (def, faults) -> {
            def.essence().rankDeeds().forEach(deed -> fact(deed.fact(), "essence.rank_deeds", faults));
            def.originEcho().from().keySet().forEach(origin ->
                    exists(origin, archetypes, "originEcho.from", faults));
        });
        repeated(archetypes, def -> def.essence().verb()).forEach((verb, ids) -> report.error(
                "essence.verb repetido en " + names(archetypes, ids) + ": «" + verb
                        + "». Cada clase necesita una capacidad que ninguna otra tenga. Siguen cargadas."));
        keep(rituals, report, (def, faults) -> exists(def.archetype(), archetypes, "archetype", faults));
        rejectRepeated(rituals, RitualDef::combination, "la combinación", report);
        keep(missions, report, (def, faults) -> {
            if (FixedNumbers.MISSIONS.of(def.id().getPath()).isEmpty()) {
                faults.add("no tiene número fijo en codecinis_numeros.json");
            }
            List<MissionDef.Step> steps = new ArrayList<>(def.trail());
            steps.add(0, def.start());
            steps.forEach(step -> {
                fact(step.fact(), "fact", faults);
                when(step.when(), "when", faults);
            });
            def.outcomes().forEach(outcome -> {
                fact(outcome.fact(), "outcomes.fact", faults);
                outcome.meaning().ifPresent(id -> exists(id, meanings, "outcomes.meaning", faults));
                outcome.rewardPage().ifPresent(id -> exists(id, pages, "outcomes.reward_page", faults));
            });
        });
        Set<String> understood = meanings.all().stream().map(MeaningDef::meaning).collect(Collectors.toSet());
        keep(lines, report, (def, faults) -> def.lines().forEach(line -> {
            when(line.when(), "when", faults);
            line.moment().filter(moment -> !words.knowsMoment(moment)).ifPresent(moment ->
                    faults.add("moment «" + moment + "» no está en la lista de momentos de vocabulary/"));
            // Lo que se dice cada vez que ocurre (note) no se recuerda: no necesita número.
            line.key().filter(key -> !line.note() && FixedNumbers.LINES.of(key).isEmpty()).ifPresent(key ->
                    faults.add("key «" + key + "» no tiene número fijo en codecinis_numeros.json"));
        }));
        // Dos frases con el mismo nombre no se distinguen en una partida guardada: salen los dos archivos.
        Map<String, List<ResourceLocation>> owners = new TreeMap<>();
        lines.ids().forEach(id -> lines.get(id).lines().forEach(line -> line.key().ifPresent(key -> {
            owners.computeIfAbsent(key, k -> new ArrayList<>()).add(id);
        })));
        owners.forEach((key, files) -> {
            if (files.size() > 1) {
                report.error(files.stream().distinct().map(lines::name).collect(Collectors.joining(" y "))
                        + ": la frase «" + key + "» está repetida. Se rechazan hasta que quede una sola.");
                files.forEach(lines::reject);
            }
        });
        // Dos preguntas con el mismo order compartirían el bit con que se recuerda si se contestó.
        Map<Integer, List<ResourceLocation>> asked = new TreeMap<>();
        lines.ids().forEach(id -> lines.get(id).lines().stream().filter(LinesDef.Line::asks)
                .forEach(line -> asked.computeIfAbsent(line.order(), k -> new ArrayList<>()).add(id)));
        asked.forEach((order, files) -> {
            if (files.size() > 1) {
                report.error(files.stream().distinct().map(lines::name).collect(Collectors.joining(" y "))
                        + ": hay dos preguntas con order " + order + ". Se rechazan hasta que quede una sola.");
                files.forEach(lines::reject);
            }
        });
        // Una frase que responde a un significado inexistente no hace daño: nunca se dirá. Se avisa sin perder el resto.
        lines.all().forEach(def -> def.lines().forEach(line -> line.meaning()
                .filter(meaning -> !understood.contains(meaning)).ifPresent(meaning -> report.warn(
                        lines.name(def.id()) + ": la frase «" + line.text().orElse("") + "» responde a meaning «" + meaning
                                + "», que ninguna regla de mind/meanings produce. Nunca se dirá."))));
        keep(dialogues, report, (def, faults) -> def.replies().forEach(reply -> when(reply.when(), "when", faults)));
        possibleTies(report);
    }

    private interface Check<T> {
        void run(T def, List<String> faults);
    }

    private <T> void keep(DefinitionLoader<T> loader, Report report, Check<T> check) {
        for (ResourceLocation id : List.copyOf(loader.ids())) {
            List<String> faults = new ArrayList<>();
            check.run(loader.get(id), faults);
            if (!faults.isEmpty()) {
                loader.reject(id);
                report.error(loader.name(id) + ": archivo rechazado. "
                        + faults.stream().distinct().collect(Collectors.joining("; ")));
            }
        }
    }

    private void fact(String fact, String field, List<String> faults) {
        if (!words.knowsFact(fact)) {
            faults.add(field + " «" + fact + "» no está en la lista de hechos de vocabulary/");
        }
    }

    private void when(When when, String field, List<String> faults) {
        when.range().keySet().stream().filter(number -> !words.knowsNumber(number)).forEach(number ->
                faults.add(field + ".range «" + number + "» no está en la lista de números de vocabulary/"));
        List<String> used = new ArrayList<>(when.has());
        used.addAll(when.lacks());
        used.stream().filter(mark -> !words.knowsMark(mark)).forEach(mark ->
                faults.add(field + " «" + mark + "» no está en la lista de marcas de vocabulary/"));
    }

    private static void exists(ResourceLocation id, DefinitionLoader<?> where, String field, List<String> faults) {
        if (where.get(id) == null) {
            faults.add(field + " «" + id + "» no existe en " + where.folder() + "/ (o fue rechazado)");
        }
    }

    private static <T> Map<Object, List<ResourceLocation>> repeated(DefinitionLoader<T> loader, Function<T, Object> key) {
        Map<Object, List<ResourceLocation>> groups = new TreeMap<>(java.util.Comparator.comparing(Object::toString));
        loader.ids().forEach(id ->
                groups.computeIfAbsent(key.apply(loader.get(id)), k -> new ArrayList<>()).add(id));
        groups.values().removeIf(ids -> ids.size() < 2);
        return groups;
    }

    /** Dos archivos con el mismo valor no se pueden distinguir en una partida guardada: salen los dos. */
    private static <T> void rejectRepeated(DefinitionLoader<T> loader, Function<T, Object> key, String what,
            Report report) {
        repeated(loader, key).forEach((value, ids) -> {
            report.error(names(loader, ids) + " tienen " + what + " repetido (" + value
                    + "). Se rechazan todos hasta que uno cambie; el progreso guardado no se toca.");
            ids.forEach(loader::reject);
        });
    }

    private static String names(DefinitionLoader<?> loader, List<ResourceLocation> ids) {
        return ids.stream().map(loader::name).collect(Collectors.joining(" y "));
    }

    /** Dos reglas del mismo hecho, igual de fuertes, que podrían cumplirse a la vez: conviene darles prioridad. */
    private void possibleTies(Report report) {
        List<MeaningDef> rules = new ArrayList<>(meanings.all());
        Set<String> seen = new HashSet<>();
        for (MeaningDef one : rules) {
            for (MeaningDef other : rules) {
                if (one.id().compareTo(other.id()) < 0 && one.fact().equals(other.fact())
                        && one.sameStrength(other) && !one.when().excludes(other.when())
                        && seen.add(one.id() + "|" + other.id())) {
                    report.warn(meanings.name(one.id()) + " y " + meanings.name(other.id())
                            + " pueden empatar al interpretar «" + one.fact() + "». Ganaría "
                            + meanings.name(one.id()) + " por orden alfabético; dale priority a una.");
                }
            }
        }
    }
}
