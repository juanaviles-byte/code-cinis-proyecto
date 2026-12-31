package nexo.red;

import java.math.BigInteger;
import java.security.*;
import java.security.interfaces.*;
import java.security.spec.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Piezas criptográficas del enlace. Solo usa lo que ya traen Java y Android. */
public final class Cripto {
    private Cripto() {}
    static final SecureRandom AZAR = new SecureRandom();
    static final int LARGO_PUBLICA = 65;

    public static byte[] azar(int n) { byte[] b = new byte[n]; AZAR.nextBytes(b); return b; }

    static KeyPair parEfimero() throws GeneralSecurityException {
        KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
        g.initialize(new ECGenParameterSpec("secp256r1"), AZAR);
        return g.generateKeyPair();
    }

    static byte[] escribirPublica(PublicKey k) {
        ECPoint p = ((ECPublicKey) k).getW();
        byte[] r = new byte[LARGO_PUBLICA];
        r[0] = 4;
        copiar(p.getAffineX(), r, 1);
        copiar(p.getAffineY(), r, 33);
        return r;
    }

    private static void copiar(BigInteger n, byte[] destino, int desde) {
        byte[] b = n.toByteArray();
        int sobra = Math.max(0, b.length - 32), largo = b.length - sobra;
        System.arraycopy(b, sobra, destino, desde + 32 - largo, largo);
    }

    /** Lee la clave del otro lado y comprueba que el punto pertenezca de verdad a la curva. */
    static PublicKey leerPublica(byte[] b, PublicKey propia) throws GeneralSecurityException {
        if (b.length != LARGO_PUBLICA || b[0] != 4) throw new InvalidKeyException("clave con otro formato");
        ECParameterSpec curva = ((ECPublicKey) propia).getParams();
        BigInteger x = new BigInteger(1, Arrays.copyOfRange(b, 1, 33)), y = new BigInteger(1, Arrays.copyOfRange(b, 33, 65));
        BigInteger p = ((ECFieldFp) curva.getCurve().getField()).getP();
        BigInteger derecha = x.multiply(x).add(curva.getCurve().getA()).multiply(x).add(curva.getCurve().getB()).mod(p);
        if (x.compareTo(p) >= 0 || y.compareTo(p) >= 0 || !y.multiply(y).mod(p).equals(derecha))
            throw new InvalidKeyException("punto fuera de la curva");
        return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(new ECPoint(x, y), curva));
    }

    static byte[] secreto(PrivateKey mia, PublicKey suya) throws GeneralSecurityException {
        KeyAgreement a = KeyAgreement.getInstance("ECDH");
        a.init(mia);
        a.doPhase(suya, true);
        return a.generateSecret();
    }

    static byte[] resumen(byte[]... partes) throws GeneralSecurityException {
        MessageDigest d = MessageDigest.getInstance("SHA-256");
        for (byte[] p : partes) d.update(p);
        return d.digest();
    }

    static byte[] sello(byte[] clave, byte[]... partes) throws GeneralSecurityException {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(new SecretKeySpec(clave, "HmacSHA256"));
        for (byte[] p : partes) m.update(p);
        return m.doFinal();
    }

    /** Deriva una clave de 32 bytes para un uso concreto (HKDF de un solo bloque). */
    static byte[] derivar(byte[] secreto, byte[] sal, String uso) throws GeneralSecurityException {
        byte[] prk = sello(sal, secreto);
        return sello(prk, uso.getBytes(java.nio.charset.StandardCharsets.UTF_8), new byte[] {1});
    }

    static boolean iguales(byte[] a, byte[] b) { return MessageDigest.isEqual(a, b); }
}
