package com.codecinis.client.duelo;

import com.codecinis.CodeCinis;
import com.codecinis.client.ArcaneBridge;
import com.codecinis.core.duelo.*;
import com.codecinis.core.duelo.Contienda.*;
import com.codecinis.hilo.Hilo;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import org.lwjgl.glfw.GLFW;

/** El duelo de invocadores, visto por quien juega. Contra el libro o contra otra persona es la misma pantalla: solo cambia quien juzga. */
public final class PantallaContienda extends Screen implements ArcaneBridge.RoleScreen {
    /** Quien decide: aqui mismo contra el libro, o el servidor entre dos. */
    interface Juez { void juega(Accion a); default void pasa() { } void rinde(); default void sale(boolean gana) { } default void cierra() { } default boolean pausa() { return false; } }
    private static final ResourceLocation NAIPES = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/duelo/naipes.png"), TINTAS = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/duelo/tinta.png");
    private static final List<String> ORDEN = List.of("marco", "dorso", "sobre", "hongo", "cuervo", "sota", "grabadora", "lobo", "arana", "caballero", "golem", "comodin", "buho", "tortuga", "zorro", "abeja", "serpiente", "ciervo", "virtud", "vigilia", "alquimia", "naturaleza", "temple", "sombras", "corrupcion", "oficio", "caminante", "mano", "guardiana", "huerta", "baluarte", "maestro", "compadres", "carreta", "bestia", "farol", "molino", "balanza", "volteado", "cosecha", "aguas", "trato", "torre", "estrella", "luna", "sol", "campana", "arbol", "pradera", "desierto", "lava", "nieve", "cueva", "aldea", "juramento", "deuda", "silencio", "espada", "escudo");
    private enum Foco { MANO, CAMPO, BLANCO, CONTESTA }

    final Arena a; private final Juez juez; private final int yo; private final String otro; private Contienda d; private Foco foco = Foco.MANO; private int cual, campo, edad, desdeFin, avisoRinde; private List<Accion> blancos = List.of(); private int blanco; private String dice = ""; private int diceEdad = 99; private long tic; private boolean cerrada; private float sube, baja, bajaAntes; private int decide = -1, une = -1; private final Map<String, Figuras.Cuerpo> cuerpos = new HashMap<>();

    private PantallaContienda(int yo, String otro, AbstractClientPlayer rival, java.util.function.Function<PantallaContienda, Juez> j, List<Suceso> l) { super(Component.translatable("codecinis.contienda")); this.yo = yo; this.otro = otro; a = new Arena(yo); a.rival = rival; juez = j.apply(this); recibe(l); a.foto = l.isEmpty() ? null : l.get(0).foto(); }

    /** Contra el libro. Corre entero en este juego. */
    public static void contraElLibro(List<String> mio, String rival, int nivel) {
        Contienda real = Contienda.nueva(mio, Naipes.MAZOS.get(rival).cartas(), System.nanoTime() >>> 5);
        Minecraft.getInstance().setScreen(new PantallaContienda(0, Naipes.MAZOS.get(rival).nombre(), null, p -> new Juez() {
            private int piensa;
            @Override public void juega(Accion x) { p.recibe(real.haz(0, x)); piensa = 0; }
            @Override public void pasa() { if (real.fin != null || !p.a.quieta() || (real.espera != null ? real.espera.quien : real.toca) != 1) { piensa = 0; return; } if (++piensa < (p.a.prisa ? 3 : 11)) return; piensa = 0; Accion x = real.piensa(1, nivel); if (x != null) p.recibe(real.haz(1, x)); }
            @Override public void rinde() { p.recibe(real.rinde(0)); } @Override public boolean pausa() { return true; }
            @Override public void sale(boolean gana) { CompoundTag t = new CompoundTag(); t.putString("hace", "fin"); t.putBoolean("gana", gana); Hilo.pide("cartas", t); }
        }, real.empieza()));
    }
    /** Lo que manda el servidor cuando son dos. */
    public static void deDos(CompoundTag t) {
        Minecraft mc = Minecraft.getInstance(); List<Suceso> l = t.contains("b") ? Contienda.escucha(t.getByteArray("b")) : List.of();
        switch (t.getString("que")) {
            case "empieza" -> { /* al reconectar llega otra vez: cerrar la anterior no es rendirse */ if (mc.screen instanceof PantallaContienda p) { p.cerrada = true; p.a.cierra(); } mc.setScreen(new PantallaContienda(t.getInt("yo"), t.getString("nombre"), mc.level != null && mc.level.getEntity(t.getInt("ser")) instanceof AbstractClientPlayer q ? q : null, p -> new Juez() {
                @Override public void juega(Accion x) { CompoundTag q = new CompoundTag(); q.putString("hace", "juega"); try { var b = new java.io.ByteArrayOutputStream(); Contienda.accion(new java.io.DataOutputStream(b), x); q.putByteArray("b", b.toByteArray()); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } Hilo.pide("contienda", q); }
                @Override public void rinde() { CompoundTag q = new CompoundTag(); q.putString("hace", "rinde"); Hilo.pide("contienda", q); }
                @Override public void cierra() { CompoundTag q = new CompoundTag(); q.putString("hace", "sale"); Hilo.pide("contienda", q); }
            }, l)); }
            case "sigue" -> { if (mc.screen instanceof PantallaContienda p) p.recibe(l); }
            case "espera" -> { if (mc.screen instanceof PantallaContienda p) p.di(I18n.get("codecinis.contienda.volvera", p.otro)); }
            case "cierra" -> { if (mc.screen instanceof PantallaContienda p) { p.d = null; mc.setScreen(null); } if (mc.player != null) mc.player.displayClientMessage(Component.translatable("codecinis.contienda." + t.getString("por"), t.getString("nombre")), true); }
            default -> { }
        }
    }
    private void recibe(List<Suceso> l) { if (l.isEmpty()) return; d = l.get(l.size() - 1).foto(); a.recibe(l); foco = Foco.MANO; blancos = List.of(); }

    @Override protected void init() { com.codecinis.client.BookScreen.enfoca(this); }
    @Override public boolean isPauseScreen() { return juez != null && juez.pausa(); }
    @Override public void removed() { if (!cerrada && minecraft.getConnection() == null) { cerrada = true; a.cierra(); } if (!cerrada) { cerrada = true; if (d != null && d.fin == null) juez.rinde(); else juez.cierra(); a.cierra(); } }
    @Override public void tick() {
        edad++; diceEdad++; bajaAntes = baja; baja += ((toca() ? 0 : 1) - baja) * .25F; if (avisoRinde > 0) avisoRinde--; tic = System.nanoTime(); a.pasa(); juez.pasa(); if (Arena.VIVA != a) { minecraft.setScreen(null); return; }
        if (a.fin != null && a.quieta()) { if (++desdeFin == 1) juez.sale(a.fin == yo); return; }
        if (toca()) { if (d.espera != null) { if (foco != Foco.CONTESTA) { foco = Foco.CONTESTA; blancos = d.puede(yo); blanco = 0; } } else if (d.puede(yo).size() == 1 && d.combate) hazlo(d.puede(yo).get(0)); } cual = Mth.clamp(cual, 0, Math.max(0, mano().size() - 1)); marca();
    }
    private boolean toca() { return d != null && d.fin == null && a.quieta() && a.entra > 60 && (d.espera != null ? d.espera.quien : d.toca) == yo; }
    private List<Carta> mano() { return a.foto == null ? List.of() : a.foto.j[yo].mano; }
    private void suena(SoundEvent e, float t) { Arena.suena(e, .7F, t); }
    private void di(String s) { dice = s; diceEdad = 0; }
    private static String t(String c, Object... q) { return I18n.get("codecinis.contienda." + c, q); }

    // ------------------------------------------------------------------ elegir

    private void marca() {
        a.marcaP = a.marcaZ = -1; a.puede.clear(); if (!toca()) return; if (foco == Foco.CAMPO) { a.marcaP = yo; a.marcaZ = campo; } if (foco == Foco.BLANCO && blanco < blancos.size()) { for (Accion x : blancos) if (x.a() >= 0) a.puede.add(x.lado() * 3 + x.a()); Accion x = blancos.get(blanco); a.marcaP = x.lado(); a.marcaZ = x.a(); }
        if (foco == Foco.MANO && d.combate) for (int i = 0; i < 3; i++) if (d.ataca(yo, i)) a.puede.add(yo * 3 + i); if (foco == Foco.CONTESTA && d.espera != null && d.espera.por.a() >= 0) { a.marcaP = d.espera.por.lado(); a.marcaZ = d.espera.por.a(); }
    }
    private void hazlo(Accion x) { foco = Foco.MANO; blancos = List.of(); juez.juega(x); }
    private void elige() {
        if (a.fin != null) { if (desdeFin > 12) sale(); return; } if (!toca()) { a.prisa = true; return; }
        switch (foco) {
            case CONTESTA -> hazlo(blancos.get(blanco)); case BLANCO -> { Accion x = blancos.get(blanco); /* unir es siempre una eleccion: se confirma */ if (x.que() == Que.FUNDE && une != x.a()) { une = x.a(); suena(SoundEvents.BOOK_PAGE_TURN, 1.2F); di(t("une.seguro", Naipes.TODAS.get(d.j[yo].zona[x.a()].f).nombre())); return; } une = -1; suena(SoundEvents.UI_BUTTON_CLICK.value(), 1.3F); hazlo(x); }
            case CAMPO -> { if (d.j[yo].zona[campo] == null) return; if (d.combate) apunta(campo); else { Accion x = de(Que.POSTURA, campo); if (x != null) { hazlo(x); foco = Foco.CAMPO; } else no("nogira"); } }
            case MANO -> { if (d.combate) { for (int i = 0; i < 3; i++) if (d.ataca(yo, i)) { campo = i; foco = Foco.CAMPO; return; } return; } if (cual >= mano().size()) return; Carta k = mano().get(cual); List<Accion> l = new ArrayList<>(); for (Accion x : d.puede(yo)) if (x.carta() == k.id && !x.guardia()) l.add(x); if (l.isEmpty()) { porque(k); return; } if (l.size() == 1 && l.get(0).a() < 0) { hazlo(l.get(0)); return; } /* primero los lugares libres; unir va al final */ l.sort(Comparator.comparing(x -> x.que() == Que.FUNDE)); une = -1; blancos = l; blanco = 0; foco = Foco.BLANCO; suena(SoundEvents.BOOK_PAGE_TURN, 1.6F); }
        }
    }
    /** Cuadrado: en guardia al poner, u ofrecerla si ya esta en la arena. */
    private void otra() {
        if (!toca()) return; if (foco == Foco.BLANCO) { Accion x = blancos.get(blanco); if (x.que() == Que.INVOCA) hazlo(new Accion(Que.INVOCA, x.carta(), x.de(), x.lado(), x.a(), true)); return; }
        if (foco == Foco.CAMPO && !d.combate) { Accion x = de(Que.OFRENDA, campo); if (x == null) { no("noofrece"); return; } if (decide != campo) { decide = campo; di(t("seguro")); return; } decide = -1; hazlo(x); }
    }
    private Accion de(Que q, int z) { for (Accion x : d.puede(yo)) if (x.que() == q && x.de() == z) return x; return null; }
    private void apunta(int z) { List<Accion> l = new ArrayList<>(); for (Accion x : d.puede(yo)) if (x.que() == Que.ATACA && x.de() == z) l.add(x); if (l.isEmpty()) { no(d.j[yo].zona[z].guardia ? "enguardia" : "noataca"); return; } if (l.size() == 1) { hazlo(l.get(0)); return; } blancos = l; blanco = 0; foco = Foco.BLANCO; }
    private void porque(Carta k) { Lado q = d.j[yo]; int c = d.costo(yo, k); if (c > q.brasa) no("brasa", c); else if (k.es(Naipes.Tipo.CRIATURA)) no(q.fundio ? "yaunio" : "llena"); else if (k.es(Naipes.Tipo.PACTO)) no("dospactos"); else if (k.es(Naipes.Tipo.SUELO)) no("yaesta"); else no("sinblanco"); }
    private void no(String c, Object... q) { suena(SoundEvents.DISPENSER_FAIL, 1.1F); di(t(c, q)); }
    private void siguiente() {
        if (a.fin != null) { sale(); return; } if (!toca()) { a.prisa = true; return; } if (foco == Foco.CONTESTA) { hazlo(new Accion(Que.PASA, 0, -1, 0, -1, false)); return; }
        for (Accion x : d.puede(yo)) if (x.que() == Que.COMBATE) { hazlo(x); return; } for (Accion x : d.puede(yo)) if (x.que() == Que.TERMINA) { hazlo(x); return; }
    }
    private void vuelve() { if (a.fin != null) { sale(); return; } if (foco == Foco.CONTESTA && toca()) { hazlo(new Accion(Que.PASA, 0, -1, 0, -1, false)); return; } decide = une = -1; if (foco == Foco.BLANCO || foco == Foco.CAMPO) { foco = Foco.MANO; blancos = List.of(); return; } if (avisoRinde > 62) return; if (avisoRinde > 0) { avisoRinde = 0; if (d.fin == null) juez.rinde(); return; } avisoRinde = 70; di(t("rinde")); }
    private void sale() { cerrada = true; juez.cierra(); a.cierra(); if (juez.pausa()) com.codecinis.client.BookScreen.capitulo("mazo", ""); else minecraft.setScreen(null); }
    private void corre(int s) {
        if (a.fin != null) return; decide = une = -1; switch (foco) { case BLANCO, CONTESTA -> { if (!blancos.isEmpty()) blanco = Math.floorMod(blanco + s, blancos.size()); } case CAMPO -> { for (int i = 0; i < 3; i++) { campo = Math.floorMod(campo + s, 3); if (d.j[yo].zona[campo] != null) break; } } default -> { int n = mano().size(); if (n > 0) cual = Math.floorMod(cual + s, n); sube = 0; } } suena(SoundEvents.BOOK_PAGE_TURN, 1.7F);
    }
    private void sube(boolean si) { if (!toca() || foco == Foco.BLANCO || foco == Foco.CONTESTA) return; if (si && foco == Foco.MANO) { for (int i = 0; i < 3; i++) { int q = (campo + i) % 3; if (d.j[yo].zona[q] != null) { campo = q; foco = Foco.CAMPO; suena(SoundEvents.BOOK_PAGE_TURN, 1.4F); return; } } } else if (!si && foco == Foco.CAMPO) foco = Foco.MANO; }

    @Override public void pressRole(String r) { if (!r.equals("volver") && !r.equals("abrir")) avisoRinde = 0; switch (r) { case "izquierda" -> corre(-1); case "derecha" -> corre(1); case "arriba" -> sube(true); case "abajo" -> sube(false); case "aceptar" -> elige(); case "secundaria", "principal" -> otra(); case "cinta_siguiente", "siguiente" -> siguiente(); case "volver", "abrir" -> vuelve(); default -> { } } }
    @Override public void releaseRole(String r) { if (r.equals("aceptar") || r.equals("cinta_siguiente") || r.equals("siguiente")) a.prisa = false; }
    private static String rol(int k) { return switch (k) { case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda"; case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha"; case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba"; case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo"; case GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> "aceptar"; case GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_Q -> "secundaria"; case GLFW.GLFW_KEY_E, GLFW.GLFW_KEY_TAB -> "cinta_siguiente"; case GLFW.GLFW_KEY_ESCAPE -> "volver"; default -> ""; }; }
    @Override public boolean keyPressed(int k, int c, int m) { String r = rol(k); if (r.isEmpty()) return super.keyPressed(k, c, m); pressRole(r); return true; }
    @Override public boolean keyReleased(int k, int c, int m) { releaseRole(rol(k)); return true; }
    @Override public boolean mouseReleased(double x, double y, int b) { a.prisa = false; return true; }
    @Override public boolean mouseClicked(double x, double y, int b) {
        if (a.fin != null || !toca()) { elige(); return true; } if (x > width - 92 && y > height - 26) { siguiente(); return true; }
        if (foco == Foco.CONTESTA) { for (int i = 0; i < blancos.size(); i++) if (y >= height / 2 - 12 + i * 16 && y < height / 2 + 4 + i * 16 && Math.abs(x - width / 2.0) < 90) { blanco = i; elige(); } return true; }
        for (int p = 0; p < 2; p++) for (int i = 0; i < 3; i++) { float[] q = a.punto(a.x(i), .6F, a.z(p)); if (q == null || Math.abs(q[0] - x) > 34 || Math.abs(q[1] - y) > 30 || y > height - 60) continue; if (foco == Foco.BLANCO) { for (int k = 0; k < blancos.size(); k++) if (blancos.get(k).lado() == p && blancos.get(k).a() == i) { blanco = k; if (b == 1) otra(); else elige(); return true; } } else if (p == yo && d.j[yo].zona[i] != null) { campo = i; foco = Foco.CAMPO; if (b == 1) otra(); else elige(); return true; } }
        if (foco == Foco.BLANCO) { for (int k = 0; k < blancos.size(); k++) if (blancos.get(k).a() < 0 && y < height / 3.0) { blanco = k; elige(); return true; } vuelve(); return true; }
        int n = mano().size(); for (int i = n - 1; i >= 0; i--) { int hx = manoX(i, n); if (x >= hx && x < hx + W && y > height - H - 16) { if (cual == i) elige(); else { cual = i; foco = Foco.MANO; sube = 0; } return true; } } return true;
    }

    // ------------------------------------------------------------------ dibujar

    private static final int W = 48, H = 66; private int paso(int n) { return Math.min(W + 3, (width - 210) / Math.max(1, n)); } private int manoX(int i, int n) { int p = paso(n); return width / 2 - (p * (n - 1) + W) / 2 + i * p; }
    private Figuras.Cuerpo cuerpo(Naipes.Naipe n, List<String> t) { return cuerpos.computeIfAbsent(n.id() + t, q -> new Figuras.Cuerpo(n.id(), n.cuesta(), Arena.tinta(t))); }
    private static int fondo(Naipes.Tipo t) { return switch (t) { case CRIATURA -> 0xFFEADFC4; case CONJURO -> 0xFFC8DCE4; case SUELO -> 0xFFCFE0B4; case PACTO -> 0xFFE4B8A4; case COSA -> 0xFFD4D4DC; }; }
    /** Una carta, del porte que se pida. */
    private void carta(GuiGraphics g, float x, float y, float k, Naipes.Naipe n, List<String> t, int costo, int gol, int agu, boolean clara, boolean apaga, float gira) {
        var s = g.pose(); s.pushPose(); s.translate(x, y, 0); s.scale(k, k, 1); int c = 0xFF000000 | Arena.tinta(t), e = t.size() > 1 ? 0xFF000000 | Arena.TINTA.get(t.get(1)) : c; g.fill(-1, -1, W + 1, H + 1, clara ? 0xFFFFD070 : 0xFF1C120C); g.fill(0, 0, W / 2, H, c); g.fill(W / 2, 0, W, H, e); g.fill(3, 3, W - 3, H - 3, fondo(n.tipo())); g.fill(4, 13, W - 4, 48, 0xFF2E2A34); g.fill(4, 38, W - 4, 48, 0xFF46403C);
        if (n.id().isEmpty()) { g.fill(3, 3, W - 3, H - 3, 0xFF2A2A44); g.fill(W / 2 - 5, H / 2 - 9, W / 2 + 5, H / 2 + 9, 0xFFFFB040); s.popPose(); return; }
        if (n.tipo() == Naipes.Tipo.CRIATURA) { g.flush(); var pm = s.last().pose(); g.enableScissor((int) (pm.m30() + 4 * pm.m00()), (int) (pm.m31() + 4 * pm.m11()), (int) (pm.m30() + (W - 4) * pm.m00()), (int) (pm.m31() + 48 * pm.m11())); Figuras.Cuerpo q = cuerpo(n, t); float m = Math.min(28 / Math.max(.4F, q.alto), 34 / Math.max(.4F, q.ancho * (n.mundo() ? 2.5F : 2))); s.pushPose(); s.translate(W / 2F, 46, 60); s.scale(m, -m, m); s.mulPose(Axis.XP.rotationDegrees(14)); s.mulPose(Axis.YP.rotationDegrees(150 + gira)); Figuras.Pose p = new Figuras.Pose(); p.t = 40 + gira * .5F; Lighting.setupForEntityInInventory(); q.dibuja(s, g.bufferSource(), p, 1); g.flush(); Lighting.setupFor3DItems(); s.popPose(); g.disableScissor(); }
        else { int i = ORDEN.indexOf(n.id()); if (i >= 0) { g.fill(4, 13, W - 4, 48, 0xFFF4EAD0); s.pushPose(); s.translate(W / 2F - 11.5F, 13.5F, 0); s.scale(1.14F, 1.14F, 1); g.blit(NAIPES, 0, 0, i * 20, 0, 20, 30, 1180, 30); g.setColor((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1); g.blit(TINTAS, 0, 0, i * 20, 0, 20, 30, 1180, 30); g.setColor(1, 1, 1, 1); s.popPose(); } }
        s.pushPose(); s.translate(0, 0, 140); float z = Math.min(.72F, (W - 9F) / Math.max(1, font.width(n.nombre()))); s.pushPose(); s.translate(W / 2F, 5.2F, 0); s.scale(z, z, 1); g.drawString(font, n.nombre(), -font.width(n.nombre()) / 2, 0, 0x2A1810, false); s.popPose();
        if (costo >= 0) { g.fill(2, H - 16, 13, H - 3, 0xFFB5480F); g.drawString(font, "" + costo, 8 - font.width("" + costo) / 2, H - 13, 0xFFF4D8, false); } if (n.tipo() == Naipes.Tipo.CRIATURA) { numero(g, W - 21, H - 13, gol, 0xB02818); numero(g, W - 8, H - 13, agu, 0x1E5A94); } else { String q = t("tipo." + n.tipo().name().toLowerCase(Locale.ROOT)); s.scale(.5F, .5F, 1); g.drawString(font, q, (int) ((W - 5) / .5F) - font.width(q), (int) ((H - 10.5F) / .5F), 0x5A4030, false); }
        s.popPose(); if (apaga) { s.pushPose(); s.translate(0, 0, 150); g.fill(0, 0, W, H, clara ? 0x60201814 : 0x90201814); s.popPose(); } s.popPose();
    }
    private void numero(GuiGraphics g, int x, int y, int n, int c) { String q = "" + n; g.drawString(font, q, x - font.width(q) / 2, y, c, false); }
    private void centro(GuiGraphics g, String q, float x, float y, float k, int c) { var s = g.pose(); s.pushPose(); s.translate(x, y, 0); s.scale(k, k, 1); g.drawString(font, q, -font.width(q) / 2, 0, c, true); s.popPose(); }

    @Override public void render(GuiGraphics g, int mx, int my, float parcial) {
        a.fino = Mth.clamp((System.nanoTime() - tic) / 5e7F, 0, 1); float t = edad + a.fino; transicion(g); if (a.entra < 40 || a.foto == null) return; Contienda f = a.foto; Lado m = f.j[yo], o = f.j[1 - yo]; var s = g.pose(); sube = Math.min(1, sube + .12F);
        // Los numeros de cada criatura, sobre ella.
        for (Arena.Actor q : a.actores.values()) { if (q.muere >= 0 || q.edad < 14 || a.fin != null) continue; float[] p = a.punto(q.x, -.05F, q.z + (q.p == yo ? 1.15F : 1.05F)); if (p == null) continue; Ser u = q.ser; int gol = f.j[q.p].zona[q.zona] != null ? f.golpeDe(q.p, q.zona) : u.g; int x = (int) p[0], y = (int) p[1] - 4; g.fill(x - 19, y - 2, x + 19, y + 10, 0xC0140E0A); g.fill(x - 19, y - 2, x + 19, y - 1, u.guardia ? 0xFF9CC8E8 : 0xFFFF8050); String b = "" + Math.max(0, u.a); g.drawString(font, "⚔" + gol, x - 16, y, gol > Naipes.TODAS.get(u.f).golpe() ? 0xFFD070 : 0xFFB0A0, false); g.drawString(font, "♥" + b, x + 17 - font.width("♥" + b), y, u.a < u.m ? 0xFF7060 : 0xA8D0F8, false); if (u.guardia) g.drawCenteredString(font, "◈", x, y - 11, 0x9CC8E8); }
        for (Arena.Aviso q : a.avisos) { float k = (q.edad()[0] + a.fino) / 34F; float[] p = a.punto(q.x(), q.y() + k * .9F, q.z()); if (p != null) centro(g, q.texto(), p[0], p[1], k < .12F ? 1 + k * 12 : 2.2F - k * .6F, (int) (Math.min(1, (1 - k) * 3) * 255) << 24 | q.color()); }
        // Arriba, el rival; abajo, lo mio.
        placa(g, 8, 8, otro, o, a.tiembla1, 0xFFE0A890, false); placa(g, 8, height - 38, minecraft.player.getGameProfile().getName(), m, a.tiembla0, 0xFFFFD070, true);
        for (int i = 0; i < o.mano.size(); i++) { int x = 118 + i * 9; g.fill(x, 9, x + 13, 28, 0xFF14100C); g.fill(x + 1, 10, x + 12, 27, 0xFF2A2A44); g.fill(x + 5, 15, x + 8, 22, 0xFFFFB040); }
        int n = a.fin != null ? 0 : m.mano.size(); boolean mia = toca(); float ba = Mth.lerp(a.fino, bajaAntes, baja) * 48; s.pushPose(); s.translate(0, ba, 0); for (int i = 0; i < n; i++) { if (i == cual && foco != Foco.CAMPO) continue; Carta k = m.mano.get(i); carta(g, manoX(i, n), height - H - 8, 1, k.n, k.t, f.costo(yo, k), k.n.golpe(), k.n.aguante(), false, !mia || f.costo(yo, k) > m.brasa || f.combate, 0); }
        if (cual < n && foco != Foco.CAMPO) { Carta k = m.mano.get(cual); s.pushPose(); s.translate(0, 0, 200); float z = 1 + .28F * sube; carta(g, manoX(cual, n) - W * (z - 1) / 2, height - H * z - 10 - 4 * sube, z, k.n, k.t, f.costo(yo, k), k.n.golpe(), k.n.aguante(), mia && !f.combate, mia && !f.combate && f.costo(yo, k) > m.brasa, Mth.sin(t * .06F) * 22); s.popPose(); } s.popPose(); if (mia && a.cartelEdad > 20 && cual < n && foco != Foco.CAMPO && foco != Foco.CONTESTA) detalle(g, m.mano.get(cual).n, m.mano.get(cual).t, null);
        else if (mia && foco == Foco.CAMPO && m.zona[campo] != null) detalle(g, Naipes.TODAS.get(m.zona[campo].f), m.zona[campo].t, m.zona[campo]);
        if (foco == Foco.BLANCO && blanco < blancos.size()) { Accion x = blancos.get(blanco); if (x.a() >= 0 && x.lado() != yo && o.zona[x.a()] != null) detalle(g, Naipes.TODAS.get(o.zona[x.a()].f), o.zona[x.a()].t, o.zona[x.a()]); if (x.que() == Que.ATACA || x.que() == Que.FUNDE) pronostico(g, x); if (x.a() < 0 && x.lado() != yo) { float[] p = a.punto(0, 2.4F, -7.2F); if (p != null) centro(g, "▼", p[0], p[1] - 34 + Mth.sin(t * .3F) * 3, 2, 0xFFFFD070); } }
        if (a.muestra != null) { Arena.Muestra q = a.muestra; float k = Mth.clamp((q.edad + a.fino) / 5F, 0, 1), z = 1.9F * (1.25F - .25F * k); Naipes.Naipe u = Naipes.TODAS.get(q.id); s.pushPose(); s.translate(0, 0, 260); int x = q.p == yo ? width - 118 : 20; carta(g, x, height / 2F - H * z / 2 - 16, z, u, q.t, u.cuesta(), u.golpe(), u.aguante(), true, false, (q.edad + a.fino) * 6); String w = efecto(u, true); int yy = (int) (height / 2F + H * z / 2 - 10); for (FormattedCharSequence r : font.split(Component.literal(w), 110)) { g.drawString(font, r, x - 6, yy, 0xFFF4DC); yy += 10; } s.popPose(); }
        if (a.cartelEdad < 34) { float k = (a.cartelEdad + a.fino) / 34F, z = k < .15F ? 3.4F - k * 6 : 2.5F; int al = (int) (Mth.clamp((1 - k) * 4, 0, 1) * 255); if (al > 8) { g.fill(0, height / 2 - 52, width, height / 2 - 20, al * 5 / 10 << 24 | 0x100A08); centro(g, a.cartel, width / 2F, height / 2F - 45, z, al << 24 | a.cartelColor); } }
        g.fill(width - 142, 6, width - 6, f.suelo.isEmpty() ? 34 : 58, 0x90140E0A); String es = f.suelo.isEmpty() ? t("aqui") : Naipes.TODAS.get(f.suelo).nombre(); g.drawString(font, es, width - 10 - font.width(es), 10, 0xF0E4C8); int yy = 21; String[] ds = Contienda.DICE.get("@" + f.suelo); if (ds != null) { s.pushPose(); s.scale(.75F, .75F, 1); for (FormattedCharSequence r : font.split(Component.literal(ds[1]), 170)) { g.drawString(font, r, (int) ((width - 10) / .75F) - font.width(r), (int) (yy / .75F), 0xC8B898); yy += 8; } s.popPose(); } String tu = t("turno", f.turno); g.drawString(font, tu, width - 10 - font.width(tu), yy + 2, 0x988870);
        if (foco == Foco.CONTESTA && mia) contesta(g); ayuda(g, mia); if (a.fin != null && a.quieta()) fin(g, t); if (diceEdad < 50) { int al = Math.min(255, (50 - diceEdad) * 16); int w = font.width(dice); g.fill(width / 2 - w / 2 - 6, height - H - 46, width / 2 + w / 2 + 6, height - H - 32, al * 3 / 4 << 24 | 0x1A100C); if (al > 8) g.drawCenteredString(font, dice, width / 2, height - H - 43, al << 24 | 0xFFE0B0); }
    }
    /** El lugar se deshace en pixeles y aparece la arena. */
    private void transicion(GuiGraphics g) {
        float k = a.entra + a.fino; if (k > 30) return; int l = 14, nx = width / l + 1, ny = height / l + 1; for (int i = 0; i < nx; i++) for (int j = 0; j < ny; j++) { float dx = (i - nx / 2F) / nx, dy = (j - ny / 2F) / ny, r = Mth.sqrt(dx * dx + dy * dy) * 13 + ((i * 7 + j * 13) % 5) * .8F; if (k > r + 1 && k < 17 + r) { int c = (i * 31 + j * 17) % 7; g.fill(i * l, j * l, i * l + l, j * l + l, 0xFF000000 | (c == 0 ? 0xFFB040 : c < 3 ? 0x3A2418 : c < 5 ? 0x2A1C14 : 0x1C120C)); } }
    }
    private void placa(GuiGraphics g, int x, int y, String nom, Lado l, int tiembla, int c, boolean mio) {
        if (tiembla > 0) x += (int) (Mth.sin(tiembla * 2.4F) * 3); g.fill(x, y, x + 106, y + 30, 0xC0140E0A); g.fill(x, y, x + 2, y + 30, c); var s = g.pose(); float ka = Math.min(1, 64F / Math.max(1, font.width(nom))); s.pushPose(); s.translate(x + 6, y + 4 + (1 - ka) * 4, 0); s.scale(ka, ka, 1); g.drawString(font, nom, 0, 0, c, false); s.popPose(); s.pushPose(); s.translate(x + 82, y + 4, 0); s.scale(2, 2, 1); g.drawString(font, "" + l.vida, -font.width("" + l.vida) / 2 + 3, 0, tiembla > 0 || l.vida <= 6 ? 0xFFFF6048 : 0xFFFFF4DC, true); s.popPose();
        for (int i = 0; i < Contienda.TOPE; i++) { int bx = x + 6 + i * 10; g.fill(bx, y + 17, bx + 8, y + 25, 0xFF3A2418); if (i < l.brasa) { g.fill(bx + 1, y + 18, bx + 7, y + 24, 0xFFFF8A28); g.fill(bx + 2, y + 19, bx + 4, y + 21, 0xFFFFE090); } }
    }
    private static String efecto(Naipes.Naipe n, boolean corto) { String[] e = Contienda.DICE.get(n.id()); if (n.tipo() == Naipes.Tipo.SUELO) e = Contienda.DICE.get("@" + n.id()); if (e == null) return ""; return e[1] + (n.tipo() == Naipes.Tipo.CONJURO && !e[2].isEmpty() && !corto ? "\n" + t("alotro") + " " + e[2] : ""); }
    private void detalle(GuiGraphics g, Naipes.Naipe n, List<String> ti, Ser u) {
        List<Component> l = new ArrayList<>(); String e = efecto(n, false); for (String q : e.split("\n")) if (!q.isEmpty()) l.add(Component.literal(q)); for (String q : ti) { String[] x = Contienda.DICE.get("~" + q); l.add(Component.literal(Naipes.TINTAS.get(q).nombre() + ": " + x[1])); } if (Contienda.RAPIDOS.contains(n.id())) l.add(Component.literal(t("rapida"))); if (u != null) { if (u.manto) l.add(Component.literal(t("manto"))); if (u.quieta) l.add(Component.literal(t("quieta"))); }
        List<FormattedCharSequence> r = new ArrayList<>(); for (Component q : l) { r.addAll(font.split(q, 124)); r.add(null); } int h = 16; for (var q : r) h += q == null ? 3 : 10; int x = 8, y = Math.max(46, height / 2 - h / 2 - 14); g.fill(x, y, x + 136, y + h, 0xC8140E0A); g.fill(x, y, x + 2, y + h, 0xFF000000 | Arena.tinta(ti)); g.drawString(font, n.nombre(), x + 7, y + 4, 0xFFF0D0, false); y += 16; for (var q : r) { if (q == null) { y += 3; continue; } g.drawString(font, q, x + 7, y, 0xD8C8A8, false); y += 10; }
    }
    /** Que pasaria con ese ataque, antes de hacerlo. */
    private void pronostico(GuiGraphics g, Accion x) {
        int q = d.golpeDe(yo, x.de()); String w; int c = 0xFFFFD070;
        if (x.que() == Que.FUNDE) { Carta k = d.enMano(yo, x.carta()); Ser m = d.j[yo].zona[x.a()]; if (k == null || m == null) return; int e = d.mayor(k, m) ? 1 : 0; w = t("va.une", Naipes.TODAS.get(m.f).nombre(), Math.max(m.g, k.n.golpe()) + 1 + e, m.a + k.n.aguante() - 1 + 2 * e); }
        else if (x.a() < 0) w = t("va.directo", d.golpeDirecto(yo, x.de()));
        else {
            Ser y = d.j[1 - yo].zona[x.a()], m = d.j[yo].zona[x.de()]; if (y == null || m == null) return; if (m.t.contains("vigilia")) q++; q += y.marca; if (y.guardia) q = Math.max(1, q - (y.t.contains("temple") ? 1 : 0));
            int h = y.guardia ? y.t.contains("temple") && (y.manto || q < y.a) ? 1 : 0 : m.t.contains("sombras") ? 0 : d.golpeDe(1 - yo, x.a()); if (m.manto) h = 0; String su = y.manto ? t("va.manto") : q >= y.a ? t("va.cae") : t("va.queda", y.a - q), mia = h <= 0 ? "" : h >= m.a ? t("va.caetuya") : t("va.quedatuya", m.a - h); w = mia.isEmpty() ? su : su + "  ·  " + mia; if (h >= m.a) c = !y.manto && q >= y.a ? 0xFFFFA060 : 0xFFFF6048;
        }
        int a0 = font.width(w), y0 = height - H - 64; g.fill(width / 2 - a0 / 2 - 6, y0, width / 2 + a0 / 2 + 6, y0 + 14, 0xD0140E0A); g.drawCenteredString(font, w, width / 2, y0 + 3, c);
    }
    private void contesta(GuiGraphics g) {
        var s = g.pose(); s.pushPose(); s.translate(0, 0, 300); int w = 190, h = 34 + blancos.size() * 16, x = width / 2 - w / 2, y = height / 2 - 46; g.fill(x, y, x + w, y + h, 0xE81A100C); g.renderOutline(x, y, w, h, 0xFFFFB050); String q = d.espera.pacto ? t("salva", Naipes.TODAS.get(d.espera.usado.n.id()).nombre()) : t("te." + d.espera.por.que().name().toLowerCase(Locale.ROOT), d.fuera == null ? "" : d.fuera.n.nombre()); int yy = y + 6; for (FormattedCharSequence r : font.split(Component.literal(q), w - 12)) { g.drawString(font, r, x + 6, yy, 0xFFE0B0, false); yy += 10; } y = height / 2 - 12;
        for (int i = 0; i < blancos.size(); i++) { Accion k = blancos.get(i); String nom = t("pasa"); if (k.que() == Que.USA) for (Lado l : List.of(d.j[yo])) { for (Carta c : l.pactos) if (c.id == k.carta()) nom = c.n.nombre(); for (Carta c : l.mano) if (c.id == k.carta()) nom = c.n.nombre() + " · " + d.costo(yo, c); } if (i == blanco) g.fill(x + 4, y + i * 16 - 3, x + w - 4, y + i * 16 + 11, 0xFFB5480F); g.drawString(font, nom, x + 10, y + i * 16, i == blanco ? 0xFFF4D8 : 0xC8B090, false); } s.popPose();
        if (blanco < blancos.size() && blancos.get(blanco).que() == Que.USA) for (Lado l : List.of(d.j[yo])) { for (Carta c : l.pactos) if (c.id == blancos.get(blanco).carta()) detalle(g, c.n, c.t, null); for (Carta c : l.mano) if (c.id == blancos.get(blanco).carta()) detalle(g, c.n, c.t, null); }
    }
    private void ayuda(GuiGraphics g, boolean mia) {
        boolean p = ArcaneBridge.controllerLive(); String x = p ? "✕" : "R", q = p ? "□" : "F", r = p ? "R1" : "E", o = p ? "○" : "Esc", w; if (a.fin != null) w = ""; else if (!mia) w = a.quieta() && d != null ? t(juez.pausa() ? "piensa" : "espera", otro) : t("apura", x); else w = switch (foco) { case MANO -> d.combate ? t("ay.combate", x, r) : t("ay.mano", x, r); case CAMPO -> d.combate ? t("ay.ataca", x, o) : t("ay.campo", x, q, o); case BLANCO -> blancos.get(blanco).que() == Que.INVOCA ? t("ay.invoca", x, q, o) : blancos.get(blanco).que() == Que.FUNDE ? t("ay.une", x, o) : t("ay.blanco", x, o); case CONTESTA -> t("ay.contesta", x, o); }; var s = g.pose(); s.pushPose(); s.translate(width - 8, height - 11, 0); s.scale(.8F, .8F, 1); for (String k : w.split("  ")) { g.drawString(font, k, -font.width(k), 0, 0xFFE0B0, true); s.translate(0, -12, 0); } s.popPose();
        if (mia && foco != Foco.CONTESTA) { String f = d.combate ? t("fase.combate") : t("fase.prepara"); g.drawString(font, f, width - 8 - font.width(f), height - 66, d.combate ? 0xFF7048 : 0xFFD070); }
    }
    private void fin(GuiGraphics g, float t) { boolean e = a.fin < 0, si = a.fin == yo; String w = e ? t("fin.empate") : si ? t("fin.ganas") : t("fin.pierdes", otro); g.fill(0, height / 2 - 40, width, height / 2 + 26, 0xC0100A08); centro(g, w, width / 2F, height / 2F - 28, 3, si ? 0xFFFFD070 : e ? 0xFFE0D8C8 : 0xFFE08870); boolean p = ArcaneBridge.controllerLive(); g.drawCenteredString(font, t("fin.sale", p ? "✕" : "R"), width / 2, height / 2 + 8, 0xC8B898); }
}
