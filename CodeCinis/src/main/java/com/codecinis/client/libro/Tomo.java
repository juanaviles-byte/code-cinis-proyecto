package com.codecinis.client.libro;

import com.codecinis.CodeCinis;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * Un libro armado: sus piezas, su textura y la forma de moverlo y dibujarlo. El movimiento común a todos los libros
 * (tapas, cierre, cintas, hojas y estados) está aquí; el de las piezas propias viene escrito en los datos de cada libro.
 * Dibujarlo cuesta unos cientos de caras y ninguna partícula.
 */
public final class Tomo {
    private static final float DEG = Mth.DEG_TO_RAD;
    private static final int GRID_COLUMNS = 4;
    private static final int GRID_ROWS = 5;
    /** En reposo, cada puntada brilla apenas durante estos segundos, y después le toca a otra. */
    private static final float STITCH_SECONDS = 5;
    private static final float STITCH_GLOW = 0.3F;
    private static final float[] UP = {0, 1, 0};
    private static final float[][] FACE_NORMALS = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    private static int counter;

    String id;
    int thickness;
    int rank;
    float pages;
    float inner;
    float openAngle;
    JsonObject sounds;
    int boxCount;
    int extraCount;

    Bone root;
    Bone front;
    /** Lo que va pegado por fuera a la tapa de adelante: sube un punto con cada latido. */
    Bone frontCover;
    /** Tiene algún hueco por el que se ve otro lado. */
    boolean ventanas;
    Bone backHinge;
    Bone overFront;
    /**
     * Trae piezas que se apartan de la tapa al abrir y vuelven a posarse (una corona, un broche, un frasco). Están hechas
     * para un libro abierto del todo: con el libro abierto a medias quedarían en el aire, separadas de la tapa.
     */
    public boolean loosePieces;
    Bone ribs;
    Bone strapA;
    Bone strapB;
    boolean looseStrap;
    Bone twine;
    final Bone[] ribbons = new Bone[6];
    Bone glyphLeft;
    Bone glyphRight;
    Box glyphLeftBox;
    Box glyphRightBox;
    /** Por dibujo, por aspecto y por cuadro: su recorte. Los emblemas tienen un solo aspecto y un solo cuadro. */
    int[][][][] glyphFrames;
    /** Por dibujo y por aspecto: los recortes a medio escribir. Nulo en los emblemas. */
    int[][][][] glyphWrite;
    /** Ticks por cuadro de cada dibujo. */
    int[] glyphRhythm;
    Bone vein;
    /** Ancho y largo del lugar de la veta, en píxeles del libro, y la barra de este libro por su nombre interno. */
    float veinWidth;
    float veinLength;
    String bar = Bars.NONE;
    /** Un libro que no es de clase no lleva Brasa en el lomo. */
    boolean sinCostura;
    /** La veta en cada color de pilar, luego cada una estropeada, y al final la propia del libro y su versión estropeada. */
    Bone flash;
    Bone stubLeft;
    Bone stubRight;
    Bone leaf;
    Bone leafTip;
    Bone tornPage;
    Bone freshPage;
    final Bone[] embers = new Bone[TomoBuilder.EMBERS];
    final Bone[] stitches = new Bone[TomoBuilder.STITCHES];
    final Bone[] specks = new Bone[TomoBuilder.SPECKS];
    Bone[] arc;
    Bone[] motes;

    private ResourceLocation baseTexture;
    private ResourceLocation glowTexture;
    private ResourceLocation ashTexture;
    private final Quaternionf turn = new Quaternionf();
    private final org.joml.Matrix3f eye = new org.joml.Matrix3f();
    private final org.joml.Matrix3f local = new org.joml.Matrix3f();
    private final org.joml.Vector3f vector = new org.joml.Vector3f();
    private final float[] skyward = new float[3];

    /** Brillo de cada grupo en este cuadro. */
    private float emberLevel;
    private float glyphLevel;
    private float edgeLevel;
    /** La puntada que brilla apenas en reposo: en qué cruce de la cuadrícula de la tapa está y cuánto brilla ahora. */
    private int spotColumn;
    private int spotRow;
    private float spotLevel;
    private float fixedLevel;
    private float veinLevel;
    private float veinFill;
    /** Cuánto se levanta cada página, en radianes: la costura sigue esa inclinación. */
    private float veinAngle;
    private float textureSize = 256;
    /** La matriz de la pieza y la normal de la cara que se están dibujando. */
    private float m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32;
    private float nx, ny, nz;
    private boolean cull;

    /** No flota, no respira y no hojea. */
    boolean quieto;
    /** Late: la tapa sube un punto y lo encendido sube con ella. */
    boolean late;

    public boolean quieto() {
        return quieto;
    }

    public String id() {
        return id;
    }

    /** Cajas del cuerpo del libro, sin contar las que solo aparecen un momento (brasas, costuras, ceniza). */
    public int boxCount() {
        return boxCount - extraCount;
    }

    public int extraCount() {
        return extraCount;
    }

    public JsonObject sounds() {
        return sounds;
    }

