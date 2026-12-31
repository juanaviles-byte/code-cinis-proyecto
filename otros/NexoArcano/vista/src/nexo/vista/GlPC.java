package nexo.vista;

import static org.lwjgl.opengl.GL33C.*;
import java.nio.ByteBuffer;
import nexo.motor.Gl;

final class GlPC implements Gl {
    private int parte(int tipo, String c) { int s = glCreateShader(tipo); glShaderSource(s, c); glCompileShader(s); if (glGetShaderi(s, GL_COMPILE_STATUS) == 0) throw new IllegalStateException(glGetShaderInfoLog(s)); return s; }
    public int programa(String v, String f) { int p = glCreateProgram(); glAttachShader(p, parte(GL_VERTEX_SHADER, v)); glAttachShader(p, parte(GL_FRAGMENT_SHADER, f)); glLinkProgram(p); if (glGetProgrami(p, GL_LINK_STATUS) == 0) throw new IllegalStateException(glGetProgramInfoLog(p)); return p; }
    public int lugar(int p, String n) { return glGetUniformLocation(p, n); }
    public void usar(int p) { glUseProgram(p); }
    public void entero(int l, int v) { glUniform1i(l, v); }
    public void num(int l, float v) { glUniform1f(l, v); }
    public void vec(int l, int k, int n, float[] v) { if (k == 2) glUniform2fv(l, v); else if (k == 3) glUniform3fv(l, v); else glUniform4fv(l, v); }
    public void mat(int l, float[] m) { glUniformMatrix4fv(l, false, m); }
    public int arreglo(int lado, int capas, boolean color) {
        int t = glGenTextures(); glBindTexture(GL_TEXTURE_2D_ARRAY, t); glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, color ? GL_SRGB8_ALPHA8 : GL_RGBA8, lado, lado, capas, 0, GL_RGBA, GL_UNSIGNED_BYTE, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameterf(GL_TEXTURE_2D_ARRAY, 0x84FE, 4); return t;
    }
    public void capa(int t, int c, int lado, ByteBuffer d) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, c, lado, lado, 1, GL_RGBA, GL_UNSIGNED_BYTE, d); }
    public void capas(int t, int n, int lado, ByteBuffer d) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, 0, lado, lado, n, GL_RGBA, GL_UNSIGNED_BYTE, d); }
    public void reducir(int t) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); glGenerateMipmap(GL_TEXTURE_2D_ARRAY); }
    public int textura(int w, int h, int tipo) {
        int t = glGenTextures(); glBindTexture(GL_TEXTURE_2D, t);
        if (tipo == SOMBRA) { glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT16, w, h, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_SHORT, (ByteBuffer) null); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL); }
        else glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, (ByteBuffer) null);
        for (int p : new int[] {GL_TEXTURE_MIN_FILTER, GL_TEXTURE_MAG_FILTER}) glTexParameteri(GL_TEXTURE_2D, p, GL_LINEAR); for (int p : new int[] {GL_TEXTURE_WRAP_S, GL_TEXTURE_WRAP_T}) glTexParameteri(GL_TEXTURE_2D, p, GL_CLAMP_TO_EDGE); return t;
    }
    public void subir(int t, int w, int h, ByteBuffer d) { glActiveTexture(GL_TEXTURE7); glBindTexture(GL_TEXTURE_2D, t); glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, d); }
    public void unir(int u, boolean arr, int t) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(arr ? GL_TEXTURE_2D_ARRAY : GL_TEXTURE_2D, t); }
    public int lienzo(int c, int p, int w, int h) {
        int f = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, f);
        if (c != 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, c, 0); else { glDrawBuffer(GL_NONE); glReadBuffer(GL_NONE); }
        if (p > 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, p, 0); if (p < 0) { int r = glGenRenderbuffers(); hondos.put(f, r); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, r); }
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("lienzo incompleto"); return f;
    }
    public void enLienzo(int f, int w, int h, boolean c, boolean p, float r, float g, float b) { glBindFramebuffer(GL_FRAMEBUFFER, f); glViewport(0, 0, w, h); glDepthMask(true); glClearColor(r, g, b, 1); glClear((c ? GL_COLOR_BUFFER_BIT : 0) | (p ? GL_DEPTH_BUFFER_BIT : 0)); }
    public int[] malla() { return new int[] {glGenVertexArrays(), glGenBuffers(), glGenBuffers()}; }
    public void datos(int[] m, ByteBuffer v, int n, ByteBuffer i, int bi, boolean viva) {
        glBindVertexArray(m[0]); glBindBuffer(GL_ARRAY_BUFFER, m[1]); glBufferData(GL_ARRAY_BUFFER, v, viva ? GL_STREAM_DRAW : GL_STATIC_DRAW); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, m[2]); glBufferData(GL_ELEMENT_ARRAY_BUFFER, i, viva ? GL_STREAM_DRAW : GL_STATIC_DRAW);
        for (int k = 0; k < 4; k++) glEnableVertexAttribArray(k); glVertexAttribPointer(0, 3, GL_FLOAT, false, 36, 0); glVertexAttribPointer(1, 4, GL_FLOAT, false, 36, 12); glVertexAttribPointer(2, 2, GL_FLOAT, false, 36, 28); glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, 4, n * 36L);
    }
    public void dibujar(int[] m, int n) { glBindVertexArray(m[0]); glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_INT, 0); }
    private int vacio; public void pantalla() { if (vacio == 0) vacio = glGenVertexArrays(); glBindVertexArray(vacio); glDrawArrays(GL_TRIANGLES, 0, 3); }
    public void modo(int m) {
        if (m == PLANO || m == SUMA) glDisable(GL_DEPTH_TEST); else glEnable(GL_DEPTH_TEST); glDepthMask(m != VIDRIO); if (m == NORMAL || m == MOLDE || m == VIDRIO) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE);
        if (m == MOLDE) { glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(2, 3); } else glDisable(GL_POLYGON_OFFSET_FILL);
        if (m == VIDRIO) { glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); } else if (m == SUMA) { glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_COLOR); } else glDisable(GL_BLEND);
    }
    public void borrarTextura(int t) { glDeleteTextures(t); }
    /** La profundidad de cada lienzo: se borra con él. */ private final java.util.Map<Integer, Integer> hondos = new java.util.HashMap<>(); public void borrarLienzo(int l) { glDeleteFramebuffers(l); Integer h = hondos.remove(l); if (h != null) glDeleteRenderbuffers(h); }
    public void borrarMalla(int[] m) { glDeleteVertexArrays(m[0]); glDeleteBuffers(m[1]); glDeleteBuffers(m[2]); }
}
