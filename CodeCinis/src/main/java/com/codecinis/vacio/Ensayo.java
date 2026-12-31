package com.codecinis.vacio;

import com.codecinis.core.vacio.*;
import com.codecinis.core.vacio.Escena.Reverso;
import com.codecinis.magic.ConjurosDelReves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/** Para probar sin esperar dias: pone el camino donde se pide. No lo llama nadie en el juego. */
public final class Ensayo {
    private Ensayo() { }
    public static String haz(ServerPlayer p, String que) {
        Suyo u = Suyo.de(p); String[] q = que.split(","); int n = q.length > 1 && q[1].matches("-?\\d+") ? Integer.parseInt(q[1]) : 0; int d = Queda.dia(p); switch (q[0]) {
            case "nota" -> { u.q.alguna = 3; Queda.nota(p, u); }
            case "etapa" -> { u.c.etapa = n; u.c.contacto = true; u.c.fin = 0; u.c.cerrado = false; u.c.hecha = q.length > 2; u.c.desde = d - 1; u.charlo = -99; }
            case "fin" -> { u.c.etapa = 5; u.c.contacto = true; u.c.hecha = true; u.c.fin = n; u.uso = -99; }
            case "tonos" -> { u.c.tonos[0] = n; u.c.tonos[1] = Integer.parseInt(q[2]); u.c.tonos[2] = Integer.parseInt(q[3]); u.c.ultimo = -1; }
            case "sabe" -> { for (Reverso r : Reverso.values()) if ((n >> r.ordinal() & 1) != 0) { u.q.sabe.add(r); ConjurosDelReves.aprende(p, r); } u.quietud = 30; }
            case "pega" -> { u.q.pegada = Escena.de(q[1]); u.q.abrio = -99; u.q.vistas.remove(u.q.pegada); if (u.q.pegada.voz == Escena.Voz.CUENTA) u.cofres.add(new Suyo.Sitio(p.level(), p.blockPosition().offset(300, 0, 260), 4)); if (u.bestia.isEmpty()) u.bestia = "Milo"; }
            case "abiertas" -> { for (int i = 0; i < n; i++) u.q.abiertas.put(Escena.values()[i * 2], d); u.q.alguna = n; }
            case "sucede" -> Vislumbres.sucede(p, Escena.de(q[1]));
            case "cierra" -> Vislumbres.cierra(p, u, q[1]);
            case "casa" -> u.casa = new Suyo.Sitio(p.level(), p.blockPosition(), d);
            case "luz" -> u.luces.add(new Suyo.Sitio(p.level(), p.blockPosition().offset(200, 0, 0), d - 4));
            case "termino" -> u.fines.add(new Suyo.Sitio(p.level(), p.blockPosition(), d));
            case "recuerdos" -> { u.recuerda(d, Queda.V + "cronica.nombre", "Milo"); u.recuerda(d, Queda.V + "cronica.herramienta", "{\"translate\":\"item.minecraft.iron_pickaxe\"}"); u.recuerda(d, Queda.V + "cronica.cama", "{\"translate\":\"biome.minecraft.plains\"}"); }
            case "vela" -> { BlockPos b = p.blockPosition().relative(p.getDirection(), n); while (!p.level().getBlockState(b).canBeReplaced()) b = b.above(); BlockState s = ConectaVacio.VELA.get().defaultBlockState(); p.level().setBlock(b, s, 3); if (q.length > 2) VelaNegra.enciende(p.serverLevel(), b, s, VelaNegra.DURA); }
            case "toca" -> Queda.vela(p, null);
            case "quinta" -> { u.c.etapa = 5; u.c.hecha = false; u.c.fin = 0; u.c.contacto = true; Queda.quinta(p, u); }
            case "hueco" -> Hueco.saca(p, u);
            case "lanza" -> { return "lanza " + q[1] + " " + Reversos.lanza(p, Reverso.values()[n], 1); }
            case "quietud" -> { u.quietud = n; Queda.quietud(p, u); }
            case "despierta" -> { net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerWakeUpEvent(p, false, false)); }
            case "dice" -> { }
            case "cofre" -> { long t0 = System.nanoTime(); Suyo.Sitio s = Vislumbres.cofre(p, u); return "cofre " + (s == null ? "ninguno" : s.b.toShortString() + " a " + s.dia) + " en " + (System.nanoTime() - t0) / 1000000 + " ms"; }
            case "saco" -> { u.guardado = true; Hueco.saca(p, u); }
            case "paginas" -> { int k = 0; for (Reverso r : Reverso.values()) if (com.codecinis.core.CodeCinisColecciones.get(p.server).of(p.getUUID()).hasPage(ConjurosDelReves.pagina(r)) && com.codecinis.magic.Spells.page(ConjurosDelReves.pagina(r)).isPresent()) k++; return "paginas " + k; }
            default -> { return "no se " + que; } }
        if (!q[0].equals("dice")) { u.guarda(p); Queda.cuenta(p); }
        return que + " -> etapa " + u.c.etapa + (u.c.hecha ? " hecha" : "") + " fin " + u.c.fin + " tonos " + java.util.Arrays.toString(u.c.tonos) + " pegada " + u.q.pegada + " abiertas " + u.q.abiertas.keySet() + " sabe " + u.q.sabe + " ultima " + u.ultima + " encargo " + u.encargo + " cronica " + u.cronica.size() + " guardado " + u.guardado + " quietud " + u.quietud + " cofres " + u.cofres.size() + " bytes " + tamano(p);
    }
    private static int tamano(ServerPlayer p) { var b = new java.io.ByteArrayOutputStream(); try { net.minecraft.nbt.NbtIo.write(com.codecinis.hilo.Hilo.lee(p, "vacio"), new java.io.DataOutputStream(b)); } catch (java.io.IOException e) { return -1; } return b.size(); }
}
