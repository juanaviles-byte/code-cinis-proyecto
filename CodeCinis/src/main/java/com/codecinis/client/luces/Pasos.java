package com.codecinis.client.luces;

import com.codecinis.CodeCinis;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.*;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryUtil;

/**
 * Los programas, los lienzos y el orden en que se dibuja. No usa las clases de sombreado del juego: asi un fallo aqui solo apaga la luz,
 * y nada se compila ni ocupa memoria de video mientras no se pide. Todo pasa por GlStateManager, para que lo que el juego cree que esta
 * puesto siga siendo cierto.
 */
final class Pasos {
    /** Los pasos, en orden. Sirve para medirlos por separado. */ enum Paso { BRILLO, SOMBRA, ONDA, FAROL, RAYOS, MUNDO, COPIA }
    private static final class Programa { int id, u, f, paso, cuanto, donde; }
    private static final class Lienzo { int f, t, w, h; }
    private static final int NIVELES = 5;
    private static Programa claro, baja, sube, sombra, rayos, alto, maximo, onda, farol; private static int vao; private static boolean roto; /** Solo para medir el procesador: da todas las ordenes menos la de pintar. */ static boolean seco;
    private static Lienzo sale, sombras, rayo, lamp; /** La luz del cubo, de ida y de vuelta. */ private static final Lienzo[] ondas = new Lienzo[2]; private static int cual; private static final Lienzo[] cadena = new Lienzo[NIVELES]; private static int ancho, alta; private static boolean conMaximo;
    static final FloatBuffer U = MemoryUtil.memAllocFloat(67 * 4), F = MemoryUtil.memAllocFloat(42 * 4);
    private Pasos() { }
    static boolean roto() { return roto; }

