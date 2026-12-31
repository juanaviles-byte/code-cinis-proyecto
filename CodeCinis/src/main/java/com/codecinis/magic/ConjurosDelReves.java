package com.codecinis.magic;

import com.codecinis.core.*;
import com.codecinis.core.vacio.Escena.Reverso;
import com.codecinis.vacio.Reversos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** Los ocho Reversos, puestos donde el libro busca sus conjuros: se lanzan, cuestan y descansan como cualquier otro. */
public final class ConjurosDelReves {
    private static final int PRIMERA = 900;
    private ConjurosDelReves() { }
    public static int pagina(Reverso r) { return PRIMERA + r.ordinal(); }
    public static void conecta() { for (Reverso r : Reverso.values()) ConjurosVivos.suma("reverso_" + r.id(), r.dura, (p, fuerza) -> Reversos.lanza(p, r, fuerza)); }

    /** La pagina queda cosida y, si hay un par libre, marcada. Verdadero si es nueva. */
    public static boolean aprende(ServerPlayer p, Reverso r) {
        CodeCinisColecciones todas = CodeCinisColecciones.get(p.server); int n = pagina(r); if (!todas.of(p.getUUID()).sew(n)) return false; todas.setDirty();
        p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { for (int i = 0; i < CodeCinisPlayerData.BOOKMARK_PAIRS; i++) if (d.bookmark(i, false) == CodeCinisPlayerData.NO_PAGE && d.bookmark(i, true) == CodeCinisPlayerData.NO_PAGE) { d.setBookmark(i, false, n); break; } });
        com.codecinis.book.BookSync.send(p); return true;
    }
    /** En el par que esta abierto. Lo que habia sigue en el libro. */
    public static void marca(ServerPlayer p, Reverso r) { if (!CodeCinisColecciones.get(p.server).of(p.getUUID()).hasPage(pagina(r))) return; p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> d.setBookmark(d.openPair(), false, pagina(r))); com.codecinis.book.BookSync.send(p); }
    public static void olvida(ServerPlayer p, Reverso r) {
        CodeCinisColecciones todas = CodeCinisColecciones.get(p.server); int n = pagina(r); if (!todas.of(p.getUUID()).unsew(n)) return; todas.setDirty();
        p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { for (int i = 0; i < CodeCinisPlayerData.BOOKMARK_PAIRS; i++) for (boolean der : new boolean[] {false, true}) if (d.bookmark(i, der) == n) d.setBookmark(i, der, CodeCinisPlayerData.NO_PAGE); }); com.codecinis.book.BookSync.send(p);
    }
    /** La misma luz de Candil, que ilumina y no prende nada. */
    public static boolean alumbra(ServerPlayer p) {
        Vec3 ojo = p.getEyePosition(), fin = ojo.add(p.getLookAngle().scale(5)); BlockHitResult h = p.level().clip(new ClipContext(ojo, fin, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p)); BlockPos b = h.getType() == HitResult.Type.MISS ? BlockPos.containing(fin) : h.getBlockPos().relative(h.getDirection()); return CandleLights.place(p, b);
    }
    public static boolean perdona(ServerPlayer p, net.minecraft.world.entity.LivingEntity q) { return Spells.spares(p, q); }
}
