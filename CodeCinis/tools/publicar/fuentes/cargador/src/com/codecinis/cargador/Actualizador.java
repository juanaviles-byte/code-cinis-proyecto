package com.codecinis.cargador;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Lo que la ventana del menú le puede pedir al cargador, y lo que contesta. Se hablan solo con textos, para que el cargador
 * no tenga que cambiar cuando cambie el mod: {@code {"pide": "estado"}} y vuelve un mapa. Nunca lanza nada ni detiene el juego.
 */
public final class Actualizador implements Function<Map<String, String>, Map<String, String>> {
    public static final int ESPERA_MS = 5000;
    private final Deposito dep;
    private final Red red;
    private final String canal;
    /** Lo que está corriendo ahora, para la ventana. */
    private final Map<String, String> fijo = new HashMap<>();
    private String fase = "nada", motivo = "";
    private long bajados, total, desde;
    private int vuelta;
    private Ficha hay;

    /** @param red nulo si la dirección no sirve: el juego anda igual, sin actualizaciones */
    public Actualizador(Deposito dep, Red red, String canal, Ficha enUso, Map<String, String> extra) {
        this.dep = dep;
        this.red = red;
        this.canal = canal;
        fijo.putAll(extra);
        fijo.put("protocolo", "1");
        fijo.put("canal", canal);
        fijo.put("datos", enUso == null ? "0" : String.valueOf(enUso.datos));
    }

    @Override
    public Map<String, String> apply(Map<String, String> m) {
        try {
            switch (m.getOrDefault("pide", "")) {
                case "menu" -> dep.llego();
                case "busca" -> busca("si".equals(m.get("a_mano")));
                case "baja" -> baja();
                case "ahora_no" -> dep.anota("hasta", LocalDate.now().plusDays(1).toString());
                case "avisa" -> dep.anota("avisa", m.getOrDefault("valor", "si"), "hasta", "");
                case "siempre" -> dep.anota("siempre", m.getOrDefault("valor", "no"));
                case "vuelve" -> { dep.vuelve(); synchronized (this) { fase = "nada"; vuelta++; } }
                case "visto" -> dep.anota("aviso", "");
                case "copia" -> { Path p = Copias.guarda(dep.dir, Path.of(m.get("mundo")), Integer.parseInt(m.get("datos"))); return Map.of("copia", p == null ? "" : p.toString()); }
                default -> { }
            }
        } catch (IOException | RuntimeException e) {
            Map<String, String> r = estado();
            r.put("error", String.valueOf(e.getMessage()));
            return r;
        }
        return estado();
    }

    public synchronized Map<String, String> estado() {
        // Más de cinco segundos es lo mismo que no tener internet; lo que llegue después ya no cuenta.
        if (fase.equals("buscando") && System.currentTimeMillis() - desde > ESPERA_MS) { fase = "sin_red"; vuelta++; }
        Map<String, String> r = new HashMap<>(fijo);
        for (String k : new String[] {"activa", "anterior", "siguiente", "aviso", "descartada"}) r.put(k, dep.dato(k));
        r.put("avisa", dep.dato("avisa").equals("no") ? "no" : "si");
        r.put("siempre", dep.dato("siempre").equals("si") ? "si" : "no");
        r.put("callado", dep.dato("avisa").equals("no") || LocalDate.now().toString().compareTo(dep.dato("hasta")) < 0 ? "si" : "no");
        r.put("fase", fase);
        r.put("motivo", motivo);
        r.put("bajados", String.valueOf(bajados));
        r.put("total", String.valueOf(total));
        if (hay != null) {
            r.put("version", hay.version);
            r.put("tamano", String.valueOf(conParche() ? hay.parche.tamano() : hay.tamano));
            for (int i = 0; i < hay.notas.size(); i++) r.put("nota." + (i + 1), hay.notas.get(i));
        }
        return r;
    }

    private boolean conParche() { return hay.parche != null && hay.parche.desde().equals(dep.dato("activa")) && hay.parche.tamano() < hay.tamano * 6 / 10; }

    private void hilo(String n, Runnable r) {
        Thread t = new Thread(r, "Code Cinis " + n);
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private synchronized void busca(boolean aMano) {
        if (fase.equals("buscando") || fase.equals("bajando")) return;
        int mia = ++vuelta;
        fase = "buscando";
        motivo = "";
        hay = null;
        desde = System.currentTimeMillis();
        hilo("busca", () -> {
            String que = "sin_red", por = "";
            Ficha f = null;
            try {
                if (red == null) throw new IOException("sin dirección");
                f = dep.lee(red.trae("indice-" + canal + ".txt", Ficha.MAXIMO));
                que = f.canal.equals(canal) && dep.sirve(f, aMano) ? "hay" : "al_dia";
            } catch (IOException | RuntimeException e) {
                por = String.valueOf(e.getMessage());
            }
            synchronized (this) {
                estado();
                if (mia != vuelta) return;
                fase = que;
                motivo = por;
                hay = que.equals("hay") ? f : null;
            }
        });
    }

    private synchronized void baja() {
        if (hay == null || fase.equals("bajando")) return;
        Ficha f = hay;
        boolean trozo = conParche();
        fase = "bajando";
        motivo = "";
        bajados = 0;
        total = trozo ? f.parche.tamano() : f.tamano;
        hilo("baja", () -> {
            String que = "lista", por = "";
            Path t = dep.dir.resolve(f.archivo + "." + ProcessHandle.current().pid() + ".parcial"), p = dep.dir.resolve(f.archivo + "." + ProcessHandle.current().pid() + ".trozo.parcial");
            try {
                if (Files.getFileStore(dep.dir).getUsableSpace() < f.tamano * 2 + (20L << 20)) throw new IOException("espacio");
                boolean listo = false;
                if (trozo) try {
                    red.baja(f.parche.archivo(), p, f.parche.tamano(), this::avance);
                    if (!Firma.huella(p).equals(f.parche.sha256())) throw new IOException("parche dañado");
                    Parche.aplica(dep.jar(f.parche.desde()), p, t, f.tamano);
                    dep.acepta(f, t);
                    listo = true;
                } catch (IOException | RuntimeException noCalza) {
                    // El parche es solo un atajo: si algo no calza, se baja el JAR entero.
                    synchronized (this) { bajados = 0; total = f.tamano; }
                }
                if (!listo) {
                    red.baja(f.archivo, t, f.tamano, this::avance);
                    dep.acepta(f, t);
                }
            } catch (IOException | RuntimeException e) {
                que = "fallo";
                por = String.valueOf(e.getMessage());
            } finally {
                try {
                    Files.deleteIfExists(t);
                    Files.deleteIfExists(p);
                } catch (IOException e) {
                    // Queda como «parcial» y se limpia en otro arranque.
                }
            }
            synchronized (this) { fase = que; motivo = por; }
        });
    }

    private synchronized void avance(long n) { bajados = n; }
}
