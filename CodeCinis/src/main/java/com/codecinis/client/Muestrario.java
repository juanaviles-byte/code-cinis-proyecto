package com.codecinis.client;

import com.codecinis.client.libro.Actor;
import com.codecinis.client.libro.BookSounds;
import com.codecinis.client.libro.Ease;
import com.codecinis.client.libro.Library;
import com.codecinis.client.libro.Pose;
import com.codecinis.client.libro.Tomo;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/**
 * Muestrario de libros, solo para pruebas: deja ver cada libro con el mando antes de que existan las clases en el juego.
 * Se cambia de libro, de grosor, de rango y de estado, y se abre, se cierra y se lanza. No guarda nada ni cambia ninguna
 * regla: lo que se elige aquí solo se ve. Sus textos van en español directo porque no es parte del juego final.
 */
public final class Muestrario extends Screen implements ArcaneBridge.RoleScreen {
    private static final String[] STATES = {"Guardado", "Activo", "Lanzando", "Arrancando una página", "Con una página arrancada",
            "Cosiendo una página", "Sin Brasa", "Se acerca: poca vida"};
    private static final String[] VIEWS = {"Como en la lámina", "De frente", "Girando"};
    private static final String[] PAGES = {"Emblema del libro", "Chispa y Candil", "Candil y Chispa", "Aliento de Brasa y Chispa",
            "Rocío y Aliento de Brasa", "Raíz y Candil", "Vaho y Rocío", "Brote y Vaho", "Llamado y Brote"};
    /** Los dibujos de cada par de «Páginas»: izquierda y derecha. */
    private static final String[][] PAGE_GLYPHS = {null, {"chispa", "candil"}, {"candil", "chispa"}, {"aliento_de_brasa", "chispa"},
            {"rocio", "aliento_de_brasa"}, {"raiz", "candil"}, {"vaho", "rocio"}, {"brote", "vaho"}, {"llamado", "brote"}};
    /**
     * «Conjuro de prueba»: pone ese conjuro en el cuarto par del libro de verdad, para lanzarlo en el mundo. Es la manera de
     * probar las páginas que entregan misiones que todavía no existen. Cada uno con el número de su página.
     */
    private static final String[] TRY = {"Ninguno", "Aliento de Brasa", "Rocío", "Raíz", "Vaho", "Brote", "Llamado"};
    private static final int[] TRY_INDEX = {-1, 2, 3, 4, 5, 6, 7};
    /** «Página de enfrente» del conjuro de prueba: lo que le presta su margen. */
    private static final String[] FACING = {"Nada", "Chispa: lejos", "Candil: doble", "Aliento de Brasa: ancho", "Rocío: para otro"};
    private static final int[] FACING_INDEX = {-1, 0, 1, 2, 3};
    /** «Sonido al azar»: los conjuros que pueden sonar. */
    private static final String[] QUIZ = {"Chispa", "Candil", "Aliento de Brasa", "Rocío", "Raíz", "Vaho", "Brote", "Llamado"};
    private static final String[] ASPECTS = {"Recién escrito", "Usado", "Dominado"};
    /** Para comparar formas: la barra del libro, y la de la clase pura de cada pilar. */
    private static final String[] VEINS = {"La del libro", "Alquimia: líquido que hierve", "Vigilia: luz recta", "Sombras: sombra en cubitos",
            "Corrupción: grieta con llamas negras", "Virtud: cinco velas", "Oficio y Naturaleza: bloques que se arman", "Temple: hoja de espada"};
    private static final String[] VEIN_BARS = {null, "gran_alquimista", "arquitecto_del_sello", "sombra_del_umbral", "monarca_del_abismo",
            "heraldo_de_los_dioses", "invocador_de_materia", "campeon_del_codice"};
    private static final String[] BAD = {"hollín", "vidrio empañado", "gris pálido", "negro con filo rojo", "yeso agrietado", "hoja seca",
            "óxido"};
    private static final String[] STYLES = {"Automática: según el uso", "Contenida", "Intensa", "Espectacular"};
    /** Cuánto se muestra lo que Cruz confirmó: dos segundos. */
    private static final int CONFIRM_TICKS = 40;
    private int confirmedRow;
    /** Si no es negativo, la apertura queda fija en este valor (de 0 a 1). Solo para pruebas. */
    private float heldOpen = -1;
    private boolean heldClosing;
    private int confirmedTicks;

