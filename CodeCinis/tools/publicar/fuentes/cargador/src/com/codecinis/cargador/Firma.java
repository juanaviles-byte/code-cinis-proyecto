package com.codecinis.cargador;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

/** Firma Ed25519 y huella SHA-256, con lo que trae Java. Aquí solo hay llaves públicas. */
public final class Firma {
    private Firma() { }

    public static List<PublicKey> llaves(String base64) throws GeneralSecurityException {
        List<PublicKey> l = new ArrayList<>();
        for (String s : base64.split(",")) if (!s.isBlank()) l.add(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(s.trim()))));
        return l;
    }

    public static boolean calza(List<PublicKey> llaves, byte[] datos, int desde, byte[] firma) {
        for (PublicKey k : llaves) try {
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(k);
            s.update(datos, desde, datos.length - desde);
            if (s.verify(firma)) return true;
        } catch (GeneralSecurityException e) {
            // Una firma mal hecha es lo mismo que una que no calza.
        }
        return false;
    }

    public static MessageDigest sha() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String huella(Path p) throws IOException {
        MessageDigest d = sha();
        try (InputStream in = Files.newInputStream(p)) {
            byte[] b = new byte[1 << 16];
            for (int n; (n = in.read(b)) > 0; ) d.update(b, 0, n);
        }
        return HexFormat.of().formatHex(d.digest());
    }
}
