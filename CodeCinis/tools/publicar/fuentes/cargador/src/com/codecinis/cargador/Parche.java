package com.codecinis.cargador;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

/**
 * Arma el JAR nuevo con el anterior y lo que cambió. Dentro de un gzip: «CCP1» y órdenes. 1: copia del viejo (desde, cuánto).
 * 2: bytes nuevos (cuánto, los bytes). 0: fin. Quien llama compara después la huella firmada; si no calza, baja el entero.
 */
public final class Parche {
    public static final int MARCA = 0x43435031;

    private Parche() { }

    public static void aplica(Path viejo, Path parche, Path nuevo, long tamano) throws IOException {
        byte[] v = Files.readAllBytes(viejo);
        long van = 0;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(parche)))); OutputStream s = Files.newOutputStream(nuevo)) {
            if (in.readInt() != MARCA) throw new IOException("no es un parche");
            for (int o; (o = in.readByte()) != 0; ) {
                int desde = o == 1 ? in.readInt() : 0, n = in.readInt();
                if (o != 1 && o != 2 || n < 0 || desde < 0 || (van += n) > tamano || o == 1 && (long) desde + n > v.length) throw new IOException("parche dañado");
                if (o == 1) s.write(v, desde, n);
                else s.write(in.readNBytes(n));
            }
        }
    }
}
