package nexo.app.tres;

import static android.opengl.GLES30.*;
import java.nio.ByteBuffer;
import nexo.motor.Gl;

final class GlAndroid implements Gl {
    private int parte(int tipo, String c) { int s = glCreateShader(tipo); glShaderSource(s, c); glCompileShader(s); int[] r = new int[1]; glGetShaderiv(s, GL_COMPILE_STATUS, r, 0); if (r[0] == 0) throw new IllegalStateException(glGetShaderInfoLog(s)); return s; }
    @Override public int programa(String v, String f) { int p = glCreateProgram(), a = parte(GL_VERTEX_SHADER, v), b = parte(GL_FRAGMENT_SHADER, f); glAttachShader(p, a); glAttachShader(p, b); glLinkProgram(p); int[] r = new int[1]; glGetProgramiv(p, GL_LINK_STATUS, r, 0); if (r[0] == 0) throw new IllegalStateException(glGetProgramInfoLog(p)); glDeleteShader(a); glDeleteShader(b); return p; }
    @Override public int lugar(int p, String n) { return glGetUniformLocation(p, n); }
    @Override public void usar(int p) { glUseProgram(p); }
    @Override public void entero(int l, int v) { glUniform1i(l, v); }
    @Override public void num(int l, float v) { glUniform1f(l, v); }
    @Override public void vec(int l, int k, int n, float[] v) { if (k == 2) glUniform2fv(l, n, v, 0); else if (k == 3) glUniform3fv(l, n, v, 0); else glUniform4fv(l, n, v, 0); }
    @Override public void mat(int l, float[] m) { glUniformMatrix4fv(l, 1, false, m, 0); }
    private static int una() { int[] r = new int[1]; glGenTextures(1, r, 0); return r[0]; }
    @Override public int arreglo(int lado, int capas, boolean color) {
        int t = una(); glBindTexture(GL_TEXTURE_2D_ARRAY, t); int n = 1; while (lado >> n > 0) n++; glTexStorage3D(GL_TEXTURE_2D_ARRAY, n, color ? GL_SRGB8_ALPHA8 : GL_RGBA8, lado, lado, capas);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_LINEAR); String ex = glGetString(GL_EXTENSIONS); if (color && ex != null && ex.contains("texture_filter_anisotropic")) glTexParameterf(GL_TEXTURE_2D_ARRAY, 0x84FE, 2); return t;
    }
    @Override public void capa(int t, int c, int lado, ByteBuffer d) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, c, lado, lado, 1, GL_RGBA, GL_UNSIGNED_BYTE, d); }
    @Override public void capas(int t, int n, int lado, ByteBuffer d) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, 0, lado, lado, n, GL_RGBA, GL_UNSIGNED_BYTE, d); }
    @Override public void reducir(int t) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); glGenerateMipmap(GL_TEXTURE_2D_ARRAY); }
    @Override public int textura(int w, int h, int tipo) {
        int t = una(); glBindTexture(GL_TEXTURE_2D, t); glTexStorage2D(GL_TEXTURE_2D, 1, tipo == SOMBRA ? GL_DEPTH_COMPONENT16 : GL_RGBA8, w, h);
        if (tipo == SOMBRA) { glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL); }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); return t;
    }
    @Override public void subir(int t, int w, int h, ByteBuffer d) { glActiveTexture(GL_TEXTURE7); glBindTexture(GL_TEXTURE_2D, t); glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, d); }
    @Override public void unir(int u, boolean arr, int t) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(arr ? GL_TEXTURE_2D_ARRAY : GL_TEXTURE_2D, t); }
    @Override public int lienzo(int c, int p, int w, int h) {
        int[] r = new int[1]; glGenFramebuffers(1, r, 0); int f = r[0]; glBindFramebuffer(GL_FRAMEBUFFER, f); if (c != 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, c, 0); else { glDrawBuffers(1, new int[] {GL_NONE}, 0); glReadBuffer(GL_NONE); }
        if (p > 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, p, 0); if (p < 0) { glGenRenderbuffers(1, r, 0); hondos.put(f, r[0]); glBindRenderbuffer(GL_RENDERBUFFER, r[0]); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT16, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, r[0]); }
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("lienzo incompleto"); return f;
    }
    @Override public void enLienzo(int f, int w, int h, boolean c, boolean p, float r, float g, float b) { glBindFramebuffer(GL_FRAMEBUFFER, f); glViewport(0, 0, w, h); glDepthMask(true); glClearColor(r, g, b, 1); glClear((c ? GL_COLOR_BUFFER_BIT : 0) | (p ? GL_DEPTH_BUFFER_BIT : 0)); }
    @Override public int[] malla() { int[] r = new int[3], b = new int[2]; glGenVertexArrays(1, r, 0); glGenBuffers(2, b, 0); r[1] = b[0]; r[2] = b[1]; return r; }
    @Override public void datos(int[] m, ByteBuffer v, int n, ByteBuffer i, int bi, boolean viva) {
        int uso = viva ? GL_STREAM_DRAW : GL_STATIC_DRAW; glBindVertexArray(m[0]); glBindBuffer(GL_ARRAY_BUFFER, m[1]); glBufferData(GL_ARRAY_BUFFER, n * 40, v, uso); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, m[2]); glBufferData(GL_ELEMENT_ARRAY_BUFFER, bi, i, uso);
        for (int k = 0; k < 4; k++) glEnableVertexAttribArray(k); glVertexAttribPointer(0, 3, GL_FLOAT, false, 36, 0); glVertexAttribPointer(1, 4, GL_FLOAT, false, 36, 12); glVertexAttribPointer(2, 2, GL_FLOAT, false, 36, 28); glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, 4, n * 36);
    }
    @Override public void dibujar(int[] m, int n) { glBindVertexArray(m[0]); glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_INT, 0); }
    private int vacio; @Override public void pantalla() { if (vacio == 0) { int[] r = new int[1]; glGenVertexArrays(1, r, 0); vacio = r[0]; } glBindVertexArray(vacio); glDrawArrays(GL_TRIANGLES, 0, 3); }
    @Override public void modo(int m) {
        boolean plano = m == PLANO || m == SUMA; if (plano) { glDisable(GL_DEPTH_TEST); glDisable(GL_CULL_FACE); } else { glEnable(GL_DEPTH_TEST); glEnable(GL_CULL_FACE); } glDepthMask(m != VIDRIO);
        if (m == MOLDE) { glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(2, 3); } else glDisable(GL_POLYGON_OFFSET_FILL);
        if (m == VIDRIO) { glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); } else if (m == SUMA) { glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_COLOR); } else glDisable(GL_BLEND);
    }
    @Override public void borrarTextura(int t) { glDeleteTextures(1, new int[] {t}, 0); }
    /** La profundidad de cada lienzo: se borra con él. */ private final java.util.Map<Integer, Integer> hondos = new java.util.HashMap<>(); @Override public void borrarLienzo(int l) { glDeleteFramebuffers(1, new int[] {l}, 0); Integer h = hondos.remove(l); if (h != null) glDeleteRenderbuffers(1, new int[] {h}, 0); }
    @Override public void borrarMalla(int[] m) { glDeleteVertexArrays(1, m, 0); glDeleteBuffers(2, m, 1); }
}
