package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.core.memoria.Hecho;
import com.codecinis.memoria.Memoria;
import com.codecinis.senales.*;
import com.codecinis.senales.Senal.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que la gente hace cuando le llega una señal. Depende de quien es, de como esta y de donde vive: al herrero lo mueve el martillo, al de
 * las islas el viento, al del socavon el temblor. Lo mismo dos veces no da lo mismo, y un lugar muy golpeado contesta cada vez menos.
 */
final class Contesta {
    private static final Map<String, float[]> CANSA = new HashMap<>();
    private Contesta() { }
    static void olvida() { CANSA.clear(); }

    /** Cuanto le importa a cada lugar lo que trae cada medio, y ciertas cosas en particular. */
    private static float oido(Tipo t, Senal s) {
        float k = switch (t) { case HERREROS -> s.que() == Que.FORJA ? 2.2F : s.medio() == Medio.PIEDRA ? 1.3F : s.que() == Que.FUEGO ? .5F : 1; case SOCAVON -> s.que() == Que.TEMBLOR ? 2.2F : s.medio() == Medio.PIEDRA ? 1.6F : 1; case CASCADA, PALAFITOS -> s.medio() == Medio.AGUA ? 1.8F : 1; case ISLAS, COPAS -> s.medio() == Medio.AIRE ? 1.4F : 1; case HONGAL, TAIGA -> s.medio() == Medio.RAIZ ? 1.7F : 1; case SABANA -> s.que() == Que.FUEGO ? 2.4F : 1; case NIEVE -> s.que() == Que.FUEGO ? .6F : 1; case DESIERTO -> s.medio() == Medio.AGUA ? 1.6F : 1; case CALETA -> s.medio() == Medio.AGUA ? 1.4F : 1; case CERRO -> s.medio() == Medio.PIEDRA ? 1.3F : 1; default -> 1; }; return k;
    }
    private static float cansa(ServerLevel l, Pueblo p, Que q) { float[] c = CANSA.computeIfAbsent(p.clave + q.ordinal(), k -> new float[2]); long t = l.getGameTime(); c[0] = Math.max(0, c[0] - (t - (long) c[1]) / 300F); c[1] = t; c[0] += .12F; return 1 / (1 + c[0]); }

