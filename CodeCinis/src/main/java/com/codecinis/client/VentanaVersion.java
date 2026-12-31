package com.codecinis.client;

import com.codecinis.CodeCinis;
import com.codecinis.PuenteCargador;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

/**
 * El libro abierto en el menú: a la izquierda, qué pasa; a la derecha, qué se puede hacer. Con mando, teclado o ratón. Nada
 * se baja, se cambia ni se cierra sin que el jugador lo elija, salvo que haya pedido «Siempre».
 */
public final class VentanaVersion extends Screen implements ArcaneBridge.RoleScreen {
    public enum Vista { OFRECE, BAJANDO, LISTA, VOLVIO, SUELTO, DISTINTA, AJUSTES, CONFIRMA }

    private record Opcion(String texto, String debajo, Runnable hace) { }

    private static final ResourceLocation TEXTURA = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/gui/libro.png");
    private static final int ANCHO = 288, ALTO = 192, ATLAS = 512, HOJA = 112;
    private static final int TINTA = 0x3A2418, BRASA = 0xB5480F, TENUE = 0x5E4C2E, LETRA = 0xFFF4E4;
    /** Lo que se apriete justo al aparecer iba para el menú, no para esta ventana. */
    private static final int SORDA_MS = 350;

    private final Screen antes;
    private final String otra;
    private final long nacio = Util.getMillis();
    private Vista vista;
    private Map<String, String> e = Map.of();
    private List<Opcion> opciones = List.of();
    private int elegida, tic;
    private boolean mando, buscando;

    public VentanaVersion(Screen antes, Vista vista, String otra) {
        super(Component.literal("Versión de Code Cinis"));
        this.antes = antes;
        this.vista = vista;
        this.otra = otra;
        refresca();
    }

    @Override
    protected void init() {
        ArcaneBridge.focus(this);
        mando = ArcaneBridge.controllerLive();
    }

    private String v(String k) { return e.getOrDefault(k, ""); }
    private boolean si(String k) { return "si".equals(e.get(k)); }
    private boolean enMenu() { return minecraft == null || minecraft.level == null; }

    @Override
    public void tick() {
        if (++tic % 10 == 0) mando = ArcaneBridge.controllerLive();
        if (tic % 2 == 0) refresca();
    }

    private void refresca() {
        e = PuenteCargador.pide("estado");
        String fase = v("fase");
        if (vista == Vista.OFRECE && fase.equals("bajando")) va(Vista.BAJANDO);
        if (vista == Vista.BAJANDO && fase.equals("lista")) { AvisoVersion.yaVioLista(); va(Vista.LISTA); suena(1.2F); }
        if (vista == Vista.BAJANDO && fase.equals("fallo")) va(Vista.OFRECE);
        if (buscando && !fase.equals("buscando")) {
            buscando = false;
            if (fase.equals("hay")) { AvisoVersion.yaVioHay(); va(Vista.OFRECE); }
        }
        opciones = lista();
        elegida = Math.max(0, Math.min(elegida, opciones.size() - 1));
    }

    private void va(Vista n) {
        vista = n;
        elegida = 0;
    }

    private void pide(String q, String... mas) {
        e = PuenteCargador.pide(q, mas);
        opciones = lista();
    }

