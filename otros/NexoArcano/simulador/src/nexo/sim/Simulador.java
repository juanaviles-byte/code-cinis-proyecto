package nexo.sim;

import java.awt.*;
import java.io.*;
import java.util.*;
import javax.swing.*;
import nexo.red.*;

/** Se hace pasar por el juego: muestra el código, el texto y el signo que manda la tablet. */
public final class Simulador implements EnlacePC.Oyente {
    static final String FRASE = "¡El ñandú comió piñones, qué güeno! ÁÉÍÓÚÜÑ ¿áéíóúüñ?";
    private static final Color FONDO = new Color(0x1d140e), PANEL = new Color(0x36291f), TINTA = new Color(0xf6e8cc), SUAVE = new Color(0xd0ba99), COBRE = new Color(0xf5a866), BIEN = new Color(0xaddf96);
    private final JLabel estado = rotulo("Buscando la tablet…", 26, COBRE), codigo = rotulo(" ", 84, TINTA), demora = rotulo("Demora: —", 18, SUAVE);
    private final JTextArea texto = new JTextArea(7, 30);
    private final Mundo mundo = new Mundo(); private static final String[] RAZON = {"", "materiales", "lugar", "mala"}; private final JComboBox<String> juicio = new JComboBox<>(new String[] {"Sí, acepta", "No: faltan materiales", "No: no es el lugar", "No: mala senda"}); private volatile int decide;
    private final java.util.List<Double> tiempos = new ArrayList<>();
    private EnlacePC enlace; private final nexo.red.Reparto reparto = new nexo.red.Reparto(carpeta()); private int enviado = -1;
    /** Los mismos libros que la app, con su orden y sus nombres: salen de «lista.txt» y de las fichas comunes, que van dentro del simulador. */
    static final String[][] LIBROS = libros();
    private static String[][] libros() { try { java.util.List<String[]> l = new ArrayList<>(); for (String id : nexo.ficha.Ficha.lista(texto("aspectos/lista.txt", "motor/recursos/aspectos/lista.txt"))) l.add(new String[] {id, nexo.ficha.Ficha.leer(texto("comun/fichas/" + id + ".txt", "comun/recursos/fichas/" + id + ".txt")).nombre}); return l.toArray(new String[0][]); } catch (IOException e) { throw new UncheckedIOException(e); } }
    /** Dentro del simulador armado, o de la carpeta del proyecto si se corre suelto. */
    private static String texto(String dentro, String fuera) throws IOException { try (InputStream e = Simulador.class.getResourceAsStream("/" + dentro)) { return new String(e != null ? e.readAllBytes() : java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(fuera)), java.nio.charset.StandardCharsets.UTF_8); } }
    /** La app nueva se busca junto al simulador. */
    private static File carpeta() { try { File f = new File(Simulador.class.getProtectionDomain().getCodeSource().getLocation().toURI()); return f.isFile() ? f.getParentFile() : f; } catch (java.net.URISyntaxException | RuntimeException e) { return new File("."); } }

    public static void main(String[] a) throws Exception {
        File casa = new File(System.getProperty("user.home"), ".nexoarcano/simulador.properties");
        ClavesArchivo claves = new ClavesArchivo(casa);
        Simulador s = new Simulador();
        s.enlace = new EnlacePC(claves.id(), claves, s);
        for (String ip : a) s.enlace.agregarDireccion(ip);
        SwingUtilities.invokeAndWait(s::armar);
        s.enlace.iniciar();
    }

    private void armar() {
        JFrame v = new JFrame("Nexo Arcano · Simulador del juego");
        JPanel izq = columna(), der = columna(), todo = new JPanel(new BorderLayout(18, 0));
        todo.setBackground(FONDO); todo.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        texto.setEditable(false); texto.setLineWrap(true); texto.setWrapStyleWord(true);
        texto.setFont(new Font("Segoe UI", Font.PLAIN, 20)); texto.setBackground(PANEL); texto.setForeground(TINTA);
        texto.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        for (JComponent c : new JComponent[] {estado, codigo, rotulo("Texto que llegó", 18, SUAVE), new JScrollPane(texto), demora}) { c.setAlignmentX(0); izq.add(c); izq.add(Box.createVerticalStrut(10)); }
        JPanel botones = new JPanel(new GridLayout(0, 2, 8, 8)); botones.setOpaque(false); botones.setAlignmentX(0);
        boton(botones, "El juego pide texto", "pide=letrero");
        boton(botones, "Deja de pedir texto", "pide=nada");
        boton(botones, "Brasa alta", "brasa=1.0");
        boton(botones, "Brasa baja", "brasa=0.12"); boton(botones, "Mala senda", "mala=si"); boton(botones, "Buena senda", "mala=no"); boton(botones, "Trae cuatro metales", "metales=0:6,1:4,8:3,14:2"); boton(botones, "Trae los 22 metales", todos());
        juicio.setFont(new Font("Segoe UI", Font.BOLD, 18)); juicio.addActionListener(e -> decide = juicio.getSelectedIndex()); juicio.setAlignmentX(0); juicio.setMaximumSize(new Dimension(2000, 42)); JComboBox<String> libros = new JComboBox<>(); for (String[] l : LIBROS) libros.addItem(l[1]); libros.setMaximumRowCount(20); libros.setFont(new Font("Segoe UI", Font.BOLD, 18)); libros.setAlignmentX(0); libros.setMaximumSize(new Dimension(2000, 42)); libros.addActionListener(e -> mandar("libro=" + LIBROS[libros.getSelectedIndex()][0])); izq.add(rotulo("Qué libro lleva", 18, SUAVE)); izq.add(libros); izq.add(Box.createVerticalStrut(10));
        izq.add(rotulo("Qué responde el juego", 18, SUAVE)); izq.add(juicio); izq.add(Box.createVerticalStrut(10)); izq.add(botones); izq.add(Box.createVerticalStrut(10));
        JPanel mano = new JPanel(new BorderLayout(8, 0)); mano.setOpaque(false); mano.setAlignmentX(0); JTextField ip = new JTextField(); ip.setFont(new Font("Segoe UI", Font.PLAIN, 18)); JButton b = new JButton("Buscar en esta dirección"); b.setFont(new Font("Segoe UI", Font.BOLD, 16)); b.setFocusPainted(false);
        b.addActionListener(e -> { String t = ip.getText().trim(); if (!t.matches("\\d{1,3}(\\.\\d{1,3}){3}")) { aviso("Escribe la dirección tal como aparece en la tablet."); return; } try { enlace.agregarDireccion(t); aviso("Buscando también en " + t + "…"); } catch (java.net.UnknownHostException x) { aviso("Esa dirección no sirve."); } });
        mano.add(ip, BorderLayout.CENTER); mano.add(b, BorderLayout.EAST); izq.add(rotulo("Si no la encuentra sola", 18, SUAVE)); izq.add(mano);
        for (JComponent c : new JComponent[] {rotulo("Tu mundo", 18, SUAVE), mundo}) { c.setAlignmentX(0); der.add(c); der.add(Box.createVerticalStrut(10)); }
        todo.add(izq, BorderLayout.CENTER); todo.add(der, BorderLayout.EAST);
        v.setContentPane(todo); v.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); v.pack(); v.setLocationRelativeTo(null); v.setVisible(true);
        v.addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosing(java.awt.event.WindowEvent e) { enlace.detener(); } });
    }

    /** El único juego de mentira: revisa lo mismo que revisará el juego, clave conocida y datos del tamaño justo. Las pruebas de las dos vistas pasan por aquí. */
    private static final java.util.List<String> PROPUESTOS = java.util.Arrays.asList("plazo", "voto", "escudo", "camino", "cinturon", "aleacion", "formacion", "sello", "par", "guardias", "urna", "senal", "constructo", "sentencia", "pulso", "tiro", "incienso", "rodeo", "pendon", "frontera", "niebla", "forjar", "incrustar");
    public static boolean valido(String c, byte[] d) {
        switch (c) {
            case "verter": return d.length == 2 && d[0] >= 0 && d[0] < 4 && d[1] >= 0 && d[1] < 4 && d[0] != d[1];
            case "juicio": return d.length == 1 && d[0] >= 0 && d[0] <= 100;
            case "eslabones": { if (d.length != 5) return false; int v = 0; for (byte b : d) if (b >= 0 && b < 5) v |= 1 << b; return v == 31; }
            // Los que siguen son propuestas: el juego todavía no los tiene. Aquí se aceptan para poder probar el libro.
            case "plazo": return d.length == 1 && d[0] >= 1 && d[0] <= 3;
            case "voto": { if (d.length < 1 || d.length > 3) return false; int v = 0; for (byte b : d) { if (b < 0 || b > 2 || (v >> b & 1) == 1) return false; v |= 1 << b; } return true; }
            case "escudo": return d.length == 1 && (d[0] == 0 || d[0] == 1);
            case "camino": return d.length > 0 && d.length <= 64;
            case "cinturon": { if (d.length != 4) return false; int v = 0; for (byte b : d) if (b >= 0 && b < 4) v |= 1 << b; return v == 15; }
            case "aleacion": return d.length == 2 && d[0] >= 0 && d[0] < d[1] && d[1] < 4;
            case "formacion": { if (d.length != 5) return false; boolean una = false; for (byte b : d) { if (b < 0 || b > 2) return false; una |= b != 2; } return una; }
            case "sello": { if (d.length < 9 || d.length > 49 || d[0] < 0 || d[0] > 2) return false; java.util.Set<Integer> ya = new java.util.HashSet<>(); for (int i = 1; i < d.length; i++) { int a = d[i] & 255, b = d[i + 1 < d.length ? i + 1 : 1] & 255; if (!ya.add(a) || Math.abs(a % 16 - b % 16) + Math.abs(a / 16 - b / 16) != 1) return false; } return true; }
            case "par": return d.length == 2 && d[0] >= 0 && d[0] < d[1] && d[1] < 4;
            case "incienso": return d.length == 3 && d[0] >= 0 && d[0] < 3 && d[1] >= 0 && d[1] < 6 && d[2] >= 0 && d[2] < 6 && d[1] != d[2];
            case "pulso": { if (d.length < 3 || d.length > 6) return false; for (byte b : d) if (b < 2 || b > 40) return false; return true; }
            case "rodeo": { if (d.length != 17 || d[0] < 0 || d[0] > 1) return false; for (int i = 1; i < 17; i++) if ((d[i] & 255) >= 160) return false; for (int i = 2; i < 17; i++) if (i != 9 && Math.max(Math.abs((d[i] & 15) - (d[i - 1] & 15)), Math.abs((d[i] >> 4 & 15) - (d[i - 1] >> 4 & 15))) > 6) return false; for (int i = 2; i < 17; i++) if (d[i] != d[1]) return true; return false; }
            case "pendon": { if (d.length != 25 || d[24] < 0 || d[24] > 2) return false; for (int i = 0; i < 24; i++) if (d[i] != 0) return true; return false; }
            case "frontera": { if (d.length != 8) return false; float n = 0; for (int i = 0; i < 8; i++) { if (d[i] < 22 || d[i] > 60) return false; n += d[i] * d[(i + 1) % 8]; } return Math.abs(n / (8 * 42 * 42) - 1) < .04f; }
            case "niebla": { if (d.length != 32) return false; int n = 0; for (byte b : d) n += Integer.bitCount(b & 255); return n == 90; }
            case "forjar": return nexo.herreria.Taller.vale(d);
            case "incrustar": return d.length == 1 && d[0] >= 0 && d[0] < 3;
            case "tiro": { if (d.length != 3) return false; for (byte b : d) if (b < 0 || b > 2) return false; return true; }
            case "sentencia": case "guardias": { if (d.length != 3) return false; int v = 0; for (byte b : d) if (b >= 0 && b < 3) v |= 1 << b; return v == 7; }
            case "urna": return d.length == 1 && d[0] >= 0 && d[0] < 3;
            case "senal": { if (d.length < 3 || d.length > 8 || d[0] < 0 || d[0] > 3) return false; for (int i = 1; i < d.length; i++) for (int j = 1; j < i; j++) if (d[i] == d[j]) return false; return true; }
            case "constructo": { if (d.length != 5) return false; for (byte b : d) if (b < 0 || b > 2) return false; return true; }
            case "juramento": case "marca": { if (d.length != Tipos.LADO_SIGNO * Tipos.LADO_SIGNO) return false; int n = 0; for (byte b : d) if ((b & 255) > 90) n++; return n > 0; }
        }
        return c.equals("trazo:chispa") || c.equals("trazo:candil") ? d.length == Tipos.LADO_SIGNO * Tipos.LADO_SIGNO : c.equals("proyectar") ? d.length == 1 && d[0] >= 0 && d[0] < 4 : c.equals("sembrar") ? d.length > 0 && d.length <= 48 : c.equals("recoger-ritual"); }
    private static String todos() { StringBuilder s = new StringBuilder("metales="); for (int i = 0; i < nexo.herreria.Aleacion.MATERIAL.length; i++) s.append(i == 0 ? "" : ",").append(i).append(":9"); return s.toString(); }
    private void mandar(String dato) { new Thread(() -> { if (!enlace.enviar(Mensaje.letras(Tipos.ESTADO, dato))) aviso("Todavía no hay tablet conectada."); }).start(); }
    private void boton(JPanel p, String t, String dato) {
        JButton b = new JButton(t); b.setFont(new Font("Segoe UI", Font.BOLD, 16)); b.setFocusPainted(false);
        b.addActionListener(e -> mandar(dato));
        p.add(b);
    }
    private static JPanel columna() { JPanel p = new JPanel(); p.setOpaque(false); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); return p; }
    private static JLabel rotulo(String t, int tam, Color c) { JLabel l = new JLabel(t); l.setFont(new Font("Segoe UI", Font.BOLD, tam)); l.setForeground(c); return l; }
    private static void ui(Runnable r) { SwingUtilities.invokeLater(r); }

    @Override public void mostrar(String c) { ui(() -> { estado.setText("Escribe este código en la tablet"); estado.setForeground(COBRE); codigo.setText(c.substring(0, 3) + " " + c.substring(3)); }); }
    @Override public void ocultar() { ui(() -> codigo.setText(" ")); }
    @Override public void conectado(String nombre, String ip) { synchronized (tiempos) { tiempos.clear(); } ui(() -> { estado.setText("Conectado con " + nombre); estado.setForeground(BIEN); }); }
    @Override public void cortado(String m) { ui(() -> { estado.setText("Buscando de nuevo: " + m); estado.setForeground(COBRE); }); }
    @Override public void aviso(String t) { ui(() -> { estado.setText(t); estado.setForeground(COBRE); }); }

    @Override public void demora(double ms) {
        double mitad, peor;
        synchronized (tiempos) {
            tiempos.add(ms); if (tiempos.size() > 60) tiempos.remove(0);
            java.util.List<Double> o = new ArrayList<>(tiempos); Collections.sort(o);
            mitad = o.get(o.size() / 2); peor = o.get(o.size() - 1);
        }
        ui(() -> demora.setText(String.format("Demora de ida y vuelta: %.0f ms · la peor: %.0f ms", mitad, peor)));
    }

    @Override public void llego(Mensaje m) {
        Mensaje parte = reparto.atender(m); if (parte != null) { enlace.enviar(parte); if (parte.tipo == Tipos.PARTE) { nexo.red.Version v = reparto.hay(m.datos[8]); int va = v == null ? 0 : (int) ((java.nio.ByteBuffer.wrap(parte.datos).getInt(4) + parte.datos.length - 8L) * 100 / v.largo); if (va != enviado) { enviado = va; ui(() -> { estado.setText(va == 100 ? "La app nueva ya está en la tablet" : "Enviando la app nueva: " + va + " %"); estado.setForeground(BIEN); }); } } return; }
        if (m.tipo == Tipos.TEXTO) {
            String t = m.textoConId();
            enlace.enviar(Mensaje.acuse(m.id()));
            ui(() -> texto.setText(t + (t.equals(FRASE) ? "\n\n✓ Llegó idéntico, con ñ y tildes." : "")));
        } else if (m.tipo == Tipos.PEDIDO && m.sano()) {
            String c = m.clave(); byte[] d = m.datosPedido(); int que = decide; boolean bueno = valido(c, d), si = bueno && (que == 0 || c.equals("recoger-ritual")); enlace.enviar(Mensaje.respuesta(m.id(), si, si ? "" : bueno ? RAZON[que] : "lugar"));
            ui(() -> { if (!si) { estado.setText("El juego dijo que no"); estado.setForeground(COBRE); return; } estado.setText("El juego dijo que sí"); estado.setForeground(BIEN); if (c.startsWith("trazo:")) mundo.arde(c.substring(6), d); else if (c.equals("proyectar")) mundo.proyecta(d[0]); else if (c.equals("recoger-ritual")) mundo.vacio(); else if (c.equals("verter")) mundo.frasco(d[0], d[1]); else if (c.equals("juicio")) mundo.juzga(d[0]); else if (c.equals("eslabones")) mundo.ordena(d); else if (c.equals("juramento")) mundo.jura(d); else if (c.equals("marca")) mundo.marca(d); else if (PROPUESTOS.contains(c)) estado.setText("Aceptado: «" + c + "» es una propuesta, el juego todavía no lo tiene"); else { int[] q = new int[d.length]; for (int i = 0; i < q.length; i++) q[i] = d[i] & 255; mundo.siembra(q); } });
        }
    }
}
