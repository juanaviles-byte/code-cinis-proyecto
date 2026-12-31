package com.codecinis.core.tumba;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.IntFunction;
import org.junit.jupiter.api.*;

class TumbaTest {
    /** En el mod, las dos listas viven juntas en los recursos; se distinguen por su archivo. */
    static final Path RAIZ = Path.of(System.getProperty("user.dir")).resolve("src/main/resources");
    static final Set<String> APARTE = new HashSet<>();
    static final List<String> PILARES = List.of("alquimia", "vigilia", "sombras", "corrupcion", "virtud", "oficio", "temple");
    static final Map<String, FichaTumba> LISTA = new LinkedHashMap<>();
    static final Map<String, Path> CARPETA = new HashMap<>();
    static List<String> ids;
    static IntFunction<String> nombre;

    @BeforeAll
    static void lee() throws Exception {
        carga(RAIZ, "tumbas.json");
        int antes = LISTA.size();
        carga(RAIZ, "tumbas_reservadas.json");
        APARTE.addAll(new ArrayList<>(LISTA.keySet()).subList(antes, LISTA.size()));
        ids = LISTA.keySet().stream().filter(s -> !s.equals("sin_clase") && !s.equals("cubierta")).toList();
        nombre = n -> n >= 0 && n < ids.size() ? ids.get(n) : null;
    }

    static void carga(Path raiz, String archivo) throws Exception {
        JsonObject o = JsonParser.parseString(Files.readString(raiz.resolve("assets/codecinis/" + archivo))).getAsJsonObject().getAsJsonObject("tumbas");
        for (String id : o.keySet()) {
            JsonObject f = o.getAsJsonObject(id), p = f.getAsJsonObject("placa");
            JsonArray a = f.has("pilares") ? f.getAsJsonArray("pilares") : new JsonArray();
            int[] pil = new int[a.size()];
            for (int i = 0; i < pil.length; i++) pil[i] = PILARES.indexOf(a.get(i).getAsString());
            LISTA.put(id, new FichaTumba(id, f.get("modelo").getAsString(), pil, f.has("necro"),
                    f.has("gema") ? Integer.parseInt(f.get("gema").getAsString().substring(1), 16) : -1, f.has("cubierta_para_otros"),
                    p.get("x").getAsFloat(), p.get("y").getAsFloat(), p.get("z").getAsFloat(), p.get("ancho").getAsFloat()));
            CARPETA.put(id, raiz);
        }
    }

    static EleccionTumba.Vista ve(int clase, int origen, int pilares, boolean dueno) {
        return EleccionTumba.elige(new MarcaTumba(clase, origen, pilares), dueno, nombre, LISTA);
    }

    @Test void cadaClaseTieneSuTumbaYNingunaSeRepite() {
        Set<String> vistos = new HashSet<>();
        for (int n = 0; n < ids.size(); n++) assertTrue(vistos.add(ve(n, -1, 0, true).ficha().modelo()), ids.get(n));
        assertEquals(28, LISTA.values().stream().filter(f -> !APARTE.contains(f.id())).count());
    }

    @Test void laMarcaVaYVuelveIgual() {
        for (int c = -1; c < 128; c++) for (int o = -1; o < 128; o += 7) for (int p = 0; p < 128; p += 5) {
            MarcaTumba m = new MarcaTumba(c, o, p);
            assertEquals(m, MarcaTumba.lee(m.empaca()));
        }
    }

    @Test void sinMarcaODeVersionNuevaSeVeLaLapidaDeSiempre() {
        assertNull(MarcaTumba.lee(0));
        assertNull(MarcaTumba.lee(2L << 56 | 5));
        assertTrue(EleccionTumba.elige(null, true, nombre, LISTA).original());
        assertTrue(EleccionTumba.elige(new MarcaTumba(3, -1, 1), true, nombre, Map.of()).original());
    }

    @Test void cambiarDeClaseDespuesNoCambiaLaTumba() {
        long alMorir = new MarcaTumba(4, 2, 1).empaca();
        var antes = EleccionTumba.elige(MarcaTumba.lee(alMorir), true, nombre, LISTA);
        assertNotEquals(antes.ficha(), ve(9, 4, 3, true).ficha());
        assertEquals(antes, EleccionTumba.elige(MarcaTumba.lee(alMorir), true, nombre, LISTA));
    }

