package com.codecinis.client.canciller;

import com.codecinis.client.*;
import com.codecinis.client.claro.Botones;
import com.codecinis.core.guerra.*;
import com.codecinis.core.guerra.Batalla.*;
import com.codecinis.hilo.Hilo;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.level.material.MapColor;
import org.lwjgl.glfw.GLFW;

/**
 * La mesa de mando. A la izquierda, el lugar de verdad visto desde arriba y partido en casillas; a la derecha, lo que se sabe. Se da una
 * orden a cada pieza, y recien al dar la voz se mueven las dos partes a la vez. El otro no espera, pero el tablero si: aqui nada apura.
 */
public final class MesaMando extends Screen implements ArcaneBridge.RoleScreen {
    static final ResourceLocation HOJA = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/guerra/piezas.png"); private static final int M = 63, N = Batalla.N; private static final String T = "codecinis.guerra.";
    private static final int FONDO = 0xFF0F1B1E, PETROLEO = 0xFF103E40, PAPEL = 0xFFE8D2A5, SOMBRA = 0xFFB79C6C, TINTA = 0xFF2A1C14, TENUE = 0xFF6E563A, LATON = 0xFFCB9B54, LACRE = 0xFF9C2F26, CREMA = 0xFFF7E3B9;
    private static final int CAMINA = 12, CADA = 7;
    private Batalla b; private List<Suceso> pasa = List.of(); private ListTag piensa = new ListTag(); private final boolean practica; private final int rango; private DynamicTexture tela; private ResourceLocation lugar;
    private int cx = 4, cy = 1, edad, anda = 999, espera; private Pieza toma; private String dice = ""; private int diceHasta; private boolean suelta;
    // Donde quedo cada cosa en pantalla.
    private int x0, y0, c, px, pw;

    private MesaMando(CompoundTag t, Batalla b) { super(Component.translatable(T + "titulo")); this.b = b; practica = t.getBoolean("p"); rango = t.getInt("rango"); piensa = t.getList("o", Tag.TAG_COMPOUND); pinta(t.getByteArray("mapa")); }
    static void llega(CompoundTag t) {
        Minecraft m = Minecraft.getInstance(); switch (t.getString("que")) {
            case "abre" -> { Batalla b = Batalla.lee(t.getByteArray("b")); if (b != null && t.getByteArray("mapa").length == M * M) m.setScreen(new MesaMando(t, b)); }
            case "pasa" -> { if (m.screen instanceof MesaMando q && q.practica == t.getBoolean("p")) { Batalla b = Batalla.lee(t.getByteArray("b")); if (b != null) q.sigue(b, t); } } default -> { }
        }
    }
    private void sigue(Batalla n, CompoundTag t) {
        int[] s = t.getIntArray("s"); List<Suceso> l = new ArrayList<>(); for (int i = 0; i + 4 < s.length; i += 5) l.add(new Suceso(Que.values()[s[i]], s[i + 1], s[i + 2], s[i + 3], s[i + 4])); boolean nueva = n.jornada != b.jornada; b = n; pasa = l; piensa = t.getList("o", Tag.TAG_COMPOUND); espera = 0; toma = null; if (nueva) { anda = 0; suena(SoundEvents.BAMBOO_WOOD_STEP, .7F); }
    }
    /** El suelo de verdad, con los colores del mapa del juego, un poco apagado para que las piezas se lean. */
    private void pinta(byte[] mapa) {
        NativeImage im = new NativeImage(M, M, false); for (int y = 0; y < M; y++) for (int x = 0; x < M; x++) { int k = (mapa[y * M + x] & 255) < 4 ? 0xFF4A5A48 : MapColor.getColorFromPackedId(mapa[y * M + x]); int r = k & 255, g = k >> 8 & 255, a = k >> 16 & 255, gris = (r * 3 + g * 5 + a * 2) / 10; r = (r * 3 + gris) * 21 / 100; g = (g * 3 + gris) * 21 / 100; a = (a * 3 + gris) * 21 / 100; im.setPixelRGBA(x, y, 0xFF000000 | a << 16 | g << 8 | r); }
        tela = new DynamicTexture(im); lugar = Minecraft.getInstance().getTextureManager().register("codecinis_mesa", tela);
    }
    @Override public void removed() { if (lugar != null) minecraft.getTextureManager().release(lugar); }
    @Override protected void init() { BookScreen.enfoca(this); c = Math.max(14, Math.min(36, (height - 34) / N)); pw = Math.min(236, width - c * N - 28); x0 = Math.max(10, (width - c * N - 10 - pw) / 2); y0 = (height - 22 - c * N) / 2 + 2; px = x0 + c * N + 10; }
    /** Si se llego desde el libro, al salir se vuelve a esa hoja. */ static boolean delLibro;
    @Override public void onClose() { super.onClose(); if (delLibro) { delLibro = false; BookScreen.capitulo("canciller", ""); } }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { edad++; if (espera > 0) espera--; if (diceHasta > 0) diceHasta--; if (anda < 999 && ++anda >= dura()) anda = 999; if (anda < 999 && anda >= CAMINA) { int i = (anda - CAMINA) / CADA; if ((anda - CAMINA) % CADA == 0 && i < golpes().size()) switch (golpes().get(i).que()) { case HIERE -> suena(SoundEvents.PLAYER_ATTACK_STRONG, .9F); case RESISTE -> suena(SoundEvents.SHIELD_BLOCK, 1.1F); case CAE -> suena(SoundEvents.ARMOR_EQUIP_CHAIN, .6F); case TOMA -> suena(SoundEvents.NOTE_BLOCK_BELL.value(), 1.1F); case CORTADA -> suena(SoundEvents.CHAIN_BREAK, .9F); case FIN -> suena(b.gano == Batalla.MIO ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.RAID_HORN.value(), 1); default -> { } } } }