    // ------------------------------------------------------------------ programas
    private static String lee(String n) throws IOException { try (InputStream i = Minecraft.getInstance().getResourceManager().open(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "shaders/luz/" + n))) { return new String(i.readAllBytes(), StandardCharsets.UTF_8); } }
    private static int pieza(int tipo, String n, String s) throws IOException { int i = GL20C.glCreateShader(tipo); GlStateManager.glShaderSource(i, List.of(s)); GL20C.glCompileShader(i); if (GL20C.glGetShaderi(i, GL20C.GL_COMPILE_STATUS) == 0) { String q = GL20C.glGetShaderInfoLog(i); GL20C.glDeleteShader(i); throw new IOException(n + ": " + q); } return i; }
    private static Programa arma(String n, boolean lugar, boolean max) throws IOException {
        String cab = "#version 150\n" + (max ? "#define MAXIMO\n" : "") + lee("comun.glsl") + (lugar ? lee("lugar.glsl") : "") + (max ? lee("volumen.glsl") : ""); int v = pieza(GL20C.GL_VERTEX_SHADER, "pantalla.vsh", "#version 150\n" + lee("pantalla.vsh")), f = pieza(GL20C.GL_FRAGMENT_SHADER, n, cab + lee(n)); Programa p = new Programa(); p.id = GL20C.glCreateProgram();
        GL20C.glAttachShader(p.id, v); GL20C.glAttachShader(p.id, f); GL30C.glBindFragDataLocation(p.id, 0, "sale"); GL20C.glLinkProgram(p.id); GL20C.glDeleteShader(v); GL20C.glDeleteShader(f); if (GL20C.glGetProgrami(p.id, GL20C.GL_LINK_STATUS) == 0) { String q = GL20C.glGetProgramInfoLog(p.id); GL20C.glDeleteProgram(p.id); throw new IOException(n + ": " + q); }
        GlStateManager._glUseProgram(p.id); String[] q = {"Color", "Hondo", "Mapa", "Brillo", "Sombra", "Rayos", "Materia", "Clase", "Onda", "Farol"}; for (int i = 0; i < q.length; i++) { int l = GL20C.glGetUniformLocation(p.id, q[i]); if (l >= 0) GL20C.glUniform1i(l, i); } p.u = GL20C.glGetUniformLocation(p.id, "U"); p.f = GL20C.glGetUniformLocation(p.id, "F"); p.paso = GL20C.glGetUniformLocation(p.id, "Paso"); p.cuanto = GL20C.glGetUniformLocation(p.id, "Cuanto"); p.donde = GL20C.glGetUniformLocation(p.id, "Donde"); return p;
    }
    private static void programas(boolean max) throws IOException {
        if (alto == null) { claro = arma("claro.fsh", false, false); baja = arma("baja.fsh", false, false); sube = arma("sube.fsh", false, false); alto = arma("mundo.fsh", true, false); vao = GlStateManager._glGenVertexArrays(); }
        if (max && maximo == null) { sombra = arma("sombra.fsh", true, false); rayos = arma("rayos.fsh", false, false); onda = arma("onda.fsh", false, true); farol = arma("farol.fsh", true, true); maximo = arma("mundo.fsh", true, true); }
    }

    // ------------------------------------------------------------------ lienzos
    private static Lienzo lienzo(int w, int h, int forma) throws IOException {
        Lienzo l = new Lienzo(); l.w = Math.max(1, w); l.h = Math.max(1, h); l.t = GlStateManager._genTexture(); l.f = GlStateManager.glGenFramebuffers(); RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(l.t);
        GlStateManager._texParameter(3553, 10241, 9729); GlStateManager._texParameter(3553, 10240, 9729); GlStateManager._texParameter(3553, 10242, 33071); GlStateManager._texParameter(3553, 10243, 33071); GlStateManager._texParameter(3553, GL12C.GL_TEXTURE_MAX_LEVEL, 0);
        boolean flota = forma != GL11C.GL_RGBA8 && forma != GL30C.GL_RG8; GlStateManager._texImage2D(3553, 0, forma, l.w, l.h, 0, forma == GL30C.GL_RG8 ? GL30C.GL_RG : forma == GL30C.GL_RGBA16F ? GL11C.GL_RGBA : forma == GL11C.GL_RGBA8 ? GL11C.GL_RGBA : GL11C.GL_RGB, flota ? GL11C.GL_FLOAT : GL11C.GL_UNSIGNED_BYTE, null);
        GlStateManager._glBindFramebuffer(36160, l.f); GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, l.t, 0); int e = GlStateManager.glCheckFramebufferStatus(36160); if (e != 36053) throw new IOException("lienzo " + l.w + "x" + l.h + " incompleto: " + e); return l;
    }
    private static Lienzo suelta(Lienzo l) { if (l != null) { GlStateManager._deleteTexture(l.t); GlStateManager._glDeleteFramebuffers(l.f); } return null; }
    private static void lienzos(int w, int h, boolean max) throws IOException {
        if (w != ancho || h != alta) { sueltaLienzos(); ancho = w; alta = h; }
        if (sale == null) { sale = lienzo(w, h, GL11C.GL_RGBA8); for (int i = 0; i < NIVELES; i++) cadena[i] = lienzo(w >> i + 1, h >> i + 1, GL30C.GL_R11F_G11F_B10F); }
        if (max && sombras == null) { sombras = lienzo(w / 2, h / 2, GL30C.GL_RG8); lamp = lienzo(w / 2, h / 2, GL30C.GL_RGBA16F); nitido(lamp); rayo = lienzo(w / 4, h / 4, GL30C.GL_R11F_G11F_B10F); } else if (!max && sombras != null) { sombras = suelta(sombras); rayo = suelta(rayo); lamp = suelta(lamp); }
        for (int i = 0; i < 2; i++) if (max && ondas[i] == null) { ondas[i] = lienzo(Materia.HOJA, Materia.HOJA, GL30C.GL_RGBA16F); nitido(ondas[i]); GL11C.glClearColor(0, 0, 0, 0); GlStateManager._colorMask(true, true, true, true); GL11C.glClear(16384); } else if (!max) ondas[i] = suelta(ondas[i]);
    }
    private static void nitido(Lienzo l) { RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(l.t); GlStateManager._texParameter(3553, 10241, 9728); GlStateManager._texParameter(3553, 10240, 9728); }
    private static void sueltaLienzos() { lamp = suelta(lamp); sale = suelta(sale); sombras = suelta(sombras); rayo = suelta(rayo); for (int i = 0; i < NIVELES; i++) cadena[i] = suelta(cadena[i]); ancho = alta = 0; }
    /** Al apagarse no queda nada en la tarjeta. */
    static void suelta() { sueltaLienzos(); for (int i = 0; i < 2; i++) ondas[i] = suelta(ondas[i]); for (Programa p : new Programa[] {claro, baja, sube, sombra, rayos, alto, maximo, onda, farol}) if (p != null) GL20C.glDeleteProgram(p.id); claro = baja = sube = sombra = rayos = alto = maximo = onda = farol = null; if (vao != 0) { GlStateManager._glDeleteVertexArrays(vao); vao = 0; } }
    /** Al recargar los recursos se vuelve a intentar. */ static void olvida() { suelta(); roto = false; }

    // ------------------------------------------------------------------ dibujar
    private static void toma(int unidad, int t) { RenderSystem.activeTexture(GL13C.GL_TEXTURE0 + unidad); RenderSystem.bindTexture(t); }
    private static void pinta(Programa p, Lienzo l) { GlStateManager._glBindFramebuffer(36160, l.f); GlStateManager._viewport(0, 0, l.w, l.h); if (!seco) GL11C.glDrawArrays(GL11C.GL_TRIANGLES, 0, 3); }
    private static void usa(Programa p, boolean datos) { GlStateManager._glUseProgram(p.id); if (datos && p.u >= 0) GL20C.glUniform4fv(p.u, U); if (datos && p.f >= 0) GL20C.glUniform4fv(p.f, F); }

    /** Dibuja sobre el lienzo principal del juego. {@code sx, sy} es donde cae el astro en la pantalla; sin rayos no se da ese paso. */
    static void dibuja(RenderTarget m, boolean max, int mapa, boolean conRayos, float sx, float sy, boolean conSombra) {
        if (roto) return;
        try {
            programas(max); lienzos(m.width, m.height, max); GlStateManager._disableBlend(); GlStateManager._disableDepthTest(); GlStateManager._depthMask(false); GlStateManager._disableCull(); GlStateManager._colorMask(true, true, true, true); GlStateManager._glBindVertexArray(vao); toma(1, m.getDepthTextureId()); toma(2, mapa); toma(0, m.getColorTextureId());
            int filtro = m.filterMode; GlStateManager._texParameter(3553, 10241, 9729); GlStateManager._texParameter(3553, 10240, 9729);
            Medidor.abre(Paso.BRILLO); usa(claro, true); pinta(claro, cadena[0]); usa(baja, false); for (int i = 1; i < NIVELES; i++) { toma(0, cadena[i - 1].t); GL20C.glUniform2f(baja.paso, 1F / cadena[i - 1].w, 1F / cadena[i - 1].h); pinta(baja, cadena[i]); }
            usa(sube, false); GlStateManager._enableBlend(); GlStateManager._blendFunc(1, 1); for (int i = NIVELES - 1; i > 0; i--) { toma(0, cadena[i].t); GL20C.glUniform2f(sube.paso, 1F / cadena[i].w, 1F / cadena[i].h); GL20C.glUniform1f(sube.cuanto, .85F); pinta(sube, cadena[i - 1]); } GlStateManager._disableBlend(); Medidor.cierra();
            if (max) {
                Medidor.abre(Paso.SOMBRA); usa(sombra, true); pinta(sombra, sombras); Medidor.cierra();
                if (conRayos) { Medidor.abre(Paso.RAYOS); toma(0, m.getColorTextureId()); usa(rayos, true); GL20C.glUniform2f(rayos.donde, sx, sy); pinta(rayos, rayo); Medidor.cierra(); }
                toma(4, sombras.t); toma(5, rayo.t); toma(6, Materia.telaA()); toma(7, Materia.telaB());
                // La luz avanza un bloque por pasada: dos por cuadro, o una si van muchos cuadros.
                Medidor.abre(Paso.ONDA); usa(onda, true); for (int i = Minecraft.getInstance().getFps() > 110 ? 1 : 2; i > 0; i--) { toma(8, ondas[cual].t); cual ^= 1; pinta(onda, ondas[cual]); } Medidor.cierra();
                toma(8, ondas[cual].t); Medidor.abre(Paso.FAROL); usa(farol, true); pinta(farol, lamp); Medidor.cierra(); toma(9, lamp.t);
            }
            Medidor.abre(Paso.MUNDO); toma(3, cadena[0].t); toma(0, m.getColorTextureId()); Programa p = max ? maximo : alto; usa(p, true); pinta(p, sale); Medidor.cierra();
            // De vuelta, solo el color: la profundidad del juego queda como estaba.
            Medidor.abre(Paso.COPIA); GlStateManager._glBindFramebuffer(36008, sale.f); GlStateManager._glBindFramebuffer(36009, m.frameBufferId); if (!seco) GlStateManager._glBlitFrameBuffer(0, 0, sale.w, sale.h, 0, 0, m.width, m.height, 16384, 9728); Medidor.cierra();
            toma(0, m.getColorTextureId()); GlStateManager._texParameter(3553, 10241, filtro); GlStateManager._texParameter(3553, 10240, filtro);
        } catch (IOException | RuntimeException e) { Medidor.cierra(); roto = true; com.mojang.logging.LogUtils.getLogger().error("Code Cinis: la luz del mundo no anda en este equipo; se apaga y el juego sigue igual", e); suelta(); }
        for (int i = 9; i >= 0; i--) toma(i, 0); GlStateManager._glUseProgram(0); GlStateManager._glBindVertexArray(0); com.mojang.blaze3d.vertex.BufferUploader.invalidate(); m.bindWrite(true); RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.depthMask(true); RenderSystem.enableCull(); RenderSystem.defaultBlendFunc(); RenderSystem.disableBlend();
    }
}
