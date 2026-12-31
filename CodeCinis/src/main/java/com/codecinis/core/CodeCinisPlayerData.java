package com.codecinis.core;

import java.util.Arrays;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

/**
 * Estado ligero del personaje. Serializado ocupa menos de {@value #MAX_BYTES} bytes (hay una prueba que lo vigila).
 * Las claves cortas y su significado están en docs/CORE_API.md. Páginas y recuerdos van en {@link CodeCinisColecciones}.
 */
public final class CodeCinisPlayerData implements INBTSerializable<CompoundTag> {
    public static final int MAX_BYTES = 256;
    public static final int NO_ARCHETYPE = -1;
    /** Hueco vacío en un marcapáginas. Queda fuera del rango de páginas para que ninguna se pierda. */
    public static final int NO_PAGE = 0xFFFF;
    public static final int BOOKMARK_PAIRS = 6;
    public static final int MAX_EMBER = 100;
    /** Un punto de Brasa cada tres segundos: de 0 a 100 en cinco minutos. */
    public static final int TICKS_PER_EMBER = 60;
    public static final int MAX_DEBT = 100;
    public static final int MAX_TIER = 4;

    private static final Set<String> KEYS = Set.of("arch", "orig", "pMask", "echo", "tier", "es", "hj", "br", "brT",
            "mk", "op", "post", "debt", "debtExp", "bond", "cdAb", "cdPet", "oaths", "seal");

    private short archetype;
    private short origin;
    private byte pillars;
    private byte echoes;
    private byte tier;
    private short essence;
    private byte bossMark;
    private short ember;
    private long emberTime;
    /** Un número por par: la página izquierda en los 16 bits altos y la derecha en los bajos. */
    private final int[] bookmarks = new int[BOOKMARK_PAIRS];
    private byte openPair;
    private byte posture;
    private short debt;
    private long debtExpiry;
    private byte bond;
    private long abilityReady;
    private long companionReady;
    private long oaths;
    @Nullable
    private BlockPos seal;
    /** Claves que este mod no reconoce: se guardan otra vez tal como llegaron. */
    private CompoundTag unknown = new CompoundTag();
    /** Lo leído, si lo guardó un mod más nuevo: se devuelve intacto, porque aquí no se entiende completo. */
    @Nullable
    private CompoundTag newer;
    /** Hora del último conjuro. No se guarda. */
    private long lastCast = Long.MIN_VALUE / 2;

    public CodeCinisPlayerData() {
        reset();
    }

    private void reset() {
        archetype = NO_ARCHETYPE;
        origin = NO_ARCHETYPE;
        pillars = echoes = tier = bossMark = openPair = posture = bond = 0;
        essence = debt = 0;
        ember = MAX_EMBER;
        emberTime = debtExpiry = abilityReady = companionReady = oaths = 0L;
        Arrays.fill(bookmarks, NO_PAGE << 16 | NO_PAGE);
        seal = null;
    }

    @Override
    public CompoundTag serializeNBT() {
        if (newer != null) {
            return newer.copy();
        }
        CompoundTag tag = unknown.copy();
        DataVersion.write(tag);
        tag.putShort("arch", archetype);
        tag.putShort("orig", origin);
        tag.putByte("pMask", pillars);
        tag.putByte("echo", echoes);
        tag.putByte("tier", tier);
        tag.putShort("es", essence);
        tag.putByte("hj", bossMark);
        tag.putShort("br", ember);
        tag.putLong("brT", emberTime);
        tag.putIntArray("mk", bookmarks.clone());
        tag.putByte("op", openPair);
        tag.putByte("post", posture);
        tag.putShort("debt", debt);
        tag.putLong("debtExp", debtExpiry);
        tag.putByte("bond", bond);
        tag.putLong("cdAb", abilityReady);
        tag.putLong("cdPet", companionReady);
        tag.putLong("oaths", oaths);
        if (seal != null) {
            tag.putLong("seal", seal.asLong());
        }
        return tag;
    }

    /** Tolera datos viejos, incompletos o dañados: lo que falta vuelve a su valor inicial y lo demás se acota. */
    @Override
    public void deserializeNBT(CompoundTag tag) {
        reset();
        newer = DataVersion.isNewer(tag) ? tag.copy() : null;
        unknown = DataVersion.unknown(tag, KEYS);
        if (tag.contains("arch", Tag.TAG_ANY_NUMERIC)) {
            setArchetype(tag.getShort("arch"));
        }
        if (tag.contains("orig", Tag.TAG_ANY_NUMERIC)) {
            origin = clampArchetype(tag.getShort("orig"));
        }
        pillars = (byte) (tag.getByte("pMask") & 0x7F);
        echoes = (byte) (tag.getByte("echo") & 0x7F);
        setTier(tag.getByte("tier"));
        essence = (short) Math.max(0, tag.getShort("es"));
        bossMark = tag.getByte("hj");
        if (tag.contains("br", Tag.TAG_ANY_NUMERIC)) {
            setEmber(tag.getShort("br"), tag.getLong("brT"));
        }
        readBookmarks(tag);
        openPair = (byte) Mth.clamp(tag.getByte("op"), 0, BOOKMARK_PAIRS - 1);
        posture = (byte) Mth.clamp(tag.getByte("post"), 0, 100);
        setDebt(tag.getShort("debt"), tag.getLong("debtExp"));
        bond = (byte) Mth.clamp(tag.getByte("bond"), 0, 100);
        abilityReady = tag.getLong("cdAb");
        companionReady = tag.getLong("cdPet");
        oaths = tag.getLong("oaths");
        seal = tag.contains("seal", Tag.TAG_LONG) ? BlockPos.of(tag.getLong("seal")) : null;
    }

