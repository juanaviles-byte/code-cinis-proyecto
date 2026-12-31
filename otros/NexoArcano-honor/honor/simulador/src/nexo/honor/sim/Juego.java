package nexo.honor.sim;

import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.swing.*;
import nexo.color.Paleta;
import nexo.micelio.*;
import nexo.red.*;

/** Se hace pasar por el juego en el PC de prueba: muestra el código, responde a cada pedido y manda Brasa y vida. */
public final class Juego implements EnlacePC.Oyente {
    static final String[] HONGOS = {"Risueño", "Del revés", "Eco", "Gigante", "Manso", "Farol"}, PARTES = {"Cabeza", "Torso", "Dos brazos", "Piernas"}, PINTAS = {"Cuerpo", "Sombrero", "Motas"}, RAZON = {"", "materiales", "lugar", "mala"};
    private static final Color FONDO = new Color(0x0c1413), PANEL = new Color(0x1a2a28), TINTA = new Color(0xe8dcb8), SUAVE = new Color(0x9fb8b0), VIVO = new Color(0x7ce3db), BIEN = new Color(0xaddf96), NO = new Color(0xf5a866);
    private final JLabel estado = rotulo("Buscando el teléfono…", 26, VIVO), codigo = rotulo(" ", 84, TINTA), demora = rotulo("Demora: —", 18, SUAVE); private final JTextArea pedidos = new JTextArea(9, 34); private final JComboBox<String> juicio = new JComboBox<>(new String[] {"Sí, acepta", "No: faltan materiales", "No: aquí no se puede", "No: mala senda"}); private volatile int decide; private EnlacePC enlace; private final Reparto reparto;
    /** Un pedido repetido se contesta igual y no se hace dos veces. */ private final LinkedHashMap<Integer, Mensaje> hechos = new LinkedHashMap<>(); private volatile int aceptados;
    Juego(File junto) { reparto = new Reparto(junto); }