    private List<Opcion> lista() {
        List<Opcion> l = new ArrayList<>();
        switch (vista) {
            case OFRECE -> {
                Runnable baja = () -> { pide("baja"); va(Vista.BAJANDO); };
                l.add(new Opcion(v("fase").equals("fallo") ? "Reintentar" : "Actualizar", "Baja " + mide(v("tamano")), baja));
                if (v("canal").equals("pruebas") && !si("siempre")) l.add(new Opcion("Siempre", "Bajar sola cada versión", () -> { pide("siempre", "valor", "si"); baja.run(); }));
                l.add(new Opcion("Ahora no", "Te aviso mañana", () -> { pide("ahora_no"); onClose(); }));
            }
            case BAJANDO -> l.add(new Opcion("Seguir jugando", "Sigue bajando sola", this::onClose));
            case LISTA -> {
                if (enMenu()) l.add(new Opcion("Cerrar para usarla", "Cierra el juego", () -> minecraft.stop()));
                l.add(new Opcion("Seguir jugando", "Entra la próxima vez", this::onClose));
            }
            case VOLVIO -> l.add(new Opcion("Entendido", "", () -> { pide("visto"); onClose(); }));
            case SUELTO -> {
                l.add(new Opcion("Abrir la carpeta", "Se abre «mods»", () -> Util.getPlatform().openFile(FMLPaths.MODSDIR.get().toFile())));
                l.add(new Opcion("Ahora no", "", this::onClose));
            }
            case DISTINTA -> {
                if (mayor(otra, AvisoVersion.version())) l.add(new Opcion("Buscar la nueva", buscando ? "Buscando…" : v("fase").equals("sin_red") ? "Sin conexión" : v("fase").equals("al_dia") ? "Todavía no está" : "La misma para los dos", this::busca));
                l.add(new Opcion("Entendido", "", this::onClose));
            }
            case AJUSTES -> {
                if (PuenteCargador.hay()) {
                    boolean baja = v("fase").equals("bajando");
                    if (v("fase").equals("hay")) l.add(new Opcion("Ver la " + v("version"), "Hay una nueva", () -> { AvisoVersion.yaVioHay(); va(Vista.OFRECE); }));
                    else l.add(new Opcion("Buscar ahora", baja ? "Bajando…" : buscando ? "Buscando…" : switch (v("fase")) { case "al_dia" -> "Estás al día"; case "sin_red" -> "Sin conexión"; default -> ""; }, () -> { if (!baja) busca(); }));
                    if (!v("anterior").isEmpty() && v("siguiente").isEmpty() && !baja) l.add(new Opcion("Volver a la " + v("anterior"), "Entra al abrir otra vez", () -> va(Vista.CONFIRMA)));
                    l.add(new Opcion("Avisar: " + (si("avisa") ? "sí" : "no"), "Cuando haya una nueva", () -> pide("avisa", "valor", si("avisa") ? "no" : "si")));
                    l.add(new Opcion("Bajar sola: " + (si("siempre") ? "sí" : "no"), "Al abrir el juego", () -> pide("siempre", "valor", si("siempre") ? "no" : "si")));
                }
                l.add(new Opcion("Cerrar", "", this::onClose));
            }
            case CONFIRMA -> {
                l.add(new Opcion("No, me quedo", "", () -> va(Vista.AJUSTES)));
                l.add(new Opcion("Sí, volver", "Entra al abrir otra vez", () -> { pide("vuelve"); va(e.containsKey("error") ? Vista.AJUSTES : Vista.LISTA); }));
            }
        }
        return l;
    }

    private void busca() {
        buscando = true;
        pide("busca", "a_mano", "si");
    }

    /** Lo de la izquierda: un título, una versión grande si hace falta y frases cortas. */
    private String titulo() {
        return switch (vista) {
            case OFRECE -> v("fase").equals("fallo") ? "No se pudo bajar" : "Versión nueva";
            case BAJANDO -> "Bajando";
            case LISTA -> "Lista";
            case VOLVIO -> "Volví a la que servía";
            case SUELTO -> "Sobra un archivo";
            case DISTINTA -> "Versiones distintas";
            case AJUSTES -> "Tu versión";
            case CONFIRMA -> "¿Volver a la " + v("anterior") + "?";
        };
    }

    private String numero() {
        return switch (vista) {
            case OFRECE, BAJANDO -> v("version");
            case LISTA -> v("siguiente");
            case CONFIRMA, SUELTO -> "";
            default -> AvisoVersion.version();
        };
    }

