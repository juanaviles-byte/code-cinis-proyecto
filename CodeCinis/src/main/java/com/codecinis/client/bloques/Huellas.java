package com.codecinis.client.bloques;

import com.codecinis.client.calidad.Topes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * La huella de cada paso: un pie y despues el otro, mirando hacia donde se camina, en pixeles de la grilla del bloque. Oscurece o
 * aclara lo que ya hay debajo, asi que toma el color de cualquier suelo. En lo blando se hunde y dura; en lo duro apenas se nota.
 * Una huella no se mueve: el dibujo queda guardado en la tarjeta y se rehace solo cuando una nace, se borra un poco o se va.
 */
public final class Huellas {
    private static final float PX = 1 / 16F;
    /** Suelas vistas con la punta hacia arriba. {@code #} se hunde entero, {@code +} la mitad, {@code o} el borde que se levanta. */
    private static final String[] BOTA = {".##.", "####", "####", "####", ".##.", "....", ".##.", ".##."}, PATA = {"#.#", "###", ".#."}, RAMA = {"#.#.#", ".###.", "..#..", "..#.."};
    /** Cuanto se marca, cuanto dura y de que color. {@code luz}: brilla en vez de hundirse. */
    private record Suelo(float hondo, int dura, int color, boolean luz) { }
    private static final class Una { double x, y, z; int cos, sen, nace; String[] forma; Suelo s; float fuerza; boolean espejo; BlockPos en; BlockState era; int va; }
    private static final Una[] SON = new Una[Topes.HUELLAS]; private static int sigue; private static boolean izquierda;
    public static long nanos; public static int cuadros, pinta;
    private Huellas() { }
    private static VertexBuffer tela; private static boolean cambia, hay; private static int visto = -1, quedan; private static Vec3 base = Vec3.ZERO; private static net.minecraft.client.multiplayer.ClientLevel donde;
    static void olvida() { java.util.Arrays.fill(SON, null); quedan = 0; hay = false; cambia = false; if (tela != null) { tela.close(); tela = null; } }