    void upload(Atlas atlas) {
        int number = counter++;
        textureSize = atlas.size;
        baseTexture = register("color_" + number, atlas.image(atlas.base));
        glowTexture = register("brillo_" + number, atlas.image(atlas.glow));
        ashTexture = register("ceniza_" + number, atlas.image(atlas.ash()));
        markOpaque(root, atlas);
    }

    /**
     * Una caja cerrada y sin huecos nunca muestra sus caras de atrás: se pueden saltar sin que cambie nada de lo que se ve.
     * Se decide aquí, mirando la textura ya pintada, y no a ojo.
     */
    private static void markOpaque(Bone bone, Atlas atlas) {
        for (Box box : bone.boxes) {
            boolean opaque = !box.soft && !box.flat && box.x1 > box.x0 && box.y1 > box.y0 && box.z1 > box.z0;
            for (int face = 0; opaque && face < Box.FACES; face++) {
                int[] rect = box.rect[face];
                opaque = rect != null;
                for (int y = 0; opaque && y < rect[3]; y++) {
                    for (int x = 0; opaque && x < rect[2]; x++) {
                        opaque = atlas.base[(rect[1] + y) * atlas.size + rect[0] + x] >>> 24 == 0xFF;
                    }
                }
            }
            box.opaque = opaque || box.piel;
        }
        for (Bone child : bone.children) {
            markOpaque(child, atlas);
        }
    }

