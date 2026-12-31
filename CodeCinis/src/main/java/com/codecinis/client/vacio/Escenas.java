package com.codecinis.client.vacio;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;

/**
 * Lo que se mueve sobre cada dibujo quieto: dos o tres detalles, en los mismos pixeles del dibujo. Nunca se ve quien lo hace. Las medidas
 * son las de la lamina, de 192 por 108.
 */
final class Escenas {
    private static final int TINTA = 0xFF1A1412, PAPEL = 0xFFC9BEA8;
    private Escenas() { }
    private static void c(GuiGraphics g, double x, double y, double w, double h, int color) { int X = (int) Math.round(x), Y = (int) Math.round(y); g.fill(X, Y, X + (int) w, Y + (int) h, color); }
    private static int al(float a, int rgb) { return (int) (Mth.clamp(a, 0, 1) * 255) << 24 | rgb & 0xFFFFFF; }
    private static int azar(int a, int b) { int h = a * 73856093 ^ b * 19349663; h ^= h >>> 13; return h * 1274126177 >>> 8 & 0xFFFF; }
    /** De 0 a 1 entre esos dos momentos. */ private static float de(float t, float a, float b) { return Mth.clamp((t - a) / (b - a), 0, 1); }

    private static void nieve(GuiGraphics g, float t, int n, int y1, float cae) { for (int i = 0; i < n; i++) { float v = .16F + azar(i, 3) % 100 / 420F, y = (azar(i, 1) % 108 + t * v * cae) % y1, x = azar(i, 2) % 192 + Mth.sin(t * .02F + i) * 3; c(g, x, y, 1, 1, al(.35F + azar(i, 5) % 50 / 100F, 0xE8ECF2)); } }
    private static void llama(GuiGraphics g, float t, int x, int y) { int h = 3 + (azar((int) (t / 5), 7) % 5 == 0 ? 1 : 0); c(g, x - 1, y - h - 1, 3, h + 1, 0xFFB8AE9E); c(g, x, y - h, 1, h, 0xFF000000); c(g, x, y - h - 2, 1, 1, 0xFFE8E2D4); }
    /** Una estrella que estaba y ya no. */
    private static void falta(GuiGraphics g, float t, int x, int y, float cuando) { if (t < cuando) { c(g, x, y, 1, 1, 0xFFDCE8FF); c(g, x - 1, y, 3, 1, 0x60DCE8FF); c(g, x, y - 1, 1, 3, 0x60DCE8FF); } }
    private static void letra(GuiGraphics g, int x, int y, int ancho, float k, int color) { int van = (int) (ancho * k); for (int i = 0; i < van; i++) { int q = azar(i, y); if (i % 6 == 5) continue; c(g, x + i, y, 1, 1, color); if (q % 7 == 0) c(g, x + i, y - 1, 1, 1, color); if (q % 9 == 0) c(g, x + i, y + 1, 1, 1, color); } }

