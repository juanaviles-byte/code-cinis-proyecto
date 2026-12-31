package com.codecinis.soberano;

import com.codecinis.cuerpos.Fuente;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** El cuerpo prestado sale de los mismos diez puñados que la corte y la defensa. */
final class ArenaDelCuerpo implements Fuente {
    private static final int GRIETA = 3;
    private final Enchufe enchufe;

    ArenaDelCuerpo(Enchufe enchufe) { this.enchufe = enchufe; }

    @Override public boolean puede(ServerPlayer p) { return enchufe.esSoberano(p) && enchufe.tieneLibro(p); }
    /** Sin mirar el libro: al moverlo en la mochila deja de contar un instante, y siempre vuelve. */
    @Override public boolean sigue(ServerPlayer p) { return enchufe.esSoberano(p); }
    @Override public int brasa(ServerPlayer p) { return enchufe.brasa(p); }
    @Override public void gastaBrasa(ServerPlayer p, int cuanta) { enchufe.gastaBrasa(p, cuanta); }
    @Override public int libres(ServerPlayer p) { return Soberano.de(p).corte.cubren(); }
    @Override public void ocupa(ServerPlayer p, int punados) { Soberano.de(p).corte.cuerpo(punados); }
    @Override public void rompe(ServerPlayer p) {
        Soberano.Estado e = Soberano.de(p);
        e.vinculo.agrieta(GRIETA);
        enchufe.guardaGrieta(p, e.vinculo.grieta());
    }
    @Override public boolean enemigo(ServerPlayer p, LivingEntity q) { return Soberano.enemigo(q, p); }
}
