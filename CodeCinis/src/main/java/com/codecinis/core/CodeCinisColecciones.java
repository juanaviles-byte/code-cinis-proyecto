package com.codecinis.core;

import com.mojang.logging.LogUtils;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Lo que el libro guarda de cada jugador y no cabe en {@link CodeCinisPlayerData}. Un archivo por mundo. */
public final class CodeCinisColecciones extends SavedData {
    public static final int MAX_BYTES_PER_PLAYER = 4096;
    /** Páginas posibles en todo el mod, numeradas de 0 a 1.023. Cada jugador guarda un bit por página. */
    public static final int PAGES = 1024;
    /** Clases posibles, numeradas de 0 a 127. Cada jugador guarda un byte por clase. */
    public static final int ARCHETYPES = 128;
    /** Gremios posibles, numerados desde 1. El 0 es «ninguno». */
    public static final int GUILDS = 16;
    /** Encargos posibles entre todos los gremios, numerados desde 1. Cada jugador guarda un bit por encargo. */
    public static final int GUILD_TASKS = 128;
    public static final int MAX_GUILD_GRADE = 3;
    public static final int MEMORIES = 24;
    public static final int MEMORY_BYTES = 12;
    /** Misiones que se pueden dar por terminadas, numeradas desde 1. Medio byte por misión. */
    public static final int FINISHED_MISSIONS = 256;
    public static final int ACTIVE_TASKS = 3;
    public static final int ACTIVE_MISSIONS = 3;
    private static final String FILE = "codecinis_colecciones";
    private static final Logger LOGGER = LogUtils.getLogger();

    private final Map<UUID, Entry> players = new HashMap<>();
    /** Claves que este mod no reconoce: se guardan otra vez tal como llegaron. */
    private CompoundTag unknown = new CompoundTag();
    /** Lo leído, si lo guardó un mod más nuevo: se devuelve intacto, porque aquí no se entiende completo. */
    @Nullable
    private CompoundTag newer;

