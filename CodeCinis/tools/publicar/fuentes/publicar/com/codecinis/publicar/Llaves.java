package com.codecinis.publicar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/** Genera el par de llaves. La privada queda en un archivo aparte y nunca se muestra; la pública se imprime. */
public final class Llaves {
    public static void main(String[] a) throws Exception {
        Path p = Path.of(a[0]).toAbsolutePath();
        if (Files.exists(p)) { System.err.println("Ya existe " + p + ". No se toca: si se pierde esa llave hay que reinstalar el cargador en todos los PC."); System.exit(1); }
        System.out.println(nueva(p));
    }

    public static String nueva(Path p) throws GeneralSecurityException, IOException {
        KeyPair k = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        Files.createDirectories(p.getParent());
        Files.createFile(p);
        try {
            Files.setPosixFilePermissions(p, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException windows) {
            // En Windows la carpeta del usuario ya es solo suya.
        }
        Files.writeString(p, "-----BEGIN PRIVATE KEY-----\n" + Base64.getEncoder().encodeToString(k.getPrivate().getEncoded()) + "\n-----END PRIVATE KEY-----\n", StandardOpenOption.TRUNCATE_EXISTING);
        return Base64.getEncoder().encodeToString(k.getPublic().getEncoded());
    }

    public static PrivateKey lee(Path p) throws GeneralSecurityException, IOException {
        return KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(Files.readString(p).replaceAll("-----[A-Z ]+-----|\\s", ""))));
    }
}