    public static void main(String[] a) throws Exception {
        boolean sola = a.length > 0 && a[0].equals("--sin-ventana"); File casa = new File(System.getProperty("user.home"), ".nexofungico/pc.properties"); if (sola) casa = File.createTempFile("nexofungico", ".properties"); if (sola) casa.delete(); casa.getParentFile().mkdirs(); ClavesArchivo k = new ClavesArchivo(casa); Juego j = new Juego(carpeta()); j.sola = sola; j.enlace = new EnlacePC(k.id(), k, j, Integer.getInteger("nexo.udp", Tipos.PUERTO_UDP)); for (int i = sola ? 1 : 0; i < a.length; i++) j.enlace.agregarDireccion(a[i]);
        if (!sola) SwingUtilities.invokeAndWait(() -> { JFrame v = j.armar(); v.setLocationRelativeTo(null); v.setVisible(true); }); j.enlace.iniciar(); java.util.Timer reloj = new java.util.Timer(true); reloj.schedule(new TimerTask() { @Override public void run() { j.corre(); } }, 2000, Long.getLong("nexo.cada", 3000)); if (sola) { BufferedReader e = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)); for (String l; (l = e.readLine()) != null; ) { if (l.equals("fin")) break; if (l.startsWith("decide ")) j.decide = Integer.parseInt(l.substring(7)); else if (l.equals("crece")) j.crece(); else j.mandar(l); } j.enlace.detener(); System.exit(0); }
    }
    private boolean sola; private void dice(String t) { if (sola) { System.out.println(t); System.out.flush(); } }
    private static File carpeta() { try { File f = new File(Juego.class.getProtectionDomain().getCodeSource().getLocation().toURI()); return f.isFile() ? f.getParentFile() : f; } catch (java.net.URISyntaxException | RuntimeException e) { return new File("."); } }

    JFrame armar() {
        JFrame v = new JFrame("Nexo Fúngico · Juego de prueba"); JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBackground(FONDO); p.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26)); pedidos.setEditable(false); pedidos.setLineWrap(true); pedidos.setWrapStyleWord(true); pedidos.setFont(new Font("Segoe UI", Font.PLAIN, 19)); pedidos.setBackground(PANEL); pedidos.setForeground(TINTA); pedidos.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        juicio.setFont(new Font("Segoe UI", Font.BOLD, 18)); juicio.addActionListener(e -> decide = juicio.getSelectedIndex()); JPanel r = new JPanel(new GridLayout(4, 2, 10, 6)); r.setOpaque(false); barra(r, "Brasa", 73, n -> "brasa=" + n / 100f); for (int i = 0; i < 3; i++) { int k = i; barra(r, "Vida del esbirro " + (i + 1), 100, n -> "vida-" + k + "=" + n); }
        JPanel mano = new JPanel(new BorderLayout(8, 0)); mano.setOpaque(false); JTextField ip = new JTextField(); ip.setFont(new Font("Segoe UI", Font.PLAIN, 18)); JButton b = new JButton("Buscar en esta dirección"); b.setFont(new Font("Segoe UI", Font.BOLD, 16)); b.addActionListener(e -> { String t = ip.getText().trim(); if (!t.matches("\\d{1,3}(\\.\\d{1,3}){3}")) { aviso("Escribe cuatro números con puntos."); return; } try { enlace.agregarDireccion(t); aviso("Buscando también en " + t + "…"); } catch (java.net.UnknownHostException x) { aviso("Esa dirección no sirve."); } }); mano.add(ip, BorderLayout.CENTER); mano.add(b, BorderLayout.EAST);
        JButton mas = new JButton("Vivero: pasar a la etapa siguiente"); mas.setFont(new Font("Segoe UI", Font.BOLD, 16)); mas.addActionListener(e -> crece());
        for (JComponent c : new JComponent[] {estado, codigo, rotulo("Lo que pidió el teléfono", 18, SUAVE), new JScrollPane(pedidos), rotulo("Qué responde el juego", 18, SUAVE), juicio, r, mas, rotulo("Si no lo encuentra solo", 18, SUAVE), mano, demora}) { c.setAlignmentX(0); p.add(c); p.add(Box.createVerticalStrut(10)); }
        v.setContentPane(p); v.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); v.pack(); v.addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosing(java.awt.event.WindowEvent e) { enlace.detener(); } }); return v;
    }
    private void barra(JPanel p, String t, int ya, java.util.function.IntFunction<String> dato) { JLabel l = rotulo(t + ": " + ya, 17, SUAVE); JSlider s = new JSlider(0, 100, ya); s.setOpaque(false); s.addChangeListener(e -> { l.setText(t + ": " + s.getValue()); if (!s.getValueIsAdjusting()) mandar(dato.apply(s.getValue())); }); p.add(l); p.add(s); }
    private static JLabel rotulo(String t, int tam, Color c) { JLabel l = new JLabel(t); l.setFont(new Font("Segoe UI", Font.BOLD, tam)); l.setForeground(c); return l; }
    /** Lo último dicho de cada cosa: se repite al volver a unirse. */ private final Map<String, String> ultimo = Collections.synchronizedMap(new LinkedHashMap<>());
    private void mandar(String dato) { int en = dato.indexOf('='); if (en > 0) ultimo.put(dato.substring(0, en), dato); new Thread(() -> { if (!enlace.enviar(Mensaje.letras(Tipos.ESTADO, dato))) aviso("Todavía no hay teléfono unido."); }).start(); }

    private static boolean entre(byte[] d, int de, int a, int tope) { if (d.length < a) return false; for (int i = de; i < a; i++) if (d[i] < 0 || d[i] >= tope) return false; return true; }
    /** Revisa cada pedido como lo hará el juego y lo dice en palabras; nulo si está mal hecho. */
    public static String lee(String c, byte[] d) {
        switch (c) {
            case "injertar": { if (d.length != 9 || !entre(d, 5, 9, 6)) return null; StringBuilder s = new StringBuilder("Injertar"); for (int i = 0; i < 4; i++) s.append(i == 0 ? ": " : ", ").append(PARTES[i]).append(' ').append(HONGOS[d[5 + i]]); return s.toString(); }
            case "mezclar": { if (d.length < 1 || d.length > 40 || d[0] < 0 || d[0] >= 36 || d[0] / 6 == d[0] % 6) return null; String n = new String(d, 1, d.length - 1, StandardCharsets.UTF_8); return "Mezclar: manda " + HONGOS[d[0] / 6] + ", acompaña " + HONGOS[d[0] % 6] + (n.isEmpty() ? "" : ", se llama " + n); }
            case "pintar": { if (d.length != 7 || d[1] < 0 || d[1] > 2 || d[0] < 0 || d[6] < 0) return null; int v = 0; int[] g = new int[9]; int n = g[8] = d[6]; for (int i = 2; i < 6; i++) v = v << 8 | d[i] & 255; for (int i = 0; i < 8; i++) n += g[i] = v >>> (28 - 4 * i) & 15; return n < 1 || n > Paleta.GOTAS ? null : "Pintar al esbirro " + (d[0] + 1) + ": " + PINTAS[d[1]] + String.format(" #%06x", Paleta.deGotas(g) & 0xffffff); }
            case "conjurar": return d.length == 1 && (d[0] == 0 || d[0] == 1) ? "Conjuro: " + (d[0] == 0 ? "Chispa" : "Candil") : null;
            case "guardar_esbirro": case "traer_esbirro": return d.length == 1 && d[0] >= 0 && d[0] < TODOS ? (c.startsWith("g") ? "Al vivero el esbirro " : "Traer al esbirro ") + (d[0] + 1) : null;
            case "cuidar": { if (d.length != 2 || d[0] < 0 || d[0] >= TODOS) return null; String[] q = {"comida", "agua", "compañía", "descanso"}, e = {"descuidado", "normal", "bien"}; StringBuilder s = new StringBuilder("Cuidado del esbirro " + (d[0] + 1)); for (int i = 0; i < 4; i++) { int v = d[1] >> 2 * i & 3; if (v > 2) return null; s.append(i == 0 ? ": " : ", ").append(q[i]).append(' ').append(e[v]); } return s.toString(); }
            case "entrenar": return d.length == 2 && d[0] >= 0 && d[0] < TODOS && d[1] >= 0 && d[1] < 4 ? "Entrena el esbirro " + (d[0] + 1) + ": " + Ramas.RAMA[d[1]] : null;
            case "encargar": return d.length == 2 && d[0] >= 0 && d[0] < TODOS && d[1] >= 0 && d[1] < 6 ? "Encargo del esbirro " + (d[0] + 1) + ": " + Encargo.TIPO[d[1]] : null;
            case "sembrar_esbirro": return d.length == 3 && d[0] >= 0 && d[0] < 20 && d[1] >= 0 && d[1] < 6 && (d[2] == -1 || d[2] >= 0 && d[2] < 6 && d[2] != d[1]) ? "Sembrar en la maceta " + (d[0] + 1) + ": " + HONGOS[d[1]] + (d[2] < 0 ? "" : " con " + HONGOS[d[2]]) : null;
            default: return null;
        }
    }
    private static final int TODOS = 23; /** Cuántas veces más rápido que el juego corren los encargos y las siembras. */ private final int rapido = Integer.getInteger("nexo.rapido", 10); private static final int[][] CRECE = {{0, 0}, {3, 2}, {31, 5}, {127, 9}}; private int etapa;
    /** Lo que está pasando: clave del estado, cuándo termina y qué se dice al terminar. */ private static final class Obra { String clave, sigue, fin; long hasta; } private final java.util.List<Obra> obras = new ArrayList<>();
    private void crece() { etapa = (etapa + 1) % 4; mandar("vivero=" + CRECE[etapa][0] + ";" + CRECE[etapa][1]); }
    private void obra(String c, byte[] d) { Obra o = new Obra(); float min; if (c.equals("encargar")) { int s = new Random().nextInt(); int[] v = Encargo.vuelve(d[1], Ramas.JOVEN, 0, true, false, s); min = Encargo.minutos(d[1], Ramas.JOVEN, Ramas.SIN, false, false); o.clave = "encargo-" + d[0]; o.sigue = d[1] + ";"; o.fin = "vuelve-" + d[0] + "=" + d[1] + ";" + v[0] + ";" + v[1] + ";" + v[2]; } else { min = Vivero.BROTA; o.clave = "siembra-" + d[0]; o.sigue = ""; o.fin = o.clave + "=0"; } o.hasta = System.currentTimeMillis() + (long) (min * 60000 / rapido); synchronized (obras) { obras.removeIf(x -> x.clave.equals(o.clave)); obras.add(o); } ultimo.keySet().removeIf(k -> k.equals(o.fin.substring(0, o.fin.indexOf('=')))); }
    private void corre() { long ya = System.currentTimeMillis(); java.util.List<Obra> q; synchronized (obras) { q = new ArrayList<>(obras); } for (Obra o : q) { if (ya >= o.hasta) { synchronized (obras) { obras.remove(o); } ultimo.remove(o.clave); mandar(o.fin); } else mandar(o.clave + "=" + o.sigue + Math.max(1, Math.round((o.hasta - ya) * rapido / 60000f))); } }
    @Override public void mostrar(String c) { dice("codigo " + c); SwingUtilities.invokeLater(() -> { estado.setText("Escribe este código en el teléfono"); codigo.setText(c.substring(0, 3) + " " + c.substring(3)); }); }
    @Override public void ocultar() { SwingUtilities.invokeLater(() -> codigo.setText(" ")); }
    @Override public void conectado(String n, String ip) { dice("unido " + ip); SwingUtilities.invokeLater(() -> { estado.setText("Unido con " + n); estado.setForeground(BIEN); }); if (reparto.hay() != null) enlace.enviar(reparto.oferta()); java.util.List<String> t; synchronized (ultimo) { t = new ArrayList<>(ultimo.values()); } for (String d : t) enlace.enviar(Mensaje.letras(Tipos.ESTADO, d)); }
    @Override public void cortado(String m) { dice("cortado"); SwingUtilities.invokeLater(() -> { estado.setText("Buscando de nuevo"); estado.setForeground(NO); }); }
    @Override public void aviso(String n) { String t = n.replace("La tablet", "El teléfono").replace("en ella", "en él"); dice("aviso " + t); SwingUtilities.invokeLater(() -> { estado.setText(t); estado.setForeground(NO); }); }
    @Override public void demora(double ms) { SwingUtilities.invokeLater(() -> demora.setText(String.format("Demora de ida y vuelta: %.0f ms", ms))); }
    @Override public void llego(Mensaje m) {
        Mensaje parte = reparto.atender(m); if (parte != null) { enlace.enviar(parte); return; } if (m.tipo == Tipos.TEXTO) { enlace.enviar(Mensaje.acuse(m.id())); return; } if (m.tipo != Tipos.PEDIDO || !m.sano()) return; Mensaje ya; synchronized (hechos) { ya = hechos.get(m.id()); } if (ya != null) { enlace.enviar(ya); return; }
        String t = lee(m.clave(), m.datosPedido()); int q = decide; boolean si = t != null && q == 0; Mensaje r = Mensaje.respuesta(m.id(), si, si ? "" : t == null ? "lugar" : RAZON[q]); synchronized (hechos) { hechos.put(m.id(), r); if (hechos.size() > 200) hechos.remove(hechos.keySet().iterator().next()); } enlace.enviar(r); String z = (si ? "SÍ  " : "NO  ") + (t == null ? "no lo conozco: " + m.clave() : t); dice("pedido " + z); if (si) { aceptados++; if (m.clave().equals("encargar") || m.clave().equals("sembrar_esbirro")) obra(m.clave(), m.datosPedido()); } SwingUtilities.invokeLater(() -> { pedidos.insert(z + "\n", 0); pedidos.setCaretPosition(0); });
    }
}
