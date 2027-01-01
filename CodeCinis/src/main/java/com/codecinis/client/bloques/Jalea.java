package com.codecinis.client.bloques;

import com.codecinis.client.calidad.Calidad;
import com.mojang.blaze3d.vertex.*;
import it.unimi.dsi.fastutil.longs.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

/**
 * La mucosa y la miel son una masa: los bloques pegados se ven como uno solo, con los cantos redondos, y se hunden y tiemblan con quien los pisa, los
 * golpea o les cae encima. Cada esquina es un peso unido a sus vecinas por resortes. Solo se ve: donde se pisa y cuanto rebota no cambia.
 * Cerca se dibuja viva; lejos, o en Ligera, queda el dibujo quieto del juego.
 */
public final class Jalea {
    private static final float REDONDO = .085F; private static final int[][] VECINO = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    /** Los que ahora se dibujan aqui. Se cambia entero: lo leen los hilos que arman el mundo. */ private static volatile LongOpenHashSet vivos = new LongOpenHashSet();
    /** Un peso: donde descansa, cuanto se corrio, con que velocidad. {@code firme}: apoyado en algo que no es jalea. */
    private static final class Peso { float x, y, z, a, b, c, pa, pb, pc, va, vb, vc; boolean firme; final Peso[] con = new Peso[6]; /* lo de este cuadro */ int visto; float X, Y, Z, nx, ny, nz, honda; }
    private static final Long2ObjectOpenHashMap<Peso> PESOS = new Long2ObjectOpenHashMap<>(); private static final List<Cara> CARAS = new ArrayList<>();
    private record Cara(BlockPos p, Direction d, Peso[] q, boolean miel) { }
    private static TextureAtlasSprite verde, miel; private static int quieto; static long nanos; static int cuadros;
    private Jalea() { }