    private static final String[] ROWS = {"Libro", "Grosor", "Rango", "Estado", "Páginas", "Aspecto", "Brasa", "Mala senda", "Efectos",
            "Vista", "En el mundo", "Ver en gris", "Conjuro de prueba", "Página de enfrente", "Probar esta clase", "Sonido al azar", "Probar al Ingeniero", "Otra clase para probar", "Probar una clase"};
    /** El filtro de color que ya trae Minecraft, con la saturación en cero: sirve para comprobar que dos conjuros se distinguen por la forma. */
    private static final net.minecraft.resources.ResourceLocation GREY = net.minecraft.resources.ResourceLocation
            .fromNamespaceAndPath(com.codecinis.CodeCinis.ID, "shaders/post/gris.json");
    /** Ticks que pasan antes de decir cuál de los dos sonó. */
    private static final int QUIZ_ANSWER = 50;
    private static final int[] THICKNESS_PAGES = {5, 12, 25, 40, 60};
    private static final Quaternionf LYING = FloatingBook.basis(0, 1, 0, 1, 0, 0, 0, 0, -1);
    private static final int INK = 0xFFF4DC;
    private static final int DIM = 0xD8CDB8;
    private static final int EMBER = 0xFFC860;

    /** Se recuerda mientras dure el juego: el muestrario se abre donde quedó. */
    private static int book;
    private static int thickness = 1;
    private static int rank = 1;
    private static int state;
    private static int pages = 1;
    private static int aspect;
    /** 0: la veta propia del libro; de 1 a 7, la de cada pilar. */
    private static int vein;
    private static boolean bad;
    private static int view;
    private static boolean inWorld;
    private static int row;
    /** «Ver en gris» queda puesto al salir del muestrario, para lanzar y mirar. Se quita aquí mismo. */
    private static boolean grey;
    private static boolean greyOn;
    private static boolean greyHooked;
    private static int tryPage;
    /** «Probar una clase»: cuál de las que se pueden elegir. */
    private static int tryLive;
    private static int tryFacing = 1;

    private final Actor actor = new Actor();
    private final Pose pose = new Pose();
    private final Quaternionf from = new Quaternionf();
    private final Quaternionf to = new Quaternionf();
    private final Matrix3f normal = new Matrix3f();
    private final Matrix3f turned = new Matrix3f();
    private final Vector3f vector = new Vector3f();
    private List<String> books = List.of();
    private boolean open;
    private boolean controller;
    private int ticks;
    private int loop;
    /** Giro que suma quien mira, con el ratón o desde las pruebas. */
    private float turnX;
    private float turnY;
    /** Las pruebas pueden fijar el instante para sacar capturas iguales. */
    private float frozen = -1;
    private float zoom = 1;
    /** Ticks sin que nadie toque nada, y cuánto se asoma el libro hacia el lado del siguiente, de 0 a 1. */
    private int quiet;
    private float peek;
    private float peekBefore;
    private static final int PEEK_AFTER = 300;
    private static final int PEEK_EVERY = 400;
    private static final int PEEK_HOLD = 50;
    /** Cuánta Brasa muestra la veta, para las capturas. */
    private float emberLeft = 1;
    /** «Sonido al azar»: -1 si no ha sonado nada; 0 sonó Chispa; 1 sonó Candil. Y hace cuántos ticks. */
    private int quiz = -1;
    private int quizTicks;
    private net.minecraft.world.phys.Vec3 quizAt = net.minecraft.world.phys.Vec3.ZERO;

    public Muestrario() {
        super(Component.literal("Muestrario de libros"));
    }

    @Override
    protected void init() {
        books = Library.books();
        book = Mth.clamp(book, 0, Math.max(0, books.size() - 1));
        ArcaneBridge.focus(this);
        controller = ArcaneBridge.controllerLive();
        applyState();
        apply();
    }

    private String id() {
        return books.isEmpty() ? Library.FIRST : books.get(book);
    }