    // ------------------------------------------------------------------ lo que se ve pasar

    private List<Suceso> golpes() { List<Suceso> l = new ArrayList<>(); for (Suceso s : pasa) if (s.que() != Que.MUEVE && s.que() != Que.LLEGA) l.add(s); return l; }
    private int dura() { return CAMINA + golpes().size() * CADA + 10; }
    private boolean moviendo() { return anda < 999; }
    private boolean puedo() { return b.gano < 0 && !moviendo() && espera == 0; }
    private static String t(String k, Object... o) { return I18n.get(T + k, o); }
    private void suena(SoundEvent s, float tono) { minecraft = Minecraft.getInstance(); minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, tono, .6F)); }
    private void di(String k, Object... o) { dice = t(k, o); diceHasta = 60; suena(SoundEvents.DISPENSER_FAIL, 1.2F); }

    // ------------------------------------------------------------------ ordenar

    private Pieza mia(int x, int y) { Pieza p = b.en(x, y); return p != null && p.lado == Batalla.MIO ? p : null; }
    /** A quien se le esta hablando: la tomada, o la que tiene debajo. */ private Pieza quien() { return toma != null ? toma : mia(cx, cy); }
    private boolean llega(Pieza p, int x, int y) { for (int[] q : b.puede(p)) if (q[0] == x && q[1] == y) return true; return false; }
    private void acepta() {
        if (moviendo()) { anda = 999; return; } if (b.gano >= 0) { onClose(); return; } if (espera > 0) return; Pieza aqui = mia(cx, cy);
        if (toma == null) { if (aqui == null) { di(b.en(cx, cy) != null && !sombra(b.en(cx, cy)) ? "no.ajena" : "no.nadie"); return; } toma = aqui; suena(SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON, 1); return; }
        if (b.ordena(toma, cx, cy, toma.postura)) { suena(SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_OFF, .8F); toma = null; return; } if (aqui != null && aqui != toma) { toma = aqui; suena(SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON, 1); return; } di(b.suelo[cy][cx] == Suelo.RIO ? "no.rio" : llega(toma, cx, cy) ? "no.ocupada" : "no.lejos");
    }
    private void postura() { if (!puedo()) return; Pieza p = quien(); if (p == null) { di("no.nadie"); return; } p.postura = Postura.values()[(p.postura.ordinal() + 1) % (rango >= 1 ? 3 : 2)]; suena(SoundEvents.BOOK_PAGE_TURN, 1.4F); }
    /** Todos a la vez: los suyos y los otros. */
    private void voz() {
        if (moviendo()) { anda = 999; return; } if (b.gano >= 0) { onClose(); return; } if (espera > 0) return; int n = 0; for (Pieza p : b.son) if (p.lado == Batalla.MIO && p.vive()) n++; int[] v = new int[n * 4]; int i = 0; for (Pieza p : b.son) if (p.lado == Batalla.MIO && p.vive()) { v[i++] = p.id; v[i++] = p.ax; v[i++] = p.ay; v[i++] = p.postura.ordinal(); }
        CompoundTag t = new CompoundTag(); t.putString("hace", "orden"); t.putBoolean("p", practica); t.putInt("j", b.jornada); t.putIntArray("o", v); Hilo.pide("guerra", t); espera = 60; toma = null; suena(SoundEvents.STONE_BUTTON_CLICK_ON, .7F);
    }
    /** La siguiente a la que todavia no se le dice nada. */
    private void otra(int s) { if (!puedo()) return; List<Pieza> l = new ArrayList<>(); for (Pieza p : b.son) if (p.lado == Batalla.MIO && p.vive()) l.add(p); if (l.isEmpty()) return; l.sort(Comparator.comparingInt(p -> p.x * 10 + p.y)); int en = -1; for (int i = 0; i < l.size(); i++) if (l.get(i).x == cx && l.get(i).y == cy) en = i; Pieza q = l.get(Math.floorMod(en + s, l.size())); for (int k = 1; k <= l.size(); k++) { Pieza r = l.get(Math.floorMod(en + s * k, l.size())); if (r.ax == r.x && r.ay == r.y) { q = r; break; } } cx = q.x; cy = q.y; toma = null; suena(SoundEvents.BOOK_PAGE_TURN, 1.7F); }
    private void vuelve() { if (toma != null) { toma = null; suena(SoundEvents.BOOK_PAGE_TURN, .9F); return; } onClose(); }
    private void corre(int dx, int dy) { cx = Mth.clamp(cx + dx, 0, N - 1); cy = Mth.clamp(cy + dy, 0, N - 1); }

    @Override public void pressRole(String r) { switch (r) { case "izquierda" -> corre(-1, 0); case "derecha" -> corre(1, 0); case "arriba" -> corre(0, 1); case "abajo" -> corre(0, -1); case "aceptar" -> acepta(); case "secundaria", "principal" -> postura(); case "cinta_siguiente", "siguiente" -> voz(); case "cinta_anterior", "anterior" -> otra(1); case "volver", "abrir" -> vuelve(); default -> { } } }
    @Override public boolean keyPressed(int k, int s, int m) {
        String r = switch (k) { case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> "izquierda"; case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> "derecha"; case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> "arriba"; case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> "abajo"; case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> "aceptar"; case GLFW.GLFW_KEY_F -> "secundaria"; case GLFW.GLFW_KEY_E -> "cinta_siguiente"; case GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_TAB -> "cinta_anterior"; case GLFW.GLFW_KEY_ESCAPE -> "volver"; default -> null; }; if (r == null) return super.keyPressed(k, s, m); pressRole(r); return true;
    }
    private int[] casilla(double x, double y) { int i = Mth.floor((x - x0) / c), j = N - 1 - Mth.floor((y - y0) / c); return Batalla.cabe(i, j) ? new int[] {i, j} : null; }
    @Override public void mouseMoved(double x, double y) { int[] q = casilla(x, y); if (q != null) { cx = q[0]; cy = q[1]; } }
    @Override public boolean mouseClicked(double x, double y, int bo) { int[] q = casilla(x, y); if (q != null) { cx = q[0]; cy = q[1]; if (bo == 1) postura(); else { Pieza a = mia(cx, cy); acepta(); suelta = a != null && toma == a; } return true; } if (x >= px && y >= boton() && y < boton() + 18) voz(); else if (b.gano >= 0) onClose(); return true; }
    /** Tambien se puede arrastrar la pieza hasta su casilla. */ @Override public boolean mouseReleased(double x, double y, int bo) { int[] q = casilla(x, y); if (bo == 0 && suelta && toma != null && q != null && (q[0] != toma.x || q[1] != toma.y)) { cx = q[0]; cy = q[1]; acepta(); } suelta = false; return true; }

    // ------------------------------------------------------------------ dibujar

    private boolean sombra(Pieza p) { return p.lado != Batalla.MIO && p.hace > 0; }
    private int sx(float x) { return Math.round(x0 + x * c); } private int sy(float y) { return Math.round(y0 + (N - 1 - y) * c); }
    private static void sena(GuiGraphics g, int cual, int x, int y) { g.blit(HOJA, x, y, cual * 8, 32, 8, 8, 128, 64); }
    private void pieza(GuiGraphics g, Pieza p, float x, float y, float al, boolean blanca) {
        int e = c >= 22 ? c * 16 / 22 : 16, ex = sx(x) + (c - e) / 2, ey = sy(y) + (c - e) / 2 - 1; com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.setColor(blanca ? 1.6F : 1, blanca ? 1.6F : 1, blanca ? 1.6F : 1, al); g.blit(HOJA, ex, ey, e, e, p.es.ordinal() * 16, p.lado * 16, 16, 16, 128, 64); g.setColor(1, 1, 1, 1);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float pa) {
        g.fill(0, 0, width, height, 0xE6000000 | FONDO & 0xFFFFFF); g.fill(x0 - 4, y0 - 4, x0 + c * N + 4, y0 + c * N + 4, 0xFF3A2418); g.fill(x0 - 3, y0 - 3, x0 + c * N + 3, y0 + c * N + 3, LATON); g.fill(x0 - 2, y0 - 2, x0 + c * N + 2, y0 + c * N + 2, 0xFF17140F); g.blit(lugar, x0, y0, c * N, c * N, 0, 0, M, M, M, M);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) { int a = sx(x), h = sy(y); if ((x + y & 1) == 0) g.fill(a, h, a + c, h + c, 0x16FFF0CC); else g.fill(a, h, a + c, h + c, 0x1A06282A); if (!b.ve(Batalla.MIO, x, y)) g.fill(a, h, a + c, h + c, 0x66081014); int s = switch (b.suelo[y][x]) { case BOSQUE -> 3; case ALTO -> 4; case CASA -> 5; case PUENTE -> 6; default -> -1; }; if (s >= 0) { com.mojang.blaze3d.systems.RenderSystem.enableBlend(); g.setColor(1, 1, 1, .6F); sena(g, s, a + 1, h + 1); g.setColor(1, 1, 1, 1); } }
        for (int i = 1; i < N; i++) { g.fill(x0 + i * c, y0, x0 + i * c + 1, y0 + c * N, 0x30100C08); g.fill(x0, y0 + i * c, x0 + c * N, y0 + i * c + 1, 0x30100C08); }
        for (Puesto q : b.puestos) { int a = sx(q.x), h = sy(q.y), d = (q.dueno + 1) * 12; marco(g, a, h, q.dueno < 0 ? 0xFFB8B0A0 : q.dueno == Batalla.MIO ? CREMA : 0xFFD8694A, 1); g.blit(HOJA, a + c - 11, h, d, 42, 10, 12, 128, 64); }
        Pieza q = puedo() ? quien() : null; if (q != null) { for (int[] z : b.puede(q)) if (z[0] != q.x || z[1] != q.y) { int a = sx(z[0]), h = sy(z[1]); g.fill(a + 1, h + 1, a + c, h + c, toma != null ? 0x55F7E3B9 : 0x28F7E3B9); if (toma != null) g.fill(a + c / 2 - 1, h + c / 2 - 1, a + c / 2 + 2, h + c / 2 + 2, CREMA); } }
        if (!moviendo()) { for (Pieza p : b.son) if (p.lado == Batalla.MIO && p.vive() && (p.ax != p.x || p.ay != p.y)) flecha(g, p, p == toma ? 0xFFFFFFFF : CREMA); piensa(g); } piezas(g, pa); if (!moviendo() && b.gano < 0) { int a = sx(cx), h = sy(cy); marco(g, a, h, (edad / 8 & 1) == 0 ? 0xFFFFFFFF : LATON, 2); } panel(g); ayuda(g); if (b.gano >= 0 && !moviendo()) fin(g);
        if (diceHasta > 0) { int w = font.width(dice), a = x0 + c * N / 2; g.fill(a - w / 2 - 6, y0 + c * N - 20, a + w / 2 + 6, y0 + c * N - 6, 0xE0171B22); g.drawCenteredString(font, dice, a, y0 + c * N - 17, CREMA); }
    }
    private void marco(GuiGraphics g, int a, int h, int k, int n) { g.fill(a, h, a + c, h + n, k); g.fill(a, h + c - n, a + c, h + c, k); g.fill(a, h + n, a + n, h + c - n, k); g.fill(a + c - n, h + n, a + c, h + c - n, k); }
    /** La orden, de casilla en casilla. */
    private void flecha(GuiGraphics g, Pieza p, int k) { float a = sx(p.x) + c / 2F, h = sy(p.y) + c / 2F, d = sx(p.ax) + c / 2F, e = sy(p.ay) + c / 2F, l = Mth.sqrt((d - a) * (d - a) + (e - h) * (e - h)); int n = (int) (l / 5); for (int i = 2; i < n; i++) { int x = Math.round(Mth.lerp(i / (float) n, a, d)), y = Math.round(Mth.lerp(i / (float) n, h, e)); boolean va = (i + edad / 3) % 4 == 0; g.fill(x - 2, y - 2, x + 2, y + 2, 0xFF17140F); g.fill(x - 1, y - 1, x + 1, y + 1, va ? LATON : k); } int x = Math.round(d), y = Math.round(e); g.fill(x - 4, y - 4, x + 4, y + 4, 0xFF17140F); g.fill(x - 3, y - 3, x + 3, y + 3, k); sena(g, p.postura.ordinal(), x - 4, y - 4); }
    /** Lo que se sospecha, como una raya de puntos. Nunca es la orden del otro: es lo que parece. */
    private void piensa(GuiGraphics g) { for (Tag x : piensa) { CompoundTag t = (CompoundTag) x; Pieza a = b.de(t.getInt("a")), d = b.de(t.getInt("b")); if (!t.getString("q").equals("busca") || a == null || d == null || !a.vive() || !d.vive()) continue; float u = sx(a.x) + c / 2F, v = sy(a.y) + c / 2F, w = sx(d.x) + c / 2F, z = sy(d.y) + c / 2F, l = Mth.sqrt((w - u) * (w - u) + (z - v) * (z - v)); int n = (int) (l / 6); for (int i = 2; i < n - 1; i++) if ((i + edad / 5) % 2 == 0) { int e = Math.round(Mth.lerp(i / (float) n, u, w)), h = Math.round(Mth.lerp(i / (float) n, v, z)); g.fill(e - 1, h - 1, e + 1, h + 1, t.getBoolean("c") ? 0xFFE05038 : 0x90E05038); } } }
    private void piezas(GuiGraphics g, float pa) {
        float t = moviendo() ? anda + pa : 999, k = Mth.clamp(t / CAMINA, 0, 1); k = k * k * (3 - 2 * k); List<Suceso> gol = moviendo() ? golpes() : List.of(); Map<Integer, Integer> cae = new HashMap<>(); for (int i = 0; i < gol.size(); i++) if (gol.get(i).que() == Que.CAE) cae.put(gol.get(i).a(), i);
        for (Pieza p : b.son) {
            Integer en = cae.get(p.id); if (!p.vive() && en == null) continue; float x = Mth.lerp(k, p.dx, p.x), y = Mth.lerp(k, p.dy, p.y), al = 1; boolean bl = false; if (en != null) { float f = (t - CAMINA - en * CADA) / 8; if (f >= 1) continue; if (f > 0) { al = 1 - f; y -= f * .4F * (p.lado == Batalla.MIO ? 1 : -1); } } if (p.es == Cual.CABALLO && k < 1) y += Mth.sin(k * Mth.PI) * .35F; if (sombra(p)) al = .42F;
            for (int i = 0; i < gol.size(); i++) { Suceso s = gol.get(i); float f = (t - CAMINA - i * CADA) / CADA; if (f < 0 || f >= 1) continue; if (s.a() == p.id && (s.que() == Que.HIERE || s.que() == Que.RESISTE)) { float z = Mth.sin(f * Mth.PI) * .3F; Pieza o = b.de(s.b()); if (o != null) { x += Integer.signum(o.x - p.x) * z; y += Integer.signum(o.y - p.y) * z; } } if (s.b() == p.id && s.que() == Que.HIERE) { bl = f < .5F; x += Mth.sin(f * 20) * .06F; } }
            pieza(g, p, x, y, al, bl); if (sombra(p)) { g.drawString(font, "?", sx(p.x) + c - 7, sy(p.y) + c - 9, 0xFFE8B060, true); continue; } int a = sx(x), h = sy(y); for (int i = 0; i < Batalla.VIDA; i++) { int z = a + c / 2 - 6 + i * 4; g.fill(z, h + c - 4, z + 4, h + c - 1, 0xFF17140F); g.fill(z + 1, h + c - 3, z + 3, h + c - 2, i < p.vida ? p.lado == Batalla.MIO ? 0xFF7FD0A0 : 0xFFE8B060 : 0xFF4A3A34); }
            if (p.cortada() && (edad / 10 & 1) == 0) sena(g, 7, a + c - 9, h + 1); if (!moviendo() && p.lado == Batalla.MIO && p.ax == p.x && p.ay == p.y && p.postura != Postura.ATACA) sena(g, p.postura.ordinal(), a, h + c - 11);
        }
        for (int i = 0; i < gol.size(); i++) { Suceso s = gol.get(i); float f = (t - CAMINA - i * CADA) / CADA; if (f < 0 || f >= 1.6F) continue; Pieza o = b.de(s.b() >= 0 && s.que() != Que.TOMA && s.que() != Que.CEDE ? s.b() : s.a()); if (o == null) continue; int a = sx(o.x) + c / 2, h = sy(o.y) + 2 - (int) (f * 6); if (s.que() == Que.HIERE) g.drawCenteredString(font, "-1", a, h, 0xFFFF7058); else if (s.que() == Que.RESISTE) sena(g, 1, a - 4, h); else if (s.que() == Que.CEDE) sena(g, 2, a - 4, h); else if (s.que() == Que.CORTADA) sena(g, 7, a - 4, h); }
    }

    // ------------------------------------------------------------------ lo que se sabe

    private int boton() { return y0 + c * N - 15; }
    private int escribe(GuiGraphics g, String s, int x, int y, int an, int k) { for (FormattedCharSequence l : font.split(Component.literal(s), an)) { g.drawString(font, l, x, y, k, false); y += 9; } return y; }
    private void panel(GuiGraphics g) {
        int y = y0 - 4, al = c * N + 8, x = px + 8, an = pw - 16; g.fill(px, y, px + pw, y + al, 0xFF3A2418); g.fill(px + 1, y + 1, px + pw - 1, y + al - 1, PAPEL); g.fill(px + 1, y + al - 4, px + pw - 1, y + al - 1, SOMBRA); g.fill(px + 1, y + 1, px + pw - 1, y + 15, PETROLEO); g.drawString(font, t(practica ? "practica" : "titulo"), x, y + 4, CREMA, false); String j = t("jornada", Math.min(b.jornada + (b.gano < 0 ? 1 : 0), Batalla.TOPE), Batalla.TOPE); g.drawString(font, j, px + pw - 8 - font.width(j), y + 4, LATON, false); y += 21;
        // Quien va sumando mas por los puestos.
        for (int l = 0; l < 2; l++) { String n = t(l == 0 ? "tuyos" : "otros"); g.drawString(font, n, x, y, TINTA, false); int a = x + 44; for (int i = 0; i < Batalla.META; i++) { int z = a + i * 8; g.fill(z, y, z + 7, y + 7, 0xFF8C7450); g.fill(z + 1, y + 1, z + 6, y + 6, i < b.lleva[l] ? l == 0 ? 0xFF2F8A88 : LACRE : 0xFFD8BE8C); } for (int i = 0; i < b.tiene(l); i++) g.blit(HOJA, a + Batalla.META * 8 + 4 + i * 11, y - 3, (l + 1) * 12, 42, 10, 12, 128, 64); y += 12; }
        // Cuanto falta para que los suyos se retiren: se ve venir.
        if (b.parte[Batalla.MIO] > 0) { double f = (b.fuerza(Batalla.MIO) / b.parte[Batalla.MIO] - Batalla.RETIRA) / (1 - Batalla.RETIRA); int n = (int) Math.ceil(Mth.clamp(f, 0, 1) * Batalla.META); g.drawString(font, t("aguante"), x, y, TINTA, false); int a = x + 44, k = n <= 3 && (edad / 10 & 1) == 0 ? 0xFFE8B060 : n <= 3 ? LACRE : 0xFF5B8A4A; for (int i = 0; i < Batalla.META; i++) { int z = a + i * 8; g.fill(z, y + 1, z + 7, y + 6, i < n ? k : 0xFFD8BE8C); } y += 12; }
        g.fill(x, y + 1, px + pw - 8, y + 2, SOMBRA); y += 7;
        Pieza p = quien(), e = b.en(cx, cy); if (toma == null && e != null && e.lado != Batalla.MIO) p = e; int fin = boton() - 4;
        if (p != null) {
            g.blit(HOJA, x, y - 1, 20, 20, p.es.ordinal() * 16, p.lado * 16, 16, 16, 128, 64); g.drawString(font, t("es." + p.es.clave()), x + 25, y, p.lado == Batalla.MIO ? 0xFF1F5F61 : LACRE, false); y = Math.max(y + 21, escribe(g, t("hace." + p.es.clave()), x + 25, y + 10, an - 25, TENUE) + 3); if (sombra(p)) y = escribe(g, t("sombra", p.hace), x, y, an, LACRE); if (p.cortada()) { sena(g, 7, x, y); y = escribe(g, t("cortada"), x + 11, y, an - 11, LACRE) + 1; }
            if (p.lado == Batalla.MIO && b.gano < 0) { sena(g, p.postura.ordinal(), x, y); y = escribe(g, t("postura." + p.postura.name().toLowerCase(Locale.ROOT)), x + 11, y, an - 11, TINTA) + 2; y = pronostico(g, p, x, y, an); }
        }
        Suelo s = b.suelo[cy][cx]; if (y < fin - 18 && s != Suelo.LLANO) y = escribe(g, t("suelo." + s.name().toLowerCase(Locale.ROOT)), x, y, an, TENUE) + 2; Puesto u = b.puesto(cx, cy); if (u != null && y < fin - 18) y = escribe(g, t("puesto." + (u.dueno + 1)), x, y, an, TENUE) + 2;
        if (!piensa.isEmpty() && y < fin - 20) { g.fill(x, y + 1, px + pw - 8, y + 2, SOMBRA); y += 5; g.drawString(font, t("ojo"), x, y, 0xFF1F5F61, false); y += 10; for (Tag q : piensa) { CompoundTag o = (CompoundTag) q; if (y > fin - 18) break; Pieza a = b.de(o.getInt("a")), d = b.de(o.getInt("b")); y = escribe(g, t("ojo." + o.getString("q"), a == null ? "" : t("su." + a.es.clave()), d == null ? "" : t("tu." + d.es.clave())) + " " + t(o.getBoolean("c") ? "claro" : "dudoso"), x, y, an, TINTA) + 1; } } else if (p == null && y < fin - 30) escribe(g, t(b.jornada == 0 ? "empieza" : "nada"), x, y, an, TINTA);
        int by = boton(); boolean si = b.gano < 0; if (si && !moviendo() && y < by - 14) { int n = 0, d = 0; for (Pieza z : b.son) if (z.lado == Batalla.MIO && z.vive()) { n++; if (z.ax != z.x || z.ay != z.y) d++; } String w = t("dadas", d, n); g.drawString(font, w, px + pw - 8 - font.width(w), by - 11, TENUE, false); } g.fill(x, by, px + pw - 8, by + 13, 0xFF17140F); g.fill(x + 1, by + 1, px + pw - 9, by + 12, espera > 0 || moviendo() ? 0xFF6E6250 : LACRE); g.drawCenteredString(font, t(moviendo() ? "mira" : espera > 0 ? "espera" : si ? "voz" : "cierra"), px + pw / 2, by + 3, CREMA);
    }
    /** Si se queda donde se le ordeno, contra quien se topa y como se ve. Con palabras: la guerra no da porcentajes. */
    private int pronostico(GuiGraphics g, Pieza p, int x, int y, int an) {
        int dx = p.x, dy = p.y, tx = toma == p && llega(p, cx, cy) ? cx : p.ax, ty = toma == p && llega(p, cx, cy) ? cy : p.ay; Pieza m = null; double de = 0, ve = 0; p.x = tx; p.y = ty; for (Pieza q : b.son) if (q.lado != Batalla.MIO && q.vive() && !sombra(q) && Batalla.lejos(tx, ty, q.x, q.y) <= Math.max(p.es.alcanza(), q.es.alcanza())) { double v = b.probable(p, q); if (m == null || v * q.es.vale > de) { de = v * q.es.vale; ve = v; m = q; } } double el = m == null || Batalla.lejos(tx, ty, m.x, m.y) > m.es.alcanza() ? 0 : b.probable(m, p); boolean yo = m != null && Batalla.lejos(tx, ty, m.x, m.y) <= p.es.alcanza(); p.x = dx; p.y = dy; if (m == null) return y; if (!yo) ve = 0;
        double r = ve - el; return escribe(g, t("contra", t("su." + m.es.clave()), t(r > .22 ? "bien" : r > -.08 ? "parejo" : r > -.3 ? "mal" : "muymal")), x, y, an, r > .22 ? 0xFF1F6B3A : r > -.08 ? TINTA : LACRE) + 2;
    }
    private void ayuda(GuiGraphics g) {
        int x = x0 - 2, y = height - 14; String[][] l = b.gano >= 0 ? new String[][] {{"cruz", "cierra"}} : toma != null ? new String[][] {{"cruz", "b.aqui"}, {"cuadrado", "b.postura"}, {"circulo", "b.suelta"}} : new String[][] {{"cruz", "b.toma"}, {"cuadrado", "b.postura"}, {"L1", "b.otra"}, {"R1", "voz"}, {"circulo", "b.sale"}};
        boolean m = ArcaneBridge.controllerLive(); for (String[] q : l) { String k = m ? q[0] : switch (q[0]) { case "cruz" -> "Intro"; case "cuadrado" -> "F"; case "L1" -> "Q"; case "R1" -> "E"; default -> "Esc"; }; x += Botones.dibuja(g, font, k, x, y, true) + 3; String s = t(q[1]); g.drawString(font, s, x, y + 2, 0xFFD8C8A8, false); x += font.width(s) + 9; }
    }
    private void fin(GuiGraphics g) {
        boolean si = b.gano == Batalla.MIO; int w = c * N, y = y0 + w / 2 - 26; g.fill(x0, y, x0 + w, y + 52, 0xE8171B22); g.fill(x0, y, x0 + w, y + 2, si ? 0xFF7FD0A0 : LACRE); g.fill(x0, y + 50, x0 + w, y + 52, si ? 0xFF7FD0A0 : LACRE); var s = g.pose(); s.pushPose(); s.translate(x0 + w / 2F, y + 8, 0); s.scale(1.6F, 1.6F, 1); g.drawCenteredString(font, t(si ? "fin.gana" : "fin.pierde"), 0, 0, si ? 0xFFBFF0D0 : 0xFFFFB0A0); s.popPose(); int yy = y + 27; for (FormattedCharSequence l : font.split(Component.literal(t("por." + (si ? "gana." : "pierde.") + b.por)), w - 16)) { g.drawCenteredString(font, l, x0 + w / 2, yy, CREMA); yy += 10; }
    }
    /** Para probar. */ public String estado() { return "jornada " + b.jornada + " lleva " + b.lleva[0] + "-" + b.lleva[1] + " gano " + b.gano + " " + b.por + " toma " + (toma == null ? "-" : toma.es) + " cursor " + cx + "," + cy + " piensa " + piensa; }
    /** Para probar: deja que ordene la misma cabeza que manda al otro lado. */ public void prueba() { if (!puedo()) return; Estratega.ordena(b, Batalla.MIO, Estratega.Manera.DIRECTA, 0, new Random()); voz(); }
}