    /** Los datos vienen de un mod más nuevo: se pueden leer, pero los cambios no se guardan. */
    public boolean isFromNewerVersion() {
        return newer != null;
    }

    private static short clampArchetype(int id) {
        return (short) (id >= 0 && id < CodeCinisColecciones.ARCHETYPES ? id : NO_ARCHETYPE);
    }

    public int archetype() {
        return archetype;
    }

    public void setArchetype(int id) {
        archetype = clampArchetype(id);
    }

    public int origin() {
        return origin;
    }

    /** Cambia de clase sin borrar el pasado: la clase actual pasa a ser el origen y sus pilares quedan como eco. */
    public void evolveTo(int id, int newPillars) {
        origin = archetype;
        echoes |= pillars;
        setArchetype(id);
        pillars = (byte) (newPillars & 0x7F);
        tier = 0;
        essence = 0;
    }

    public boolean hasPillar(Pillar pillar) {
        return (pillars & pillar.bit()) != 0;
    }

    public boolean hasEcho(Pillar pillar) {
        return (echoes & pillar.bit()) != 0;
    }

    public int tier() {
        return tier;
    }

    public void setTier(int value) {
        tier = (byte) Mth.clamp(value, 0, MAX_TIER);
    }

    public int ember() {
        return ember;
    }

    public long emberTime() {
        return emberTime;
    }

    public void setEmber(int value, long gameTime) {
        ember = (short) Mth.clamp(value, 0, MAX_EMBER);
        emberTime = gameTime;
    }

    /** Brasa a esta hora, con lo que ha vuelto desde el último cambio. Si el mundo retrocede sus horas, no cambia. */
    public static int emberAt(int ember, long since, long now) {
        return (int) Math.min(MAX_EMBER, ember + Math.max(0, now - since) / TICKS_PER_EMBER);
    }

    public int emberAt(long now) {
        return emberAt(ember, emberTime, now);
    }

    /** Pasa a {@code ember} lo que ya volvió, sin perder la fracción de punto en curso. */
    private void settleEmber(long now) {
        int current = emberAt(now);
        emberTime = current >= MAX_EMBER || now < emberTime ? now : emberTime + (long) (current - ember) * TICKS_PER_EMBER;
        ember = (short) current;
    }

    /**
     * Gasta Brasa, hasta dejarla en cero. Lo que falte ya no se anota solo como Deuda: la Deuda nace únicamente cuando se
     * recibe algo que importa, y eso lo decide quien llama ({@link #addDebt}).
     */
    public void spendEmber(int cost, long now) {
        settleEmber(now);
        ember = (short) Math.max(0, ember - cost);
    }

    public void addDebt(int amount) {
        setDebt(debt + Math.max(0, amount), debtExpiry);
    }

    /** Junto a una fogata, el tiempo cuenta el doble. */
    public void warm(int ticks, long now) {
        emberTime -= ticks;
        settleEmber(now);
    }

    /** Verdadero, y anota la hora, si pasó el tiempo mínimo desde el último conjuro. */
    public boolean readyToCast(long now, int minTicks) {
        if (now >= lastCast && now - lastCast < minTicks) {
            return false;
        }
        lastCast = now;
        return true;
    }

    public int openPair() {
        return openPair;
    }

    public void setOpenPair(int pair) {
        openPair = (byte) Mth.clamp(pair, 0, BOOKMARK_PAIRS - 1);
    }

    public boolean hasBookmarks() {
        return Arrays.stream(bookmarks).anyMatch(pair -> pair != (NO_PAGE << 16 | NO_PAGE));
    }

    public int debt() {
        return debt;
    }

    public long debtExpiry() {
        return debtExpiry;
    }

    public void setDebt(int value, long expiry) {
        debt = (short) Mth.clamp(value, 0, MAX_DEBT);
        debtExpiry = expiry;
    }

    /** Página marcada (0 a 1.023) o {@link #NO_PAGE}. */
    public int bookmark(int pair, boolean right) {
        return right ? bookmarks[pair] & 0xFFFF : bookmarks[pair] >>> 16;
    }

    public void setBookmark(int pair, boolean right, int page) {
        if (page != NO_PAGE && (page < 0 || page >= CodeCinisColecciones.PAGES)) {
            throw new IllegalArgumentException("Página fuera de 0.." + (CodeCinisColecciones.PAGES - 1) + ": " + page);
        }
        bookmarks[pair] = right ? bookmarks[pair] & 0xFFFF0000 | page : bookmarks[pair] & 0xFFFF | page << 16;
    }

    private void readBookmarks(CompoundTag tag) {
        int[] saved = tag.getIntArray("mk");
        for (int pair = 0; pair < Math.min(saved.length, BOOKMARK_PAIRS); pair++) {
            setBookmark(pair, false, validPage(saved[pair] >>> 16));
            setBookmark(pair, true, validPage(saved[pair] & 0xFFFF));
        }
        // Formato de la primera entrega: un byte por página y 255 para «vacío».
        byte[] old = tag.getByteArray("mk");
        for (int slot = 0; slot < Math.min(old.length, BOOKMARK_PAIRS * 2); slot++) {
            int page = Byte.toUnsignedInt(old[slot]);
            setBookmark(slot / 2, slot % 2 == 1, page == 255 ? NO_PAGE : page);
        }
    }

    private static int validPage(int page) {
        return page < CodeCinisColecciones.PAGES ? page : NO_PAGE;
    }

    public boolean oath(int bit) {
        return (oaths >>> bit & 1L) != 0;
    }

    public void setOath(int bit, boolean value) {
        oaths = value ? oaths | 1L << bit : oaths & ~(1L << bit);
    }

    @Nullable
    public BlockPos seal() {
        return seal;
    }

    public void setSeal(@Nullable BlockPos pos) {
        seal = pos == null ? null : pos.immutable();
    }
}
