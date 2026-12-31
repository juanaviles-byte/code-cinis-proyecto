package nexo.red;

import java.io.*;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

/** Conexión ya vinculada: cada mensaje viaja cifrado, numerado y comprobado. */
public final class Canal implements Closeable {
    private static final int MAXIMO = 1 << 17;
    private final Socket enchufe;
    private final DataInputStream entra;
    private final DataOutputStream sale;
    private final SecretKeySpec claveSale, claveEntra;
    private long nSale, nEntra;

    Canal(Socket s, DataInputStream entra, DataOutputStream sale, byte[] claveSale, byte[] claveEntra) {
        this.enchufe = s; this.entra = entra; this.sale = sale;
        this.claveSale = new SecretKeySpec(claveSale, "AES");
        this.claveEntra = new SecretKeySpec(claveEntra, "AES");
    }

    private static Cipher cifrador(int modo, SecretKeySpec clave, long numero) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(modo, clave, new GCMParameterSpec(128, ByteBuffer.allocate(12).putInt(0).putLong(numero).array()));
        return c;
    }

    public synchronized void enviar(Mensaje m) throws IOException {
        byte[] claro = new byte[m.datos.length + 1];
        claro[0] = (byte) m.tipo;
        System.arraycopy(m.datos, 0, claro, 1, m.datos.length);
        try {
            byte[] c = cifrador(Cipher.ENCRYPT_MODE, claveSale, nSale++).doFinal(claro);
            byte[] trama = ByteBuffer.allocate(4 + c.length).putInt(c.length).put(c).array();
            sale.write(trama);
            sale.flush();
        } catch (GeneralSecurityException e) { throw new IOException("no se pudo cifrar", e); }
    }

    /** Espera el siguiente mensaje. Si algo no calza, corta: nunca entrega datos dudosos. */
    public Mensaje recibir() throws IOException {
        int largo = entra.readInt();
        if (largo < 17 || largo > MAXIMO) throw new IOException("trama de tamaño imposible");
        byte[] c = new byte[largo];
        entra.readFully(c);
        try {
            byte[] claro = cifrador(Cipher.DECRYPT_MODE, claveEntra, nEntra++).doFinal(c);
            return new Mensaje(claro[0] & 255, java.util.Arrays.copyOfRange(claro, 1, claro.length));
        } catch (GeneralSecurityException e) { throw new IOException("mensaje alterado o clave distinta", e); }
    }

    public void limiteDeSilencio(int ms) throws IOException { enchufe.setSoTimeout(ms); }
    @Override public void close() { try { enchufe.close(); } catch (IOException e) { /* ya estaba cerrado */ } }
}
