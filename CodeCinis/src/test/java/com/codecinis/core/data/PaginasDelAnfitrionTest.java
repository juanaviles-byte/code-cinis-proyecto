package com.codecinis.core.data;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.ShippedJson;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/** Quien entra a la partida de otro no lee los JSON: sus conjuros se veían en blanco hasta que el anfitrión empezó a contárselos. */
class PaginasDelAnfitrionTest {
    @Test void elInvitadoTerminaConLasMismasPaginasQueElAnfitrion() {
        Catalog anfitrion = new Catalog(), invitado = new Catalog(); anfitrion.load(ShippedJson::files);
        assertFalse(anfitrion.pages.all().isEmpty()); assertTrue(invitado.pages.all().isEmpty(), "un invitado parte sin páginas");
        FriendlyByteBuf red = new FriendlyByteBuf(Unpooled.buffer()); red.writeNbt(PaginasDelAnfitrion.escribe(anfitrion.pages.all()));
        assertTrue(red.readableBytes() < 1 << 19, "pesa " + red.readableBytes());
        CompoundTag llega = red.readNbt(); invitado.pages.recibe(PaginasDelAnfitrion.lee(llega));
        assertEquals(anfitrion.pages.ids(), invitado.pages.ids()); assertEquals(List.copyOf(anfitrion.pages.all()), List.copyOf(invitado.pages.all()));
        // Los tres con que parte cualquiera, sin clase.
        for (int i = 0; i < 3; i++) { int n = i; assertTrue(invitado.pages.all().stream().anyMatch(p -> p.index() == n && p.type() == PageDef.Type.CONJURO), "falta el conjuro " + n); }
    }
}
