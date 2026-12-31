package com.codecinis.client.soberano;

import com.codecinis.core.soberano.Brillo;
import com.codecinis.core.soberano.Brote;
import com.codecinis.core.soberano.Forma;
import com.codecinis.core.soberano.Silueta;
import com.codecinis.soberano.Sorpresas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.ParticleStatus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * La materia viva de la clase: granos negros con luz adentro. Corren por el brazo, salen por la mano, toman forma, golpean
 * y vuelven; o brotan del suelo con sus conjuros. Nada queda flotando.
 *
 * <p>No es una simulación: cada grano sigue un camino calculado a partir de su número y del tiempo, así que no guarda nada
 * por grano y no hace nada por tick. Sigue los cinco momentos: carga (por el brazo), salida (por la mano), viaje (pierde
 * algunos granos, que caen), golpe (salpica) y resto (vuelve). La luz dice qué hace la acción: entra en dos o tres ticks y se
 * va en unos diez, desde las puntas hacia el origen, y la lleva cerca de un tercio de los granos.
 */
public final class MateriaViva {
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** El grano sin luz, y el violeta apagado de la grieta que lleva el que sí la tiene cuando todavía no brilla. */
    private static final int NEGRO = 0x100D15, APAGADO = 0x3A1F5C;
    private static final float PIXEL = 1 / 16F;
    private static final int TOPE = 260;
    /** El lado de cada celda de una silueta, en bloques. */
    private static final float CELDA = .08F;

    /** La materia de un jugador, mientras está fuera del brazo. */
    public static final class Salida {
        final Forma forma;
        final Brillo brillo;
        final double x, y, z;
        final long desde;
        /** La silueta de la pieza hundida que tomó, o cero. */
        final int pieza;

        Salida(Forma forma, Brillo brillo, double x, double y, double z, long desde, int pieza) {
            this.forma = forma;
            this.brillo = brillo;
            this.x = x;
            this.y = y;
            this.z = z;
            this.desde = desde;
            this.pieza = pieza;
        }

        float edad(float parcial) { return ahora() - desde + parcial; }

        /** De 0 a 1: cuánto apunta el brazo hacia donde va la materia. */
        float apunta(float edad) { return Math.min(Mth.clamp(edad / 3, 0, 1), Mth.clamp((dura(forma) - edad) / 4, 0, 1)); }
    }

    private record Brotado(Brote tipo, int ser, double x, double y, double z, int dato, long desde) { }

    private static final Map<Integer, Salida> SALIDAS = new HashMap<>();
    /** Lo que la materia trajo pegado al tocar algo: qué, y hasta cuándo. */
    private static final Map<Integer, long[]> PEGADO = new HashMap<>();
    private static final List<Brotado> BROTES = new ArrayList<>();

    /** Los granos del dibujo en curso: lugar, tamaño (cero es que no se ve) y luz (negativa es sin luz). */
    private static final float[] X = new float[TOPE], Y = new float[TOPE], Z = new float[TOPE], TAM = new float[TOPE], LUZ = new float[TOPE];
    private static final Vector3f V = new Vector3f();
    private static final Matrix4f AL_REVES = new Matrix4f();

    private MateriaViva() { }

    private static long ahora() {
        ClientLevel l = Minecraft.getInstance().level;
        return l == null ? 0 : l.getGameTime();
    }

    private static boolean pocas() { return Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL; }

    // ---------------------------------------------------------------- lo que llega del servidor

    public static void sale(int jugador, int forma, int brillo, float x, float y, float z, int extra) {
        Forma f = Forma.de(forma);
        boolean pieza = Silueta.es(extra);
        SALIDAS.put(jugador, new Salida(f, Brillo.de(brillo), x, y, z, ahora(), pieza ? extra : 0));
        if (extra != 0 && !pieza && !pocas()) PEGADO.put(jugador, new long[] {extra, ahora() + dura(f) + 70});
    }

    /** Un golpe de herramienta de quien juega, sin esperar al servidor. Devuelve en cuántos ticks va el próximo. */
    static int pica(Entity p, Vec3 en, int silueta) {
        SALIDAS.put(p.getId(), new Salida(Forma.TOQUE, Brillo.TRANSFORMA, en.x, en.y, en.z, ahora(), silueta));
        return dura(Forma.TOQUE);
    }

    public static void brota(int tipo, int ser, float x, float y, float z, int dato) {
        Brote b = Brote.de(tipo);
        com.codecinis.client.claro.Marca.brote(b, ser, x, y, z, dato);
        if ((b == Brote.TANTEA || b == Brote.CORONA) && pocas()) return;
        if (BROTES.size() < 12) BROTES.add(new Brotado(b, ser, x, y, z, dato, ahora()));
    }