    static void oye(ServerLevel l, LivingEntity x, Senal s, float queda) {
        if (x instanceof Animal b) { if (queda > .35F && (s.que() == Que.TEMBLOR || s.que() == Que.FUEGO || s.que() == Que.MIEDO && queda > .5F) && b.onGround() && !b.isLeashed() && !b.isVehicle()) { Vec3 v = DefaultRandomPos.getPosAway(b, 10, 4, s.donde().getCenter()); if (v != null) b.getNavigation().moveTo(v.x, v.y, v.z, 1.5); } return; }
        if (!(x instanceof Villager v)) return; Pueblo p = Aldeas.vive(l.getServer(), v.getUUID()); if (p == null || !p.viva || p.sitios == null || !p.sitios.lista) return; Alguien a = p.de(v); if (a == null || v.isTrading()) return; float k = queda * oido(p.t(), s) * cansa(l, p, s.que()); if (v.isSleeping()) { if (k < .55F || s.que() != Que.MIEDO && s.que() != Que.TEMBLOR && s.que() != Que.LLAMADO && s.que() != Que.FUEGO) return; v.stopSleeping(); }
        if (Faenas.de(v) != null) return; var r = l.random; long ya = l.getGameTime(); Vec3 c = s.donde().getCenter(); boolean miedo = a.es(Rasgo.MIEDOSA), curiosa = a.es(Rasgo.CURIOSA);
        switch (s.que()) {
            case MIEDO -> { if (a.rol == Rol.GUARDIA && r.nextFloat() < k * 3) { acerca(l, v, s.donde(), c, .75, Tareas.lleva(p.t(), Rol.GUARDIA), 200, "miedo"); break; } if (r.nextFloat() > k * (miedo ? 5 : 2.6F)) { mira(v, c, 50); break; } BlockPos b = a.cama == Long.MIN_VALUE ? p.sitios.uno(l, p, "casa", a.suyo(5, 50)) : Sitios.lado(l, BlockPos.of(a.cama)); if (b != null) Vida.manda(v, Vida.ir(b, null, .8, Items.AIR, ya + 260 + r.nextInt(300), "miedo")); a.siente(-3); if (r.nextInt(3) == 0) { v.playSound(SoundEvents.VILLAGER_NO, .8F, v.getVoicePitch()); Senales.repite(l, s, v.blockPosition(), .4F); } }
            case LLAMADO -> { if (r.nextFloat() < k * 2.4F && a.rol != Rol.GUARDIA) acerca(l, v, p.campana, p.campana.getCenter(), .62, Items.AIR, 260 + r.nextInt(160), "llamado"); }
            case MUSICA -> { if (a.animo > -70 && r.nextFloat() < k * (a.es(Rasgo.AUSTERA) ? .5F : 1.5F) && (Vida.plan(v.getUUID()) == null || Vida.plan(v.getUUID()).t == null)) { acerca(l, v, s.donde(), c, .5, Items.AIR, 200 + r.nextInt(200), "musica"); a.siente(2); } }
            case FUEGO -> { if ((a.rol == Rol.AGUADOR || a.rol == Rol.CONSTRUYE || a.rol == Rol.GUARDIA) && r.nextFloat() < k * 4) acerca(l, v, s.donde(), c, .85, a.rol == Rol.AGUADOR ? Items.WATER_BUCKET : Items.BUCKET, 240, "fuego"); else if (r.nextFloat() < k * 2) lejos(l, v, c, 120, "miedo"); }
            case FORJA -> { if (a.rol == Rol.TALLER && s.saltos() < 2 && r.nextFloat() < k * .8F) { v.swing(InteractionHand.MAIN_HAND, true); l.playSound(null, v.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, .25F, 1.5F); Senales.repite(l, s, v.blockPosition(), s.fuerza() * .6F); } else if (r.nextFloat() < k * 1.4F) mira(v, c, 40); }
            case TEMBLOR -> { a.siente(-2); if (p.t().hondo() ? r.nextFloat() < k * 3 : miedo && r.nextFloat() < k * 2) acerca(l, v, p.campana, c, .85, Items.AIR, 300 + r.nextInt(200), "miedo"); else mira(v, c, 60); if (r.nextInt(5) == 0) v.playSound(SoundEvents.VILLAGER_NO, .7F, v.getVoicePitch()); }
            case CONJURO -> { if (curiosa && r.nextFloat() < k * 2.5F) acerca(l, v, s.donde(), c, .6, Items.AIR, 160, "conjuro"); else if (miedo && r.nextFloat() < k * 2.5F) lejos(l, v, c, 100, "conjuro"); else if (r.nextFloat() < k * 2) mira(v, c, 60); }
            case PENA -> { if (s.dato().startsWith("trato_")) { a.siente(-2); break; } a.siente(-Math.round(6 * queda) - 1); if (a.es(Rasgo.TIERNA) && r.nextFloat() < k * 2) acerca(l, v, s.donde(), c, .5, Items.POPPY, 300, "pena"); else mira(v, c, 80); }
            case ALEGRIA -> { a.siente(s.dato().startsWith("trato_") ? 2 : Math.round(5 * queda) + 1); if (r.nextFloat() < k * 1.5F && v.onGround() && !a.mayor()) { v.getJumpControl().jump(); v.playSound(SoundEvents.VILLAGER_CELEBRATE, .6F, v.getVoicePitch()); } }
            case CAIDA -> { if (p.t() == Tipo.TAIGA && a.rol == Rol.TALLER && r.nextFloat() < k * 2) acerca(l, v, s.donde(), c, .6, Items.IRON_AXE, 160, "arbol"); else if (r.nextFloat() < k) mira(v, c, 40); }
            case HERIDA -> { if ((a.rol == Rol.SIEMBRA || a.rol == Rol.CURA) && r.nextFloat() < k * 2.5F) { acerca(l, v, s.donde(), c, .65, Items.AIR, 140, "herida"); if (s.quien() != null && p.sitios.deLaAldea(s.donde()) && l.getPlayerByUUID(s.quien()) != null) { p.c.rechazo(a.id, s.quien(), 2, Memoria.dia(l.getServer())); v.playSound(SoundEvents.VILLAGER_NO, .9F, v.getVoicePitch()); } } else if (p.t() == Tipo.HONGAL && r.nextFloat() < k * 1.5F) mira(v, c, 60); }
            case CUIDADO -> { if (r.nextFloat() < k * 2 && s.quien() != null && l.getPlayerByUUID(s.quien()) != null) { mira(v, c, 60); if (a.rol == Rol.SIEMBRA || a.rol == Rol.CURA || a.es(Rasgo.TIERNA)) { p.c.gesto(a.id, s.quien(), 1, "ayuda", Memoria.dia(l.getServer())); l.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.8, v.getZ(), 4, .3, .3, .3, .02); } } }
            default -> { }
        }
    }
    private static void mira(Villager v, Vec3 c, int t) { v.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.LOOK_TARGET, new net.minecraft.world.entity.ai.behavior.BlockPosTracker(c), t); v.getLookControl().setLookAt(c); Vida.Plan q = Vida.plan(v.getUUID()); if (q != null && q.llego) q.mira = c; }
    private static void acerca(ServerLevel l, Villager v, BlockPos b, Vec3 c, double prisa, net.minecraft.world.item.Item mano, int t, String por) { double x = v.getRandom().nextFloat() * 6.283, d = por.equals("fuego") ? 1.5 : 2 + v.getRandom().nextFloat() * 3; BlockPos a = Sitios.pisa(l, BlockPos.containing(c.x + Math.cos(x) * d, b.getY(), c.z + Math.sin(x) * d)); if (a == null) { mira(v, c, 60); return; } Vida.manda(v, Vida.ir(a, c, prisa, mano, l.getGameTime() + t, por)); }
    private static void lejos(ServerLevel l, Villager v, Vec3 c, int t, String por) { Vec3 x = DefaultRandomPos.getPosAway(v, 12, 5, c); if (x != null) Vida.manda(v, Vida.ir(BlockPos.containing(x), c, .75, Items.AIR, l.getGameTime() + t, por)); }

    /** Cosas de la aldea entera: el miedo le baja la seguridad, y cuidar el huerto se nota. */
    static void pasa(ServerLevel l, Senal s) { if (s.saltos() > 0 || s.que() != Que.MIEDO && s.que() != Que.CUIDADO && s.que() != Que.TEMBLOR) return; Pueblo p = Aldeas.alcanza(l, s.donde(), false); if (p == null || !p.viva) return; if (s.que() == Que.MIEDO && s.dato().equals("ataque") && p.c.ataques < 6) { p.c.ataques++; p.c.cambio(); } else if (s.que() == Que.CUIDADO && p.sitios != null && p.sitios.deLaAldea(s.donde()) && s.quien() != null && l.getPlayerByUUID(s.quien()) instanceof ServerPlayer j) p.aporta(j, Cosa.COMIDA, 1); }

    /** Le contaron algo que hizo un jugador: lo toma como se lo toma cada uno. */
    static void supo(Villager quien, Hecho h) { var s = quien.getServer(); Pueblo p = s == null ? null : Aldeas.vive(s, quien.getUUID()); if (p == null || h.sujetos.isEmpty()) return; boolean malo = h.tipo.equals("aldeano_golpeado") || h.tipo.equals("aldeano_muerto"), bueno = h.tipo.equals("aldeano_ayudado") || h.tipo.equals("aldeano_curado"); if (malo || bueno) p.c.supo(quien.getUUID(), h.sujetos.get(0), h.quien, bueno, Memoria.dia(s)); }
}