    /** Lleva lo elegido al libro de la pantalla y, si se pidió, al que flota en el mundo. */
    private void apply() {
        actor.book = id();
        actor.thickness = thickness;
        actor.rank = rank;
        int left = pages == 0 ? Library.glyph("libro:" + id()) : Library.glyph("codecinis:" + PAGE_GLYPHS[pages][0]);
        int right = pages == 0 ? -1 : Library.glyph("codecinis:" + PAGE_GLYPHS[pages][1]);
        if (left != actor.leftGlyph || right != actor.rightGlyph) {
            // Cambiar de páginas pasa la hoja, y la tinta de las nuevas se escribe sola.
            actor.flip(false, left, right, true, true);
        }
        actor.leftAspect = actor.rightAspect = aspect;
        actor.bar = VEIN_BARS[vein];
        actor.veinBad = bad;
        actor.style = com.codecinis.client.fx.Fx.styleFor(aspect);
        LiveBook.show(inWorld ? id() : null, thickness, rank);
        if (inWorld) {
            LiveBook.look(aspect, VEIN_BARS[vein], bad);
        } else {
            LiveBook.look(-1, null, false);
        }
    }

    private void applyState() {
        open = state != 0 && state != 6 && state != 7;
        loop = 0;
    }

    @Override
    public void tick() {
        if (++ticks % 10 == 0) {
            controller = ArcaneBridge.controllerLive();
        }
        if (confirmedTicks > 0) {
            confirmedTicks--;
        }
        actor.wantOpen = open;
        actor.dullTarget = state == 6 ? 1 : 0;
        actor.nearTarget = state == 7 ? 1 : 0;
        actor.emberLeft = state == 6 ? 0 : emberLeft;
        actor.leftTorn = state == 4;
        loop++;
        // Dejado quieto un buen rato, se asoma un momento hacia el siguiente. Nunca en una captura con el instante fijo.
        boolean peeks = ++quiet >= PEEK_AFTER && (quiet - PEEK_AFTER) % PEEK_EVERY < PEEK_HOLD && state <= 1 && view != 2 && frozen < 0
                && heldOpen < 0 && books.size() > 1 && com.codecinis.client.fx.Fx.frills();
        peekBefore = peek;
        peek = Mth.approach(peek, peeks ? 1 : 0, 0.07F);
        if (quiz >= 0 && quizTicks++ == 4 && quiz == 0 && minecraft != null && minecraft.level != null) {
            // La línea de Chispa llega en un quinto de segundo: ahí suena el golpe.
            com.codecinis.magic.SpellSounds.sparkHit(minecraft.level, quizAt, false);
        }
        if (state == 2 && loop % 34 == 10) {
            cast();
        } else if (state == 3 && loop % 56 == 14) {
            actor.tear();
        } else if (state == 5 && loop % 64 == 14) {
            actor.sew();
        }
        actor.tick();
    }

    private void cast() {
        int gesture = Library.gesture(actor.leftGlyph);
        actor.castAs(gesture);
        Tomo tomo = actor.tomo();
        if (tomo != null && gesture == 0) {
            // Solo el golpe hace sonar el libro: Candil es un aliento, y no comparte sonidos con Chispa.
            BookSounds.play(tomo, "lanzar");
        }
    }