    @Test void claseDesconocidaUsaLaSencillaConGemaDeSuPilar() {
        var v = ve(126, -1, 1 << 4, true);
        assertEquals("sin_clase", v.ficha().id());
        assertEquals(ColorPilar.PILAR[4], v.gema());
    }

    @Test void lasReservadasSoloLasVeSuDueno() {
        for (int n = 0; n < ids.size(); n++) {
            FichaTumba f = LISTA.get(ids.get(n));
            assertEquals(APARTE.contains(f.id()), f.cubierta(), f.id());
            assertEquals(f, ve(n, -1, 0, true).ficha());
            var otro = ve(n, -1, 0, false);
            if (f.cubierta()) {
                assertEquals("cubierta", otro.ficha().id());
                assertEquals(0xFFFFFF, otro.gema());
                assertEquals(ColorPilar.CANTO, ve(0, n, 0, false).canto(), "el canto delata a " + f.id());
            } else assertEquals(f, otro.ficha());
        }
    }

    @Test void violetaSoloParaLoNecro() {
        for (FichaTumba f : LISTA.values()) {
            int c = f.color(), r = c >> 16, g = c >> 8 & 255, b = c & 255;
            if (b > g + 40 && r > g + 40) assertEquals(ColorPilar.NECRO, c, f.id());
        }
        for (int c : ColorPilar.PILAR) assertNotEquals(ColorPilar.NECRO, c);
    }

    @Test void elNombreNuncaSaleDeLaPlaca() {
        for (FichaTumba f : LISTA.values()) for (int w = 1; w <= 200; w++) {
            float e = EleccionTumba.escala(w, f.ancho());
            assertTrue(e <= 0.02F && e * w * 16 <= f.ancho() + 1e-3, f.id());
        }
    }

    @Test void reabreSoloLaPropiaYLaUltima() {
        UUID a = new UUID(1, 1), b = new UUID(2, 2), m1 = new UUID(3, 3), m2 = new UUID(4, 4);
        assertTrue(AvisoTumba.reabre(a, a, m2, m2));
        assertFalse(AvisoTumba.reabre(b, a, m2, m2));
        assertFalse(AvisoTumba.reabre(a, a, m1, m2));
        assertFalse(AvisoTumba.reabre(a, a, m1, null));
    }

    @Test void girarCuatroVecesDejaTodoIgualYUnaLlevaElNorteAlEste() {
        int[] c = new int[32];
        for (int i = 0; i < 4; i++) {
            c[i * 8] = Float.floatToRawIntBits(.25F + i * .125F); c[i * 8 + 1] = Float.floatToRawIntBits(.5F); c[i * 8 + 2] = Float.floatToRawIntBits(0F);
            c[i * 8 + 6] = 0xB000; c[i * 8 + 7] = (-127 & 0xFF) << 16;
        }
        int[] g = Giro.gira(c, 1);
        for (int i = 0; i < 4; i++) {
            assertEquals(1F, Float.intBitsToFloat(g[i * 8]));
            assertEquals(127, (byte) g[i * 8 + 7]);
            assertEquals(0, (byte) (g[i * 8 + 7] >> 16));
            assertEquals(0xB000, g[i * 8 + 6]);
        }
        assertArrayEquals(c, Giro.gira(c, 4));
        assertArrayEquals(c, Giro.gira(g, 3));
    }

    @Test void losModelosCumplenLosLimites() throws Exception {
        for (FichaTumba f : LISTA.values()) {
            Path p = CARPETA.get(f.id()).resolve("assets/codecinis/models/block/tumba/" + f.id() + ".json");
            JsonObject m = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            JsonArray e = m.getAsJsonArray("elements");
            assertTrue(e.size() <= 14, f.id());
            JsonObject b = e.get(0).getAsJsonObject();
            assertEquals("[0,0,0]", b.get("from").toString());
            assertEquals(16, b.getAsJsonArray("to").get(0).getAsInt());
            assertEquals("down", b.getAsJsonObject("faces").getAsJsonObject("down").get("cullface").getAsString(), "sin esto se ve un hoyo en el suelo");
            for (Map.Entry<String, JsonElement> t : m.getAsJsonObject("textures").entrySet()) {
                String s = t.getValue().getAsString();
                if (!s.startsWith("codecinis:")) { assertTrue(s.startsWith("minecraft:block/"), s); continue; }
                String r = "assets/codecinis/textures/" + s.substring(10) + ".png";
                assertTrue(Files.exists(RAIZ.resolve(r)), f.id() + " " + s);
            }
        }
    }
}
