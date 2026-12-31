package com.codecinis.client;

import com.codecinis.CodeCinis;
import com.codecinis.client.claro.Ajustes;
import com.codecinis.golem.Interruptor;
import com.codecinis.client.claro.Fichas;
import com.codecinis.client.claro.Hoja;
import com.codecinis.client.claro.Linea;
import com.codecinis.core.data.PageDef;
import com.codecinis.magic.Spells;
import com.codecinis.net.BookNetwork;
import com.codecinis.net.BookState;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * El libro completo. Primero, «Qué puedo hacer»: los botones de la clase puesta. Después Hoy, con la Brasa; los conjuros,
 * donde se arranca y se restaura; y los ajustes.
 */
public final class BookScreen extends Screen implements ArcaneBridge.RoleScreen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/gui/libro.png");
    private static final int ATLAS = 512;
    private static final int WIDTH = 288;
    private static final int HEIGHT = 192;
    private static final int PAGE_MARGIN = 22;
    private static final int PAGE_WIDTH = WIDTH / 2 - PAGE_MARGIN * 2;
    private static final int INK = 0x3A2418;
    private static final int FADED = 0x9A8260;
    private static final int EMBER = 0xB5480F;
    private static final int RIBBON = 0xFF6E2A1C;
    private static final int RIBBON_DIM = 0xFF4A3026;
    private static final int PARCHMENT = 0xF0DFB8;
    private static final int LINE_HEIGHT = 12;
    private static final int NAMES_PER_PAGE = 10;

    private enum Ribbon {
        AHORA("ahora", 0xFF8A3A1C), PUEDO("", 0xFF6E2A1C), CLASE("clase", 0xFF6B4A1E), MUNDO("mundo", 0xFF3F5A2C), OFICIOS("oficios", 0xFF4A4C52), CARTAS("cartas", 0xFF28545C), PAGINAS("", 0xFF7A2430), CONTRATAPA("", 0xFF4A3026);

        /** El grupo del Cuaderno que muestra, o vacio si es una hoja aparte. */ final String grupo; final int tela;
        Ribbon(String grupo, int tela) { this.grupo = grupo; this.tela = tela; }
        boolean cuaderno() { return !grupo.isEmpty(); }
        static Ribbon de(String grupo) { for (Ribbon r : values()) if (r.cuaderno() && r.grupo.equals(grupo)) return r; return AHORA; }
        net.minecraft.world.item.ItemStack icono() {
            int n = com.codecinis.client.story.ClientStory.archetype();
            return switch (this) { case CLASE -> n >= 0 ? com.codecinis.manos.Manos.suyo(n) : new net.minecraft.world.item.ItemStack(Items.LEATHER_CHESTPLATE); case AHORA -> new net.minecraft.world.item.ItemStack(Items.COMPASS); case PUEDO -> new net.minecraft.world.item.ItemStack(Items.STONE_BUTTON); case MUNDO -> new net.minecraft.world.item.ItemStack(Items.FILLED_MAP); case OFICIOS -> new net.minecraft.world.item.ItemStack(Items.ANVIL); case CARTAS -> new net.minecraft.world.item.ItemStack(Items.PAPER); case PAGINAS -> new net.minecraft.world.item.ItemStack(Items.BLAZE_POWDER); default -> new net.minecraft.world.item.ItemStack(Items.COMPARATOR); };
        }

        Component title() {
            return Component.translatable("codecinis.ribbon." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    /** Se recuerda mientras dure el juego: el libro se abre donde quedó. */
    private static Ribbon ribbon = Ribbon.AHORA;
    /**
     * El muestrario de libros, si viene en este JAR. Es solo para pruebas: la versión final se arma sin él
     * ({@code gradlew build -PsinMuestrario}) y entonces esto queda nulo y el libro no lo ofrece.
     */
    @org.jetbrains.annotations.Nullable
    private static final java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> SHOWCASE = showcase();

    private static java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> showcase() {
        try {
            Class<?> type = Class.forName("com.codecinis.client.Muestrario");
            return () -> {
                try {
                    return (net.minecraft.client.gui.screens.Screen) type.getDeclaredConstructor().newInstance();
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
        } catch (ClassNotFoundException | LinkageError absent) {
            return null;
        }
    }

    private final Component note = Component.translatable("codecinis.book.first_note");
    private final HoldAction hold = new HoldAction();
    private boolean heldByController;
    private long openedAt = -1;
    private int focus;
    private boolean controller;
    private int ticks;

    public BookScreen() {
        super(Component.translatable("codecinis.book.title"));
    }

    /** Para las pantallas de otros paquetes que tambien se manejan con el mando. */
    public static <T extends Screen & ArcaneBridge.RoleScreen> void enfoca(T pantalla) { ArcaneBridge.focus(pantalla); }

    /** El libro abierto en un capitulo del Cuaderno, desde un mueble o desde una ayuda. */
    public static void capitulo(String clave, String desde) {
        com.codecinis.client.mas.Cuaderno.abre(clave, desde);
        ribbon = Ribbon.de(com.codecinis.client.mas.Cuaderno.grupo());
        net.minecraft.client.Minecraft.getInstance().setScreen(new BookScreen());
    }

    /** Desde una hoja del libro a otra. {@code @botones} y {@code @conjuros} son las que no van en el Cuaderno. */
    public static void ve(String clave) {
        if (clave.equals("@botones")) ribbon = Ribbon.PUEDO; else if (clave.equals("@conjuros")) ribbon = Ribbon.PAGINAS;
        else { com.codecinis.client.mas.Cuaderno.abre(clave, ""); ribbon = Ribbon.de(com.codecinis.client.mas.Cuaderno.grupo()); }
    }

    @Override
    public void removed() {
        com.codecinis.client.mas.Cuaderno.cierra();
        super.removed();
    }

    @Override
    protected void init() {
        // init() se repite al cambiar el tamaño de la ventana: solo suena y empieza a escribir la primera vez.
        if (openedAt < 0) {
            openedAt = Util.getMillis();
            // Lo del mundo pudo cambiar con el libro cerrado: se pregunta de nuevo.
            if (ribbon.cuaderno() && com.codecinis.client.mas.Cuaderno.mueble().isEmpty()) com.codecinis.client.mas.Cuaderno.grupo(ribbon.grupo);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.8F));
        }
        hold.release();
        ArcaneBridge.focus(this);
        controller = ArcaneBridge.controllerLive();
    }

    @Override
    public void tick() {
        if (++ticks % 10 == 0) {
            controller = ArcaneBridge.controllerLive();
        }
        if (!minecraft.isWindowActive()) {
            hold.release();
        }
        if (hold.tick()) {
            focused().ifPresent(page -> {
                if (!state().torn().get(page.index())) {
                    // El libro se cierra para que el conjuro salga hacia donde se mira.
                    onClose();
                    ClientBook.askAimed(minecraft.player, BookNetwork.Act.TEAR, page.index());
                } else if (hasMaterials()) {
                    BookNetwork.ask(BookNetwork.Act.RESTORE, page.index());
                    play(1.2F);
                }
            });
        }
    }

    private static BookState state() {
        return ClientBook.state();
    }

    private Optional<PageDef> focused() {
        int[] pages = pages();
        return ribbon != Ribbon.PAGINAS || pages.length == 0 ? Optional.empty() : Spells.page(pages[Math.min(focus, pages.length - 1)]);
    }

    /** Las páginas cosidas que el mod conoce, en orden. */
    private static int[] pages() {
        return state().pages().stream().filter(index -> Spells.page(index).isPresent()).toArray();
    }

    private boolean hasMaterials() {
        return minecraft.player.getAbilities().instabuild || minecraft.player.getInventory().countItem(Items.CHARCOAL) > 0
                && minecraft.player.getInventory().countItem(Items.INK_SAC) > 0;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        float zoom = zoom();
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2F, height / 2F, 0);
        graphics.pose().scale(zoom, zoom, 1);
        graphics.pose().translate(-width / 2F, -height / 2F, 0);
        int left = left();
        int top = top();
        for (Ribbon each : Ribbon.values()) {
            int x = ribbonX(each);
            boolean esta = each == ribbon; int alto = esta ? 20 : 16, w = ribbonWidth(each);
            graphics.fill(x, top - alto, x + w, top + 6, 0xFF000000 | mezcla(each.tela, esta ? 100 : 62));
            graphics.fill(x, top - alto, x + w, top - alto + 1, 0xFF000000 | mezcla(each.tela, esta ? 170 : 90)); graphics.fill(x, top - alto, x + 1, top + 6, 0xFF000000 | mezcla(each.tela, esta ? 135 : 78)); graphics.fill(x + w - 1, top - alto, x + w, top + 6, 0xFF000000 | mezcla(each.tela, 45));
        }
        graphics.blit(TEXTURE, left, top, 0, 0, WIDTH, HEIGHT, ATLAS, ATLAS);
        for (Ribbon each : Ribbon.values()) {
            boolean esta = each == ribbon; int x = ribbonX(each);
            graphics.renderItem(each.icono(), x + 3, top - (esta ? 18 : 15));
            if (esta) graphics.drawString(font, each.title(), x + 22, top - 13, PARCHMENT, false);
        }
        int first = left + PAGE_MARGIN;
        int second = left + WIDTH / 2 + PAGE_MARGIN;
        if (ribbon == Ribbon.PUEDO) {
            // Aquí hay más que decir: los márgenes son más angostos.
            Hoja.dibuja(graphics, font, left + PAGE_MARGIN - 6, left + WIDTH / 2 + PAGE_MARGIN - 12, top + PAGE_MARGIN - 4, PAGE_WIDTH + 14, top + HEIGHT - PAGE_MARGIN + 4);
        } else if (ribbon.cuaderno()) {
            com.codecinis.client.mas.Cuaderno.dibuja(graphics, font, left + PAGE_MARGIN - 4, left + WIDTH / 2 + PAGE_MARGIN - 12, top + PAGE_MARGIN - 4, PAGE_WIDTH + 14, HEIGHT - PAGE_MARGIN * 2 + 8, controller);
        } else if (ribbon == Ribbon.CONTRATAPA) {
            drawBack(graphics, first, second, top + PAGE_MARGIN);
        } else {
            drawNames(graphics, first, top + PAGE_MARGIN);
            focused().ifPresent(page -> drawPage(graphics, page, second, top + PAGE_MARGIN - 4));
        }
        graphics.pose().popPose();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /**
     * Con el texto «Televisor», el libro entero crece hasta llenar la pantalla. Así las letras se leen desde el sillón y
     * cada renglón conserva sus mismas palabras: nada se corta ni se reacomoda.
     */
    private float zoom() {
        if (!ClientPrefs.television()) {
            return 1;
        }
        float fit = Math.min((width - 8F) / WIDTH, (height - 46F) / HEIGHT);
        return Math.max(1, (float) Math.floor(fit * 8) / 8);
    }

    /** Los ajustes de la Contratapa, de arriba abajo. */
    private static final String[] BACK_ROWS = {"text", "fx", "bar.side", "bar.size", "talk", "xp", "linea", "pistas", "marca", "mundo", "version", "granos",
            "ui_barra", "ui_inventario", "ui_menu", "ui_particulas", "bloques", "recoge", "veta", "calidad", "luz", "dibujos", "vivo", "rostro"};
    /** El ultimo es de una sola clase: para las demas no existe. */
    private static int filas() { return com.codecinis.client.soberano.ConectaSoberano.mia() ? BACK_ROWS.length : BACK_ROWS.length - 1; }
    /** Los de la interfaz van en una segunda hoja: se pasa a ella bajando mas alla del ultimo. */
    private static final int BACK_FIRST = 12;
    /** Los primeros van en la página izquierda; los de la ayuda, en la derecha. */
    private static final int BACK_LEFT = 6;
    private static final String[] TALK = {"callado", "normal", "conversador"};
    /** Gólems de aldea y monstruos con su historia: ninguno, unos, otros o los dos. */
    private static final String[] MUNDO = {"no", "golems", "monstruos", "los_dos"};
    private static int mundo() { return (Interruptor.GOLEMS.guardado() ? 1 : 0) | (Interruptor.MONSTRUOS.guardado() ? 2 : 0); }
    private int backRow;

    /** La Contratapa: los ajustes del libro. Se elige uno hacia arriba o abajo y se cambia hacia los lados. */
    private void drawBack(GuiGraphics graphics, int first, int second, int y) {
        int from = backRow < BACK_FIRST ? 0 : BACK_FIRST;
        graphics.drawString(font, from == 0 ? "▼" : "▲", second + PAGE_WIDTH - 2, from == 0 ? top() + HEIGHT - PAGE_MARGIN - 8 : y, EMBER, false);
        for (int i = from; i < (from == 0 ? BACK_FIRST : filas()); i++) {
            boolean chosen = i == backRow;
            // Con seis ajustes van más juntos, para que todos quepan en la página.
            int x = i - from < BACK_LEFT ? first : second;
            int line = y + (i - from) % BACK_LEFT * (HEIGHT - PAGE_MARGIN * 2) / (BACK_LEFT + 1);
            graphics.drawString(font, Component.translatable("codecinis.back." + BACK_ROWS[i]), x, line, chosen ? EMBER : FADED, false);
            Component value = Component.translatable("codecinis.back." + BACK_ROWS[i] + "." + backValue(i));
            graphics.drawString(font, chosen ? Component.literal("◀ ").append(value).append(" ▶") : value, x, line + LINE_HEIGHT - 2,
                    INK, false);
        }
        boolean luego = backRow == 9 && Interruptor.espera();
        paragraph(graphics, luego ? Component.translatable("codecinis.back.mundo.luego")
                : Component.translatable("codecinis.back.hint", controller ? "✚ ▲▼" : "W S", controller ? "✚ ◀▶" : "A D"), second,
                y + (HEIGHT - PAGE_MARGIN * 2) / (BACK_LEFT + 1) * BACK_LEFT + 1, luego ? EMBER : FADED);
    }

    private static String backValue(int row) {
        return switch (row) {
            case 0 -> ClientPrefs.television() ? "tv" : "normal";
            case 1 -> ClientPrefs.calmFx() ? "calm" : "normal";
            case 2 -> ClientPrefs.barLeft() ? "left" : "right";
            case 3 -> ClientPrefs.barBig() ? "big" : "normal";
            case 4 -> TALK[Math.max(0, Math.min(TALK.length - 1, ClientVoice.talk()))];
            case 5 -> ClientPrefs.xpOwn() ? "class" : "normal";
            case 6 -> Ajustes.linea() ? "si" : "no";
            case 7 -> Ajustes.pistas() ? "si" : "no";
            case 12 -> com.codecinis.client.interfaz.Gustos.barra() ? "si" : "no";
            case 13 -> com.codecinis.client.interfaz.Gustos.inventario() ? "si" : "no";
            case 14 -> com.codecinis.client.interfaz.Gustos.menu() ? "si" : "no";
            case 15 -> com.codecinis.client.interfaz.Gustos.chispas() ? "si" : "no";
            case 16 -> com.codecinis.client.bloques.Gusto.BLOQUES.si() ? "si" : "no";
            case 17 -> com.codecinis.client.bloques.Gusto.RECOGE.si() ? "si" : "no";
            case 18 -> com.codecinis.client.bloques.Gusto.VETA.si() ? "si" : "no";
            case 19 -> com.codecinis.client.calidad.Calidad.actual().name().toLowerCase(java.util.Locale.ROOT);
            case 20 -> com.codecinis.client.luces.Luces.estado();
            case 21 -> com.codecinis.client.calidad.Dibujos.estado();
            case 22 -> com.codecinis.client.vivo.Vivo.estado();
            case 23 -> com.codecinis.soberano.Rostros.mio < 0 ? "suyo" : com.codecinis.soberano.Rostros.TODOS[com.codecinis.soberano.Rostros.mio];
            case 8 -> Ajustes.marca() ? "si" : "no";
            case 9 -> MUNDO[mundo()];
            case 11 -> com.codecinis.client.granos.Granos.cuantos().name().toLowerCase(java.util.Locale.ROOT);
            default -> "ver";
        };
    }

    /** Cambia el ajuste elegido de la Contratapa. Casi todos tienen dos valores; cuánto conversa el libro tiene tres. */
    private void toggleBack(int step) {
        if (ribbon.cuaderno() && com.codecinis.client.mas.Cuaderno.lado(step)) play(1.3F);
        if (ribbon != Ribbon.CONTRATAPA) {
            return;
        }
        switch (backRow) {
            case 4 -> {
                int talk = Math.max(0, Math.min(TALK.length - 1, ClientVoice.talk() + step));
                if (talk == ClientVoice.talk()) {
                    return;
                }
                // Se ve al instante; el servidor lo guarda y confirma.
                ClientVoice.setTalk(talk);
                BookNetwork.ask(BookNetwork.Act.TALK, talk);
            }
            case 0 -> {
                ClientPrefs.setTelevision(!ClientPrefs.television());
                BookLine.say(Component.translatable("codecinis.back.sample"));
            }
            case 1 -> ClientPrefs.setCalmFx(!ClientPrefs.calmFx());
            case 2 -> ClientPrefs.setBarLeft(!ClientPrefs.barLeft());
            case 3 -> ClientPrefs.setBarBig(!ClientPrefs.barBig());
            case 5 -> ClientPrefs.setXpOwn(!ClientPrefs.xpOwn());
            case 6 -> Ajustes.linea(!Ajustes.linea());
            case 7 -> {
                // Al volver a encenderlas salen todas de nuevo, también las que ya se sabían.
                if (Ajustes.pistas()) {
                    Ajustes.pistas(false);
                } else {
                    Ajustes.olvida();
                }
            }
            case 12 -> com.codecinis.client.interfaz.Gustos.barra(!com.codecinis.client.interfaz.Gustos.barra());
            case 13 -> com.codecinis.client.interfaz.Gustos.inventario(!com.codecinis.client.interfaz.Gustos.inventario());
            case 14 -> com.codecinis.client.interfaz.Gustos.menu(!com.codecinis.client.interfaz.Gustos.menu());
            case 16 -> com.codecinis.client.bloques.Gusto.BLOQUES.cambia();
            case 17 -> com.codecinis.client.bloques.Gusto.RECOGE.cambia();
            case 18 -> com.codecinis.client.bloques.Gusto.VETA.cambia();
            case 19 -> { var q = com.codecinis.client.calidad.Calidad.values(); com.codecinis.client.calidad.Calidad.pon(q[Math.floorMod(com.codecinis.client.calidad.Calidad.actual().ordinal() + (step < 0 ? -1 : 1), q.length)]); }
            case 20 -> com.codecinis.client.luces.Luces.cambia();
            case 21 -> com.codecinis.client.calidad.Dibujos.cambia();
            case 22 -> com.codecinis.client.bloques.Gusto.VIVO.cambia();
            case 23 -> { int n = com.codecinis.soberano.Rostros.TODOS.length + 1; com.codecinis.soberano.Rostros.mio = Math.floorMod(com.codecinis.soberano.Rostros.mio + 1 + Integer.signum(step), n) - 1; com.codecinis.hilo.Hilo.pide("rostro", "n", com.codecinis.soberano.Rostros.mio); }
            case 15 -> com.codecinis.client.interfaz.Gustos.chispas(!com.codecinis.client.interfaz.Gustos.chispas());
            case 8 -> Ajustes.marca(!Ajustes.marca());
            case 9 -> {
                // Gólems y monstruos: cuatro valores. Vale al abrir el juego de nuevo; hasta entonces se avisa abajo.
                int mundo = Math.max(0, Math.min(MUNDO.length - 1, mundo() + step));
                if (mundo == mundo()) {
                    return;
                }
                Interruptor.GOLEMS.pon((mundo & 1) != 0);
                Interruptor.MONSTRUOS.pon((mundo & 2) != 0);
            }
            case 11 -> com.codecinis.client.granos.Granos.siguiente();
            default -> minecraft.setScreen(new VentanaVersion(this, VentanaVersion.Vista.AJUSTES, ""));
        }
        play(1.1F);
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private int ribbonWidth(Ribbon each) {
        return each == ribbon ? font.width(each.title()) + 27 : 22;
    }

    /** Esa tela, mas clara o mas oscura. */
    private static int mezcla(int c, int por) { return Math.min(255, (c >> 16 & 255) * por / 100) << 16 | Math.min(255, (c >> 8 & 255) * por / 100) << 8 | Math.min(255, (c & 255) * por / 100); }

    private int ribbonX(Ribbon each) {
        int x = left() + 8;
        for (Ribbon before : Ribbon.values()) {
            if (before == each) {
                return x;
            }
            x += ribbonWidth(before) + 2;
        }
        return x;
    }

    private void drawNames(GuiGraphics graphics, int x, int y) {
        int[] pages = pages();
        focus = Math.max(0, Math.min(focus, pages.length - 1));
        int first = focus / NAMES_PER_PAGE * NAMES_PER_PAGE;
        for (int i = first; i < Math.min(pages.length, first + NAMES_PER_PAGE); i++) {
            int line = y + (i - first) * LINE_HEIGHT;
            boolean torn = state().torn().get(pages[i]);
            graphics.drawString(font, ClientBook.pageName(pages[i]), x + (i == focus ? 6 : 0), line, torn ? FADED : INK, false);
            if (i == focus) {
                graphics.fill(x, line + 1, x + 2, line + 7, 0xFF000000 | EMBER);
            }
        }
    }

    private void drawPage(GuiGraphics graphics, PageDef page, int x, int y) {
        String key = "codecinis.page." + page.id().getPath();
        boolean torn = state().torn().get(page.index());
        int ink = torn ? FADED : INK;
        Linea.dibujo(graphics, page.id().toString(), 0, x, y - 3, 1, !torn);
        graphics.drawString(font, Component.translatable(key), x + 16, y, torn ? FADED : EMBER, false);
        y = paragraph(graphics, Component.translatable(key + ".text"), x, y + LINE_HEIGHT + 2, ink);
        Component facing = Component.translatable(key + ".facing");
        if (!facing.getString().isEmpty()) {
            y = paragraph(graphics, facing, x, y + 4, ink);
        }
        // Lo que hace falta para que salga, con las mismas palabras que se ven al jugar.
        Fichas.Conjuro sheet = Fichas.conjuro(page.id().getPath());
        Fichas.Falta need = sheet == null || sheet.pide().isEmpty() ? null : Fichas.falta(sheet.pide());
        if (need != null) {
            y = paragraph(graphics, Component.literal(need.dice()), x, y + 4, torn ? FADED : EMBER);
        }
        int rest = Spells.descansa(page) / 20;
        paragraph(graphics, rest > 0 ? Component.translatable("codecinis.page.cost_rest", page.cost(), rest)
                : Component.translatable("codecinis.page.cost", page.cost()), x, y + 4, ink);
        int bottom = top() + HEIGHT - PAGE_MARGIN - 26;
        String button = controller ? "△" : "R";
        if (!torn) {
            paragraph(graphics, Component.translatable("codecinis.page.tear", button), x, bottom, INK);
        } else if (hasMaterials()) {
            paragraph(graphics, Component.translatable("codecinis.page.restore", button), x, bottom, INK);
        } else {
            paragraph(graphics, Component.translatable("codecinis.page.materials"), x, bottom, EMBER);
        }
        drawTear(graphics, torn, hold.progress());
    }

    private int paragraph(GuiGraphics graphics, Component text, int x, int y, int color) {
        for (FormattedCharSequence line : font.split(text, PAGE_WIDTH + 6)) {
            graphics.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    /** El borde roto junto al lomo: crece al arrancar y se cierra al restaurar. */
    private void drawTear(GuiGraphics graphics, boolean torn, float progress) {
        int length = Math.round((HEIGHT - 28) * (torn ? 1 - (hasMaterials() ? progress : 0) : progress));
        int x = left() + WIDTH / 2;
        for (int step = 0; step < length; step += 2) {
            int bite = 4 + Math.floorMod(step * step * 31 / 7, 7); // siempre el mismo borde, sin un patrón a la vista
            int y = top() + 14 + step;
            int bottom = top() + 14 + Math.min(step + 2, length);
            graphics.fill(x, y, x + bite, bottom, 0xFF2A1A12);
            graphics.fill(x + bite, y, x + bite + 2, bottom, 0xFF8A5A32);
        }
    }

    private void play(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch));
    }

    private void turnTo(Ribbon next) {
        if (next != ribbon) {
            ribbon = next;
            if (next.cuaderno()) com.codecinis.client.mas.Cuaderno.grupo(next.grupo);
            hold.release();
            play(1);
        }
    }

    private void turnRibbon(int step) {
        turnTo(Ribbon.values()[Math.floorMod(ribbon.ordinal() + step, Ribbon.values().length)]);
    }

    private void moveFocus(int step) {
        if (ribbon.cuaderno()) {
            if (com.codecinis.client.mas.Cuaderno.mueve(step)) play(1.4F);
            return;
        }
        if (ribbon == Ribbon.CONTRATAPA) {
            int next = Math.max(0, Math.min(filas() - 1, backRow + Integer.signum(step)));
            if (next != backRow) {
                backRow = next;
                play(1.4F);
            }
            return;
        }
        int next = Math.max(0, Math.min(pages().length - 1, focus + step));
        if (ribbon == Ribbon.PAGINAS && next != focus) {
            focus = next;
            hold.release();
            play(1.4F);
        }
    }

    @Override
    public void pressRole(String role) {
        switch (role) {
            case "abrir" -> onClose();
            case "volver" -> { if (ribbon.cuaderno() && com.codecinis.client.mas.Cuaderno.vuelve()) play(.9F); else onClose(); }
            case "cinta_anterior" -> turnRibbon(-1);
            case "cinta_siguiente" -> turnRibbon(1);
            case "arriba" -> moveFocus(-1);
            case "abajo" -> moveFocus(1);
            case "izquierda" -> toggleBack(-1);
            case "derecha" -> toggleBack(1);
            case "anterior" -> moveFocus(-NAMES_PER_PAGE);
            case "siguiente" -> moveFocus(NAMES_PER_PAGE);
            // El mando manda «aceptar» con la equis y «principal» con el triangulo: en el libro son lo mismo.
            case "principal", "aceptar" -> {
                if (ribbon.cuaderno()) {
                    if (com.codecinis.client.mas.Cuaderno.principal()) play(1.2F);
                } else if (ribbon == Ribbon.PAGINAS) {
                    hold.press();
                    heldByController = ArcaneBridge.fromController();
                }
            }
            // Solo para pruebas: el muestrario de libros. No está en la versión final.
            case "secundaria" -> {
                if (ribbon.cuaderno()) {
                    if (com.codecinis.client.mas.Cuaderno.segunda()) play(1.1F);
                } else if (SHOWCASE != null) {
                    minecraft.setScreen(SHOWCASE.get());
                }
            }
            default -> { }
        }
    }

    @Override
    public void releaseRole(String role) {
        if (role.equals("principal") || role.equals("aceptar")) {
            hold.release();
        }
    }

    /**
     * El mando soltó todo. Solo cancela lo que mantenía el mando: Arcane Controller avisa esto en cada tick mientras no
     * recibe datos, y si cancelara también el teclado, sin mando encendido no se podría arrancar ni restaurar una página.
     */
    @Override
    public void resetRoles() {
        if (heldByController) {
            hold.release();
        }
    }

    private static String roleOf(int keyCode) {
        return switch (keyCode) {
            case GLFW.GLFW_KEY_Q -> "cinta_anterior";
            case GLFW.GLFW_KEY_E -> "cinta_siguiente";
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba";
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo";
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda";
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha";
            case GLFW.GLFW_KEY_PAGE_UP -> "anterior";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "siguiente";
            case GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> "principal";
            case GLFW.GLFW_KEY_M -> "secundaria";
            // Como el circulo del mando: de un capitulo se vuelve a la lista, y de la lista se cierra.
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_BACKSPACE -> "volver";
            default -> "";
        };
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (BookClient.OPEN_BOOK.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        if (!roleOf(keyCode).isEmpty()) {
            pressRole(roleOf(keyCode));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        releaseRole(roleOf(keyCode));
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        turnRibbon(delta > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float zoom = zoom();
        mouseX = (mouseX - width / 2.0) / zoom + width / 2.0;
        mouseY = (mouseY - height / 2.0) / zoom + height / 2.0;
        for (Ribbon each : Ribbon.values()) {
            if (mouseX >= ribbonX(each) && mouseX < ribbonX(each) + ribbonWidth(each) && mouseY >= top() - 20 && mouseY < top() + 4) {
                turnTo(each);
                return true;
            }
        }
        if (ribbon.cuaderno()) {
            if (button == 1) { pressRole("volver"); return true; }
            if (com.codecinis.client.mas.Cuaderno.toca(mouseX, mouseY, left() + PAGE_MARGIN - 4, top() + PAGE_MARGIN - 4, PAGE_WIDTH + 14)) play(1.3F);
            return true;
        }
        int row = (int) Math.floor((mouseY - top() - PAGE_MARGIN) / LINE_HEIGHT);
        if (ribbon == Ribbon.PAGINAS && mouseX >= left() && mouseX < left() + WIDTH / 2.0 && row >= 0 && row < NAMES_PER_PAGE) {
            int target = focus / NAMES_PER_PAGE * NAMES_PER_PAGE + row;
            if (target < pages().length) {
                moveFocus(target - focus);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public Component getNarrationMessage() {
        return focused().map(page -> (Component) Component.translatable("codecinis.page." + page.id().getPath())).orElse(note);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
