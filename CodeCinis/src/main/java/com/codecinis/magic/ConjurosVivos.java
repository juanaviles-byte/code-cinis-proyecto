package com.codecinis.magic;

import com.codecinis.core.data.PageDef;
import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.Conjuro;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Los conjuros propios de las clases vivas, puestos donde los busca {@link Spells}. Solo le salen a quien lleva la clase. */
public final class ConjurosVivos {
    private static final Map<ResourceLocation, Spells.Spell> TODOS = new HashMap<>();

    private ConjurosVivos() { }

    public static void suma(ClaseViva clase, Conjuro c, int cual) {
        TODOS.put(ResourceLocation.fromNamespaceAndPath("codecinis", c.nombre()), new Spells.Spell((p, margen, fuerza) -> {
            Portador j = suyo(p, clase);
            if (j == null) return false;
            if (!c.hace().lanza(j, fuerza.ordinal())) {
                Vivas.noSalio(j, cual);
                return false;
            }
            Vivas.salio(j, cual, c.descansa());
            j.avisa(Hecho.LANZA, cual, null);
            return true;
        }, c.descansa(), EnumSet.allOf(PageDef.Margin.class), c.alcanza() == null ? null : (p, margen) -> {
            Portador j = suyo(p, clase);
            return j != null && c.alcanza().alcanza(j);
        }));
    }

    /** Uno que no es de ninguna clase: le sale a quien tenga su pagina. */
    static void suma(String nombre, int descansa, java.util.function.BiPredicate<ServerPlayer, Integer> hace) { TODOS.put(ResourceLocation.fromNamespaceAndPath("codecinis", nombre), new Spells.Spell((p, margen, fuerza) -> hace.test(p, fuerza.ordinal()), descansa, EnumSet.allOf(PageDef.Margin.class), null)); }

    private static Portador suyo(ServerPlayer p, ClaseViva clase) {
        Portador j = Vivas.de(p);
        return j != null && j.clase == clase ? j : null;
    }

    static Spells.Spell de(ResourceLocation efecto) { return TODOS.get(efecto); }
}