    public static CodeCinisColecciones get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(CodeCinisColecciones::load, CodeCinisColecciones::new, FILE);
    }

    /** Después de cambiar una entrada hay que llamar a {@link #setDirty()} para que se guarde. */
    public Entry of(UUID player) {
        return players.computeIfAbsent(player, id -> new Entry());
    }

    public static CodeCinisColecciones load(CompoundTag tag) {
        CodeCinisColecciones data = new CodeCinisColecciones();
        data.newer = DataVersion.isNewer(tag) ? tag.copy() : null;
        data.unknown = DataVersion.unknown(tag, Set.of("players"));
        for (Tag element : tag.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) element;
            if (saved.hasUUID("id")) {
                Entry entry = Entry.load(saved.getCompound("d"));
                data.players.put(saved.getUUID("id"), entry);
                if (entry.bytes() > MAX_BYTES_PER_PLAYER) {
                    // Nunca se recorta lo guardado: se conserva entero y solo se impide que crezca.
                    LOGGER.warn("Code Cinis: los datos de {} ocupan {} bytes, sobre el límite de {}. Se conservan "
                            + "completos; la colección de clase no podrá crecer hasta que bajen.",
                            saved.getUUID("id"), entry.bytes(), MAX_BYTES_PER_PLAYER);
                }
            }
        }
        return data;
    }

    /** Los datos vienen de un mod más nuevo: se pueden leer, pero los cambios no se guardan. */
    public boolean isFromNewerVersion() {
        return newer != null;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (newer != null) {
            return tag.merge(newer);
        }
        tag.merge(unknown);
        DataVersion.write(tag);
        ListTag list = new ListTag();
        players.forEach((id, entry) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("id", id);
            saved.put("d", entry.save());
            list.add(saved);
        });
        tag.put("players", list);
        return tag;
    }

    public static final class Entry {
        private static final Set<String> KEYS = Set.of("pg", "tn", "rk", "ax", "tr", "bs", "gr", "ms", "mm", "ln", "own",
                "mc", "gt", "gd", "ga", "gq", "mf", "ta", "fs", "fd", "fr", "bk", "us", "dd", "do", "hc", "cf", "bd");

        private final BitSet pages = new BitSet(PAGES);
        private final BitSet torn = new BitSet(PAGES);
        /** Manchas de cada página ({@link PageMark#pack}). Cero: ninguna. */
        private final byte[] marks = new byte[PAGES];
        /** Rango alcanzado en cada clase, más uno. Cero: nunca vivida. */
        private final byte[] ranks = new byte[ARCHETYPES];
        private final byte[] axes = new byte[Axis.values().length];
        private byte trust;
        private long bosses;
        private long grafts;
        /** Tres misiones de cuatro bytes: número de misión, paso y avance. */
        private final int[] missions = new int[ACTIVE_MISSIONS];
        private final byte[] memories = new byte[MEMORIES * MEMORY_BYTES];
        private final SaidLines lines = new SaidLines();
        /** Desenlace de cada misión terminada, de 1 a 15. Cero: sin terminar. */
        private final byte[] finishedMissions = new byte[FINISHED_MISSIONS];
        /** Tres encargos de cuatro bytes: número de encargo en los 8 bits altos y avance en los otros 24. */
        private final int[] tasks = new int[ACTIVE_TASKS];
        private final byte[] guildTrust = new byte[GUILDS];
        /** 0 nada, 1 conocido, 2 miembro, 3 maestro. Se conserva aunque el jugador cambie de gremio. */
        private final byte[] guildGrades = new byte[GUILDS];
        private byte guild;
        private final BitSet guildTasks = new BitSet(GUILD_TASKS);
        private CompoundTag unknown = new CompoundTag();
        /** El libro mismo, cuando no hay ranura de Curios donde llevarlo. */
        @Nullable
        private CompoundTag keptBook;
        /** Colección propia de la clase (almas, fórmulas, especies). Cada clase define su contenido. */
        private CompoundTag own = new CompoundTag();
        /** Cuántas veces se lanzó cada conjuro, de a tres bytes: página (dos) y veces, hasta 255. Solo cambia su dibujo. */
        private byte[] uses = new byte[0];
        /** Deuda nacida de hechizos: el día del mundo y cuánto va ese día. */
        private int spellDebtDay;
        private int spellDebtToday;
        /** Deuda pagada con Brasa, y en qué día. */
        private int paidDay;
        private int paidToday;
        /** El último día del mundo en que Brote hizo crecer un cultivo, más uno. Cero: nunca. */
        private int sproutDay;
        /** De dónde viene la Deuda que hay: {@link DebtOrigin}, un byte cada uno. */
        private final byte[] debtOrigins = new byte[DebtOrigin.values().length];
        /** Los hechos del día y la variedad para subir de rango: {@link Progreso}. */
        private Progreso progress = new Progreso();
        private boolean progressUsed;
        /** Cómo va la confianza del libro y lo que su mente recuerda entre sesiones: {@link Confianza}. */
        private Confianza confianza = new Confianza();
        private boolean confianzaUsed;

        public CompoundTag save() {
            CompoundTag tag = unknown.copy();
            tag.putByteArray("pg", pages.toByteArray());
            tag.putByteArray("tn", torn.toByteArray());
            tag.putByteArray("rk", ranks.clone());
            tag.putByteArray("ax", axes.clone());
            tag.putByte("tr", trust);
            tag.putLong("bs", bosses);
            tag.putLong("gr", grafts);
            tag.putIntArray("ms", missions.clone());
            tag.putByteArray("mm", memories.clone());
            tag.put("own", own.copy());
            putTrimmed(tag, "mc", marksOfSewnPages());
            putTrimmed(tag, "gt", guildTrust);
            putTrimmed(tag, "gd", guildGrades);
            putTrimmed(tag, "gq", guildTasks.toByteArray());
            putTrimmed(tag, "mf", finishedMissionsByHalves());
            lines.save(tag);
            if (Arrays.stream(tasks).anyMatch(task -> task != 0)) {
                tag.putIntArray("ta", tasks.clone());
            }
            if (keptBook != null) {
                tag.put("bk", keptBook.copy());
            }
            if (guild != 0) {
                tag.putByte("ga", guild);
            }
            if (uses.length > 0) {
                tag.putByteArray("us", uses.clone());
            }
            if (spellDebtToday > 0 || paidToday > 0) {
                tag.putIntArray("dd", new int[] {spellDebtDay, spellDebtToday, paidDay, paidToday});
            }
            putTrimmed(tag, "do", debtOrigins);
            if (sproutDay != 0) {
                tag.putInt("bd", sproutDay);
            }
            if (progressUsed) {
                tag.putByteArray("hc", progress.save());
            }
            if (confianzaUsed) {
                tag.putByteArray("cf", confianza.save());
            }
            return tag;
        }

        static Entry load(CompoundTag tag) {
            Entry entry = new Entry();
            entry.unknown = DataVersion.unknown(tag, KEYS);
            entry.pages.or(BitSet.valueOf(tag.getByteArray("pg")));
            entry.readMarks(tag.getByteArray("mc"));
            entry.pages.clear(PAGES, Math.max(PAGES, entry.pages.length()));
            entry.torn.or(BitSet.valueOf(tag.getByteArray("tn")));
            entry.torn.and(entry.pages);
            copy(tag.getByteArray("rk"), entry.ranks);
            copy(tag.getByteArray("ax"), entry.axes);
            entry.trust = (byte) Mth.clamp(tag.getByte("tr"), 0, 100);
            entry.bosses = tag.getLong("bs");
            entry.grafts = tag.getLong("gr");
            int[] missions = tag.getIntArray("ms");
            System.arraycopy(missions, 0, entry.missions, 0, Math.min(missions.length, ACTIVE_MISSIONS));
            copy(tag.getByteArray("mm"), entry.memories);
            entry.lines.load(tag);
            entry.keptBook = tag.contains("bk", Tag.TAG_COMPOUND) ? tag.getCompound("bk").copy() : null;
            byte[] halves = tag.getByteArray("mf");
            for (int slot = 0; slot < Math.min(FINISHED_MISSIONS, halves.length * 2); slot++) {
                entry.finishedMissions[slot] = (byte) (halves[slot / 2] >> slot % 2 * 4 & 0xF);
            }
            int[] tasks = tag.getIntArray("ta");
            System.arraycopy(tasks, 0, entry.tasks, 0, Math.min(tasks.length, ACTIVE_TASKS));
            entry.own = tag.getCompound("own").copy();
            copy(tag.getByteArray("gt"), entry.guildTrust);
            copy(tag.getByteArray("gd"), entry.guildGrades);
            entry.guild = (byte) Mth.clamp(tag.getByte("ga"), 0, GUILDS);
            entry.guildTasks.or(BitSet.valueOf(tag.getByteArray("gq")));
            byte[] uses = tag.getByteArray("us");
            entry.uses = Arrays.copyOf(uses, uses.length / 3 * 3);
            int[] spellDebt = tag.getIntArray("dd");
            if (spellDebt.length >= 2) {
                entry.spellDebtDay = spellDebt[0];
                entry.spellDebtToday = Math.max(0, spellDebt[1]);
            }
            if (spellDebt.length >= 4) {
                entry.paidDay = spellDebt[2];
                entry.paidToday = Math.max(0, spellDebt[3]);
            }
            copy(tag.getByteArray("do"), entry.debtOrigins);
            entry.sproutDay = tag.getInt("bd");
            if (tag.contains("hc", Tag.TAG_BYTE_ARRAY)) {
                entry.progress = Progreso.load(tag.getByteArray("hc"));
                entry.progressUsed = true;
            }
            if (tag.contains("cf", Tag.TAG_BYTE_ARRAY)) {
                entry.confianza = Confianza.load(tag.getByteArray("cf"));
                entry.confianzaUsed = true;
            }
            return entry;
        }

        private byte[] finishedMissionsByHalves() {
            byte[] halves = new byte[FINISHED_MISSIONS / 2];
            for (int slot = 0; slot < FINISHED_MISSIONS; slot++) {
                halves[slot / 2] |= (byte) (finishedMissions[slot] << slot % 2 * 4);
            }
            return halves;
        }

        /** Un byte por página cosida, en orden: así solo ocupa lo que el jugador tiene. */
        private byte[] marksOfSewnPages() {
            byte[] packed = new byte[pages.cardinality()];
            int slot = 0;
            for (int page = pages.nextSetBit(0); page >= 0; page = pages.nextSetBit(page + 1)) {
                packed[slot++] = marks[page];
            }
            return packed;
        }

        private void readMarks(byte[] packed) {
            int slot = 0;
            for (int page = pages.nextSetBit(0); page >= 0 && page < PAGES && slot < packed.length;
                    page = pages.nextSetBit(page + 1)) {
                marks[page] = packed[slot++];
            }
        }

        /** Sin los ceros del final; si no queda nada, no se escribe la clave. */
        private static void putTrimmed(CompoundTag tag, String key, byte[] values) {
            int length = values.length;
            while (length > 0 && values[length - 1] == 0) {
                length--;
            }
            if (length > 0) {
                tag.putByteArray(key, Arrays.copyOf(values, length));
            }
        }

        private static void copy(byte[] from, byte[] to) {
            System.arraycopy(from, 0, to, 0, Math.min(from.length, to.length));
        }

        public boolean hasPage(int index) {
            return pages.get(index);
        }

        /** Veces que se ha lanzado el conjuro de esa página, hasta 255. */
        public int uses(int page) {
            for (int i = 0; i + 2 < uses.length; i += 3) {
                if (((uses[i] & 0xFF) << 8 | uses[i + 1] & 0xFF) == page) {
                    return uses[i + 2] & 0xFF;
                }
            }
            return 0;
        }

        /** Anota un lanzamiento. Devuelve verdadero si cambió algo que haya que guardar. */
        public boolean addUse(int page) {
            for (int i = 0; i + 2 < uses.length; i += 3) {
                if (((uses[i] & 0xFF) << 8 | uses[i + 1] & 0xFF) == page) {
                    if ((uses[i + 2] & 0xFF) == 0xFF) {
                        return false;
                    }
                    uses[i + 2]++;
                    return true;
                }
            }
            if (page < 0 || page >= PAGES || uses.length >= 3 * 64) {
                return false;
            }
            uses = Arrays.copyOf(uses, uses.length + 3);
            uses[uses.length - 3] = (byte) (page >> 8);
            uses[uses.length - 2] = (byte) page;
            uses[uses.length - 1] = 1;
            return true;
        }

        /** Deuda nacida de hechizos en ese día del mundo. */
        public int spellDebt(int day) {
            return day == spellDebtDay ? spellDebtToday : 0;
        }

        /** Deuda pagada con Brasa en ese día del mundo. */
        public int paidDebt(int day) {
            return day == paidDay ? paidToday : 0;
        }

        public void addPaidDebt(int day, int amount) {
            paidToday = Math.max(0, paidDebt(day) + amount);
            paidDay = day;
        }

        public void addSpellDebt(int day, int amount) {
            spellDebtToday = spellDebt(day) + Math.max(0, amount);
            spellDebtDay = day;
            noteDebt(DebtOrigin.HECHIZOS, amount);
        }

        /** Brote ya hizo crecer un cultivo en ese día del mundo: uno al día por jugador. */
        public boolean sproutedOn(int day) {
            return sproutDay == day + 1;
        }

        public void setSprouted(int day) {
            sproutDay = day + 1;
        }

        /** La Deuda recuerda su origen: cuánta nació de cada cosa. Se vacía cuando ya no se debe nada. */
        public void noteDebt(DebtOrigin origin, int amount) {
            debtOrigins[origin.ordinal()] = (byte) Mth.clamp((debtOrigins[origin.ordinal()] & 0xFF) + amount, 0, CodeCinisPlayerData.MAX_DEBT);
        }

        public int debtFrom(DebtOrigin origin) {
            return debtOrigins[origin.ordinal()] & 0xFF;
        }

        public void forgetDebtOrigins() {
            Arrays.fill(debtOrigins, (byte) 0);
        }

        /** Los hechos del día y la variedad para subir de rango. Quien lo cambie debe marcar los datos para guardar. */
        public Progreso progress() {
            progressUsed = true;
            return progress;
        }

        /** La confianza del libro. Quien la cambie debe marcar los datos para guardar. */
        public Confianza confianza() {
            confianzaUsed = true;
            return confianza;
        }

        /** Cose una página. Devuelve falso si ya estaba. */
        public boolean sew(int index) {
            if (index < 0 || index >= PAGES) {
                throw new IllegalArgumentException("Índice de página fuera de 0.." + (PAGES - 1) + ": " + index);
            }
            boolean isNew = !pages.get(index);
            pages.set(index);
            return isNew;
        }

        /** Quita una página sin dejar rastro: ni rota, ni marcas, ni usos. Devuelve falso si no estaba. */
        public boolean unsew(int index) {
            if (index < 0 || index >= PAGES || !pages.get(index)) {
                return false;
            }
            pages.clear(index);
            torn.clear(index);
            marks[index] = 0;
            for (int i = 0; i + 2 < uses.length; i += 3) {
                if (((uses[i] & 0xFF) << 8 | uses[i + 1] & 0xFF) == index) {
                    byte[] less = new byte[uses.length - 3];
                    System.arraycopy(uses, 0, less, 0, i);
                    System.arraycopy(uses, i + 3, less, i, uses.length - i - 3);
                    uses = less;
                    break;
                }
            }
            return true;
        }

        public BitSet pages() {
            return (BitSet) pages.clone();
        }

        public BitSet tornPages() {
            return (BitSet) torn.clone();
        }

        /** El libro guardado por Code Cinis, como objeto ya escrito en NBT, o nulo. */
        @Nullable
        public CompoundTag keptBook() {
            return keptBook;
        }

        public void setKeptBook(@Nullable CompoundTag book) {
            keptBook = book;
        }

        public boolean isTorn(int index) {
            return torn.get(index);
        }

        public void setTorn(int index, boolean value) {
            torn.set(index, value && pages.get(index));
        }

        /** Ninguna, una o dos manchas. */
        public List<PageMark> marks(int index) {
            return PageMark.unpack(marks[index]);
        }

        /**
         * Mancha una página cosida, con una o dos manchas. Devuelve falso y no cambia nada si no la tiene o si los datos
         * del jugador pasarían de {@value #MAX_BYTES_PER_PLAYER} bytes.
         */
        public boolean setMarks(int index, PageMark one, @Nullable PageMark other) {
            if (!pages.get(index)) {
                return false;
            }
            byte previous = marks[index];
            int before = bytes();
            marks[index] = PageMark.pack(one, other);
            int after = bytes();
            if (after > MAX_BYTES_PER_PLAYER && after > before) {
                marks[index] = previous;
                return false;
            }
            return true;
        }

        /** Desenlace con que terminó la misión (1 a 15) o 0 si no la ha terminado. */
        public int missionOutcome(int mission) {
            return finishedMissions[mission - 1];
        }

        public void finishMission(int mission, int outcome) {
            finishedMissions[mission - 1] = (byte) Mth.clamp(outcome, 1, 15);
        }

        /** Lugar (0 a 2) donde está activa esa misión, o −1. El número de misión va en los 16 bits altos. */
        public int missionSlot(int mission) {
            for (int slot = 0; slot < ACTIVE_MISSIONS; slot++) {
                if (missions[slot] >>> 16 == mission) {
                    return slot;
                }
            }
            return -1;
        }

        /** Paso de la misión activa (0 es el comienzo), o −1 si no está activa. */
        public int missionStep(int mission) {
            int slot = missionSlot(mission);
            return slot < 0 ? -1 : missions[slot] >>> 8 & 0xFF;
        }

        /** Avance dentro del paso, de 0 a 255, o 0 si no está activa. */
        public int missionProgress(int mission) {
            int slot = missionSlot(mission);
            return slot < 0 ? 0 : missions[slot] & 0xFF;
        }

        /**
         * Empieza la misión o cambia su paso y su avance. Falso si ya terminó o si no queda lugar: hay tres a la vez.
         */
        public boolean setMission(int mission, int step, int progress) {
            if (mission < 1 || mission > FINISHED_MISSIONS || missionOutcome(mission) != 0) {
                return false;
            }
            int slot = missionSlot(mission);
            if (slot < 0) {
                slot = missionSlot(0);
            }
            if (slot < 0) {
                return false;
            }
            missions[slot] = mission << 16 | Mth.clamp(step, 0, 255) << 8 | Mth.clamp(progress, 0, 255);
            return true;
        }

        /** Termina la misión con ese desenlace (1 a 15) y libera su lugar. */
        public void closeMission(int mission, int outcome) {
            int slot = missionSlot(mission);
            if (slot >= 0) {
                missions[slot] = 0;
            }
            finishMission(mission, outcome);
        }

        /** Encargo activo en esa posición (0 a 2), o 0 si está libre. */
        public int activeTask(int slot) {
            return tasks[slot] >>> 24;
        }

        public int taskProgress(int slot) {
            return tasks[slot] & 0xFFFFFF;
        }

        public void setActiveTask(int slot, int task, int progress) {
            if (task < 0 || task > GUILD_TASKS) {
                throw new IllegalArgumentException("Encargo fuera de 0.." + GUILD_TASKS + ": " + task);
            }
            tasks[slot] = task << 24 | Mth.clamp(progress, 0, 0xFFFFFF);
        }

        /** Uno de los 24 recuerdos, como doce bytes. Quien lo escriba define su contenido. */
        public byte[] memory(int slot) {
            return Arrays.copyOfRange(memories, slot * MEMORY_BYTES, (slot + 1) * MEMORY_BYTES);
        }

        public void setMemory(int slot, byte[] memory) {
            System.arraycopy(memory, 0, memories, slot * MEMORY_BYTES, MEMORY_BYTES);
        }

        public SaidLines lines() {
            return lines;
        }

        /** Gremio actual (1 a 16) o 0 si no tiene. Los gremios se programan más adelante: aquí solo está su espacio. */
        public int guild() {
            return guild;
        }

        public void setGuild(int number) {
            guild = (byte) Mth.clamp(number, 0, GUILDS);
        }

        public int guildTrust(int number) {
            return guildTrust[number - 1];
        }

        public void setGuildTrust(int number, int value) {
            guildTrust[number - 1] = (byte) Mth.clamp(value, 0, 100);
        }

        public int guildGrade(int number) {
            return guildGrades[number - 1];
        }

        public void setGuildGrade(int number, int grade) {
            guildGrades[number - 1] = (byte) Mth.clamp(grade, 0, MAX_GUILD_GRADE);
        }

        public boolean isGuildTaskDone(int number) {
            return guildTasks.get(number - 1);
        }

        public void finishGuildTask(int number) {
            if (number < 1 || number > GUILD_TASKS) {
                throw new IllegalArgumentException("Encargo fuera de 1.." + GUILD_TASKS + ": " + number);
            }
            guildTasks.set(number - 1);
        }

        public int pageCount() {
            return pages.cardinality();
        }

        public int axis(Axis axis) {
            return axes[axis.ordinal()];
        }

        public void addToAxis(Axis axis, int amount) {
            axes[axis.ordinal()] = (byte) Mth.clamp(axis(axis) + amount, -100, 100);
        }

        /** Rango alcanzado (0 a 4) o −1 si nunca se vivió esa clase. */
        public int rank(int archetype) {
            return ranks[archetype] - 1;
        }

        public void reachRank(int archetype, int tier) {
            int capped = Mth.clamp(tier, 0, CodeCinisPlayerData.MAX_TIER);
            ranks[archetype] = (byte) Math.max(ranks[archetype], capped + 1);
        }

        /** Copia de la colección propia de la clase. Para cambiarla, {@link #setOwn}. */
        public CompoundTag own() {
            return own.copy();
        }

        /**
         * Reemplaza la colección propia de la clase, que es lo único que puede crecer sin tope. Si con ella los datos
         * del jugador pasaran de {@value #MAX_BYTES_PER_PLAYER} bytes, no cambia nada y devuelve falso: quien llama
         * decide qué hacer (por ejemplo, avisar que no cabe otra alma). Reducir siempre se acepta.
         */
        public boolean setOwn(CompoundTag candidate) {
            CompoundTag previous = own;
            int before = bytes();
            own = candidate.copy();
            int after = bytes();
            if (after > MAX_BYTES_PER_PLAYER && after > before) {
                own = previous;
                return false;
            }
            return true;
        }

        /** Tamaño real al guardarse. Solo se calcula al cambiar la colección de clase, nunca por tick. */
        public int bytes() {
            ByteArrayOutputStream out = new ByteArrayOutputStream(1024);
            try {
                NbtIo.write(save(), new DataOutputStream(out));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return out.size();
        }

        /** Solo para pruebas: llena todo con datos reales de tamaño máximo, salvo la colección de clase. */
        void fillForTest() {
            pages.set(0, PAGES);
            torn.set(0, PAGES);
            Arrays.fill(ranks, (byte) 5);
            Arrays.fill(axes, (byte) -100);
            trust = 100;
            bosses = grafts = -1L;
            Arrays.fill(missions, -1);
            Arrays.fill(memories, (byte) -1);
            Arrays.fill(finishedMissions, (byte) 15);
            Arrays.fill(tasks, -1);
            for (int line = 1; line <= 1500; line++) {
                lines.say(line, line <= 1430 ? 1 : 10 + (line - 1431) / 10);
            }
            Arrays.fill(guildTrust, (byte) 100);
            Arrays.fill(guildGrades, (byte) MAX_GUILD_GRADE);
            guild = GUILDS;
            guildTasks.set(0, GUILD_TASKS);
            confianzaUsed = true;
        }
    }
}