    static void mueve(GuiGraphics g, String cual, float t, int eligio, CompoundTag tag) {
        switch (cual) {
            case "umbral" -> { llama(g, t, 96, 56); int o = (int) (de(t, 90, 220) * 3); c(g, 124 + o, 74, 1, 6, 0x500A0A0D); float p = (t * .4F) % 60; if (p < 14) c(g, 98, 57 + p * .7F, 1, 1, 0xFF35313B); }
            case "templo" -> { falta(g, t, 120, 22, 130); falta(g, t, 78, 12, 260); for (int i = 0; i < 4; i++) { float p = (t * .25F + i * 31) % 40; int x = 36 + azar(i, 4) % 15 * 8; c(g, x + Mth.sin(p * .3F + i), 88 - p, 1, 1, al(.35F - p / 120, 0x8C8A92)); } }
            case "nieve" -> nieve(g, t, 46, 108, 1); case "rastro" -> { nieve(g, t, 26, 108, .7F); int i = (int) (t / 6) % 58; if (i < 42) { double a = i / 42.0 * 6.283; c(g, 96 + Math.cos(a) * 62 + i % 2 * 2, 80 + Math.sin(a) * 20, 3, 2, 0xFF3A4050); } c(g, 95, 74 - (azar((int) (t / 4), 2) & 1), 2, 2, 0xFFB08050); }
            case "mesa" -> { for (int i = 0; i < 2; i++) { int x = i == 0 ? 80 : 152; for (int k = 0; k < 4; k++) { float p = (t * .22F + k * 9) % 34; c(g, x + Mth.sin(p * .35F + k) * 1.4F, 61 - p * .5F, 1, 1, al(.4F - p / 85, 0xC8C2B8)); } } if (azar((int) (t / 7), 9) % 11 == 0) c(g, 90, 20, 12, 4, 0x50000000); }
            case "sala" -> { int o = (int) (Mth.sin(t * .015F) * 1.6F); c(g, 95 + o, 24, 1, 56, 0x40000000); float p = de(t, 60, 260); c(g, 64, 78, 22 * p, 1, 0x30B8AE9E); c(g, 66, 80, 26 * p, 1, 0x20B8AE9E); c(g, 119, 40, 3, 38, azar((int) (t / 40), 3) % 3 == 0 ? 0xFF020204 : 0x00000000); }
            case "campo" -> { falta(g, t, 40, 16, 120); for (int i = 0; i < 5; i++) { float p = (t * .5F + i * 47) % 240 - 20; c(g, p, 66 + i * 8, 3 + i, 1, al(.16F, 0x9A98A2)); } }
            case "armas" -> { for (int i = 0; i < 6; i++) { float p = (t * .35F + i * 41) % 230 - 20; c(g, p, 60 + i * 7, 5 + i, 1, al(.14F, 0xB4ACA0)); } int b = (int) (t / 3) % 90; if (b < 6) c(g, 44, 72 - b, 1, 2, 0x90FFFFFF); }
            case "colina" -> { int l = azar((int) (t / 9), 1) % 7 == 0 ? 0x60000000 : 0x18000000; c(g, 142, 42, 5, 5, l); falta(g, t, 60, 18, 150); for (int i = 0; i < 4; i++) { float p = (t * .2F + i * 12) % 46; c(g, 151 + Mth.sin(p * .2F) * 2 + p * .1F, 29 - p * .4F, 1 + (int) (p / 24), 1, al(.4F - p / 120, 0x8C8A92)); } }
            case "pieza" -> { int o = (int) (Mth.sin(t * .03F) * 2); for (int i = 0; i < 5; i++) c(g, 84 + i * 1 + (i > 2 ? o : 0), 14, 1, 26, 0x708C8890); for (int i = 0; i < 6; i++) { float p = (t * .12F + i * 17) % 50; c(g, 88 + azar(i, 2) % 26 + p * .15F, 48 + p * .8F, 1, 1, al(.3F * (1 - p / 50), 0xB8C4E0)); } }
            case "oscuro" -> { float p = de(t, 20, 160); c(g, 60, 66, 1, 1, al(.35F * (1 - p), 0xDCE8FF)); c(g, 128, 40, 1, 1, al(.3F * (1 - de(t, 120, 300)), 0xDCE8FF)); }
            case "puesto" -> { for (int i = 0; i < 6; i++) { float p = (t * .7F + i * 23) % 56; c(g, 92 + i * 8, 86 - p, 1, 5, 0xB0FFFFFF); } falta(g, t, 30, 24, 100); falta(g, t, 164, 40, 220); falta(g, t, 150, 12, 340); }
            case "sombra" -> { llama(g, t, 40, 58); float p = de((t % 200), 150, 166); if (p > 0 && p < 1) { int w = (int) (22 * Math.abs(1 - 2 * p)); if (p < .5F) c(g, 120, 24, w, 24, 0x60000000); else c(g, 120 - w, 24, w, 24, 0x60000000); } }

            // ---------------------------------------------------------- las doce
            case "dia_corregido" -> { float a = de(t, 40, 70), b = de(t, 90, 120), d = de(t, 140, 170); c(g, 83, 37, 18 * a, 1, 0xFF7A2E22); c(g, 69, 58, 14 * b, 1, 0xFF7A2E22); c(g, 99, 79, 16 * d, 1, 0xFF7A2E22); if (d >= 1) { c(g, 103, 92, 1, 2, TINTA); c(g, 102, 94, 1, 1, TINTA); } float p = (t * .3F) % 70; if (p < 10) c(g, 150, 86 + p * .4F, 1, 1, TINTA); }
            case "lista_de_la_casa" -> { int i = (int) (t / 14) % 13; if (i < 9 && i != 3) c(g, 59 + i * 9, 95 - i * 4, 8, 3, 0x70B5480F); }
            case "turno_de_guardia" -> { nieve(g, t, 40, 108, 1); if (azar((int) (t / 6), 3) % 6 == 0) c(g, 137, 36, 6, 8, 0x50000000); float p = t % 170; if (p > 120 && p < 150 && (int) (p / 5) % 2 == 0) { c(g, 89, 49, 5, 5, 0x40FFFFFF); } }
            case "pieza_sin_nombre" -> { float p = de(t, 50, 130), q = de(t, 150, 210); if (p > 0) { c(g, 114, 60, 20 * p, 1, al(p, 0x3E342C)); c(g, 114, 75, 20 * p, 1, al(p, 0x3E342C)); if (p >= 1) { c(g, 133, 60, 1, 16, 0xFF3E342C); c(g, 116, 62, 6, 12, al(q, 0xD8CEBA)); } } int o = (int) (de(t, 230, 250) * 3); c(g, 139 + o, 48, 4, 1, 0xFF3E342C); c(g, 139 + o, 48, 1, 6, 0xFF3E342C); c(g, 142 + o, 48, 1, 6, 0xFF3E342C); }
            case "cuarto_con_letreros" -> { int o = Mth.sin(t * .05F) > .4F ? 1 : 0; c(g, 90 + 12, 12 - o, 2, 1 + o, 0xFFF0E8D4); c(g, 146 + 10, 70 - o, 2, 1 + o, 0xFFF0E8D4); float p = .25F + .2F * Mth.sin(t * .04F); for (int i = 0; i < 6; i++) if (i != 2) c(g, 26 + i * 1.4F, 33, 1, 2, al(p, 0x3E342C)); c(g, 66, 50, 6 * de(t, 40, 60), 1, 0xFF7A2E22); c(g, 148, 66, 6 * de(t, 90, 110), 1, 0xFF7A2E22); }
            case "sin_senal" -> { int s = (int) (t / 2); boolean va = t < 34 || (int) (t / 11) % 9 == 0; int n = va ? 420 : 90; for (int i = 0; i < n; i++) { int x = 42 + azar(i, s) % 96, y = 16 + azar(i + 999, s) % 62; c(g, x, y, 2, 1, azar(i, s + 3) % 2 == 0 ? al(va ? .8F : .35F, 0xB0B4B8) : al(va ? .8F : .35F, 0x14161A)); } if (!va) for (int i = 0; i < 9; i++) { float p = (t * 1.1F + azar(i, 1) % 40) % 20; c(g, 53 + azar(i, 2) % 22, 23 + p, 1, 2, 0x90A8B4C0); } double a = t * .02; c(g, 95 + Math.sin(a) * 3, 28 - Math.cos(a) * 3, 1, 1, 0xFF14161A); c(g, 95 + Math.sin(a) * 2, 28 - Math.cos(a) * 2, 1, 1, 0xFF14161A); c(g, 95, 26, 1, 3, 0xFF14161A); int y = (int) (t * .5F) % 62; c(g, 42, 16 + y, 96, 2, 0x18FFFFFF); }
            case "cocina_ajena" -> { for (int i = 0; i < 4; i++) { int o = Math.round(Mth.sin(t * .05F + i) * .6F); c(g, 19 + i * 6 + o, 40, 3, 4, 0xFFB8B2A8); } float p = (t * .25F) % 90; c(g, 63 + p * .6F, 20, 5, 1, 0x40FFFFFF); int i = (int) (de(t, 30, 190) * 6); for (int k = 0; k < i; k++) c(g, 147, 82 - k * 7, 6, 1, 0xFFE0D8C4); for (int k = 0; k < 3; k++) { float q = (t * .2F + k * 11) % 30; c(g, 73 + Mth.sin(q * .3F + k), 52 - q * .5F, 1, 1, al(.35F - q / 90, 0xE8E2D4)); } }
            case "marcas_a_la_derecha" -> { nieve(g, t, 44, 108, 1.2F); int o = (int) (t / 30) % 6; if (o < 3) { int[][] q = {{40, 100, 30}, {58, 84, 22}, {70, 73, 15}}; c(g, q[o][0] + q[o][2] * .3F, q[o][1] - q[o][2] * .5F, 2, 2, 0xC0E8C890); } else { int[][] q = {{117, 68, 15}, {130, 78, 22}, {150, 92, 30}}; c(g, q[o - 3][0] - q[o - 3][2] * .3F, q[o - 3][1] - q[o - 3][2] * .5F, 2, 2, 0xC0E8C890); } if ((int) (t / 24) % 3 == 0) c(g, 96, 55, 1, 1, 0xFFE8C27A); }
            case "carta_mojada" -> { for (int i = 0; i < 12; i++) { float p = (t * .3F + i * 19) % 120; c(g, 20 + azar(i, 1) % 150 + Mth.sin(p * .1F + i) * 3, 108 - p, 1 + i % 2, 1 + i % 2, al(.3F, 0xA8D8E0)); } for (int i = 0; i < 7; i++) { float x = 30 + i * 22 + Mth.sin(t * .03F + i * 2) * 8; c(g, x, 8 + i % 3 * 5, 12, 1, 0x28C0E8F0); } letra(g, 68, 95, 44, de(t, 40, 200), 0xFF26343A); c(g, 68, 47, 22 * de(t, 30, 50), 1, 0xFF7A2E22); }
            case "casi_seguro" -> { float p = (t * .004F) % 1; for (int i = 0; i < 6; i++) c(g, 158, 55 + (t * .8F + i * 4) % 24, 1, 2, 0xFFD8C49C); int h = (int) (p * 9); c(g, 152, 44, 13, h, 0xFF6E7680); c(g, 151, 82 - h / 2, 15, h / 2, 0xFFC8B48C); letra(g, 26, 105, 14, de(t, 60, 110), TINTA); int i = (int) (t / 12) % 18; if (i < 16) c(g, 23, 12 + i * 6, 18, 5, 0x28B5480F); }
            case "mejor_pensado" -> { float p = .35F + .35F * Mth.sin(t * .08F); c(g, 155, 71, 13, 1, al(p, 0xFFFFFF)); letra(g, 155, 90, 15, de(t, 70, 120), 0xFF14100E); c(g, 126, 88, 16 * de(t, 50, 66), 1, 0xFF14100E); int d = (int) (de(t % 260, 236, 250) * 6); if (d > 0 && d < 6) c(g, 97, 12, d * 8, 84, 0x20FFFFFF); }
            case "cuenta_del_corral" -> { int n = Math.min(8, (int) (t / 18)); for (int i = 0; i < 8; i++) if (i >= n) c(g, 23 + i * 9, 90, 8, 9, PAPEL); else if (i == n - 1) c(g, 24 + i * 9, 91, 1, 7, 0xFFB5480F); if ((int) (t / 50) % 3 == 1) { c(g, 116, 85, 7, 1, PAPEL); c(g, 118, 86, 1, 1, 0xFF3E342C); c(g, 123, 86, 1, 1, 0xFF3E342C); } int q = (int) (t / 6) % 3; c(g, 138 + q, 99, 2, 1, 0x80000000); }
            default -> { } }
    }