    private static ResourceLocation register(String name, NativeImage image) {
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "libro_armado/" + name);
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
        return location;
    }

    void close() {
        Minecraft.getInstance().getTextureManager().release(baseTexture);
        Minecraft.getInstance().getTextureManager().release(glowTexture);
        Minecraft.getInstance().getTextureManager().release(ashTexture);
    }

    /** Ángulo de cada tapa: 90 cerrado, el de su libro abierto. Al llegar se pasa un poco y se asienta. */
    private float coverAngle(Pose p) {
        float travel = Ease.SUAVE.apply(Ease.window(p.open, 0.30F, 0.92F));
        float angle = Mth.lerp(travel, 90, openAngle);
        float settle = Ease.window(p.open, 0.92F, 1);
        if (settle > 0 && settle < 1) {
            angle -= 3.5F * Mth.sin(settle * Mth.PI) * (1 - settle * 0.4F);
        }
        if (p.tear >= 0) {
            // Al arrancar una página se entrecierra, como quien se encoge.
            angle = Mth.lerp(p.open * Ease.SUAVE.apply(Ease.window(p.tear, 0, 0.18F)) * (1 - Ease.SUAVE.apply(Ease.window(p.tear, 0.75F, 1))),
                    angle, 36);
        }
        if (p.sew >= 0) {
            // Al coser se abre entero para mostrar la página nueva.
            angle = Mth.lerp(p.open * Ease.SUAVE.apply(Ease.window(p.sew, 0, 0.15F)) * (1 - Ease.SUAVE.apply(Ease.window(p.sew, 0.85F, 1))),
                    angle, 4);
        }
        if (p.refuse >= 0) {
            // Se niega: se cierra de golpe, del todo, y después vuelve.
            angle = Mth.lerp(p.open * Pose.refusal(p.refuse), angle, 90);
        }
        if (p.cast >= 0 && p.castKind == 0) {
            // Retrocede un instante al lanzar. Un conjuro de aliento no da golpe.
            angle += 5 * p.open * Mth.sin(Mth.PI * Math.min(1, p.cast * 2.2F));
        }
        return angle;
    }

    private void animate(Pose p) {
        root.resetDynamic();
        float half = pages / 2;
        float angle = coverAngle(p);
        float rad = angle * DEG;
        float sin = Mth.sin(rad);
        float cos = Mth.cos(rad);
        // Las bisagras se juntan al abrir, lo justo para que las dos mitades de páginas se toquen sin atravesarse.
        float travel = Ease.SUAVE.apply(Ease.window(p.open, 0.30F, 0.92F));
        // Cerrado, las dos mitades se pisan una pizca: con una rendija se veía una línea de puntos claros en el canto.
        float hinge = Math.max(0.2F, half * sin - inner * cos + Mth.lerp(travel, -0.012F, 0.02F));
        front.px = hinge;
        front.drz = angle;
        backHinge.px = -hinge;
        if (late && p.pulso > 0) {
            frontCover.dy = -Math.round(p.pulso * 2) * 0.25F * (1 - Ease.window(p.open, 0, 0.3F));
        }
        backHinge.drz = -angle;
        ribs.sy = Mth.lerp(travel, 1, 0.42F);
        // Lo que deja la tapa al abrirse parte posado sobre ella y termina referido al centro del libro.
        overFront.px = (half + 1) * (1 - travel);
        // En una caída larga el viento levanta lo que cuelga: para la correa y las cintas, el suelo queda arriba.
        float hang = 1 - 2 * p.lift;
        float hangX = p.gravityX * hang;
        float hangY = p.gravityY * hang;
        float hangZ = p.gravityZ * hang;

        if (strapA != null) {
            if (looseStrap) {
                // Suelta: cuelga hacia el suelo desde el canto de la tapa de atrás.
                float gx = -(hangX * cos - hangY * sin);
                float gy = hangX * sin + hangY * cos;
                float gz = -hangZ;
                float tx = gx * 0.85F + 0.25F;
                float ty = gy * 0.85F + 0.15F;
                float tz = gz * 0.85F;
                float length = Mth.sqrt(tx * tx + ty * ty + tz * tz);
                strapA.extra = strapA.own.rotationTo(0, 1, 0, tx / length, ty / length, tz / length);
                strapB.drz = -90 + 5 * Mth.sin(p.time * 1.9F);
            } else {
                // Se suelta de la hebilla, da la vuelta al canto y queda tendida por fuera de la tapa de atrás.
                strapB.drz = -90 * Ease.SUAVE.apply(Ease.window(p.open, 0, 0.18F));
                strapA.drz = -270 * Ease.SUAVE.apply(Ease.window(p.open, 0.06F, 0.5F));
            }
        }
        if (twine != null) {
            float untie = Ease.window(p.open, 0, 0.14F);
            twine.size(1 - untie);
            twine.alphaMul = untie < 0.95F ? 1 : 0;
        }

        float slide = Ease.SUAVE.apply(Ease.window(p.open, 0.35F, 0.95F));
        for (int i = 0; i < ribbons.length; i++) {
            Bone ribbon = ribbons[i];
            ribbon.dx = Mth.lerp(slide, 0, TomoBuilder.RIBBON_OPEN[i] - TomoBuilder.RIBBON_CLOSED[i]);
            // Lo que cuelga cae hacia el suelo, no hacia el pie del libro, y la tela se atrasa un poco.
            float gx;
            float gy;
            float gz;
            float rest;
            if (i < 3) {
                gx = hangX * cos + hangY * sin;
                gy = -hangX * sin + hangY * cos;
                gz = hangZ;
                rest = -1;
            } else {
                gx = -(hangX * cos - hangY * sin);
                gy = hangX * sin + hangY * cos;
                gz = -hangZ;
                rest = 1;
            }
            float sway = Mth.sin(p.time * (1.3F + i * 0.17F) + i * 1.9F) * 0.035F;
            float tx = gx + sway;
            float ty = gy;
            // Nunca vuelve hacia dentro del libro: a lo más queda tendida a lo largo del borde.
            float tz = rest > 0 ? Math.max(0.06F, gz) : Math.min(-0.06F, gz);
            float length = Mth.sqrt(tx * tx + ty * ty + tz * tz);
            if (length > 0.001F) {
                ribbon.extra = ribbon.own.rotationTo(0, 0, rest, tx / length, ty / length, tz / length);
            }
        }

        float gutterY = inner * sin + half * cos;
        float shown = Ease.window(p.open, 0.6F, 0.9F);
        glyphLeft.alphaMul = p.leftGlyph >= 0 && !p.leftTorn && p.leftGlyph < glyphFrames.length ? shown : 0;
        glyphRight.alphaMul = p.rightGlyph >= 0 && !p.rightTorn && p.rightGlyph < glyphFrames.length ? shown : 0;
        if (glyphLeft.alphaMul > 0) {
            choose(glyphLeft, glyphLeftBox, p.leftGlyph, p.leftAspect, p.leftWrite, p.time);
        }
        if (glyphRight.alphaMul > 0) {
            choose(glyphRight, glyphRightBox, p.rightGlyph, p.rightAspect, p.rightWrite, p.time);
        }
        // La Brasa del lomo: encendida desde el pie hasta donde alcanza, y nunca del todo quieta.
        // Va un poco sobre el papel, para no rozarlo: rozándolo, parpadeaba.
        vein.dy = gutterY;
        veinAngle = angle * DEG;
        vein.alphaMul = sinCostura ? 0 : shown;
        boolean soft = p.castKind == 1;
        float surge = p.cast >= 0 && p.style >= 1 ? Mth.sin(Mth.PI * Math.min(1, p.cast * (soft ? 1 : 1.6F))) : 0;
        veinFill = Mth.clamp(p.brasa, 0, 1);
        // Late despacio, como un rescoldo: nada de titilar.
        veinLevel = Mth.clamp((p.veinBad ? 0.5F : 0.84F) + 0.06F * Mth.sin(p.time * 1.3F) + 0.2F * surge, 0, 1) * (1 - 0.5F * p.dull);
        flash.alphaMul = p.style >= 2 && p.cast >= 0
                ? (soft ? 0.28F * Mth.sin(Mth.PI * p.cast) : 0.5F * Mth.sin(Mth.PI * Math.min(1, p.cast * 1.8F))) * p.open : 0;
        stubLeft.alphaMul = p.leftTorn ? shown : 0;
        stubRight.alphaMul = p.rightTorn ? shown : 0;

        leaf.alphaMul = 0;
        if (Pose.leafShows(p.flip, p.open, p.openLimit)) {
            float k = Ease.SUAVE.apply(p.flip);
            float right = 180 - angle - 2;
            float left = angle + 2;
            leaf.py = gutterY + 0.08F;
            leaf.pz = 10;
            leaf.drz = Mth.lerp(k, p.flipBack ? left : right, p.flipBack ? right : left);
            // La punta de la hoja se atrasa: se curva como papel y no gira como una tabla.
            leafTip.drz = (p.flipBack ? -30 : 30) * Mth.sin(Mth.PI * k);
            leaf.alphaMul = 1;
        }

        tornPage.alphaMul = 0;
        if (p.tear >= 0) {
            float lift = Ease.SALE.apply(Ease.window(p.tear, 0.05F, 0.55F));
            float startX = hinge + 8 * cos - (half + 0.3F) * sin;
            float startY = 8 * sin + (half + 0.3F) * cos;
            tornPage.dx = Mth.lerp(lift, startX, 1.5F);
            tornPage.dy = Mth.lerp(lift, startY, 7.5F + half);
            tornPage.dz = Mth.lerp(lift, 10, 18);
            tornPage.drz = Mth.lerp(lift, angle, 6) + Mth.sin(p.tear * 19) * 3 * lift;
            tornPage.drx = -18 * lift;
            float burn = Ease.ENTRA.apply(Ease.window(p.tear, 0.62F, 1));
            tornPage.size(Math.max(0.001F, 1 - burn));
            tornPage.alphaMul = burn < 0.97F ? 1 : 0;
        }

        freshPage.alphaMul = 0;
        for (int i = 0; i < stitches.length; i++) {
            Bone stitch = stitches[i];
            stitch.alphaMul = 0;
            if (p.sew >= 0) {
                float in = Ease.REBOTE.apply(Ease.window(p.sew, 0.16F + 0.11F * i, 0.27F + 0.11F * i));
                float out = 1 - Ease.window(p.sew, 0.88F, 1);
                stitch.dy = gutterY + 0.12F;
                stitch.dz = 3.6F + i * 3.2F;
                stitch.size(Math.max(0.001F, in * out));
                stitch.alphaMul = in * out > 0.03F ? 1 : 0;
            }
        }
        if (p.sew >= 0) {
            freshPage.alphaMul = 0.85F * Ease.window(p.sew, 0.05F, 0.3F) * (1 - Ease.window(p.sew, 0.8F, 1));
        }

        for (int i = 0; i < embers.length; i++) {
            Bone ember = embers[i];
            ember.alphaMul = 0;
            if (p.cast < 0) {
                continue;
            }
            float pageY = half + 0.6F;
            if (p.castKind == 1) {
                // Aliento: solo las motas doradas, de a una, suben despacio de la página meciéndose, y se apagan arriba.
                int mote = i / 3;
                float t = p.cast * 1.3F - mote * 0.14F;
                if (i % 3 == 0 && t > 0 && t < 1 && mote <= p.style) {
                    float pageX = 5.5F + mote * 2.2F;
                    float rise = Ease.SALE.apply(t);
                    ember.dx = hinge + pageX * cos - pageY * sin + Mth.sin(t * 5 + mote * 2) * 0.7F;
                    ember.dy = pageX * sin + pageY * cos + 8 * rise;
                    ember.dz = 8.5F + mote * 1.6F + 2.5F * rise;
                    ember.drx = 45;
                    ember.drz = 45;
                    ember.size(Math.max(0.001F, Mth.sin(Mth.PI * t) * (1.5F + 0.25F * p.style) * p.open));
                    ember.alphaMul = 1;
                }
                continue;
            }
            float t = p.cast * 1.5F - i * 0.055F;
            if (t > 0 && t < 1 && i < (p.style <= 0 ? 3 : p.style == 1 ? 5 : embers.length)) {
                // Golpe: nacen sobre la página, suben y salen disparadas hacia donde mira quien lanza.
                float pageX = 3.5F + (i * 5) % 9;
                float rise = Ease.SALE.apply(t);
                float fly = t * t * 26;
                ember.dx = hinge + pageX * cos - pageY * sin + p.aimX * fly;
                ember.dy = pageX * sin + pageY * cos + 5 * rise + p.aimY * fly;
                ember.dz = 6 + (i * 7) % 9 + 3 * rise + p.aimZ * fly;
                ember.drx = t * 300 + i * 40;
                ember.drz = t * 220;
                ember.size(Math.max(0.001F, Mth.sin(Mth.PI * t) * (1.9F - 0.09F * i) * p.open));
                ember.alphaMul = 1;
            }
        }

        for (int i = 0; i < specks.length; i++) {
            Bone speck = specks[i];
            speck.alphaMul = 0;
            if (p.dull > 0.4F || p.shake >= 0) {
                float t = p.shake >= 0 ? Mth.clamp(p.shake * 1.4F - i * 0.08F, 0, 1) : Mth.frac(p.time * 0.33F + i * 0.27F);
                float fall = t * t * 12;
                float spread = p.shake >= 0 ? (i - 1.5F) * 3 * t : 0;
                speck.dx = (i - 1.5F) * 0.9F * (1 - travel) + spread + p.gravityX * fall;
                speck.dy = 4 + i * 2.6F + p.gravityY * fall;
                speck.dz = 1 + p.gravityZ * fall;
                speck.drx = t * 200;
                speck.size(Math.max(0.001F, (1 - t) * (p.shake >= 0 ? 1.2F : p.dull)));
                speck.alphaMul = t > 0 && t < 1 ? 1 : 0;
            }
        }

        if (arc != null) {
            for (int i = 0; i < arc.length; i++) {
                float k = i / (float) (arc.length - 1);
                float lift = 21.8F + 3.6F * Mth.sin(Mth.PI * k) + 0.35F * Mth.sin(p.time * 1.3F + i * 0.9F);
                arc[i].dx = Mth.lerp(travel, half + 1.6F, (0.5F - k) * 21);
                arc[i].dy = Mth.lerp(travel, 2 + 12 * k, 2.5F);
                arc[i].dz = lift;
                arc[i].drx = p.time * 40 + i * 30;
                arc[i].dry = p.time * 25;
                arc[i].size(0.95F + 0.15F * Mth.sin(p.time * 2.1F + i * 1.7F));
            }
        }
        if (motes != null) {
            for (int i = 0; i < motes.length; i++) {
                float a = p.time * 0.45F + i * Mth.TWO_PI / motes.length;
                motes[i].dx = Mth.lerp(travel, Mth.sin(a) * 6, Mth.cos(a) * 18);
                motes[i].dy = Mth.lerp(travel, 8 + Mth.cos(a) * 11, 3 + Mth.sin(a * 1.3F + i) * 3);
                motes[i].dz = 10 + Mth.lerp(travel, Mth.sin(a * 1.7F + i) * 10, Mth.sin(a) * 13);
                motes[i].drx = p.time * 30 + i * 50;
                motes[i].drz = p.time * 20;
                motes[i].size(0.8F + 0.25F * Mth.sin(p.time * 1.6F + i * 2.3F));
            }
        }

        // El golpe enciende la página de una vez; el aliento la entibia despacio y la deja apagarse.
        float pulse = p.cast < 0 ? 0 : p.castKind == 1 ? 0.75F * Mth.sin(Mth.PI * p.cast) : Mth.sin(Mth.PI * Math.min(1, p.cast * 1.25F));
        float alive = 1 - p.dull;
        emberLevel = Mth.clamp(p.ember + pulse * 0.6F, 0, 1) * alive;
        glyphLevel = Mth.clamp(pulse * (0.55F + 0.25F * p.style) + (p.tear >= 0 ? 0.8F : 0), 0, 1) * alive;
        // Arrimarse no cambia el color ni el brillo: el canto ya no se enciende con nada.
        edgeLevel = 0;
        // En reposo, una puntada brilla apenas: un punto del borde de la tapa se enciende y se apaga despacio, y la vez
        // siguiente es otro. Se elige una vez por cuadro, no por punto dibujado.
        float turn = p.time / STITCH_SECONDS;
        int which = (int) turn;
        int at = Math.floorMod(which * 0x9E3779B1 >>> 8, 2 * (GRID_COLUMNS + GRID_ROWS));
        if (at <= GRID_COLUMNS) {
            spotColumn = at;
            spotRow = 0;
        } else if (at <= 2 * GRID_COLUMNS + 1) {
            spotColumn = at - GRID_COLUMNS - 1;
            spotRow = GRID_ROWS;
        } else if (at < 2 * GRID_COLUMNS + 1 + GRID_ROWS) {
            spotColumn = 0;
            spotRow = at - 2 * GRID_COLUMNS - 1;
        } else {
            spotColumn = GRID_COLUMNS;
            spotRow = at - 2 * GRID_COLUMNS - GRID_ROWS;
        }
        spotLevel = STITCH_GLOW * Mth.sin(Mth.PI * (turn - which)) * alive;
        fixedLevel = 1 - 0.75F * p.dull;
    }

    /** El recorte que toca: a medio escribir, con la punta encendida, o el cuadro de ahora del dibujo que se mueve. */
    private void choose(Bone bone, Box box, int glyph, int aspect, float write, float time) {
        int[][][] frames = glyphFrames[glyph];
        int a = Mth.clamp(aspect, 0, frames.length - 1);
        int[][][] stages = glyphWrite[glyph];
        if (write >= 0 && write < 1 && stages != null) {
            int stage = (int) (write * (stages[a].length + 1));
            if (stage < stages[a].length) {
                box.swap = stages[a][stage];
                bone.glowAdd = 1;
                return;
            }
        }
        box.swap = frames[a][frames[a].length == 1 ? 0 : (int) (time * 20 / Math.max(1, glyphRhythm[glyph])) % frames[a].length];
    }

    /** Dibuja el libro en la pose dada. El espacio que recibe está en píxeles del libro. */
    public void render(PoseStack stack, MultiBufferSource buffers, int light, Pose p) {
        animate(p);
        eye.set(stack.last().normal());
        skyward[0] = -p.gravityX;
        skyward[1] = -p.gravityY;
        skyward[2] = -p.gravityZ;
        place(root, stack, p, 1);
        // Solo con la cámara en el origen y en perspectiva (el mundo y la mano); en una pantalla se dibuja todo.
        cull = RenderSystem.getProjectionMatrix().m23() != 0
                && (RenderSystem.getModelViewMatrix().properties() & org.joml.Matrix4fc.PROPERTY_IDENTITY) != 0;
        VertexConsumer base = buffers.getBuffer(RenderType.entityCutoutNoCull(baseTexture));
        draw(root, base, light, p, 0);
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(glowTexture));
        draw(root, glow, light, p, 1);
        VertexConsumer soft = buffers.getBuffer(RenderType.entityTranslucent(baseTexture));
        draw(root, soft, light, p, 2);
        if (p.dull > 0.02F) {
            VertexConsumer ash = buffers.getBuffer(RenderType.entityTranslucent(ashTexture));
            draw(root, ash, light, p, 3);
        }
        if (ventanas) {
            draw(root, buffers.getBuffer(RenderType.entityCutoutNoCull(Hojas.fondo())), 0xF000F0, p, 4);
        }
        drawVein(buffers, light, p);
    }

    /** La costura viva del lomo. Reemplaza al dibujo de la barra, que no calzaba con el libro. */
    private void drawVein(MultiBufferSource buffers, int light, Pose p) {
        if (vein.visible && vein.alpha >= 0.5F) {
            Costura.dibuja(buffers, vein.matrix, root.normal, skyward, veinLength, veinAngle, p.bar != null ? p.bar : bar, veinFill, veinLevel, p, light);
        }
    }

    private void place(Bone bone, PoseStack stack, Pose p, float alpha) {
        float[] acc = bone.acc;
        java.util.Arrays.fill(acc, 0);
        acc[6] = acc[7] = acc[8] = acc[10] = 1;
        for (int i = 0; i < bone.tracks.size(); i++) {
            bone.tracks.get(i).apply(p, acc);
        }
        // Lo que no se ve no se coloca, ni tampoco lo que cuelga de ello.
        if (alpha * bone.alphaMul * Mth.clamp(acc[10], 0, 1) <= 0.02F) {
            hide(bone);
            return;
        }
        stack.pushPose();
        stack.translate(bone.px + bone.dx + acc[0], bone.py + bone.dy + acc[1], bone.pz + bone.dz + acc[2]);
        if (bone.hang != null) {
            // La gravedad llega en el espacio del libro: se pasa al de la vista y de ahí al de esta pieza.
            eye.transform(vector.set(p.gravityX, p.gravityY, p.gravityZ));
            local.set(stack.last().normal()).transformTranspose(vector);
            vector.x += Mth.sin(p.time * 1.7F + bone.px * 0.9F + bone.pz) * bone.swing;
            vector.z += Mth.sin(p.time * 1.3F + bone.px) * bone.swing * 0.6F;
            vector.normalize();
            bone.extra = bone.own.rotationTo(bone.hang[0], bone.hang[1], bone.hang[2], vector.x, vector.y, vector.z);
        }
        float rx = bone.rx + bone.drx + acc[3];
        float ry = bone.ry + bone.dry + acc[4];
        float rz = bone.rz + bone.drz + acc[5];
        if (rx != 0 || ry != 0 || rz != 0) {
            stack.mulPose(turn.rotationZYX(rz * DEG, ry * DEG, rx * DEG));
        }
        if (bone.extra != null) {
            stack.mulPose(bone.extra);
        }
        float sx = Math.max(0.001F, bone.sx * acc[6]);
        float sy = Math.max(0.001F, bone.sy * acc[7]);
        float sz = Math.max(0.001F, bone.sz * acc[8]);
        if (sx != 1 || sy != 1 || sz != 1) {
            stack.scale(sx, sy, sz);
        }
        bone.matrix.set(stack.last().pose());
        bone.normal.set(stack.last().normal());
        bone.alpha = alpha * bone.alphaMul * Mth.clamp(acc[10], 0, 1);
        bone.glow = bone.glowAdd + acc[9];
        bone.visible = bone.alpha > 0.02F && sx > 0.01F && sy > 0.01F && sz > 0.01F;
        for (int i = 0; i < bone.children.size(); i++) {
            place(bone.children.get(i), stack, p, bone.alpha);
        }
        stack.popPose();
    }

    private static void hide(Bone bone) {
        bone.visible = false;
        bone.alpha = 0;
        for (int i = 0; i < bone.children.size(); i++) {
            hide(bone.children.get(i));
        }
    }

    /** Pasadas: 0 color, 1 lo que brilla, 2 lo que se desvanece, 3 la capa apagada. */
    private void draw(Bone bone, VertexConsumer out, int light, Pose p, int pass) {
        if (bone.visible) {
            for (int i = 0; i < bone.boxes.size(); i++) {
                Box box = bone.boxes.get(i);
                switch (pass) {
                    case 0 -> {
                        if (!box.soft && !box.ventana && bone.alpha > 0.5F) {
                            quads(out, bone, box, light, 1, p, false, cull && box.opaque && box.swap == null);
                        }
                    }
                    case 1 -> {
                        if (box.hasGlow && !box.soft) {
                            float level = Mth.clamp(switch (box.glow) {
                                case BRASA -> emberLevel;
                                case GLIFO -> glyphLevel;
                                case CANTO -> edgeLevel;
                                case FIJO -> fixedLevel;
                                case PULSO -> fixedLevel * (0.3F + 0.7F * p.pulso);
                            } + bone.glow, 0, 1) * bone.alpha;
                            if (level > 0.02F || box.gridFace >= 0) {
                                // Si la caja se dibujó entera en la pasada de color, sus caras de atrás quedan tapadas.
                                quads(out, bone, box, 0xF000F0, level, p, true,
                                        cull && box.opaque && box.swap == null && bone.alpha > 0.5F);
                            }
                        }
                    }
                    case 2 -> {
                        if (box.soft) {
                            quads(out, bone, box, light, bone.alpha, p, false, false);
                        }
                    }
                    case 4 -> {
                        if (box.ventana && bone.alpha > 0.5F) {
                            quads(out, bone, box, light, 1, p, false, cull);
                        }
                    }
                    default -> {
                        if (!box.soft && !box.ventana && bone.alpha > 0.5F && box.glow != Box.Glow.GLIFO) {
                            quads(out, bone, box, light, p.dull * 0.9F, p, false, cull && box.opaque && box.swap == null);
                        }
                    }
                }
            }
        }
        for (int i = 0; i < bone.children.size(); i++) {
            draw(bone.children.get(i), out, light, p, pass);
        }
    }

    /**
     * Las caras de una caja. Cada vértice se coloca aquí mismo y se entrega al juego de una sola vez: es varias veces más
     * rápido que pedirle al juego que lo haga dato por dato, y el libro se dibuja en cada cuadro.
     *
     * @param skipHidden saltar las caras que miran hacia el otro lado; solo para cajas cerradas y sin huecos
     */
    /** Cuánto se separa de la tapa lo encendido, en las mismas unidades de las cajas. */
    private static final float GLOW_LIFT = 0.04F;

    private void quads(VertexConsumer out, Bone bone, Box box, int light, float alpha, Pose p, boolean glowPass, boolean skipHidden) {
        org.joml.Matrix4f m = bone.matrix;
        m00 = m.m00();
        m01 = m.m01();
        m02 = m.m02();
        m10 = m.m10();
        m11 = m.m11();
        m12 = m.m12();
        m20 = m.m20();
        m21 = m.m21();
        m22 = m.m22();
        m30 = m.m30();
        m31 = m.m31();
        m32 = m.m32();
        float size = textureSize;
        for (int face = 0; face < Box.FACES; face++) {
            int[] rect = box.swap != null && (face == 2 || face == 3) && box.rect[face] != null ? box.swap : box.rect[face];
            // La pasada de brillo solo dibuja las caras que tienen algo encendido.
            if (rect == null || glowPass && !box.glowFace[face]) {
                continue;
            }
            int[] right = Box.RIGHT[face];
            int[] down = Box.DOWN[face];
            int[] out3 = Box.NORMAL[face];
            float x = start(box.x0, box.x1, right[0], down[0], out3[0]);
            float y = start(box.y0, box.y1, right[1], down[1], out3[1]);
            float z = start(box.z0, box.z1, right[2], down[2], out3[2]);
            if (skipHidden) {
                // La cámara está en el origen: una cara se ve solo si mira hacia ella.
                org.joml.Matrix3f g = bone.normal;
                float gx = g.m00() * out3[0] + g.m10() * out3[1] + g.m20() * out3[2];
                float gy = g.m01() * out3[0] + g.m11() * out3[1] + g.m21() * out3[2];
                float gz = g.m02() * out3[0] + g.m12() * out3[1] + g.m22() * out3[2];
                float px = m00 * x + m10 * y + m20 * z + m30;
                float py = m01 * x + m11 * y + m21 * z + m31;
                float pz = m02 * x + m12 * y + m22 * z + m32;
                if (gx * px + gy * py + gz * pz >= 0) {
                    continue;
                }
            }
            // Una hoja suelta se ilumina como las páginas: si no, de canto se vería gris. Y lo que brilla se dibuja como
            // si mirara al cielo, porque el juego oscurece lo que mira hacia otro lado aunque brille.
            float[] normal = glowPass || box.ventana || box.lit && !box.flat ? skyward : box.flat ? UP : FACE_NORMALS[face];
            org.joml.Matrix3f shade = glowPass || box.ventana || box.flat || box.lit ? root.normal : bone.normal;
            nx = shade.m00() * normal[0] + shade.m10() * normal[1] + shade.m20() * normal[2];
            ny = shade.m01() * normal[0] + shade.m11() * normal[1] + shade.m21() * normal[2];
            nz = shade.m02() * normal[0] + shade.m12() * normal[1] + shade.m22() * normal[2];
            float width = box.size(Box.axisOf(right));
            float height = box.size(Box.axisOf(down));
            float rx = right[0] * width;
            float ry = right[1] * width;
            float rz = right[2] * width;
            float dx = down[0] * height;
            float dy = down[1] * height;
            float dz = down[2] * height;
            float u0 = (rect[0] + 0.02F) / size;
            float u1 = (rect[0] + rect[2] - 0.02F) / size;
            float v0 = (rect[1] + 0.02F) / size;
            float v1 = (rect[1] + rect[3] - 0.02F) / size;
            if (box.mirror[face] == 1) {
                float swap = u0;
                u0 = u1;
                u1 = swap;
            } else if (box.mirror[face] == 2) {
                float swap = v0;
                v0 = v1;
                v1 = swap;
            }
            if (box.ventana) {
                asoma(out, x, y, z, light);
                asoma(out, x + dx, y + dy, z + dz, light);
                asoma(out, x + rx + dx, y + ry + dy, z + rz + dz, light);
                asoma(out, x + rx, y + ry, z + rz, light);
                continue;
            }
            if (glowPass && box.gridFace == face) {
                // Lo encendido va partido en cuadrícula sobre la misma cara de la base. En el mismo plano las dos se
                // pelean y la tapa parpadea: se separa unas centésimas hacia afuera.
                x += out3[0] * GLOW_LIFT;
                y += out3[1] * GLOW_LIFT;
                z += out3[2] * GLOW_LIFT;
                for (int row = 0; row < GRID_ROWS; row++) {
                    for (int column = 0; column < GRID_COLUMNS; column++) {
                        float a0 = column / (float) GRID_COLUMNS;
                        float a1 = (column + 1) / (float) GRID_COLUMNS;
                        float b0 = row / (float) GRID_ROWS;
                        float b1 = (row + 1) / (float) GRID_ROWS;
                        vertex(out, x + rx * a0 + dx * b0, y + ry * a0 + dy * b0, z + rz * a0 + dz * b0, Mth.lerp(a0, u0, u1),
                                Mth.lerp(b0, v0, v1), light, cover(a0, b0, p) * bone.alpha);
                        vertex(out, x + rx * a0 + dx * b1, y + ry * a0 + dy * b1, z + rz * a0 + dz * b1, Mth.lerp(a0, u0, u1),
                                Mth.lerp(b1, v0, v1), light, cover(a0, b1, p) * bone.alpha);
                        vertex(out, x + rx * a1 + dx * b1, y + ry * a1 + dy * b1, z + rz * a1 + dz * b1, Mth.lerp(a1, u0, u1),
                                Mth.lerp(b1, v0, v1), light, cover(a1, b1, p) * bone.alpha);
                        vertex(out, x + rx * a1 + dx * b0, y + ry * a1 + dy * b0, z + rz * a1 + dz * b0, Mth.lerp(a1, u0, u1),
                                Mth.lerp(b0, v0, v1), light, cover(a1, b0, p) * bone.alpha);
                    }
                }
                continue;
            }
            vertex(out, x, y, z, u0, v0, light, alpha);
            vertex(out, x + dx, y + dy, z + dz, u0, v1, light, alpha);
            vertex(out, x + rx + dx, y + ry + dy, z + rz + dz, u1, v1, light, alpha);
            vertex(out, x + rx, y + ry, z + rz, u1, v0, light, alpha);
        }
    }

    /**
     * Brillo de un punto de la tapa, con u desde el lomo. En reposo, una puntada brilla apenas; al lanzar, las puntadas se
     * encienden desde el lomo hacia afuera.
     */
    private float cover(float u, float v, Pose p) {
        float blob = Math.abs(u * GRID_COLUMNS - spotColumn) < 0.01F && Math.abs(v * GRID_ROWS - spotRow) < 0.01F ? spotLevel : 0;
        float wave = 0;
        if (p.cast >= 0) {
            float head = p.cast * 1.7F;
            wave = Math.max(0, 1 - Math.abs(u - head) * 3) + Mth.clamp(head - u, 0, 1) * (1 - p.cast) * 0.7F;
        }
        return Mth.clamp(emberLevel * 0.85F + blob + wave, 0, 1);
    }

    private static float start(float min, float max, int right, int down, int normal) {
        if (normal != 0) {
            return normal > 0 ? max : min;
        }
        int direction = right != 0 ? right : down;
        return direction > 0 ? min : max;
    }

    /** Cuántas veces cabe el fondo en la pantalla: en perspectiva, por unidad de tangente; en una interfaz, por punto. */
    private static final float FONDO = 2;
    private static final float FONDO_PLANO = 1 / 96F;

    /**
     * Una esquina de un hueco. Lo de adentro se busca por dónde cae en la pantalla y no por su lugar en el libro: el libro
     * gira y eso sigue quieto, como si se mirara por una ventana. Sin sombreadores: solo cambia de dónde sale el dibujo.
     */
    private void asoma(VertexConsumer out, float x, float y, float z, int light) {
        float px = m00 * x + m10 * y + m20 * z + m30;
        float py = m01 * x + m11 * y + m21 * z + m31;
        float pz = m02 * x + m12 * y + m22 * z + m32;
        boolean deep = RenderSystem.getProjectionMatrix().m23() != 0;
        float u = deep ? FONDO * px / Math.max(0.05F, -pz) : px * FONDO_PLANO;
        float v = deep ? -FONDO * py / Math.max(0.05F, -pz) : py * FONDO_PLANO;
        out.vertex(px, py, pz, 1, 1, 1, 1, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
    }

    private void vertex(VertexConsumer out, float x, float y, float z, float u, float v, int light, float alpha) {
        out.vertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31, m02 * x + m12 * y + m22 * z + m32, 1, 1, 1,
                alpha, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
    }
}
