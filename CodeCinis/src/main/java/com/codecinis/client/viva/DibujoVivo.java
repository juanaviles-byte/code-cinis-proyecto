package com.codecinis.client.viva;

import com.codecinis.core.viva.Forma;
import com.codecinis.core.viva.Forma.Aire;
import com.codecinis.core.viva.Forma.Lugar;
import com.codecinis.core.viva.Forma.Parte;
import com.codecinis.client.viva.VistaViva.Visto;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.RedViva.Vista;
import com.codecinis.viva.Vivas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Dibuja lo vivo de todas las clases desde sus datos ({@link Forma}). En los datos, Y va hacia arriba y Z hacia adelante, para
 * todos los lugares. Como mucho {@link Forma#TOPE} cubos por jugador. Nada se dibuja a más de 32 bloques.
 */
public final class DibujoVivo extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Vetas de pixeles del tamano de los del juego: cada cubo toma su pedazo, asi ninguno se ve liso. */
    private static final ResourceLocation LISO = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/veta.png");
    private static final RenderType FIRME = RenderType.entityCutoutNoCull(LISO), TENUE = RenderType.entityTranslucent(LISO);
    private static final Map<Integer, Forma> FORMAS = new HashMap<>();
    /** Medio segundo largo de atraso para la sombra. */
    private static final float SIGUE = .12F;
    /** Lo que se lleva en la mano, visto de cerca: un poco mas chico, para que no tape. */
    private static final float CHICO = .78F;

    /** Costo: nanosegundos y cubos del último cuadro, y el promedio de nanosegundos. */
    private static long nanos;
    private static int cubos;
    private static float promedio;
    private static int ultimosCubos;
    private static long ultimo;

    /** Cómo va el cuerpo de cada jugador, suavizado: el peso de cada ánimo, la carrera, la caída y el golpe. */
    private static final class Cuerpo {
        final float[] animos = new float[4];
        float corre, cae, golpe, vaiven, antes = -1;
        int suelo = 0x8C6E50, abajo = 0x8C6E50;
        long pisa = Long.MIN_VALUE;

        void sigue(AbstractClientPlayer p, int animo, float paso, float cuantoPaso, float edad, float parcial) {
            float d = antes < 0 || edad < antes ? 1 : Math.min(1, (edad - antes) * .18F);
            antes = edad;
            for (int i = 0; i < 4; i++) animos[i] += ((i == animo ? 1 : 0) - animos[i]) * d;
            corre += (Math.min(1, cuantoPaso) - corre) * d;
            cae += (Mth.clamp((float) (p.yo - p.getY()) * 1.6F, -.4F, 1) - cae) * d;
            golpe = Mth.sin(p.getAttackAnim(parcial) * Mth.PI);
            vaiven = Mth.sin(paso * 1.33F);
            if (!p.onGround()) return;
            BlockPos b = p.getOnPos();
            if (b.asLong() == pisa) return;
            pisa = b.asLong();
            int c = p.level().getBlockState(b).getMapColor(p.level(), b).col, bajo = p.level().getBlockState(b.below()).getMapColor(p.level(), b.below()).col;
            if (c != 0) suelo = c;
            abajo = bajo != 0 ? bajo : suelo;
        }

        float cede() { return corre * (.8F + .2F * vaiven) + cae * .8F + golpe * .25F; }
    }

    private static final Int2ObjectOpenHashMap<Cuerpo> CUERPOS = new Int2ObjectOpenHashMap<>();
    private static final Cuerpo QUIETO = new Cuerpo();

    private DibujoVivo(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre) { super(padre); }

    static void capas(EntityRenderersEvent.AddLayers e) {
        FORMAS.clear();
        CUERPOS.clear();
        for (String piel : e.getSkins()) if (e.getSkin(piel) instanceof PlayerRenderer r) r.addLayer(new DibujoVivo(r));
    }

    private static Forma forma(int clase) {
        return FORMAS.computeIfAbsent(clase, n -> {
            ClaseViva c = Vivas.clase(n);
            if (c == null) return Forma.VACIA;
            String nombre = c.nombre;
            try (InputStream en = DibujoVivo.class.getResourceAsStream("/assets/codecinis/viva/" + nombre + ".json")) {
                return en == null ? Forma.VACIA : Forma.lee(new InputStreamReader(en, StandardCharsets.UTF_8));
            } catch (java.io.IOException | RuntimeException x) {
                LogUtils.getLogger().error("Code Cinis: el dibujo de {} no se pudo leer", nombre, x);
                return Forma.VACIA;
            }
        });
    }

    /** Milisegundos por cuadro, en promedio, y cubos del último cuadro. Para medir. */
    public static String costo() { return String.format(java.util.Locale.ROOT, "%.3f ms, %d cubos", promedio / 1e6F, ultimosCubos); }

    /** Nanosegundos del último cuadro. */
    public static long ultimo() { return ultimo; }

    // ---------------------------------------------------------------- en tercera persona

    @Override
    public void render(PoseStack pila, MultiBufferSource b, int luz, AbstractClientPlayer p, float paso, float cuantoPaso, float parcial, float edad, float cabeza, float mira) {
        Visto x = VistaViva.TODOS.isEmpty() ? null : VistaViva.TODOS.get(p.getId());
        if (x == null || p.isInvisible() || p.isSpectator()) return;
        Minecraft m = Minecraft.getInstance();
        if (p != m.player && m.gameRenderer.getMainCamera().getPosition().distanceToSqr(p.position()) > com.codecinis.client.calidad.Topes.lejos2(32)) return;
        long desde = System.nanoTime();
        PlayerModel<AbstractClientPlayer> modelo = getParentModel();
        if (CUERPOS.size() > 64) CUERPOS.clear();
        Cuerpo c = CUERPOS.computeIfAbsent(p.getId(), i -> new Cuerpo());
        c.sigue(p, x.v.animo(), paso, cuantoPaso, edad, parcial);
        int quedan = Forma.TOPE, n;
        for (Parte q : forma(x.v.clase()).partes) {
            if (q.lugar == Lugar.LUGAR || q.lugar == Lugar.SUELO || q.lugar == Lugar.SOMBRA || !vestida(q, x, p) || (n = toca(q, x, p, parcial)) == 0 || (quedan -= n) < 0) continue;
            pila.pushPose();
            switch (q.lugar) {
                case MANO, ARMA, OTRA -> {
                    boolean der = p.getMainArm() == HumanoidArm.RIGHT != (q.lugar == Lugar.OTRA);
                    (der ? modelo.rightArm : modelo.leftArm).translateAndRotate(pila);
                    pila.translate(der ? -1 / 16F : 1 / 16F, 10 / 16F, 0);
                    // El arma sale de la mano hacia adelante y un poco hacia arriba, como una espada.
                    if (q.lugar == Lugar.ARMA) pila.mulPose(Axis.XP.rotationDegrees(-20));
                }
                case CABEZA -> { modelo.head.translateAndRotate(pila); if (!p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()) aparta(pila, q, true); }
                default -> {
                    modelo.body.translateAndRotate(pila);
                    pila.translate(0, 6 / 16F, 2 / 16F);
                    if (!p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()) aparta(pila, q, false);
                }
            }
            // El modelo del juego está cabeza abajo y mira hacia Z negativo.
            float gr = q.lugar == Lugar.ESPALDA || q.lugar == Lugar.MANO && x.v.clase() == 4 ? GRANDE.getOrDefault(x.v.clase(), 1F) : 1;
            pila.scale(gr, -gr, -gr);
            if (com.codecinis.client.objetos.Encaje.va(pila, q, x.v.clase(), Vivas.clase(x.v.clase()).nombre, p.getMainHandItem(), false)) parte(q, x, c, pila, b, luz, p.tickCount + parcial, parcial);
            pila.popPose();
        }
        nanos += System.nanoTime() - desde;
    }

    /** Los que tapaban media pantalla o al jugador entero van más chicos. */
    private static final Map<Integer, Float> GRANDE = Map.of(4, .74F, 7, .74F, 11, .82F, 20, .86F, 21, .66F, 24, .72F, 14, .88F);
    private static final Map<Parte, net.minecraft.world.entity.EquipmentSlot> PIEZA = new java.util.IdentityHashMap<>();
    /** Qué pieza de armadura trae esa parte. Lo que cuelga de la cintura va con los pantalones; las huellas, con las botas. */
    private static net.minecraft.world.entity.EquipmentSlot pieza(Parte q) {
        return PIEZA.computeIfAbsent(q, k -> switch (k.lugar) { case CABEZA -> net.minecraft.world.entity.EquipmentSlot.HEAD; case SUELO, SOMBRA -> net.minecraft.world.entity.EquipmentSlot.FEET;
            case ESPALDA -> { float y = 0; int n = Math.max(1, k.colores.length); for (int i = 0; i < k.colores.length; i++) y += k.cubos[i * 6 + 1] + k.cubos[i * 6 + 4] / 2; yield y / n + k.eje[1] < -3.2F ? net.minecraft.world.entity.EquipmentSlot.LEGS : net.minecraft.world.entity.EquipmentSlot.CHEST; } default -> net.minecraft.world.entity.EquipmentSlot.CHEST; });
    }
    /** El cuerpo va limpio: lo quieto de la clase se ve solo en la pieza que se fabricó. Los poderes y su instrumento, siempre. */
    private static boolean vestida(Parte q, Visto x, AbstractClientPlayer p) { return q.gesto != 0 || q.lugar == Lugar.ARMA || q.lugar == Lugar.LUGAR || com.codecinis.armadura.Traje.lleva(p, pieza(q), x.v.clase()); }
    /** Si el diseño de esa clase trae algo para esa pieza. */
    public static boolean trae(int clase, net.minecraft.world.entity.EquipmentSlot s) { if (Vivas.clase(clase) == null) return false; for (Parte q : forma(clase).partes) if (q.gesto == 0 && q.lugar != Lugar.ARMA && q.lugar != Lugar.LUGAR && q.lugar != Lugar.MANO && pieza(q) == s) return true; return false; }

    private static final Map<Parte, float[]> APARTA = new java.util.IdentityHashMap<>();
    /** Con armadura puesta, lo de la clase se corre hacia afuera lo que mide la armadura, para que no se metan una en la otra. */
    private static void aparta(PoseStack pila, Parte q, boolean cabeza) {
        float[] f = APARTA.computeIfAbsent(q, k -> {
            float x = 0, y = 0, z = 0; int n = Math.max(1, k.colores.length); for (int i = 0; i < k.colores.length; i++) { x += k.cubos[i * 6] + k.cubos[i * 6 + 3] / 2; y += k.cubos[i * 6 + 1] + k.cubos[i * 6 + 4] / 2; z += k.cubos[i * 6 + 2] + k.cubos[i * 6 + 5] / 2; } x = x / n + k.eje[0]; y = y / n + k.eje[1]; z = z / n + k.eje[2];
            // En los datos Y sube y Z va hacia adelante; la espalda queda en cero y el pecho en cuatro.
            return cabeza ? new float[] {x < -3.4F ? -1.1F : x > 3.4F ? 1.1F : 0, y > 7.4F ? 1.1F : 0, z < -3.4F ? -1.1F : z > 3.4F ? 1.1F : 0} : new float[] {x < -4 ? -1.1F : x > 4 ? 1.1F : 0, y > 5.6F ? 1.1F : 0, z < .6F ? -1.1F : z > 3.6F ? 1.1F : 0}; });
        pila.translate(f[0] / 16, -f[1] / 16, -f[2] / 16);
    }

    /** Cuántos cubos toca dibujar de esa parte ahora: cero si no se ve. */
    private static int toca(Parte q, Visto x, AbstractClientPlayer p, float parcial) {
        Vista v = x.v;
        if (q.vacia && !com.codecinis.manos.Manos.libre(p) || !q.seVe(v.animo(), v.rango(), v.modo())) return 0;
        return q.gesto == 0 || q.gesto == x.gesto && avance(q, x, parcial) >= 0 ? q.cuantos() : 0;
    }

    /** De 0 a 1 dentro de su gesto; −1 si ya pasó. */
    private static float avance(Parte q, Visto x, float parcial) {
        float t = Minecraft.getInstance().level.getGameTime() - x.desde + parcial;
        return t < 0 || t > q.dura ? -1 : t / q.dura;
    }

    // ---------------------------------------------------------------- en primera persona

    static void alDibujarMano(RenderHandEvent e) {
        Vista v = VistaViva.yo();
        if (v == null || e.getHand() != InteractionHand.MAIN_HAND) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p.isInvisible()) return;
        long desde = System.nanoTime();
        Visto x = VistaViva.TODOS.get(p.getId());
        // En reposo se ve solo el objeto de la mano. Lo demás aparece mientras dura un poder.
        if (x.desde <= 0 || p.level().getGameTime() - x.desde > 16) return;
        int quedan = Forma.TOPE, n;
        for (Parte q : forma(v.clase()).partes) {
            if (q.fuera || q.lugar != Lugar.MANO && q.lugar != Lugar.ARMA || (n = toca(q, x, p, e.getPartialTick())) == 0 || (quedan -= n) < 0) continue;
            PoseStack pila = e.getPoseStack();
            pila.pushPose();
            float golpe = e.getSwingProgress(), raiz = Mth.sqrt(golpe), lado = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            pila.translate(lado * (.52F - .3F * Mth.sin(raiz * Mth.PI)), -.46F + .2F * Mth.sin(raiz * Mth.TWO_PI) - .6F * e.getEquipProgress(), -.78F - .2F * Mth.sin(golpe * Mth.PI));
            pila.mulPose(Axis.YP.rotationDegrees(180 + lado * 12));
            if (q.lugar == Lugar.ARMA) pila.mulPose(Axis.XP.rotationDegrees(-20 + 40 * Mth.sin(raiz * Mth.PI)));
            pila.scale(CHICO, CHICO, CHICO);
            if (com.codecinis.client.objetos.Encaje.va(pila, q, v.clase(), Vivas.clase(v.clase()).nombre, p.getMainHandItem(), true)) parte(q, x, QUIETO, pila, e.getMultiBufferSource(), e.getPackedLight(), p.tickCount + e.getPartialTick(), e.getPartialTick());
            pila.popPose();
        }
        nanos += System.nanoTime() - desde;
    }

    // ---------------------------------------------------------------- en el suelo y en el mundo

    static void alDibujarMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || VistaViva.TODOS.isEmpty()) return;
        long desde = System.nanoTime();
        Minecraft m = Minecraft.getInstance();
        Vec3 c = e.getCamera().getPosition();
        MultiBufferSource.BufferSource b = m.renderBuffers().bufferSource();
        PoseStack pila = e.getPoseStack();
        float parcial = e.getPartialTick();
        for (var par : VistaViva.TODOS.int2ObjectEntrySet()) {
            if (!(m.level.getEntity(par.getIntKey()) instanceof AbstractClientPlayer p) || p.isInvisible() || p.isSpectator() || p.distanceToSqr(c) > com.codecinis.client.calidad.Topes.lejos2(32)) continue;
            Visto x = par.getValue();
            int quedan = Forma.TOPE, n;
            float giro = Mth.rotLerp(parcial, p.yBodyRotO, p.yBodyRot);
            x.giro = x.conGiro ? Mth.rotLerp(SIGUE, x.giro, giro) : giro;
            x.conGiro = true;
            for (Parte q : forma(x.v.clase()).partes) {
                boolean suelo = q.lugar == Lugar.SUELO || q.lugar == Lugar.SOMBRA;
                if (!suelo && (q.lugar != Lugar.LUGAR || x.donde == null) || suelo && !p.onGround() || !vestida(q, x, p) || (n = toca(q, x, p, parcial)) == 0 || (quedan -= n) < 0) continue;
                Vec3 v = suelo ? p.getPosition(parcial) : x.donde;
                pila.pushPose();
                pila.translate(v.x - c.x, v.y - c.y + (q.lugar == Lugar.LUGAR ? 0 : .02), v.z - c.z);
                pila.mulPose(Axis.YP.rotationDegrees(-(q.lugar == Lugar.SOMBRA ? x.giro + 180 : giro)));
                parte(q, x, QUIETO, pila, b, LevelRenderer.getLightColor(m.level, BlockPos.containing(v.x, v.y + .5, v.z)), p.tickCount + parcial, parcial);
                pila.popPose();
            }
        }
        b.endBatch(FIRME);
        b.endBatch(TENUE);
        nanos += System.nanoTime() - desde;
        promedio += (nanos - promedio) * .05F;
        ultimosCubos = cubos;
        ultimo = nanos;
        nanos = 0;
        cubos = 0;
    }

    // ---------------------------------------------------------------- los cubos

    private static void parte(Parte q, Visto x, Cuerpo c, PoseStack pila, MultiBufferSource b, int luz, float t, float parcial) {
        pila.scale(1 / 16F, 1 / 16F, 1 / 16F);
        pila.translate(q.eje[0], q.eje[1], q.eje[2]);
        float gx = 0, gy = 0, gz = 0;
        if (q.giro != null) {
            float[] uno = q.giro[x.v.animo()];
            if (c == QUIETO) { gx = uno[0]; gy = uno[1]; gz = uno[2]; }
            else for (int i = 0; i < 4; i++) { float k = c.animos[i]; gx += q.giro[i][0] * k; gy += q.giro[i][1] * k; gz += q.giro[i][2] * k; }
        }
        // Primero cede con el cuerpo, y sobre eso va su inclinación.
        if (q.pesa != 0 && c != QUIETO) pila.mulPose(Axis.XP.rotationDegrees(q.pesa * c.cede()));
        if (gx != 0) pila.mulPose(Axis.XP.rotationDegrees(gx));
        if (gy != 0) pila.mulPose(Axis.YP.rotationDegrees(gy));
        if (gz != 0) pila.mulPose(Axis.ZP.rotationDegrees(gz));
        Aire a = q.aires[x.v.animo()];
        float f = t / a.ritmo() * Mth.TWO_PI, k = a.cuanto();
        switch (a.mueve()) {
            case RESPIRA -> { float s = 1 + k * Mth.sin(f); pila.scale(s, s, s); }
            case LATE -> { float s = 1 + k * (float) Math.pow(Math.max(0, Mth.sin(f)), 6); pila.scale(s, s, s); }
            case ONDEA -> pila.mulPose(Axis.ZP.rotationDegrees(k * Mth.sin(f)));
            case TIEMBLA -> pila.translate(k * Mth.sin(f), k * Mth.sin(f * 1.7F), k * Mth.sin(f * 2.3F));
            case GIRA -> pila.mulPose(Axis.YP.rotationDegrees(k == 0 ? f * Mth.RAD_TO_DEG : k * Mth.sin(f)));
            case ESTIRA -> pila.scale(1, 1, 1 + k * (.5F + .5F * Mth.sin(f)));
            default -> { }
        }
        if (q.gesto != 0) {
            // Todo gesto sale, se queda un poco y vuelve por donde salió.
            float s = Math.max(.02F, Mth.sin(avance(q, x, parcial) * Mth.PI));
            s = Math.min(1, s * 1.6F);
            pila.scale(s, s, s);
        }
        VertexConsumer vc = b.getBuffer(q.tenue ? TENUE : FIRME);
        Matrix4f m = pila.last().pose();
        Matrix3f n = pila.last().normal();
        int l = q.brilla ? LightTexture.FULL_BRIGHT : luz;
        for (int i = 0; i < q.colores.length; i++) cubo(vc, m, n, q.cubos, i * 6, q.suelo ? tinte(q.colores[i], c) : q.colores[i], l);
        cubos += q.colores.length;
    }

    /** El color del suelo que pisa. El dibujo trae grises: de 168 hacia arriba es lo de encima (pasto); más oscuro, lo de abajo (tierra). */
    private static int tinte(int gris, Cuerpo c) {
        int k = gris & 255, s = k >= 168 ? c.suelo : c.abajo;
        return gris & 0xFF000000 | Math.min(255, (s >> 16 & 255) * k / 190) << 16 | Math.min(255, (s >> 8 & 255) * k / 190) << 8 | Math.min(255, (s & 255) * k / 190);
    }

    private static final Map<Integer, Visto> MANIQUI = new HashMap<>();
    /** El traje entero de esa clase sobre un cuerpo de persona que no es un jugador: lo quieto de cabeza y espalda, sin poderes ni instrumento. */
    public static void viste(PoseStack pila, PlayerModel<?> modelo, int clase, MultiBufferSource b, int luz, float edad) {
        if (Vivas.clase(clase) == null) return; Visto x = MANIQUI.computeIfAbsent(clase, k -> { Visto v = new Visto(); v.v = new Vista(-1, k, 0, 2, 0, 0, false); return v; }); int quedan = Forma.TOPE;
        for (Parte q : forma(clase).partes) {
            if (q.gesto != 0 || q.vacia || q.lugar != Lugar.CABEZA && q.lugar != Lugar.ESPALDA || !q.seVe(0, 2, 0) || (quedan -= q.cuantos()) < 0) continue; pila.pushPose();
            if (q.lugar == Lugar.CABEZA) modelo.head.translateAndRotate(pila); else { modelo.body.translateAndRotate(pila); pila.translate(0, 6 / 16F, 2 / 16F); }
            float gr = q.lugar == Lugar.ESPALDA ? GRANDE.getOrDefault(clase, 1F) : 1; pila.scale(gr, -gr, -gr); parte(q, x, QUIETO, pila, b, luz, edad, 0); pila.popPose();
        }
    }
    /** Si esa clase ya lleva algo suyo en la espalda. */
    public static boolean espalda(int clase) { if (com.codecinis.viva.Vivas.clase(clase) == null) return false; for (Parte q : forma(clase).partes) if (q.lugar == Lugar.ESPALDA) return true; return false; }
    /** Un cubo suelto, para quien dibuja sobre el mismo cuerpo. */
    public static void caja(VertexConsumer vc, Matrix4f m, Matrix3f n, float[] c, int color, int luz) { cubo(vc, m, n, c, 0, color, luz); }

    /** Un cubo: una punta y tres orillas ya llevadas a su lugar, y desde ahí las seis caras. */
    private static void cubo(VertexConsumer vc, Matrix4f m, Matrix3f n, float[] c, int i, int color, int luz) {
        float x = c[i], y = c[i + 1], z = c[i + 2], w = c[i + 3], h = c[i + 4], d = c[i + 5];
        float px = m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), py = m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), pz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
        float ax = m.m00() * w, ay = m.m01() * w, az = m.m02() * w, bx = m.m10() * h, by = m.m11() * h, bz = m.m12() * h, dx = m.m20() * d, dy = m.m21() * d, dz = m.m22() * d;
        // arriba
        cara(vc, color, luz, n.m10(), n.m11(), n.m12(), px + bx, py + by, pz + bz, dx, dy, dz, ax, ay, az, i, d, w);
        // Lo plano, pegado al suelo, es una sola cara.
        if (h < .2F) return;
        cara(vc, color, luz, -n.m10(), -n.m11(), -n.m12(), px, py, pz, ax, ay, az, dx, dy, dz, i + 5, w, d);
        cara(vc, color, luz, -n.m20(), -n.m21(), -n.m22(), px, py, pz, bx, by, bz, ax, ay, az, i + 11, h, w);
        cara(vc, color, luz, n.m20(), n.m21(), n.m22(), px + dx, py + dy, pz + dz, ax, ay, az, bx, by, bz, i + 17, w, h);
        cara(vc, color, luz, -n.m00(), -n.m01(), -n.m02(), px, py, pz, dx, dy, dz, bx, by, bz, i + 23, d, h);
        cara(vc, color, luz, n.m00(), n.m01(), n.m02(), px + ax, py + ay, pz + az, bx, by, bz, dx, dy, dz, i + 29, h, d);
    }

    private static void cara(VertexConsumer vc, int color, int luz, float nx, float ny, float nz, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz, int cual, float ancho, float alto) {
        float a = (color >>> 24) / 255F, r = Math.min(1, (color >> 16 & 255) / 243F), g = Math.min(1, (color >> 8 & 255) / 243F), b = Math.min(1, (color & 255) / 243F);
        float u = (cual * 7 & 31) / 32F, v = (cual * 13 & 31) / 32F, p = u + ancho / 32, q = v + alto / 32;
        vc.vertex(x, y, z, r, g, b, a, u, v, OverlayTexture.NO_OVERLAY, luz, nx, ny, nz);
        vc.vertex(x + ux, y + uy, z + uz, r, g, b, a, p, v, OverlayTexture.NO_OVERLAY, luz, nx, ny, nz);
        vc.vertex(x + ux + vx, y + uy + vy, z + uz + vz, r, g, b, a, p, q, OverlayTexture.NO_OVERLAY, luz, nx, ny, nz);
        vc.vertex(x + vx, y + vy, z + vz, r, g, b, a, u, q, OverlayTexture.NO_OVERLAY, luz, nx, ny, nz);
    }
}
