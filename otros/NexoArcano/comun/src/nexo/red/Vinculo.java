package nexo.red;

import java.io.*;
import java.net.Socket;
import java.security.*;
import java.util.Arrays;

/**
 * Saludo entre el PC y la tablet.
 * La primera vez, el PC muestra seis números y la persona los escribe en la tablet. Cada número se
 * compromete antes de revelarse (como la clave numérica de Bluetooth): un intruso en la red tiene una
 * posibilidad en un millón, y escuchar el saludo no le sirve para adivinar el código.
 */
public final class Vinculo {
    private static final byte[] MARCA = {'N', 'X', 'A', '1'};
    private static final int CONOCIDO = 0, NUEVO = 1, SI = 1, NO = 0, CIFRAS = 6;

    public interface Claves { byte[] buscar(byte[] idOtro); void guardar(byte[] idOtro, byte[] clave); }
    public interface MuestraCodigo { void mostrar(String codigo); void ocultar(); }
    public interface PideCodigo { String pedir() throws IOException; }
    public static final class CodigoErrado extends IOException { CodigoErrado() { super("el código no coincide"); } }
    public static final class Desconocido extends IOException { Desconocido() { super("aparato sin vincular"); } }

    private Vinculo() {}

    public static Canal desdePC(Socket s, byte[] miId, byte[] idTablet, Claves claves, MuestraCodigo tele) throws IOException {
        try {
            DataInputStream entra = new DataInputStream(new BufferedInputStream(s.getInputStream()));
            DataOutputStream sale = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
            byte[] vieja = claves.buscar(idTablet);
            KeyPair par = Cripto.parEfimero();
            byte[] saludo = unir(MARCA, new byte[] {(byte) (vieja == null ? NUEVO : CONOCIDO)}, miId, Cripto.escribirPublica(par.getPublic()), Cripto.azar(16));
            sale.write(saludo); sale.flush();
            byte[] suyo = leer(entra, 1 + 16 + Cripto.LARGO_PUBLICA + 16);
            if (suyo[0] != SI) throw new Desconocido();
            if (!Arrays.equals(Arrays.copyOfRange(suyo, 1, 17), idTablet)) throw new IOException("respondió otro aparato");
            byte[] h = Cripto.resumen(saludo, suyo);
            byte[] z = Cripto.secreto(par.getPrivate(), Cripto.leerPublica(Arrays.copyOfRange(suyo, 17, 17 + Cripto.LARGO_PUBLICA), par.getPublic()));
            if (vieja == null) {
                String codigo = String.format(java.util.Locale.ROOT, "%06d", Cripto.AZAR.nextInt(1_000_000));
                tele.mostrar(codigo);
                try {
                    for (int i = 0; i < CIFRAS; i++) {
                        byte[] n = Cripto.azar(16);
                        sale.write(compromiso(n, h, 'P', i, codigo.charAt(i))); sale.flush();
                        byte[] c = leer(entra, 32);
                        sale.write(n); sale.flush();
                        byte[] suN = leer(entra, 16);
                        if (!Cripto.iguales(c, compromiso(suN, h, 'T', i, codigo.charAt(i)))) throw new CodigoErrado();
                    }
                } catch (EOFException e) { throw new CodigoErrado(); } finally { tele.ocultar(); }
                vieja = Cripto.derivar(z, h, "nexo vinculo");
                Canal c = abrir(s, entra, sale, z, vieja, h, true);
                confirmar(c);
                claves.guardar(idTablet, vieja);
                return c;
            }
            Canal c = abrir(s, entra, sale, z, vieja, h, true);
            confirmar(c);
            return c;
        } catch (GeneralSecurityException e) { throw new IOException("falló el saludo", e); }
    }

    public static Canal desdeTablet(Socket s, byte[] miId, Claves claves, boolean aceptaNuevos, PideCodigo persona) throws IOException {
        try {
            DataInputStream entra = new DataInputStream(new BufferedInputStream(s.getInputStream()));
            DataOutputStream sale = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
            byte[] saludo = leer(entra, 4 + 1 + 16 + Cripto.LARGO_PUBLICA + 16);
            if (!Arrays.equals(Arrays.copyOf(saludo, 4), MARCA)) throw new IOException("no es Nexo Arcano");
            boolean nuevo = saludo[4] == NUEVO;
            byte[] idPC = Arrays.copyOfRange(saludo, 5, 21), vieja = claves.buscar(idPC);
            boolean pasa = nuevo ? aceptaNuevos : vieja != null;
            KeyPair par = Cripto.parEfimero();
            byte[] mio = unir(new byte[] {(byte) (pasa ? SI : NO)}, miId, Cripto.escribirPublica(par.getPublic()), Cripto.azar(16));
            sale.write(mio); sale.flush();
            if (!pasa) throw new Desconocido();
            byte[] h = Cripto.resumen(saludo, mio);
            byte[] z = Cripto.secreto(par.getPrivate(), Cripto.leerPublica(Arrays.copyOfRange(saludo, 21, 21 + Cripto.LARGO_PUBLICA), par.getPublic()));
            if (nuevo) {
                String codigo = persona.pedir();
                if (codigo == null || codigo.length() != CIFRAS) throw new CodigoErrado();
                try {
                    for (int i = 0; i < CIFRAS; i++) {
                        byte[] c = leer(entra, 32), n = Cripto.azar(16);
                        sale.write(compromiso(n, h, 'T', i, codigo.charAt(i))); sale.flush();
                        byte[] suN = leer(entra, 16);
                        if (!Cripto.iguales(c, compromiso(suN, h, 'P', i, codigo.charAt(i)))) throw new CodigoErrado();
                        sale.write(n); sale.flush();
                    }
                } catch (EOFException e) { throw new CodigoErrado(); }
                vieja = Cripto.derivar(z, h, "nexo vinculo");
            }
            Canal c = abrir(s, entra, sale, z, vieja, h, false);
            confirmar(c);
            if (nuevo) claves.guardar(idPC, vieja);
            return c;
        } catch (GeneralSecurityException e) { throw new IOException("falló el saludo", e); }
    }

    /** Ambos lados demuestran que llegaron a la misma clave antes de dar por hecho el vínculo. */
    private static void confirmar(Canal c) throws IOException {
        c.enviar(new Mensaje(Tipos.HOLA, new byte[] {Tipos.VERSION}));
        Mensaje m = c.recibir();
        if (m.tipo != Tipos.HOLA) throw new IOException("saludo incompleto");
    }

    private static Canal abrir(Socket s, DataInputStream e, DataOutputStream o, byte[] z, byte[] larga, byte[] h, boolean soyPC) throws GeneralSecurityException {
        byte[] base = unir(z, larga);
        byte[] dePC = Cripto.derivar(base, h, "nexo pc a tablet"), deTablet = Cripto.derivar(base, h, "nexo tablet a pc");
        return soyPC ? new Canal(s, e, o, dePC, deTablet) : new Canal(s, e, o, deTablet, dePC);
    }

    private static byte[] compromiso(byte[] azar, byte[] h, char lado, int i, char cifra) throws GeneralSecurityException {
        return Cripto.sello(azar, h, new byte[] {(byte) lado, (byte) i, (byte) cifra});
    }

    private static byte[] leer(DataInputStream e, int n) throws IOException { byte[] b = new byte[n]; e.readFully(b); return b; }
    static byte[] unir(byte[]... p) {
        int n = 0; for (byte[] x : p) n += x.length;
        byte[] r = new byte[n]; n = 0;
        for (byte[] x : p) { System.arraycopy(x, 0, r, n, x.length); n += x.length; }
        return r;
    }
}