    private static Suelo suelo(Vida.Familia f) {
        return switch (f) {
            case NIEVE -> new Suelo(.42F, 900, 0x3A5A86, false); case BARRO -> new Suelo(.52F, 700, 0x120A06, false); case ARENA -> new Suelo(.34F, 500, 0x3A2410, false); case ALMA -> new Suelo(.50F, 500, 0x0A1416, false);
            case TIERRA -> new Suelo(.36F, 320, 0x140A04, false); case GRAVA -> new Suelo(.26F, 200, 0x101010, false); case PASTO -> new Suelo(.24F, 160, 0x0C1C04, false); case HONGO -> new Suelo(.28F, 260, 0x1A0E08, false); case LANA -> new Suelo(.20F, 90, 0x000000, false);
            case MIEL, MUCOSA -> new Suelo(.26F, 120, 0x201000, false); case HIELO -> new Suelo(.42F, 160, 0xFFFFFF, false); case INFIERNO -> new Suelo(.40F, 90, 0xFF7A28, true); case SCULK -> new Suelo(.55F, 60, 0x4FE8F0, true); case AMATISTA -> new Suelo(.30F, 40, 0xF4DCFF, true);
            case MADERA, TRONCO, BAMBU -> new Suelo(.14F, 50, 0x100800, false); case PIEDRA, PIZARRA, LADRILLO, OBSIDIANA, HUESO, FIN, PRISMARINA, CORAL, MENA -> new Suelo(.13F, 44, 0x000000, false); case METAL, VIDRIO -> new Suelo(.16F, 24, 0xFFFFFF, false);
            default -> null;
        };
    }
    /** @param f cuanto pesa: 1 un paso, hasta 4 al caer de alto, que deja los dos pies */
    static void deja(Vida.Familia fam, BlockPos p, BlockState s, Entity q, double y, float f) {
        Suelo u = suelo(fam); if (u == null) return; var l = Minecraft.getInstance().level;
        if (l.isRainingAt(p.above())) u = new Suelo(Math.min(.6F, u.hondo * 1.15F), u.dura / 2, u.color, u.luz); // con lluvia se marca mas y se borra antes
        boolean pie = q instanceof net.minecraft.world.entity.player.Player || q instanceof net.minecraft.world.entity.npc.AbstractVillager || q instanceof com.codecinis.grimorios.Portador || q.getType().getCategory() == MobCategory.MONSTER && q.getBbHeight() > 1.5F && q.getBbWidth() < 1;
        String[] forma = pie ? BOTA : q instanceof net.minecraft.world.entity.animal.Chicken || q instanceof net.minecraft.world.entity.animal.Parrot ? RAMA : PATA; if (q instanceof net.minecraft.world.entity.monster.Slime || q instanceof net.minecraft.world.entity.monster.Spider) return;
        // Hacia donde va el cuerpo, a cuartos de vuelta: la huella calza con los pixeles del suelo.
        float giro = q instanceof LivingEntity v ? v.yBodyRot : q.getYRot(); int c = Math.floorMod(Math.round(giro / 90), 4); int fx = c == 1 ? -1 : c == 3 ? 1 : 0, fz = c == 0 ? 1 : c == 2 ? -1 : 0; double ancho = pie ? .14 : q.getBbWidth() * .28;
        for (int k = f > 1.4F || !pie ? 2 : 1; k-- > 0; ) { izquierda = !izquierda; double lado = izquierda ? ancho : -ancho, atras = k == 1 && !pie ? -q.getBbWidth() * .5 : 0; una(p, s, q.getX() + fz * lado + fx * atras, y, q.getZ() - fx * lado + fz * atras, fx, fz, forma, u, Math.min(1.5F, .85F + .2F * f), izquierda); }
    }
    private static void una(BlockPos p, BlockState s, double x, double y, double z, int fx, int fz, String[] forma, Suelo u, float fuerza, boolean espejo) {
        var l = Minecraft.getInstance().level; BlockPos b = BlockPos.containing(x, y - .05, z); if (!b.equals(p)) { BlockState w = l.getBlockState(b); if (w.getBlock() != s.getBlock()) return; } if (l.getBlockState(b.above()).isSolid()) return;
        Una h = new Una(); h.x = Math.floor(x * 16) / 16; h.y = y + .003 + sigue % 8 * .0004; h.z = Math.floor(z * 16) / 16; h.cos = fx; h.sen = fz; h.forma = forma; h.s = u; h.fuerza = fuerza; h.espejo = espejo; h.nace = tic(); h.va = 6; h.en = b.immutable(); h.era = l.getBlockState(b); sigue %= Topes.huellas(); if (SON[sigue] == null) quedan++; SON[sigue] = h; sigue++; cambia = true;
    }
    /** Pisadas que ya estaban en el suelo cuando alguien fue a mirar: una hilera que va hacia alla. {@code nuevas}: hondas y enteras; si no, medio borradas. Sin los dibujos del suelo, polvo en los mismos sitios. */
    public static void rastro(Vec3 v, double hx, double hz, boolean nuevas) {
        var l = Minecraft.getInstance().level; if (l == null) return; boolean x = Math.abs(hx) > Math.abs(hz); int fx = x ? hx > 0 ? 1 : -1 : 0, fz = x ? 0 : hz > 0 ? 1 : -1;
        for (int i = 0; i < 14; i++) {
            double lado = i % 2 == 0 ? .16 : -.16, k = (i - 7) * .55, px = v.x + fx * k + fz * lado + (i % 5 - 2) * .06 * Math.abs(fz), pz = v.z + fz * k - fx * lado + (i % 5 - 2) * .06 * Math.abs(fx); BlockPos b = BlockPos.containing(px, v.y + 3, pz); int baja = 8; while (baja-- > 0 && l.getBlockState(b).getCollisionShape(l, b).isEmpty()) b = b.below(); BlockState s = l.getBlockState(b); if (baja < 0 || baja == 7 || !l.getFluidState(b.above()).isEmpty()) continue; Suelo u = suelo(Vida.de(s)); double y = b.getY() + s.getCollisionShape(l, b).max(Direction.Axis.Y);
            if (Gusto.BLOQUES.si() && u != null) { int antes = sigue; una(b, s, px, y, pz, fx, fz, BOTA, new Suelo(nuevas ? Math.max(.42F, u.hondo) : .34F, nuevas ? 150 : 300, u.luz ? 0x140A04 : u.color, false), 1, i % 2 == 0); Una h = antes == sigue ? null : SON[sigue - 1]; if (h != null && !nuevas) { h.nace -= 170; } }
            else l.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, s), px, y + .05, pz, 0, nuevas ? .05 : 0, 0);
        }
    }
    private static final String[][] QUEMA = {{"..#...", ".####.", "#####.", ".#####", ".####.", "...#.."}, {"...#.....", ".#####.#.", "..######.", "########.", ".########", ".#######.", "..######.", ".#.####..", "....#...."}, {".....#.......", "..#.#####.#..", "...########..", ".##########..", "..##########.", "#############", ".###########.", ".############", "..##########.", "..#########..", "...#######.#.", ".#...###.....", "......#......"}};
    /** Lo que un conjuro quema: una mancha de pixeles, mas ancha mientras mas fuerte. Se borra de a poco. */
    public static void tizna(Vec3 v, int f) {
        var l = Minecraft.getInstance().level; if (l == null || !Gusto.BLOQUES.si()) return; BlockPos b = BlockPos.containing(v.x, v.y - .05, v.z); BlockState s = l.getBlockState(b); if (s.isAir() || !s.isFaceSturdy(l, b, Direction.UP)) return; Vec3 g = Vec3.atBottomCenterOf(b); String[] m = QUEMA[Mth.clamp(f - 1, 0, 2)]; double q = (16 - m.length) / 32.0;
        // La mancha no cuelga fuera de su bloque.
        una(b, s, Mth.clamp(v.x, g.x - q, g.x + q), v.y, Mth.clamp(v.z, g.z - q, g.z + q), l.random.nextBoolean() ? 1 : -1, 0, m, new Suelo(.58F, 500, 0x120A06, false), 1, l.random.nextBoolean());
    }
    private static int tic() { return (int) (Minecraft.getInstance().level.getGameTime() & 0x3FFFFFFF); }

    /** De 6, recien hecha, a 0, ya borrada: se va de a escalones y no se aclara de a poco. */
    private static int escalon(Una h, int hoy) { float t = hoy - h.nace; return t < 0 || t > h.s.dura ? 0 : Mth.ceil(Mth.clamp((h.s.dura - t) / (h.s.dura * .4F), 0, 1) * 6); }

    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !Gusto.BLOQUES.si()) return; var mc = Minecraft.getInstance(); if (mc.level != donde) { olvida(); donde = mc.level; } if (mc.level == null || quedan == 0 && !hay) { pinta = 0; cuadros++; return; }
        long t0 = System.nanoTime(); int hoy = tic(); Vec3 c = e.getCamera().getPosition();
        // Una vez por tick: cuales cambiaron de escalon, cuales perdieron su suelo. Lejos de donde se armo, se rehace.
        if (hoy != visto) { visto = hoy; for (int i = 0; i < SON.length; i++) { Una h = SON[i]; if (h == null) continue; int q = escalon(h, hoy); if (q == 0 || (hoy + i) % 10 == 0 && mc.level.getBlockState(h.en) != h.era) { SON[i] = null; quedan--; cambia = true; } else if (q != h.va) { h.va = q; cambia = true; } } if (base.distanceToSqr(c) > 36) cambia = true; }
        if (cambia) arma(c);
        if (hay) {
            RenderSystem.enableDepthTest(); RenderSystem.depthMask(false); RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.disableCull(); RenderSystem.enablePolygonOffset(); RenderSystem.polygonOffset(-1, -10); PoseStack p = e.getPoseStack(); p.pushPose(); p.translate(base.x - c.x, base.y - c.y, base.z - c.z);
            tela.bind(); tela.drawWithShader(p.last().pose(), e.getProjectionMatrix(), GameRenderer.getPositionColorShader()); VertexBuffer.unbind(); p.popPose(); RenderSystem.polygonOffset(0, 0); RenderSystem.disablePolygonOffset(); RenderSystem.enableCull(); RenderSystem.disableBlend(); RenderSystem.depthMask(true);
        }
        nanos += System.nanoTime() - t0; cuadros++;
    }
    private static void arma(Vec3 c) {
        cambia = false; pinta = 0; base = new Vec3(Math.floor(c.x), Math.floor(c.y), Math.floor(c.z)); double hasta = Topes.huellasLejos() + 6; hasta *= hasta; BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < SON.length; i++) {
            Una h = SON[i]; if (h == null || h.va == 0) continue; double dx = h.x - base.x, dy = h.y - base.y, dz = h.z - base.z; if (dx * dx + dy * dy + dz * dz > hasta) continue;
            float vive = h.va / 6F, a = h.s.hondo * h.fuerza * vive; int alto = h.forma.length, ancho = h.forma[0].length();
            for (int v = 0; v < alto; v++) for (int u = 0; u < ancho; u++) {
                char k = h.forma[v].charAt(u); if (k == '.') continue; int n = 1; while (u + n < ancho && h.forma[v].charAt(u + n) == k) n++; // un trazo por fila, no por pixel
                // Al borrarse pierde pixeles sueltos, no se aclara entera.
                boolean suelto = vive < .7F; if (suelto) n = 1; if (suelto && ((u * 7 + v * 13 + i * 5) % 6) / 6F >= vive + .15F) continue;
                float U = (h.espejo ? ancho - u - n : u) - ancho / 2, V = alto / 2 - v - 1, x0, z0, x1, z1; // la punta mira hacia donde camina
                if (h.sen != 0) { x0 = (float) dx + U * PX; x1 = x0 + n * PX; z0 = (float) dz + (h.sen > 0 ? V : -V - 1) * PX; z1 = z0 + PX; } else { z0 = (float) dz + U * PX; z1 = z0 + n * PX; x0 = (float) dx + (h.cos > 0 ? V : -V - 1) * PX; x1 = x0 + PX; }
                caja(b, x0, (float) dy, z0, x1, z1, h.s.color, a); if (!h.s.luz && h.s.hondo > .3F && v == 0) { float g = PX * .5F; caja(b, h.sen != 0 ? x0 : h.cos > 0 ? x1 : x0 - g, (float) dy, h.sen != 0 ? h.sen > 0 ? z1 : z0 - g : z0, h.sen != 0 ? x1 : h.cos > 0 ? x1 + g : x0, h.sen != 0 ? h.sen > 0 ? z1 + g : z0 : z1, 0xFFFFFF, a * .45F); } u += n - 1;
            }
            pinta++;
        }
        var r = b.end(); hay = r.drawState().vertexCount() > 0; if (!hay) { r.release(); return; } if (tela == null) tela = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); tela.bind(); tela.upload(r); VertexBuffer.unbind();
    }
    private static void caja(BufferBuilder b, float x0, float y, float z0, float x1, float z1, int c, float a) { int r = c >> 16 & 255, g = c >> 8 & 255, z = c & 255, k = (int) (255 * Mth.clamp(a, 0, 1)); b.vertex(x0, y, z0).color(r, g, z, k).endVertex(); b.vertex(x0, y, z1).color(r, g, z, k).endVertex(); b.vertex(x1, y, z1).color(r, g, z, k).endVertex(); b.vertex(x1, y, z0).color(r, g, z, k).endVertex(); }
}