    /** La materia de ese jugador si está fuera del brazo ahora, o nulo. */
    @Nullable
    public static Salida de(Entity p, float parcial) {
        Salida s = SALIDAS.get(p.getId());
        return s == null || s.edad(parcial) >= dura(s.forma) || s.edad(parcial) < 0 ? null : s;
    }

    @SubscribeEvent
    public static void alPasarMateria(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SALIDAS.isEmpty() && PEGADO.isEmpty() && BROTES.isEmpty()) return;
        long t = ahora();
        if (t % 20 != 0) return;
        SALIDAS.values().removeIf(s -> t - s.desde > dura(s.forma) || t < s.desde);
        PEGADO.values().removeIf(p -> t > p[1]);
        BROTES.removeIf(b -> t - b.desde > vive(b) || t < b.desde);
    }

    @SubscribeEvent
    public static void alSalirMateria(ClientPlayerNetworkEvent.LoggingOut e) {
        SALIDAS.clear();
        PEGADO.clear();
        BROTES.clear();
    }

    // ---------------------------------------------------------------- los tiempos de cada forma

    private static int sube(Forma f) { return f == Forma.TOQUE ? 6 : 4; }
    private static int queda(Forma f) { return f == Forma.LATIGO ? 6 : f == Forma.TOQUE ? 3 : 2; }
    private static int vuelve(Forma f) { return f == Forma.TOQUE ? 7 : 6; }
    static int dura(Forma f) { return sube(f) + queda(f) + vuelve(f); }

    /** De 0, toda en el brazo, a 1, toda afuera. */
    private static float afuera(Forma f, float edad) {
        if (edad < sube(f)) {
            float k = 1 - edad / sube(f);
            return 1 - k * k;
        }
        float k = Mth.clamp((edad - sube(f) - queda(f)) / vuelve(f), 0, 1);
        return 1 - k * k;
    }

    /** Un número fijo de 0 a 1 para cada grano y cada uso: siempre el mismo. Se calculan una vez, al empezar. */
    private static final float[][] AZAR = new float[13][TOPE];

    static {
        for (int k = 0; k < AZAR.length; k++) for (int i = 0; i < TOPE; i++) {
            int n = i * 374761393 + k * 668265263;
            n = (n ^ n >>> 13) * 1274126177;
            AZAR[k][i] = ((n ^ n >>> 16) & 0xFFFF) / 65536F;
        }
    }

    private static float azar(int i, int k) { return AZAR[k][i]; }

    // ---------------------------------------------------------------- el brazo

    /**
     * Dónde queda un punto del mundo en el espacio en que se está dibujando. Vale igual en tercera y en primera persona:
     * las dos pilas terminan en el espacio de la cámara.
     */
    static float[] aqui(PoseStack pila, double x, double y, double z) {
        Camera c = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 o = c.getPosition();
        V.set((float) (x - o.x), (float) (y - o.y), (float) (z - o.z));
        V.rotateY((c.getYRot() + 180) * Mth.DEG_TO_RAD).rotateX(c.getXRot() * Mth.DEG_TO_RAD);
        pila.last().pose().invert(AL_REVES).transformPosition(V);
        return new float[] {V.x, V.y, V.z};
    }

    /** Hacia dónde cae lo que se suelta, en el espacio en que se está dibujando. */
    private static float[] abajo(PoseStack pila) {
        Camera c = Minecraft.getInstance().gameRenderer.getMainCamera();
        V.set(0, -1, 0);
        V.rotateY((c.getYRot() + 180) * Mth.DEG_TO_RAD).rotateX(c.getXRot() * Mth.DEG_TO_RAD);
        pila.last().pose().invert(AL_REVES).transformDirection(V);
        if (V.lengthSquared() > 1e-8F) V.normalize();
        return new float[] {V.x, V.y, V.z};
    }

    /**
     * Dibuja la materia de ese jugador. La pila ya está en el brazo derecho: el hombro en el origen y la mano en y = 10
     * píxeles. {@code enMundo}: se está dibujando en el mundo y no en una pantalla, así que se puede buscar el blanco.
     */
    static void brazo(PoseStack pila, MultiBufferSource b, int luz, Entity p, float parcial, boolean enMundo) {
        Salida s = de(p, parcial);
        long[] pegado = PEGADO.get(p.getId());
        boolean llueve = s == null && enMundo && Sorpresas.lluvia() && !pocas() && p.level().isRainingAt(p.blockPosition().above(2));
        if (s == null && pegado == null && !llueve) return;
        float[] cae = enMundo ? abajo(pila) : new float[] {0, 1, 0};
        int n = 0;
        if (s != null) {
            float[] t = enMundo ? aqui(pila, s.x, s.y, s.z) : new float[] {-PIXEL, 10 * PIXEL + 2, 0};
            n = forma(s, s.edad(parcial), t, cae);
        } else if (llueve) {
            // Quieta bajo la lluvia, gotea desde los dedos y las gotas suben de vuelta.
            float tiempo = (p.tickCount + parcial) / 34F;
            for (; n < 5; n++) {
                float fase = Mth.frac(tiempo + n * .37F), k = fase < .6F ? fase / .6F : 1 - (fase - .6F) / .4F;
                float baja = k * k * .55F;
                pon(n, -PIXEL + (azar(n, 2) - .5F) * 3 * PIXEL + cae[0] * baja, 10.4F * PIXEL + cae[1] * baja, (azar(n, 3) - .5F) * 3 * PIXEL + cae[2] * baja, PIXEL * .7F, n == 0 ? .8F : -1);
            }
        }
        if (pegado != null && (s == null || s.pieza == 0 && s.edad(parcial) > sube(s.forma) + queda(s.forma))) n = trae(n, (int) pegado[0]);
        vuelca(pila, b, luz, n, s == null ? Brillo.PROPIO.color() : s.brillo.color(), s != null && s.pieza != 0 ? aclara(Silueta.color(s.pieza)) : pegado == null ? 0 : (int) pegado[0] & 0xFFFFFF);
    }

    /** Lo que quedó pegado al guante: un pétalo, un copo o unos granos claros. Se dibujan con su propio color. */
    private static int trae(int n, int que) {
        int clase = que >>> 24, cuantos = clase == Sorpresas.GRANOS ? 5 : clase == Sorpresas.COPO ? 3 : 1;
        for (int i = 0; i < cuantos && n < TOPE; i++, n++) {
            float lado = azar(i, 11) * Mth.TWO_PI;
            pon(n, -PIXEL + Mth.cos(lado) * 3.6F * PIXEL, (8.5F + azar(i, 12) * 2) * PIXEL, Mth.sin(lado) * 3.6F * PIXEL, clase == Sorpresas.PETALO ? PIXEL * 1.5F : PIXEL * .7F, -2);
        }
        return n;
    }

    private static void pon(int i, float x, float y, float z, float tam, float luz) {
        X[i] = x;
        Y[i] = y;
        Z[i] = z;
        TAM[i] = tam;
        LUZ[i] = luz;
    }

    /** Calcula los granos de una forma, desde el hombro hasta el blanco. Devuelve cuántos son. */
    private static int forma(Salida s, float edad, float[] t, float[] cae) {
        Forma f = s.forma;
        int n = f.granos(), sube = sube(f);
        float hx = -PIXEL, hy = 10 * PIXEL, hz = 0;
        float dx = t[0] - hx, dy = t[1] - hy, dz = t[2] - hz, largo = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (largo < .3F) {
            dx = 0;
            dy = 1;
            dz = 0;
            largo = .3F;
        }
        float ax = dx / largo, ay = dy / largo, az = dz / largo;
        // Dos direcciones de costado: la primera, perpendicular al camino y lo más parecida posible al ancho del brazo.
        float ux = 1, uy = 0, uz = 0;
        if (Math.abs(ax) > .9F) {
            ux = 0;
            uz = 1;
        }
        float k = ux * ax + uy * ay + uz * az;
        ux -= ax * k;
        uy -= ay * k;
        uz -= az * k;
        float m = Mth.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= m;
        uy /= m;
        uz /= m;
        float vx = ay * uz - az * uy, vy = az * ux - ax * uz, vz = ax * uy - ay * ux;
        float fuera = afuera(f, edad), cierra = Mth.clamp((edad - sube) / 2, 0, 1);
        float barre = Mth.sin((Mth.clamp((edad - sube * .5F) / (sube * .5F + queda(f)), 0, 1) - .5F) * Mth.PI);
        float salpica = f == Forma.TOQUE ? 0 : Mth.sin(Mth.PI * Mth.clamp((edad - sube) / 4, 0, 1)) * .2F;
        // Con una pieza, dos de cada tres granos la dibujan en la punta. Mide poco más de un bloque, y menos si el blanco está encima.
        int clase = s.pieza == 0 ? -1 : Silueta.clase(s.pieza);
        float mide = Math.min(CELDA * Silueta.FILAS, largo * .8F), celda = mide / Silueta.FILAS;
        float ladea = clase < 0 ? 0 : f == Forma.TOQUE ? Mth.sin(edad * .7F) * .35F : f == Forma.GARRA ? barre * .7F : 0, cl = Mth.cos(ladea), sl = Mth.sin(ladea);
        for (int i = 0; i < n; i++) {
            float u = azar(i, 1), r2 = azar(i, 2), r3 = azar(i, 3);
            if (clase >= 0 && i % 6 != 3 && fuera > 0) {
                float alto = Silueta.alto(clase, i) * mide, lado = Silueta.lado(clase, i) * celda + (r2 - .5F) * celda * .5F;
                float va = fuera * largo - mide + alto * cl - lado * sl, o = lado * cl + alto * sl;
                if (va >= 0) {
                    if (f == Forma.LATIGO) o += barre * (va / largo) * Mth.sqrt(va / largo) * Math.min(largo + 1, 4) * .8F;
                    float q = (r3 - .5F) * celda;
                    // Los que llevan luz dicen qué hace la acción; los demás son del color de la pieza.
                    float brilla = Mth.clamp(edad / 2.5F, 0, 1) * (1 - Mth.clamp((edad - sube - queda(f)) / 6, 0, 1));
                    pon(i, hx + ax * va + ux * o + vx * q, hy + ay * va + uy * o + vy * q, hz + az * va + uz * o + vz * q, celda * 1.05F, i % 6 == 0 ? brilla : -2);
                    continue;
                }
            }
            // La lanza y la garra llevan más granos en la punta.
            if (f == Forma.LANZA || f == Forma.GARRA) u = Mth.sqrt(u);
            float en = fuera * (1 + u) - 1, giro = r2 * Mth.TWO_PI;
            float luz = i % 3 != 0 ? -1 : Mth.clamp(edad / 2.5F, 0, 1) * (1 - Mth.clamp((edad - sube - 1 - (1 - u) * 4) / 6, 0, 1));
            if (en <= -.98F) {
                TAM[i] = 0;
                continue;
            }
            if (en < 0) {
                // Carga: corre por el brazo, pegado a él, girando un poco.
                float gira = giro + edad * .25F;
                // Por fuera de la armadura, que es más ancha que el brazo.
                pon(i, hx + Mth.cos(gira) * 3.7F * PIXEL, Mth.lerp(en + 1, -2 * PIXEL, hy), Mth.sin(gira) * 3.7F * PIXEL, PIXEL, luz);
                continue;
            }
            float o1, o2, tam = PIXEL;
            switch (f) {
                case GARRA -> {
                    // Un hilo corto desde la mano y, al final, la garra: cinco dedos que rodean al enemigo y se cierran al llegar.
                    float garra = Math.min(1.3F, largo * .7F) / largo;
                    if (en < 1 - garra) {
                        float r = .06F * Mth.sqrt(r3);
                        o1 = Mth.cos(giro) * r;
                        o2 = Mth.sin(giro) * r;
                    } else {
                        float q = (en - (1 - garra)) / garra, dedo = (i % 5) * Mth.TWO_PI / 5 + .3F;
                        float r = Mth.sin(Mth.PI * q) * .44F * (1 - .55F * cierra * q) + .03F;
                        o1 = Mth.cos(dedo) * r + (r2 - .5F) * .09F;
                        o2 = Mth.sin(dedo) * r + (r3 - .5F) * .09F;
                    }
                }
                case LATIGO -> {
                    // Ancho, y barre de un lado al otro.
                    o1 = barre * en * Mth.sqrt(en) * Math.min(largo + 1, 4) * .8F + (r2 - .5F) * .2F * (1 - en * .5F);
                    o2 = Mth.sin(en * 7 + edad * .8F) * .12F * en + (r3 - .5F) * .14F;
                    tam = PIXEL * 1.15F;
                }
                case LANZA -> {
                    float r = (en > .85F ? .12F * (1 - en) / .15F + .01F : .04F) * Mth.sqrt(r3);
                    o1 = Mth.cos(giro) * r;
                    o2 = Mth.sin(giro) * r;
                    tam = PIXEL * (largo > 8 ? 1.5F : 1.15F);
                }
                default -> {
                    // Solo toca: un hilo delgado con un botón en la punta, que se mece.
                    float r = en > .88F ? .07F : .03F;
                    o1 = Mth.cos(giro) * r + Mth.sin(en * 5 + edad * .5F) * .08F * en;
                    o2 = Mth.sin(giro) * r;
                }
            }
            if (u > .8F && salpica > 0) {
                // Golpe: la punta salpica y se recoge.
                float lado = azar(i, 4) * Mth.TWO_PI;
                o1 += Mth.cos(lado) * salpica;
                o2 += Mth.sin(lado) * salpica;
            }
            float x = hx + ax * en * largo + ux * o1 + vx * o2, y = hy + ay * en * largo + uy * o1 + vy * o2, z = hz + az * en * largo + uz * o1 + vz * o2;
            if (azar(i, 5) < .07F && edad > sube * .6F) {
                // Viaje: algunos granos se sueltan por el camino y caen.
                float cayo = (edad - sube * .6F) * (edad - sube * .6F) * .006F;
                x += cae[0] * cayo;
                y += cae[1] * cayo;
                z += cae[2] * cayo;
                luz = -1;
            }
            pon(i, x, y, z, tam, luz);
        }
        return n;
    }

    // ---------------------------------------------------------------- lo que brota en el mundo

    private static int vive(Brotado b) {
        return switch (b.tipo) {
            case MANO -> 4 + b.dato + 14;
            case TANTEA -> 46;
            case COSTRA, BLINDA -> b.dato + 44;
            case PLACA -> 46;
            case CORONA -> b.dato;
            case HUNDE -> 30;
            case PUERTA -> 24;
            case PLOMADA -> b.dato + 12;
        };
    }

    @SubscribeEvent
    public static void alDibujarMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || BROTES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (l == null) return;
        // Va en el depósito común del juego, como el libro y lo demás: el juego lo manda a la tarjeta gráfica con el resto
        // del cuadro. Pedirlo puede hacer que el juego mande antes lo que tenía pendiente de otros; eso no es de la clase,
        // así que el cronómetro empieza después.
        MultiBufferSource b = mc.renderBuffers().bufferSource();
        b.getBuffer(RenderType.entityTranslucentEmissive(LISO));
        long empezo = Reloj.empieza();
        Vec3 camara = e.getCamera().getPosition();
        PoseStack pila = e.getPoseStack();
        for (Iterator<Brotado> it = BROTES.iterator(); it.hasNext(); ) {
            Brotado br = it.next();
            float edad = l.getGameTime() - br.desde + e.getPartialTick();
            if (edad > vive(br) || edad < 0) {
                it.remove();
                continue;
            }
            Entity q = br.ser < 0 ? null : l.getEntity(br.ser);
            if (br.ser >= 0 && q == null && br.tipo != Brote.MANO) {
                it.remove();
                continue;
            }
            Vec3 c = q == null ? new Vec3(br.x, br.y, br.z) : q.getPosition(e.getPartialTick());
            if (c.distanceToSqr(camara) > com.codecinis.client.calidad.Topes.lejos2(48)) continue;
            float ancho = q == null ? .6F : q.getBbWidth(), alto = q == null ? 1.4F : q.getBbHeight();
            int color = brote(br, edad, ancho, alto);
            pila.pushPose();
            pila.translate(c.x - camara.x, c.y - camara.y, c.z - camara.z);
            vuelca(pila, b, 0, cuantos(br.tipo), color, br.tipo == Brote.HUNDE ? Silueta.color(br.dato) : 0);
            pila.popPose();
        }
        Reloj.termina(empezo);
    }

    private static int cuantos(Brote b) { return b == Brote.PLACA || b == Brote.CORONA ? 60 : b == Brote.HUNDE ? 100 : 140; }

    /** Calcula los granos de un brote, con el origen a los pies. Devuelve el color de su luz en este momento. */
    private static int brote(Brotado b, float t, float ancho, float alto) {
        switch (b.tipo) {
            case MANO, TANTEA -> {
                boolean sola = b.tipo == Brote.TANTEA;
                float radio = Math.max(.35F, ancho * .75F), fin = sola ? 34 : 4 + b.dato;
                // Impaciente: tiembla en el suelo, sale de golpe y aprieta de golpe.
                float sale = t < 4 ? 0 : 1 - (1 - Mth.clamp((t - 4) / 2, 0, 1)) * (1 - Mth.clamp((t - 4) / 2, 0, 1));
                float cierra = sola ? (t < 6 ? 0 : .5F - .5F * Mth.cos((t - 6) * .45F)) : Mth.clamp(t - 6, 0, 1);
                float mece = sola && t > 6 ? Mth.sin((t - 6) * .3F) * .22F : 0;
                float baja = t <= fin ? 0 : t - fin;
                if (sola) sale *= 1 - Mth.clamp(baja / 8, 0, 1);
                for (int i = 0; i < 140; i++) {
                    float q = azar(i, 1), r2 = azar(i, 2), r3 = azar(i, 3), x, y, z;
                    if (t < 4 || i % 6 == 5) {
                        float giro = r2 * Mth.TWO_PI, r = Mth.sqrt(r3) * radio * (t < 4 ? 1.1F : 1);
                        x = Mth.cos(giro) * r + (t < 4 ? Mth.sin(t * 5 + i) * .03F : 0);
                        z = Mth.sin(giro) * r + (t < 4 ? Mth.cos(t * 6 + i) * .03F : 0);
                        y = .03F + (t < 4 ? Math.abs(Mth.sin(t * 3 + i)) * .07F : 0);
                    } else {
                        // Cinco dedos que suben alrededor y se cierran hacia adentro.
                        float giro = (i % 6) * Mth.TWO_PI / 5 + .3F, r = radio * (1 + .3F * Mth.sin(Mth.PI * q)) * (1 - cierra * .45F * q);
                        x = Mth.cos(giro) * r + (r2 - .5F) * .1F + mece * q;
                        z = Mth.sin(giro) * r + (r3 - .5F) * .1F;
                        y = alto * .85F * q * sale + .03F;
                    }
                    if (!sola && baja > 0) {
                        // Se deshace: cae y se abre.
                        y = Math.max(.02F, y - baja * baja * .02F);
                        x *= 1 + baja * .04F;
                        z *= 1 + baja * .04F;
                    }
                    float luz = i % 3 != 0 ? -1 : (t < 4 ? .35F : 1) * (sola ? sale : 1 - Mth.clamp(baja / 10, 0, 1));
                    pon(i, x, y, z, PIXEL * 1.2F, luz);
                }
                // Hace dos cosas: hiere y sujeta. Sale en rojo y cambia a celeste mientras aprieta, sin mezclar.
                return sola ? Brillo.PROPIO.color() : t < 9 ? Brillo.ATACA.color() : Brillo.SUJETA.color();
            }
            case COSTRA, BLINDA -> {
                boolean ayuda = b.tipo == Brote.BLINDA;
                int filas = 5, columnas = 7, placas = filas * columnas;
                float radio = ancho * .5F + .14F;
                for (int i = 0; i < 140; i++) {
                    int placa = i / 4, fila = placa / columnas, columna = placa % columnas, esquina = i % 4;
                    // Terca: avanza lento, por placas, de abajo hacia arriba; y al irse, también de a una.
                    float llega = (fila * columnas + (columna * 3) % columnas) / (float) placas * 24;
                    float seVa = b.dato + (fila * columnas + (columna * 5) % columnas) / (float) placas * 30;
                    if (t < llega || t > seVa + 10) {
                        TAM[i] = 0;
                        continue;
                    }
                    float giro = (columna + .5F * (fila % 2)) * Mth.TWO_PI / columnas + ((esquina & 1) == 0 ? -1 : 1) * Mth.TWO_PI / columnas * .22F;
                    float y = (fila + .5F) / filas * alto + ((esquina & 2) == 0 ? -1 : 1) * alto / filas * .22F;
                    float crece = Mth.clamp((t - llega) / 3, 0, 1);
                    // Al ayudar sube en gotas y se posa.
                    if (ayuda) y *= 1 - (1 - Mth.clamp((t - llega) / 8, 0, 1)) * (1 - Mth.clamp((t - llega) / 8, 0, 1));
                    if (t > seVa) y = Math.max(.02F, y - (t - seVa) * (t - seVa) * .02F);
                    boolean conLuz = esquina == 0 || placa % 4 == 0 && esquina == 1;
                    pon(i, Mth.cos(giro) * radio, y, Mth.sin(giro) * radio, alto / filas * .3F * crece, conLuz ? crece * (t > seVa ? 1 - (t - seVa) / 10 : 1) : -1);
                }
                return ayuda ? Brillo.AYUDA.color() : Brillo.SUJETA.color();
            }
            case PLACA -> {
                // Cuatro placas que encajan, una tras otra, del lado de quien las puso.
                Direction lado = Direction.from2DDataValue(b.dato), frente = lado.getCounterClockWise();
                for (int i = 0; i < 60; i++) {
                    int placa = i / 15;
                    float llega = placa * 5, crece = Mth.clamp((t - llega) / 6, 0, 1), vuelta = (i % 15) / 15F * 4;
                    if (t < llega || t > llega + 26) {
                        TAM[i] = 0;
                        continue;
                    }
                    float medio = .5F * (1 - (1 - crece) * (1 - crece));
                    float a = vuelta < 1 ? Mth.lerp(vuelta, -medio, medio) : vuelta < 2 ? medio : vuelta < 3 ? Mth.lerp(vuelta - 2, medio, -medio) : -medio;
                    float h = vuelta < 1 ? -medio : vuelta < 2 ? Mth.lerp(vuelta - 1, -medio, medio) : vuelta < 3 ? medio : Mth.lerp(vuelta - 3, medio, -medio);
                    float cx = lado.getStepX() * (placa % 2) - frente.getStepX() * .54F, cz = lado.getStepZ() * (placa % 2) - frente.getStepZ() * .54F;
                    pon(i, cx + lado.getStepX() * a, placa / 2 + .5F + h, cz + lado.getStepZ() * a, PIXEL * 1.4F, i % 3 == 0 ? Mth.clamp((llega + 26 - t) / 10, 0, 1) : -1);
                }
                return Brillo.PROTEGE.color();
            }
            case HUNDE -> {
                // Un charco sobre el Pedestal. La pieza baja de pie hasta perderse en él, o sube.
                float k = Mth.clamp((t - 3) / 18, 0, 1), baja = Silueta.sale(b.dato) ? 1 - k * k : k * k, abre = Math.min(Mth.clamp(t / 4, 0, 1), Mth.clamp((30 - t) / 6, 0, 1));
                int clase = Silueta.clase(b.dato);
                for (int i = 0; i < 100; i++) {
                    float r2 = azar(i, 2), r3 = azar(i, 3);
                    if (i < 40) {
                        float giro = r2 * Mth.TWO_PI + t * .05F, r = Mth.sqrt(r3) * .42F * abre;
                        pon(i, Mth.cos(giro) * r, .02F + azar(i, 4) * .03F, Mth.sin(giro) * r, PIXEL * 1.3F * abre, i % 3 == 0 ? abre : -1);
                        continue;
                    }
                    float y = (1 - Silueta.alto(clase, i)) * CELDA * Silueta.FILAS + CELDA - baja * CELDA * (Silueta.FILAS + 2);
                    // Lo que ya está bajo el charco no se ve.
                    pon(i, Silueta.lado(clase, i) * CELDA + (r2 - .5F) * .02F, y, (r3 - .5F) * CELDA, y < .02F ? 0 : CELDA, -2);
                }
                return Brillo.TRANSFORMA.color();
            }
            case PUERTA -> {
                // Dos jambas y un arco que se abren, se quedan un instante y se cierran hacia el medio.
                boolean llega = (b.dato & 16) != 0;
                float giro = (b.dato & 15) * 22.5F * Mth.DEG_TO_RAD, gx = Mth.cos(giro), gz = Mth.sin(giro);
                float abre = 1 - (1 - Mth.clamp(t / 4, 0, 1)) * (1 - Mth.clamp(t / 4, 0, 1)), cierra = Mth.clamp((t - 12) / 8, 0, 1), medio = .62F * abre * (1 - cierra * cierra);
                for (int i = 0; i < 140; i++) {
                    float u = azar(i, 1), r2 = azar(i, 2), r3 = azar(i, 3), luz = i % 3 != 0 ? -1 : 1 - Mth.clamp((t - 14) / 9, 0, 1);
                    if (i % 7 == 6) {
                        // En el suelo, lo que se junta para abrirla o se suelta al cerrarla.
                        float a = r2 * Mth.TWO_PI, r = Mth.lerp(abre, 1.6F, .5F) * Mth.sqrt(r3) * (1 + cierra);
                        pon(i, Mth.cos(a) * r, .03F, Mth.sin(a) * r, PIXEL * 1.2F, luz);
                        continue;
                    }
                    float lado, y;
                    if (u < .7F) {
                        lado = (i & 1) == 0 ? -medio : medio;
                        y = u / .7F * 1.6F * abre;
                    } else {
                        float a = (u - .7F) / .3F * Mth.PI;
                        lado = Mth.cos(a) * medio;
                        y = (1.6F + Mth.sin(a) * .6F) * abre;
                    }
                    lado += (r2 - .5F) * .12F;
                    if (cierra > 0) y = Math.max(.02F, y - cierra * cierra * r3 * 1.2F);
                    float fondo = (r3 - .5F) * .12F;
                    pon(i, gx * lado - gz * fondo, y, gz * lado + gx * fondo, PIXEL * 1.3F * (1 - .6F * Mth.clamp((t - 18) / 6, 0, 1)), luz);
                }
                // Donde se estaba, hiere y detiene. Donde se llega, solo transforma.
                return llega ? Brillo.TRANSFORMA.color() : t < 6 ? Brillo.ATACA.color() : Brillo.SUJETA.color();
            }
            case PLOMADA -> {
                // El peso cae de punta, colgado de su hilo, y se queda meciéndose. En el suelo, los granos corren hacia él.
                float cae = Mth.clamp(t / 4, 0, 1), y0 = Mth.lerp(cae * cae, 4.2F, .25F), mece = t < 4 ? 0 : Mth.sin((t - 4) * .35F) * .16F * Mth.clamp((b.dato - t) / 20, 0, 1);
                float seVa = Mth.clamp((t - b.dato) / 12, 0, 1);
                for (int i = 0; i < 140; i++) {
                    float u = azar(i, 1), r2 = azar(i, 2), r3 = azar(i, 3), a = r2 * Mth.TWO_PI, luz = i % 3 != 0 ? -1 : 1 - seVa;
                    if (i < 60) {
                        // Un trompo: angosto abajo, ancho arriba.
                        float r = (u < .75F ? u / .75F * .3F : .3F * (1 - (u - .75F) / .25F * .7F)) * Mth.sqrt(.5F + r3 * .5F);
                        pon(i, Mth.cos(a) * r + mece * (1 - u), Math.max(.02F, y0 + u * .9F - seVa * seVa * u * .9F), Mth.sin(a) * r, PIXEL * 1.5F, luz);
                    } else if (i < 80) {
                        pon(i, (r2 - .5F) * .04F, y0 + .9F + u * 2.4F, (r3 - .5F) * .04F, seVa > 0 ? 0 : PIXEL * .8F, luz);
                    } else {
                        // Un viaje por tirón, cada grano a su hora.
                        float k = t < 4 ? -1 : (t - 4) / 10 + r3 * .35F;
                        if (k < 0 || t > b.dato + 4) {
                            TAM[i] = 0;
                            continue;
                        }
                        k = Mth.frac(k);
                        float r = 4.6F * (1 - k * k) + .3F, gira = a + k * .8F;
                        pon(i, Mth.cos(gira) * r, .04F + Mth.sin(k * Mth.PI) * .12F, Mth.sin(gira) * r, PIXEL * 1.2F, luz);
                    }
                }
                return t < 7 ? Brillo.ATACA.color() : Brillo.SUJETA.color();
            }
            default -> {
                // Una corona chica sobre la cabeza.
                float crece = Mth.clamp(t / 6, 0, 1), queda = Mth.clamp((b.dato - t) / 10, 0, 1);
                for (int i = 0; i < 60; i++) {
                    if (i >= 36) {
                        TAM[i] = 0;
                        continue;
                    }
                    float giro = i / 36F * Mth.TWO_PI + t * .02F, r = Math.max(.14F, ancho * .36F) * crece;
                    pon(i, Mth.cos(giro) * r, alto + .1F + (i % 6 == 0 ? .12F : i % 6 == 3 ? .06F : 0), Mth.sin(giro) * r, PIXEL * .9F * queda, i % 3 == 0 ? queda : -1);
                }
                return Brillo.PROTEGE.color();
            }
        }
    }

    /** La pieza que empuña un corrupto, con el mango en el origen y la punta hacia arriba. Unos cuarenta granos, en la misma tanda. */
    static void empunada(PoseStack pila, MultiBufferSource b, int silueta) {
        int clase = Silueta.clase(silueta), n = Math.min(60, Silueta.celdas(clase));
        for (int i = 0; i < n; i++) {
            pon(i, Silueta.lado(clase, i) * CELDA, -Silueta.alto(clase, i) * CELDA * Silueta.FILAS, 0, CELDA * 1.1F, i % 9 == 0 ? .8F : -2);
        }
        vuelca(pila, b, 0, n, Brillo.PROPIO.color(), Silueta.color(silueta));
    }

    // ---------------------------------------------------------------- el dibujo

    /**
     * Dibuja los granos calculados, de cara a quien mira, todos en una sola tanda: cada tanda aparte le cuesta a la tarjeta
     * gráfica más que los granos mismos. El negro es negro con cualquier luz, así que va junto con los que brillan. Los de
     * luz −2 van con su propio color ({@code otro}): son lo que la materia trajo pegado.
     */
    /** El color de la pieza, un poco más claro: sobre piedra o de noche, un pico de hierro casi no se distinguía. */
    private static int aclara(int color) {
        int r = color >> 16 & 255, v = color >> 8 & 255, a = color & 255;
        return (r + (255 - r) * 2 / 5) << 16 | (v + (255 - v) * 2 / 5) << 8 | (a + (255 - a) * 2 / 5);
    }

    private static void vuelca(PoseStack pila, MultiBufferSource b, int luz, int n, int color, int otro) {
        Matrix4f m = pila.last().pose();
        Matrix3f g = pila.last().normal();
        // Las dos direcciones de la pantalla, vistas desde aquí: son las dos primeras filas del giro.
        float rx = g.m00(), ry = g.m10(), rz = g.m20(), sx = g.m01(), sy = g.m11(), sz = g.m21();
        VertexConsumer out = null;
        for (int i = 0; i < n; i++) {
            if (TAM[i] <= 0) continue;
            if (out == null) out = b.getBuffer(RenderType.entityTranslucentEmissive(LISO));
            int c = LUZ[i] == -2 ? otro : LUZ[i] < 0 || color == 0 ? NEGRO : mezcla(APAGADO, color, LUZ[i]);
            float h = TAM[i] * .5F, r = (c >> 16 & 255) / 255F, v = (c >> 8 & 255) / 255F, a = (c & 255) / 255F;
            punto(out, m, X[i] - rx * h - sx * h, Y[i] - ry * h - sy * h, Z[i] - rz * h - sz * h, r, v, a);
            punto(out, m, X[i] + rx * h - sx * h, Y[i] + ry * h - sy * h, Z[i] + rz * h - sz * h, r, v, a);
            punto(out, m, X[i] + rx * h + sx * h, Y[i] + ry * h + sy * h, Z[i] + rz * h + sz * h, r, v, a);
            punto(out, m, X[i] - rx * h + sx * h, Y[i] - ry * h + sy * h, Z[i] - rz * h + sz * h, r, v, a);
        }
    }

    private static void punto(VertexConsumer out, Matrix4f m, float x, float y, float z, float r, float v, float a) {
        out.vertex(m, x, y, z).color(r, v, a, 1).uv(.5F, .5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }

    private static int mezcla(int a, int b, float t) {
        int r = 0;
        for (int s = 16; s >= 0; s -= 8) r |= Math.round(Mth.lerp(t, a >> s & 255, b >> s & 255)) << s;
        return r;
    }
}