    private static boolean es(BlockState s) { return s.is(Blocks.SLIME_BLOCK) || s.is(Blocks.HONEY_BLOCK); }
    private static int lejos() { return !Gusto.BLOQUES.si() ? 0 : switch (Calidad.actual()) { case LIGERO -> 0; case NORMAL -> 14; case ALTO -> 20; case MAXIMO -> 28; }; }
    private static int caben() { return switch (Calidad.actual()) { case LIGERO -> 0; case NORMAL -> 96; case ALTO -> 220; case MAXIMO -> 420; }; }
    public static void conecta(IEventBus bus) {
        bus.addListener((ModelEvent.ModifyBakingResult e) -> e.getModels().replaceAll((k, m) -> k instanceof ModelResourceLocation r && !r.getVariant().equals("inventory") && m != null && r.getNamespace().equals("minecraft") && (r.getPath().equals("slime_block") || r.getPath().equals("honey_block")) ? new Aparta(m) : m));
        bus.addListener((TextureStitchEvent.Post e) -> { if (e.getAtlas().location().equals(InventoryMenu.BLOCK_ATLAS)) { verde = e.getAtlas().getSprite(ResourceLocation.fromNamespaceAndPath("codecinis", "block/jalea")); miel = e.getAtlas().getSprite(ResourceLocation.fromNamespaceAndPath("codecinis", "block/jalea_miel")); } });
    }
    /** El bloque quieto se aparta mientras el vivo esta en su lugar. */
    private static final class Aparta extends BakedModelWrapper<BakedModel> {
        private static final ModelProperty<Boolean> FUERA = new ModelProperty<>(); private static final ModelData SI = ModelData.builder().with(FUERA, true).build(); Aparta(BakedModel m) { super(m); }
        @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos p, BlockState s, ModelData d) { return vivos.contains(p.asLong()) ? SI : super.getModelData(l, p, s, d); }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction d, RandomSource r, ModelData x, @Nullable RenderType t) { return x.has(FUERA) ? List.of() : super.getQuads(s, d, r, x, t); }
    }

    // ------------------------------------------------------------------ cuales

    private static void busca(ClientLevel l, BlockPos o) {
        int r = lejos(), fuera = r + 4; LongOpenHashSet n = new LongOpenHashSet(); int tope = caben();
        for (long k : vivos) { BlockPos p = BlockPos.of(k); if (p.distSqr(o) < fuera * fuera && es(l.getBlockState(p)) && n.size() < tope) n.add(k); }
        if (r > 0) for (int cx = o.getX() - r >> 4; cx <= o.getX() + r >> 4; cx++) for (int cz = o.getZ() - r >> 4; cz <= o.getZ() + r >> 4; cz++) { LevelChunk c = l.getChunk(cx, cz); for (int s = Math.max(0, l.getSectionIndex(o.getY() - r)); s <= Math.min(c.getSectionsCount() - 1, l.getSectionIndex(o.getY() + r)); s++) { LevelChunkSection t = c.getSection(s); if (t.hasOnlyAir() || !t.maybeHas(Jalea::es)) continue; int y0 = l.getSectionYFromSectionIndex(s) << 4; for (int i = 0; i < 4096 && n.size() < tope; i++) if (es(t.getBlockState(i & 15, i >> 8, i >> 4 & 15))) { BlockPos p = new BlockPos((cx << 4) + (i & 15), y0 + (i >> 8), (cz << 4) + (i >> 4 & 15)); if (p.distSqr(o) < r * r) n.add(p.asLong()); } } }
        if (n.equals(vivos)) return; LongOpenHashSet antes = vivos, toca = new LongOpenHashSet(); for (long k : antes) if (!n.contains(k)) toca.add(SectionPos.asLong(BlockPos.of(k))); for (long k : n) if (!antes.contains(k)) toca.add(SectionPos.asLong(BlockPos.of(k)));
        vivos = n; arma(l); for (long k : toca) Minecraft.getInstance().levelRenderer.setSectionDirty(SectionPos.x(k), SectionPos.y(k), SectionPos.z(k));
    }
    private static long clave(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    /** Dos pesos por bloque y por lado: los de la orilla son de los dos que se tocan. Los que ya existian siguen moviendose. */
    private static void arma(ClientLevel l) {
        Long2ObjectOpenHashMap<Peso> antes = new Long2ObjectOpenHashMap<>(PESOS); PESOS.clear(); CARAS.clear(); BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (long k : vivos) { BlockPos p = BlockPos.of(k); for (int i = 0; i < 27; i++) { int x = p.getX() * 2 + i % 3, y = p.getY() * 2 + i / 9, z = p.getZ() * 2 + i / 3 % 3; long c = clave(x, y, z); if (PESOS.containsKey(c)) continue; Peso w = antes.get(c); if (w == null) { w = new Peso(); w.vb = antes.isEmpty() ? 0 : -.05F; } Arrays.fill(w.con, null); w.x = x / 2F; w.y = y / 2F; w.z = z / 2F; w.firme = false; PESOS.put(c, w); } }
        for (var e : PESOS.long2ObjectEntrySet()) { BlockPos n = BlockPos.of(e.getLongKey()); Peso w = e.getValue(); for (int i = 0; i < 6; i++) w.con[i] = PESOS.get(clave(n.getX() + VECINO[i][0], n.getY() + VECINO[i][1], n.getZ() + VECINO[i][2])); }
        for (long k : vivos) {
            BlockPos p = BlockPos.of(k); BlockState s = l.getBlockState(p); boolean m = s.is(Blocks.HONEY_BLOCK);
            for (Direction d : Direction.values()) {
                BlockState v = l.getBlockState(q.setWithOffset(p, d)); boolean sigue = v.getBlock() == s.getBlock(), pega = !sigue && !v.isAir() && v.isFaceSturdy(l, q, d.getOpposite()); if (sigue) continue; Peso[] n = new Peso[9]; int ax = d.getAxis().ordinal(), h = ax == 0 ? 2 : 0, j = ax == 1 ? 2 : 1;
                for (int i = 0; i < 9; i++) { int[] o = new int[3]; o[ax] = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 2 : 0; o[h] = i % 3; o[j] = i / 3; Peso w = PESOS.get(clave(p.getX() * 2 + o[0], p.getY() * 2 + o[1], p.getZ() * 2 + o[2])); n[i] = w; if (pega) w.firme = true; else { /* los cantos al aire se redondean: el peso de una punta se mete por cada cara que lo toca */ } }
                if (!pega || !v.canOcclude()) CARAS.add(new Cara(p, d, n, m));
            }
        }
        // Redondeo: cada peso se corre hacia dentro segun cuantas caras distintas al aire lo usan.
        Map<Peso, int[]> al = new IdentityHashMap<>(); for (Cara c : CARAS) for (Peso w : c.q) { int[] a = al.computeIfAbsent(w, z -> new int[3]); a[c.d.getAxis().ordinal()] = c.d.getAxisDirection().getStep(); }
        al.forEach((w, a) -> { int n = Math.abs(a[0]) + Math.abs(a[1]) + Math.abs(a[2]); if (n < 2) return; float g = REDONDO * (n == 3 ? 1.35F : 1); w.x -= a[0] * g; w.z -= a[2] * g; if (!w.firme || a[1] > 0) w.y -= a[1] * g; }); quieto = 0;
    }

    // ------------------------------------------------------------------ como se mueve

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.isPaused()) return; if (m.level == null || m.player == null) { if (!vivos.isEmpty()) { vivos = new LongOpenHashSet(); PESOS.clear(); CARAS.clear(); } return; }
        if (m.player.tickCount % 8 == 3) busca(m.level, m.player.blockPosition()); if (PESOS.isEmpty()) return; boolean toca = false;
        AABB caja = m.player.getBoundingBox().inflate(lejos() + 1); for (Entity q : m.level.getEntities((Entity) null, caja, q -> !q.isSpectator() && q.getBbWidth() < 4)) toca |= pisa(m.level, q); if (toca) quieto = 0; if (quieto > 120) return; quieto++; paso();
    }
    /** Lo que se apoya hunde; lo que cae empuja mas cuanto mas rapido venia. */
    private static boolean pisa(ClientLevel l, Entity q) {
        AABB b = q.getBoundingBox(); BlockPos p = BlockPos.containing(q.getX(), b.minY - .1, q.getZ()); if (!vivos.contains(p.asLong()) && !vivos.contains(BlockPos.containing(b.minX, b.minY - .1, b.minZ).asLong()) && !vivos.contains(BlockPos.containing(b.maxX, b.minY - .1, b.maxZ).asLong()) && !roza(b)) return false;
        float r = (float) Math.max(.45, q.getBbWidth() * .75 + .2), cae = (float) Mth.clamp(q.yo - q.getY(), 0, 1.2), anda = (float) Math.hypot(q.getX() - q.xo, q.getZ() - q.zo), pesa = Mth.clamp(q.getBbWidth() * q.getBbHeight(), .12F, 2.2F); cerca(q.getX(), b.minY, q.getZ(), r + .6F, (w, d, dx, dz) -> {
            if (Math.abs(w.y - b.minY) > .32 || w.firme) return; float f = 1 - Math.min(1, d / (r + .55F)); f = f * f * (3 - 2 * f); float hasta = -.20F * Math.min(1.25F, .55F + pesa * .4F) * f; if (w.b > hasta) w.vb += (hasta - w.b) * .35F; w.vb -= cae * .55F * f; if (anda > .03F) { w.va += (float) (q.getX() - q.xo) * .22F * f; w.vc += (float) (q.getZ() - q.zo) * .22F * f; } /* lo que se hunde bajo el pie sube alrededor */ float anillo = (float) Math.exp(-Math.pow((d - r - .25) * 3.2, 2)); w.vb += (.012F + cae * .16F) * anillo; });
        return true;
    }
    /** De lado: contra la miel uno se pega y resbala. */
    private static boolean roza(AABB b) { BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); AABB g = b.inflate(.06, 0, .06); for (int x = Mth.floor(g.minX); x <= Mth.floor(g.maxX); x++) for (int y = Mth.floor(g.minY); y <= Mth.floor(g.maxY); y++) for (int z = Mth.floor(g.minZ); z <= Mth.floor(g.maxZ); z++) if (vivos.contains(p.set(x, y, z).asLong())) { empuja(b.getCenter().x, Mth.clamp(y + .5, b.minY, b.maxY), b.getCenter().z, .9F, .02F); return true; } return false; }
    private interface Cada { void haz(Peso w, float lejos, float dx, float dz); }
    private static void cerca(double x, double y, double z, float r, Cada f) { int a = Mth.floor((x - r) * 2), b = Mth.ceil((x + r) * 2), c = Mth.floor((z - r) * 2), d = Mth.ceil((z + r) * 2), h = Mth.floor((y - .6) * 2), k = Mth.ceil((y + .6) * 2); for (int i = a; i <= b; i++) for (int j = c; j <= d; j++) for (int u = h; u <= k; u++) { Peso w = PESOS.get(clave(i, u, j)); if (w != null) { float dx = (float) (w.x - x), dz = (float) (w.z - z); f.haz(w, Mth.sqrt(dx * dx + dz * dz), dx, dz); } } }
    /** Un golpe: se aparta de ahi, y el temblor recorre la masa. */
    private static void empuja(double x, double y, double z, float r, float cuanto) { int n = Mth.ceil(r * 2); int a = Mth.floor(x * 2), b = Mth.floor(y * 2), c = Mth.floor(z * 2); for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) for (int k = -n; k <= n; k++) { Peso w = PESOS.get(clave(a + i, b + j, c + k)); if (w == null || w.firme) continue; float dx = (float) (w.x - x), dy = (float) (w.y - y), dz = (float) (w.z - z), d = Mth.sqrt(dx * dx + dy * dy + dz * dz) + .05F; if (d > r) continue; float f = cuanto * (1 - d / r) / d; w.va += dx * f; w.vb += dy * f; w.vc += dz * f; } quieto = 0; }
    private static void paso() {
        boolean mueve = false; for (Peso w : PESOS.values()) { w.pa = w.a; w.pb = w.b; w.pc = w.c; if (w.firme) continue; float a = 0, b = 0, c = 0; int n = 0; for (Peso v : w.con) if (v != null) { a += v.a; b += v.b; c += v.c; n++; } if (n > 0) { a = a / n - w.a; b = b / n - w.b; c = c / n - w.c; } w.va = (w.va - w.a * .16F + a * .34F) * .90F; w.vb = (w.vb - w.b * .16F + b * .34F) * .90F; w.vc = (w.vc - w.c * .16F + c * .34F) * .90F; }
        for (Peso w : PESOS.values()) { if (w.firme) { w.a = w.b = w.c = 0; continue; } w.a = Mth.clamp(w.a + w.va, -.42F, .42F); w.b = Mth.clamp(w.b + w.vb, -.42F, .42F); w.c = Mth.clamp(w.c + w.vc, -.42F, .42F); mueve |= Math.abs(w.va) + Math.abs(w.vb) + Math.abs(w.vc) > .0006F; } if (!mueve && quieto > 20) quieto = 999;
    }
    @SubscribeEvent public static void alGolpear(PlayerInteractEvent.LeftClickBlock e) { if (e.getLevel().isClientSide && vivos.contains(e.getPos().asLong()) && Minecraft.getInstance().hitResult instanceof BlockHitResult h) { Vec3 v = h.getLocation(), d = Vec3.atLowerCornerOf(h.getDirection().getNormal()).scale(.25); v = v.add(d); empuja(v.x, v.y, v.z, 1.3F, .16F); } }
    /** Para medir: lo que cuesta por cuadro. */ public static String gasto() { String s = vivos.size() + " bloques, " + CARAS.size() + " caras, " + nanos / 1e6 / Math.max(1, cuadros) + " ms"; nanos = 0; cuadros = 0; return s; }

    // ------------------------------------------------------------------ como se ve

    private static int vuelta; private static final List<Cara> ORDEN = new ArrayList<>();
    @SubscribeEvent public static void alDibujar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS || CARAS.isEmpty() || verde == null) return; long t0 = System.nanoTime(); Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (l == null) return; Vec3 o = e.getCamera().getPosition(); float t = m.isPaused() ? 1 : e.getPartialTick(); PoseStack s = e.getPoseStack(); s.pushPose(); Matrix4f w = s.last().pose(); var b = m.renderBuffers().bufferSource(); VertexConsumer v = b.getBuffer(RenderType.translucent()); Long2IntOpenHashMap luz = new Long2IntOpenHashMap(); BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        // Solo la piel que mira al ojo, de la mas lejana a la mas cercana. Lo de adentro no se dibuja: se cuenta cuanta masa hay detras de cada punto.
        ORDEN.clear(); vuelta++; for (Cara c : CARAS) if (e.getFrustum().isVisible(new AABB(c.p).inflate(.5))) { ORDEN.add(c); for (Peso z : c.q) if (z.visto != vuelta) { z.visto = vuelta; z.X = (float) (z.x + Mth.lerp(t, z.pa, z.a) - o.x); z.Y = (float) (z.y + Mth.lerp(t, z.pb, z.b) - o.y); z.Z = (float) (z.z + Mth.lerp(t, z.pc, z.c) - o.z); z.nx = z.ny = z.nz = 0; z.honda = -1; } }
        for (Cara c : ORDEN) { int nx = c.d.getStepX(), ny = c.d.getStepY(), nz = c.d.getStepZ(); for (int i = 0; i < 4; i++) { int a = i / 2 * 3 + i % 2; Peso A = c.q[a], B = c.q[a + 1], D = c.q[a + 4], F = c.q[a + 3]; float ux = D.X - A.X, uy = D.Y - A.Y, uz = D.Z - A.Z, wx = F.X - B.X, wy = F.Y - B.Y, wz = F.Z - B.Z, px = uy * wz - uz * wy, py = uz * wx - ux * wz, pz = ux * wy - uy * wx, k = px * nx + py * ny + pz * nz < 0 ? -1 : 1; for (Peso z : new Peso[] {A, B, D, F}) { z.nx += px * k; z.ny += py * k; z.nz += pz * k; } } }
        ORDEN.sort((a, d) -> Float.compare(lejosDe(d), lejosDe(a))); for (Cara c : ORDEN) { q.setWithOffset(c.p, c.d); cara(v, w, c, luz.computeIfAbsent(q.asLong(), k -> LevelRenderer.getLightColor(l, q)), o); }
        b.endBatch(RenderType.translucent()); s.popPose(); nanos += System.nanoTime() - t0; cuadros++;
    }
    private static float lejosDe(Cara c) { Peso p = c.q[4]; return p.X * p.X + p.Y * p.Y + p.Z * p.Z; }
    /** Cuanta masa atraviesa la mirada desde ese punto hacia adentro, hasta tres bloques. Se corta donde la masa se acaba. */
    private static float honda(Peso p, Vec3 o, boolean miel) {
        if (p.honda >= 0) return p.honda; float n = Mth.sqrt(p.X * p.X + p.Y * p.Y + p.Z * p.Z) + 1e-4F, dx = p.X / n, dy = p.Y / n, dz = p.Z / n, h = 0; for (float a = .12F; a < 3; a += .24F) { if (!vivos.contains(BlockPos.asLong(Mth.floor(o.x + p.X + dx * a), Mth.floor(o.y + p.Y + dy * a), Mth.floor(o.z + p.Z + dz * a)))) { if (a > .3F) break; continue; } h += .24F; } return p.honda = h;
    }
    private static void cara(VertexConsumer v, Matrix4f m, Cara c, int luz, Vec3 o) {
        int nx = c.d.getStepX(), ny = c.d.getStepY(), nz = c.d.getStepZ(), ax = c.d.getAxis().ordinal(), h0 = ax == 0 ? c.p.getZ() : c.p.getX(), h1 = ax == 1 ? c.p.getZ() : c.p.getY(); TextureAtlasSprite s = c.miel ? miel : verde; boolean gira = (nx + ny + nz > 0) ^ (ax == 0) ^ (ax == 1);
        for (int i = 0; i < 4; i++) {
            int a = i / 2 * 3 + i % 2, b = a + 1, d = a + 4, f = a + 3; Peso A = c.q[a], B = c.q[b], D = c.q[d], F = c.q[f]; float ux = D.X - A.X, uy = D.Y - A.Y, uz = D.Z - A.Z, wx = F.X - B.X, wy = F.Y - B.Y, wz = F.Z - B.Z, px = uy * wz - uz * wy, py = uz * wx - ux * wz, pz = ux * wy - uy * wx; if (px * nx + py * ny + pz * nz < 0) { px = -px; py = -py; pz = -pz; } if (px * (A.X + D.X) + py * (A.Y + D.Y) + pz * (A.Z + D.Z) > 0) continue;
            for (int g : gira ? new int[] {a, b, d, f} : new int[] {a, f, d, b}) {
                Peso w = c.q[g]; float n = Mth.sqrt(w.nx * w.nx + w.ny * w.ny + w.nz * w.nz) + 1e-6F, qx = w.nx / n, qy = w.ny / n, qz = w.nz / n, e = Mth.sqrt(w.X * w.X + w.Y * w.Y + w.Z * w.Z) + 1e-4F, vx = -w.X / e, vy = -w.Y / e, vz = -w.Z / e, hx = vx + .35F, hy = vy + .85F, hz = vz + .25F, hn = Mth.sqrt(hx * hx + hy * hy + hz * hz);
                // Luz de arriba, un brillo humedo donde la piel mira entre el ojo y el cielo, y el filo claro de lo que se ve de lado.
                float br = Math.max(0, (qx * hx + qy * hy + qz * hz) / hn); br *= br; br *= br; br *= br; br *= br; br *= br; float filo = 1 - Math.abs(qx * vx + qy * vy + qz * vz); filo *= filo * filo; float masa = 1 - (float) Math.exp(-honda(w, o, c.miel) * (c.miel ? 1.5F : .95F)), claro = .80F + .22F * qy - .26F * masa + .16F * filo, suma = br * .45F, alfa = Mth.clamp(.26F + .64F * masa + .22F * filo + suma * .5F, 0, .95F); int k = tono(claro, suma);
                int tu = g % 3 * 8, tv = g / 3 * 8; if ((h0 & 1) != 0) tu = 16 - tu; if ((h1 & 1) != 0) tv = 16 - tv; v.vertex(m, w.X, w.Y, w.Z).color(k, k, k, (int) (alfa * 255)).uv(s.getU(tu), s.getV(16 - tv)).uv2(luz).normal(qx, qy, qz).endVertex();
            }
        }
    }
    private static int tono(float claro, float suma) { return Mth.clamp((int) ((claro + suma) * 255), 0, 255); }
}