    private List<String> frases() {
        List<String> l = new ArrayList<>();
        switch (vista) {
            case OFRECE, BAJANDO -> {
                if (vista == Vista.OFRECE && v("fase").equals("fallo")) l.add(v("motivo").equals("espacio") ? "Falta espacio en el disco. Sigues con la " + v("activa") + "." : "Se cortó o llegó dañada. No cambió nada: sigues con la " + v("activa") + ".");
                else for (int i = 1; i <= 3; i++) if (!v("nota." + i).isEmpty()) l.add("· " + v("nota." + i));
                if (vista == Vista.OFRECE && l.size() < 3) l.add("Tienes la " + v("activa") + ".");
            }
            case LISTA -> { l.add("Entra sola cuando abras el juego otra vez."); l.add("Ahora sigues con la " + v("activa") + "."); }
            case VOLVIO -> {
                String[] a = (v("aviso") + ":").split(":", -1);
                l.add(a[0].equals("volvio") ? "La " + a[1] + " se cayó dos veces antes del menú." : "La " + a[1] + " estaba dañada.");
                l.add("Tus mundos no se tocaron.");
            }
            case SUELTO -> {
                l.add("En la carpeta «mods» queda «" + v("suelto") + "».");
                l.add("Cierra el juego y bórralo: Code Cinis ya no va ahí.");
                l.add(si("suelto.manda") ? "Mientras esté, no se actualiza." : "Ahora usas la " + AvisoVersion.version() + ".");
            }
            case DISTINTA -> {
                l.add("Tú tienes la " + AvisoVersion.version() + ". Esa partida usa la " + otra + ".");
                l.add(mayor(otra, AvisoVersion.version()) ? "Actualiza y queden en la misma." : "Pide a quien abrió la partida que actualice: el número está arriba a la derecha del menú.");
            }
            case AJUSTES -> {
                if (!PuenteCargador.hay()) l.add("Está puesta a mano: se cambia a mano.");
                else {
                    if (v("canal").equals("pruebas")) l.add("Canal de pruebas.");
                    if (!v("siguiente").isEmpty()) l.add("La " + v("siguiente") + " está lista: entra al abrir otra vez.");
                    else if (si("suelto.manda")) l.add("Viene de «mods». Mientras esté ahí, no se actualiza.");
                    if (!v("anterior").isEmpty()) l.add("Guardada: la " + v("anterior") + ".");
                }
            }
            case CONFIRMA -> { l.add("Lo que ganaste con la " + v("activa") + " podría no verse en la " + v("anterior") + "."); l.add("La " + v("activa") + " queda guardada."); }
        }
        return l;
    }

    private static boolean mayor(String a, String b) {
        try {
            return new org.apache.maven.artifact.versioning.DefaultArtifactVersion(a).compareTo(new org.apache.maven.artifact.versioning.DefaultArtifactVersion(b)) > 0;
        } catch (RuntimeException x) {
            return false;
        }
    }

    private static String mide(String bytes) {
        long b = bytes.isEmpty() ? 0 : Long.parseLong(bytes);
        return b < 1 << 20 ? Math.max(1, b >> 10) + " KB" : String.format(Locale.ROOT, "%.1f MB", b / 1048576F).replace('.', ',');
    }

    // --- Dibujo ---

    private float escala() {
        if (!ClientPrefs.television()) return 1;
        return Math.max(1, (float) Math.floor(Math.min((width - 8F) / ANCHO, (height - 12F) / ALTO) * 8) / 8);
    }

