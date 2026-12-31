package com.codecinis.publicar;

import com.codecinis.cargador.Parche;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

/** Busca en el JAR nuevo los pedazos que ya estaban en el anterior. Los sonidos y dibujos que no cambian salen gratis. */
public final class HaceParche {
    private static final int B = 32;
    private static final long M = 1_000_003;

    public static void hace(Path viejo, Path nuevo, Path parche) throws IOException {
        byte[] v = Files.readAllBytes(viejo), n = Files.readAllBytes(nuevo);
        Map<Long, Integer> donde = new HashMap<>();
        for (int i = 0; i + B <= v.length; i += B) donde.putIfAbsent(suma(v, i), i);
        long alta = 1;
        for (int i = 1; i < B; i++) alta *= M;
        try (DataOutputStream s = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(parche))))) {
            s.writeInt(Parche.MARCA);
            int suelto = 0, i = 0;
            long h = n.length >= B ? suma(n, 0) : 0;
            while (i + B <= n.length) {
                Integer j = donde.get(h);
                int a = i, b = j == null ? 0 : j, fin = i;
                if (j != null) {
                    int k = 0;
                    while (i + k < n.length && j + k < v.length && n[i + k] == v[j + k]) k++;
                    if (k >= B) {
                        fin = i + k;
                        while (a > suelto && b > 0 && n[a - 1] == v[b - 1]) { a--; b--; }
                    }
                }
                if (fin > i) {
                    nuevos(s, n, suelto, a);
                    s.writeByte(1);
                    s.writeInt(b);
                    s.writeInt(fin - a);
                    suelto = i = fin;
                    if (i + B <= n.length) h = suma(n, i);
                } else {
                    if (i + B < n.length) h = (h - (n[i] + 129L) * alta) * M + n[i + B] + 129L;
                    i++;
                }
            }
            nuevos(s, n, suelto, n.length);
            s.writeByte(0);
        }
    }

    private static void nuevos(DataOutputStream s, byte[] n, int de, int a) throws IOException {
        if (a <= de) return;
        s.writeByte(2);
        s.writeInt(a - de);
        s.write(n, de, a - de);
    }

    private static long suma(byte[] b, int i) {
        long h = 0;
        for (int k = 0; k < B; k++) h = h * M + b[i + k] + 129L;
        return h;
    }
}