    // ------------------------------------------------------------------ escuchar

    private record Suena(int cuando, SoundEvent que, float v, float tono) { }
    private static final Deque<Suena> COLA = new ArrayDeque<>(); private static int reloj;
    private static void s(int c, SoundEvent q, float v, float t) { COLA.add(new Suena(c, q, v, t)); }
    /** Lo que se oye al elegir escuchar: sonidos de Minecraft, bajos, y ninguno que sobresalte. */
    static void suena(String cual) {
        COLA.clear(); reloj = 0; switch (cual) {
            case "dia_corregido" -> { for (int i = 0; i < 7; i++) s(4 + i * 7 + i % 3 * 2, SoundEvents.BRUSH_GENERIC, .25F, 1.7F + i % 2 * .2F); }
            case "lista_de_la_casa" -> { for (int i = 0; i < 9; i++) if (i != 3) s(6 + i * 10, SoundEvents.WOOD_STEP, .3F, .8F + i * .04F); }
            case "turno_de_guardia" -> { for (int i = 0; i < 3; i++) s(10 + i * 11, SoundEvents.WOOD_HIT, .4F, .7F); for (int i = 0; i < 7; i++) s(70 + i * 13, SoundEvents.SNOW_STEP, .28F - i * .03F, .9F); }
            case "pieza_sin_nombre" -> { s(16, SoundEvents.WOOD_PLACE, .12F, .6F); s(24, SoundEvents.WOOD_STEP, .16F, .6F); s(31, SoundEvents.WOOD_STEP, .12F, .55F); }
            case "cuarto_con_letreros" -> { s(12, SoundEvents.BOOK_PAGE_TURN, .3F, .8F); s(28, SoundEvents.BRUSH_GENERIC, .2F, 1.2F); }
            case "sin_senal" -> { for (int i = 0; i < 6; i++) s(4 + i * 22, SoundEvents.WEATHER_RAIN, .1F, 1); }
            case "cocina_ajena" -> { for (int i = 0; i < 9; i++) if (i != 5) s(8 + i * 11, SoundEvents.NOTE_BLOCK_HAT.value(), .1F, .8F); }
            case "marcas_a_la_derecha" -> { for (int i = 0; i < 4; i++) s(14 + i * 34, SoundEvents.NOTE_BLOCK_COW_BELL.value(), .07F, .7F); }
            case "carta_mojada" -> { for (int i = 0; i < 5; i++) s(6 + i * 9, SoundEvents.BRUSH_GENERIC, .15F, .7F); for (int i = 0; i < 6; i++) s(60 + i * 12, SoundEvents.WOOD_STEP, .1F, .5F); }
            case "casi_seguro" -> { for (int i = 0; i < 5; i++) s(4 + i * 9, SoundEvents.SAND_HIT, .12F, 1.6F); s(54, SoundEvents.WOOD_PLACE, .2F, 1.3F); }
            case "cuenta_del_corral" -> { for (int i = 0; i < 8; i++) s(6 + i * 12 + (i == 4 ? 10 : 0), SoundEvents.BRUSH_GENERIC, .2F, 1.9F); }
            default -> { } }
    }
    static void pasa(int edad) { if (COLA.isEmpty()) return; reloj++; while (!COLA.isEmpty() && COLA.peek().cuando <= reloj) { Suena s = COLA.poll(); PantallaVacio.toca(s.que, s.v, s.tono); } }
    static void calla() { COLA.clear(); }
}