    /** Suena uno de los conjuros, sin mostrar nada, y dos segundos y medio después se dice cuál era. */
    private void quiz() {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) {
            return;
        }
        quiz = minecraft.level.random.nextInt(QUIZ.length);
        quizTicks = 0;
        quizAt = minecraft.player.getEyePosition().add(minecraft.player.getLookAngle().scale(3));
        switch (quiz) {
            case 0 -> {
                Tomo tomo = actor.tomo();
                if (tomo != null) {
                    BookSounds.play(tomo, "lanzar");
                }
                com.codecinis.magic.SpellSounds.spark(minecraft.level, quizAt, false);
            }
            case 1 -> com.codecinis.client.fx.Fx.candleSound(quizAt.x, quizAt.y, quizAt.z, false);
            case 2 -> com.codecinis.client.fx.Fx.emberBreathSound(quizAt.x, quizAt.y, quizAt.z, false);
            case 3 -> com.codecinis.client.fx.Fx.dewSound(quizAt.x, quizAt.y, quizAt.z, false);
            case 4 -> com.codecinis.client.fx.Fx.rootSound(quizAt.x, quizAt.y, quizAt.z, false);
            // Solo el comienzo: lo que suena cuando la nube se va llega mucho después.
            case 5 -> com.codecinis.client.fx.Fx.mistSound(quizAt.x, quizAt.y, quizAt.z, 0, false);
            case 6 -> com.codecinis.client.fx.Fx.sproutSound(quizAt.x, quizAt.y, quizAt.z, false, false);
            default -> com.codecinis.client.fx.Fx.callSound(quizAt.x, quizAt.y, quizAt.z, false);
        }
    }

    /** Pide al servidor el conjuro de prueba elegido. En la versión final no hay muestrario y el servidor no lo atiende. */
    private static void askTryPage() {
        if (tryPage > 0) {
            int facing = FACING_INDEX[tryFacing] < 0 ? TRY_INDEX[tryPage] : FACING_INDEX[tryFacing];
            com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_PAGE, TRY_INDEX[tryPage] + 1024 * facing);
        }
    }

    private static void setGrey(boolean on) {
        grey = on;
        if (on && !greyHooked) {
            greyHooked = true;
            // El juego quita el filtro al cambiar de cámara: se repone mientras siga elegido.
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent event) -> keepGrey());
        }
        keepGrey();
    }

    private static void keepGrey() {
        net.minecraft.client.Minecraft game = net.minecraft.client.Minecraft.getInstance();
        if (grey && game.level != null && game.gameRenderer.currentEffect() == null) {
            game.gameRenderer.loadEffect(GREY);
            greyOn = true;
        } else if (!grey && greyOn) {
            game.gameRenderer.shutdownEffect();
            greyOn = false;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF6E6E6E);
        Tomo tomo = actor.tomo();
        if (tomo != null) {
            drawBook(graphics, tomo, partialTick);
        }
        // El libro escribe en la profundidad de la pantalla y su correa tapaba los renglones: lo de aquí va siempre encima.
        graphics.flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        graphics.drawString(font, title, 12, 10, EMBER, false);
        graphics.drawString(font, Library.title(id()), 12, 22, INK, false);
        if (confirmedTicks > 0 && confirmedRow < ROWS.length) {
            fit(graphics, "Confirmado: ", "Confirmado: " + ROWS[confirmedRow] + ": " + value(confirmedRow), 12, 34, Math.max(60, x0() - 24), true);
        }
        int x = x0();
        int step = Math.max(10, Math.min(16, (height - 60) / ROWS.length));
        int y = Math.max(34, height / 2 - ROWS.length * step / 2);
        for (int i = 0; i < ROWS.length; i++) {
            boolean chosen = i == row;
            String line = ROWS[i] + ": " + (chosen ? "◀ " : "") + value(i) + (chosen ? " ▶" : "");
            fit(graphics, ROWS[i] + ": ", line, x, y + i * step, width - x - 6, chosen);
        }
        if (tomo != null) {
            graphics.drawString(font, "Cajas: " + tomo.boxCount() + " y " + tomo.extraCount() + " de efectos", x, y + ROWS.length * step + 2, DIM, false);
        }
        String hints = controller ? "L1 R1 libro   ✚ elegir y cambiar   ✕ confirmar   △ abrir o cerrar   R2 lanzar   □ vista   ○ salir"
                : "Q E libro   flechas elegir y cambiar   Enter confirmar   O abrir o cerrar   Espacio lanzar   G girar   Esc salir";
        fit(graphics, "", hints, 12, height - 16, width - 24, false);
    }

    /** Dónde empiezan los renglones de la derecha. */
    private int x0() {
        return Math.max(width * 58 / 100, width - 230);
    }

    /** Escribe un renglón que nunca se sale de la pantalla: si es más ancho que su lugar, se achica hasta caber. */
    private void fit(GuiGraphics graphics, String label, String line, int x, int y, int room, boolean chosen) {
        float shrink = Math.min(1, room / (float) Math.max(1, font.width(line)));
        PoseStack stack = graphics.pose();
        stack.pushPose();
        stack.translate(x, y + (1 - shrink) * 4, 0);
        stack.scale(shrink, shrink, 1);
        graphics.drawString(font, label, 0, 0, chosen ? EMBER : DIM, false);
        graphics.drawString(font, line.substring(label.length()), font.width(label), 0, chosen ? INK : DIM, false);
        stack.popPose();
    }

    private String value(int which) {
        return switch (which) {
            case 0 -> (book + 1) + " de " + Math.max(1, books.size()) + ": " + Library.title(id());
            case 1 -> thickness + " (" + THICKNESS_PAGES[thickness - 1] + " páginas)";
            case 2 -> String.valueOf(rank);
            case 3 -> STATES[state];
            case 4 -> PAGES[pages];
            case 5 -> ASPECTS[aspect];
            case 6 -> VEINS[vein];
            case 7 -> !bad ? "No" : vein == 0 ? "Sí" : "Sí: " + BAD[vein - 1];
            case 8 -> STYLES[ClientPrefs.forcedStyle() + 1];
            case 9 -> VIEWS[view];
            case 10 -> inWorld ? "Este libro flota contigo" : "Tu libro de siempre";
            case 11 -> grey ? "Sí: sigue al salir de aquí" : "No";
            case 12 -> tryPage == 0 ? "Ninguno" : TRY[tryPage] + ": queda en tu cuarto par";
            case 13 -> FACING[tryFacing];
            case 14 -> !Library.bookOf(com.codecinis.soberano.ClaseDePrueba.NUMERO).equals(id()) ? "Este libro no tiene clase para probar"
                    : com.codecinis.client.story.ClientStory.archetype() == com.codecinis.soberano.ClaseDePrueba.NUMERO
                            ? "La llevas puesta. Confirma para dejarla" : "Confirma para entrar";
            case 16 -> com.codecinis.client.story.ClientStory.archetype() == com.codecinis.soberano.ClaseDePrueba.INGENIERO
                    ? "La llevas puesta. Confirma para dejarla" : "Confirma para entrar";
            case 17 -> com.codecinis.client.story.ClientStory.archetype() == com.codecinis.maestro.Maestro.NUMERO
                    ? "La llevas puesta. Confirma para dejarla" : "Confirma para entrar";
            case 18 -> live() == null ? "Todavía no hay ninguna" : live().titulo + (com.codecinis.client.story.ClientStory.archetype() == live().numero
                    ? ": la llevas. Confirma para dejarla" : ": confirma para entrar");
            default -> quiz < 0 ? "Pulsa ✚ a un lado para oír uno" : quizTicks < QUIZ_ANSWER ? "¿Cuál fue?" : "Era " + QUIZ[quiz];
        };
    }

    private void drawBook(GuiGraphics graphics, Tomo tomo, float partialTick) {
        Pose p = actor.pose(partialTick, pose);
        if (heldOpen >= 0) {
            // Para mirar un cuadro detenido de la apertura o del cierre.
            p.open = heldOpen;
            p.closing = heldClosing;
        }
        if (frozen >= 0) {
            p.time = frozen;
        }
        float turn = Ease.SUAVE.apply(Ease.window(p.open, 0.05F, 0.7F));
        float scale = Math.min(width * 0.6F, height) / 40F * zoom;
        PoseStack stack = graphics.pose();
        stack.pushPose();
        stack.translate(width * 0.36F, height * 0.53F, 400);
        // La interfaz tiene el eje Y hacia abajo: aquí se da vuelta para trabajar con Y hacia arriba.
        normal.set(stack.last().normal());
        stack.scale(scale, -scale, scale);
        // El juego calcula mal las normales cuando una escala es negativa: se ponen a mano.
        stack.last().normal().set(normal).scale(1, -1, 1);
        turned.set(stack.last().normal());
        float bob = Mth.sin(p.time * 1.6F) * 0.35F * (1 - 0.6F * p.dull);
        stack.translate(0, bob - 2.5F * p.dull, 0);
        float over = Ease.SUAVE.apply(Mth.lerp(partialTick, peekBefore, peek));
        if (over > 0) {
            // Como quien lee por encima del hombro: se corre hacia el lado del siguiente, se estira y ladea la cabeza.
            stack.translate(3.2F * over, 0.8F * over, 0);
            stack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-9 * over));
        }
        if (view == 1) {
            from.set(FloatingBook.CLOSED_VIEW);
            to.set(FloatingBook.OPEN_VIEW);
        } else {
            float spin = view == 2 ? p.time * 0.7F : 0;
            from.rotationX(50 * Mth.DEG_TO_RAD).rotateY(15 * Mth.DEG_TO_RAD + spin).mul(LYING);
            to.rotationY(spin).rotateX(-44 * Mth.DEG_TO_RAD).mul(FloatingBook.OPEN_VIEW);
        }
        if (state == 7) {
            // Con poca vida se acerca: se endereza y se acerca, como en la lámina.
            from.rotationX(14 * Mth.DEG_TO_RAD).rotateY(32 * Mth.DEG_TO_RAD).mul(FloatingBook.CLOSED_VIEW);
        }
        stack.mulPose(new Quaternionf().rotationX(turnX * Mth.DEG_TO_RAD).rotateY(turnY * Mth.DEG_TO_RAD));
        stack.mulPose(from.slerp(to, turn));
        FloatingBook.shake(stack, p);
        stack.translate(0, -Mth.lerp(turn, 8, 1.5F), -10);
        normal.set(stack.last().normal());
        // Las luces de la interfaz esperan el eje de la profundidad al revés: se da vuelta solo para iluminar.
        stack.last().normal().scaleLocal(1, 1, -1);
        normal.transformTranspose(vector.set(0, 1, 0)).normalize();
        p.gravityX = vector.x;
        p.gravityY = vector.y;
        p.gravityZ = vector.z;
        normal.transformTranspose(vector.set(0.25F, -0.45F, -1)).normalize();
        p.aimX = vector.x;
        p.aimY = vector.y;
        p.aimZ = vector.z;
        Lighting.setupForEntityInInventory();
        tomo.render(stack, graphics.bufferSource(), 0xF000F0, p);
        graphics.flush();
        Lighting.setupFor3DItems();
        stack.popPose();
    }

    private void change(int step) {
        switch (row) {
            case 0 -> book = Math.floorMod(book + step, Math.max(1, books.size()));
            case 1 -> thickness = Mth.clamp(thickness + step, 1, 5);
            case 2 -> rank = Mth.clamp(rank + step, 1, 5);
            case 3 -> {
                state = Math.floorMod(state + step, STATES.length);
                applyState();
            }
            case 4 -> pages = Math.floorMod(pages + step, PAGES.length);
            case 5 -> aspect = Math.floorMod(aspect + step, ASPECTS.length);
            case 6 -> vein = Math.floorMod(vein + step, VEINS.length);
            case 7 -> bad = !bad;
            case 8 -> ClientPrefs.forceStyle(Math.floorMod(ClientPrefs.forcedStyle() + 1 + step, STYLES.length) - 1);
            case 9 -> view = Math.floorMod(view + step, VIEWS.length);
            case 10 -> inWorld = !inWorld;
            case 11 -> setGrey(!grey);
            case 12 -> {
                tryPage = Math.floorMod(tryPage + step, TRY.length);
                askTryPage();
            }
            case 13 -> {
                tryFacing = Math.floorMod(tryFacing + step, FACING.length);
                askTryPage();
            }
            case 14, 16, 17 -> { }
            case 18 -> tryLive = Math.floorMod(tryLive + step, Math.max(1, com.codecinis.viva.Vivas.elegibles().size()));
            default -> quiz();
        }
        apply();
    }

    @Override
    public void pressRole(String role) {
        quiet = 0;
        switch (role) {
            case "abrir", "volver" -> onClose();
            case "cinta_anterior", "cinta_siguiente" -> {
                book = Math.floorMod(book + (role.equals("cinta_anterior") ? -1 : 1), Math.max(1, books.size()));
                apply();
            }
            case "arriba" -> row = Math.floorMod(row - 1, ROWS.length);
            case "abajo" -> row = Math.floorMod(row + 1, ROWS.length);
            case "izquierda" -> change(-1);
            case "derecha" -> change(1);
            case "aceptar" -> confirm();
            case "principal" -> open = !open;
            case "siguiente" -> cast();
            case "secundaria", "anterior" -> {
                view = Math.floorMod(view + 1, VIEWS.length);
                turnX = turnY = 0;
            }
            default -> { }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        String role = switch (keyCode) {
            case GLFW.GLFW_KEY_Q -> "cinta_anterior";
            case GLFW.GLFW_KEY_E -> "cinta_siguiente";
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba";
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo";
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda";
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha";
            case GLFW.GLFW_KEY_ENTER -> "aceptar";
            case GLFW.GLFW_KEY_SPACE -> "siguiente";
            case GLFW.GLFW_KEY_G -> "secundaria";
            case GLFW.GLFW_KEY_O -> "principal";
            default -> null;
        };
        if (role != null) {
            pressRole(role);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        quiet = 0;
        turnY += (float) dragX * 0.6F;
        turnX = Mth.clamp(turnX + (float) dragY * 0.6F, -80, 80);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * Cruz confirma la fila elegida y lo muestra un momento. En casi todas las filas el cambio ya se ve al mover a los
     * lados; las que hacen algo (probar la clase, poner un conjuro de prueba, oír un sonido) lo hacen aquí.
     */
    private void confirm() {
        switch (row) {
            case 12, 13 -> askTryPage();
            case 14 -> tryClass();
            case 15 -> quiz();
            case 16 -> com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_CLASS, 1);
            case 17 -> com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_CLASS, 2);
            case 18 -> tryLive();
            default -> { }
        }
        apply();
        confirmedRow = row;
        confirmedTicks = CONFIRM_TICKS;
    }

    /** Entra a la clase del libro que se está mirando, o la deja. Solo existe una para probar. */
    @org.jetbrains.annotations.Nullable
    private static com.codecinis.viva.Lista live() {
        List<com.codecinis.viva.Lista> all = com.codecinis.viva.Vivas.elegibles();
        return all.isEmpty() ? null : all.get(Math.floorMod(tryLive, all.size()));
    }

    private static void tryLive() {
        if (live() != null) {
            com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_CLASS, 100 + live().numero);
        }
    }

    private void tryClass() {
        if (Library.bookOf(com.codecinis.soberano.ClaseDePrueba.NUMERO).equals(id())) {
            com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_CLASS, 0);
        }
    }

    /** Para las pruebas automáticas y las capturas: elige sin pasar por los botones. */
    public void set(String what, String value) {
        quiet = 0;
        switch (what) {
            case "libro" -> book = Math.max(0, books.indexOf(value));
            case "grosor" -> thickness = Mth.clamp(Integer.parseInt(value), 1, 5);
            case "rango" -> rank = Mth.clamp(Integer.parseInt(value), 1, 5);
            case "estado" -> {
                state = Mth.clamp(Integer.parseInt(value), 0, STATES.length - 1);
                applyState();
            }
            case "paginas" -> pages = Mth.clamp(Integer.parseInt(value), 0, PAGES.length - 1);
            case "aspecto" -> aspect = Mth.clamp(Integer.parseInt(value), 0, ASPECTS.length - 1);
            case "brasa" -> vein = Mth.clamp(Integer.parseInt(value), 0, VEINS.length - 1);
            case "mala" -> bad = value.equals("si");
            case "efectos" -> ClientPrefs.forceStyle(Integer.parseInt(value));
            case "escribir" -> actor.write(true, true);
            case "negarse" -> {
                actor.refuse();
                Tomo tomo = actor.tomo();
                if (tomo != null) {
                    BookSounds.play(tomo, "negarse");
                }
            }
            case "brasa_queda" -> emberLeft = Mth.clamp(Float.parseFloat(value), 0, 1);
            case "vista" -> view = Mth.clamp(Integer.parseInt(value), 0, VIEWS.length - 1);
            case "abierto" -> open = value.equals("si");
            case "mundo" -> inWorld = value.equals("si");
            case "gris" -> setGrey(value.equals("si"));
            case "sonido_al_azar" -> quiz();
            case "conjuro" -> {
                tryPage = Mth.clamp(Integer.parseInt(value), 0, TRY.length - 1);
                askTryPage();
            }
            case "enfrente" -> {
                tryFacing = Mth.clamp(Integer.parseInt(value), 0, FACING.length - 1);
                askTryPage();
            }
            case "giro_x" -> turnX = Float.parseFloat(value);
            case "giro_y" -> turnY = Float.parseFloat(value);
            case "instante" -> frozen = Float.parseFloat(value);
            case "acercar" -> zoom = Float.parseFloat(value);
            case "abertura" -> heldOpen = Float.parseFloat(value);
            case "cerrando" -> heldClosing = value.equals("si");
            case "lanzar" -> cast();
            case "probar" -> tryClass();
            case "probar_ingeniero" -> com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_CLASS, 1);
            case "probar_otra" -> com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_CLASS, 2);
            case "probar_viva" -> com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.TRY_CLASS, 100 + Integer.parseInt(value));
            case "arrancar" -> actor.tear();
            case "coser" -> actor.sew();
            case "sacudir" -> actor.shake();
            case "hoja" -> actor.browse(value.equals("atras"));
            default -> throw new IllegalArgumentException(what);
        }
        apply();
    }

    public Actor actor() {
        return actor;
    }
}