    private int izquierda() { return (width - ANCHO) / 2; }
    private int arriba() { return (height - ALTO) / 2; }
    private int altoOpcion() { return opciones.size() > 4 ? 25 : 28; }
    private int primera() { return arriba() + (vista == Vista.BAJANDO ? 62 : 20); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g);
        float z = escala();
        g.pose().pushPose();
        g.pose().translate(width / 2F, height / 2F, 0);
        g.pose().scale(z, z, 1);
        g.pose().translate(-width / 2F, -height / 2F, 0);
        int x = izquierda() + 19, y = arriba() + 20, d = izquierda() + ANCHO / 2 + 14;
        g.blit(TEXTURA, izquierda(), arriba(), 0, 0, ANCHO, ALTO, ATLAS, ATLAS);
        g.drawString(font, titulo(), x, y, BRASA, false);
        g.fill(x, y + 10, x + HOJA, y + 11, 0x60B5480F);
        y += 16;
        if (!numero().isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(2, 2, 1);
            g.drawString(font, numero(), 0, 0, TINTA, false);
            g.pose().popPose();
            y += 23;
        }
        frases(g, x, y, arriba() + ALTO - 20 - y);
        if (vista == Vista.BAJANDO) barra(g, d, arriba() + 24);
        for (int i = 0; i < opciones.size(); i++) {
            Opcion o = opciones.get(i);
            int h = altoOpcion(), oy = primera() + i * h;
            boolean suya = i == elegida;
            g.fill(d, oy, d + HOJA, oy + h - 3, suya ? 0xFFB5480F : 0x22704A20);
            if (suya) g.fill(d, oy, d + 2, oy + h - 3, 0xFFFFB45A);
            g.drawString(font, o.texto, d + 7, oy + (o.debajo.isEmpty() ? (h - 11) / 2 : 2), suya ? LETRA : TINTA, false);
            if (!o.debajo.isEmpty()) chica(g, o.debajo, d + 7, oy + h - 12, suya ? 0xFFE3C4 : TENUE);
        }
        chica(g, mando ? "✚ elige   ✕ acepta" : "Flechas: elige   Intro: acepta", d, arriba() + ALTO - 24, TENUE);
        g.pose().popPose();
    }

    /** Las frases a tamaño normal; si no caben, un poco más chicas antes que cortarse. */
    private void frases(GuiGraphics g, int x, int y, int alto) {
        float mide = 1;
        while (mide > .7F && altoDe((int) (HOJA / mide)) * mide > alto) mide -= .1F;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(mide, mide, 1);
        int en = 0;
        for (String s : frases()) {
            for (FormattedCharSequence r : font.split(FormattedText.of(s), (int) (HOJA / mide))) {
                g.drawString(font, r, 0, en, TINTA, false);
                en += 10;
            }
            en += 4;
        }
        g.pose().popPose();
    }

    private int altoDe(int ancho) {
        int n = 0;
        for (String s : frases()) n += font.split(FormattedText.of(s), ancho).size() * 10 + 4;
        return n;
    }

    private void chica(GuiGraphics g, String s, int x, int y, int color) {
        float m = Math.min(.8F, (HOJA - 8F) / Math.max(1, font.width(s)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(m, m, 1);
        g.drawString(font, s, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Lo que de verdad ha llegado, no una animación. */
    private void barra(GuiGraphics g, int x, int y) {
        long van = numeroDe("bajados"), son = Math.max(1, numeroDe("total"));
        g.fill(x, y, x + HOJA, y + 10, 0xFF3A2418);
        g.fill(x + 1, y + 1, x + 1 + (int) ((HOJA - 2) * Math.min(son, van) / son), y + 9, 0xFFE0701C);
        g.drawString(font, van * 100 / son + " %", x, y + 14, TINTA, false);
        chica(g, mide(v("bajados")) + " de " + mide(v("total")), x + 34, y + 16, TENUE);
    }

    private long numeroDe(String k) { return v(k).isEmpty() ? 0 : Long.parseLong(v(k)); }

    // --- Botones ---

    private void suena(float tono) { if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, tono)); }

    private void mueve(int paso) {
        int n = Math.max(0, Math.min(opciones.size() - 1, elegida + paso));
        if (n != elegida) suena(1.5F);
        elegida = n;
    }

    private void acepta() {
        if (Util.getMillis() - nacio < SORDA_MS || opciones.isEmpty()) return;
        suena(1);
        opciones.get(elegida).hace.run();
        refresca();
    }

    @Override
    public void pressRole(String papel) {
        switch (papel) {
            case "arriba", "izquierda" -> mueve(-1);
            case "abajo", "derecha" -> mueve(1);
            case "aceptar", "principal" -> acepta();
            case "volver", "abrir" -> { if (Util.getMillis() - nacio >= SORDA_MS) atras(); }
            default -> { }
        }
    }

    private void atras() {
        if (vista == Vista.CONFIRMA) va(Vista.AJUSTES);
        else onClose();
    }

    @Override
    public boolean keyPressed(int tecla, int codigo, int modos) {
        switch (tecla) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> mueve(-1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> mueve(1);
            case GLFW.GLFW_KEY_TAB -> mueve(hasShiftDown() ? -1 : 1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> acepta();
            case GLFW.GLFW_KEY_ESCAPE -> atras();
            default -> { return super.keyPressed(tecla, codigo, modos); }
        }
        return true;
    }

    private int bajo(double mx, double my) {
        float z = escala();
        double x = (mx - width / 2F) / z + width / 2F, y = (my - height / 2F) / z + height / 2F;
        int d = izquierda() + ANCHO / 2 + 14, i = (int) Math.floor((y - primera()) / altoOpcion());
        return x >= d && x <= d + HOJA && i >= 0 && i < opciones.size() ? i : -1;
    }

    @Override
    public void mouseMoved(double mx, double my) {
        int i = bajo(mx, my);
        if (i >= 0) elegida = i;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        int i = bajo(mx, my);
        if (i < 0 || boton != 0) return super.mouseClicked(mx, my, boton);
        elegida = i;
        acepta();
        return true;
    }

    @Override
    public Component getNarrationMessage() {
        return Component.literal(titulo() + ". " + numero() + ". " + String.join(" ", frases()) + (opciones.isEmpty() ? "" : " " + opciones.get(elegida).texto));
    }

    @Override
    public void onClose() { minecraft.setScreen(antes); }

    @Override
    public boolean isPauseScreen() { return true; }
}
