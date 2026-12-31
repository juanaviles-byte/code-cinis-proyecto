package com.codecinis.client.libro;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Arma un libro por capas. El esqueleto es igual para todos: lomo con costillas, dos tapas que giran, páginas disparejas,
 * seis cintas y un cierre al costado. Encima van el cuerpo de cada libro (sus colores, su tapa y sus piezas propias, leídos
 * de un archivo), el grosor y el rango. Minerales, huellas y deidades entran después por el mismo camino: cambian
 * materiales por su papel («cantonera», «puntada»…) o suman piezas, sin rehacer nada de lo anterior.
 *
 * <p>Espacios, en píxeles. «raiz»: x a lo ancho (la tapa de adelante queda en +x), y hacia quien lee, z del pie a la
 * cabeza. «frente_tapa» y «atras_tapa»: la tapa vista desde fuera, con x desde el lomo (o desde el canto en la de atrás),
 * y el relieve y z de la cabeza al pie. «frente_hoja» y «atras_hoja»: la página abierta, con x de izquierda a derecha.
 */
final class TomoBuilder {
    /** Píxeles de páginas en cada grosor: 5, 12, 25, 40 y 60 páginas. */
    private static final float[] PAGES = {1.2F, 2.4F, 4, 5.4F, 8.6F};
    static final String[] RIBBONS = {"cinta_roja", "cinta_verde", "cinta_amarilla", "cinta_azul", "cinta_morada", "cinta_celeste"};
    private static final float[] RIBBON_LENGTH = {5.6F, 4.3F, 5.1F, 4.7F, 5.4F, 4.1F};
    static final float[] RIBBON_CLOSED = {2.6F, 4.9F, 7.2F, 9.5F, 11.8F, 14.1F};
    static final float[] RIBBON_OPEN = {11.2F, 8.4F, 5.6F, 4.8F, 7.6F, 10.4F};
    static final int EMBERS = 8;
    static final int ARC = 7;
    static final int MOTES = 8;
    static final int STITCHES = 5;
    static final int SPECKS = 4;
    /** Pasos en que la tinta de un dibujo se escribe sola, antes de quedar completa. */
    static final int WRITE_STAGES = 4;
    /** La punta recién escrita: todavía arde. */
    private static final int HOT_INK = 0xFFFFE9A0;
    private static final int VEIN_WIDTH = 4;
    private static final int VEIN_LENGTH = 17;

    private final JsonObject def;
    private final int thickness;
    private final int rank;
    private final Map<String, Material> local = new HashMap<>();
    private final Map<String, String> alias = new HashMap<>();
    private final Map<Character, String> legend = new HashMap<>();
    private final Map<String, Bone> frames = new HashMap<>();
    private Atlas atlas;
    private Tomo tomo;
    private int seed;
    /** Puntos de dibujo por píxel del libro. Los de clase usan uno; un libro puede pedir un dibujo más fino. */
    private int fino = 1;
    /** La etapa de un libro que cambia de forma al avanzar, de 1 a 5; cero en los demás, que usan ese número como rango. */
    private final int etapa;

    TomoBuilder(JsonObject def, int thickness, int rank) {
        this.def = def;
        this.etapa = GsonHelper.getAsBoolean(def, "etapas", false) ? Math.max(1, Math.min(5, rank)) : 0;
        this.thickness = Math.max(1, Math.min(5, GsonHelper.getAsInt(def, "grosor", thickness)));
        this.rank = etapa > 0 ? 1 : Math.max(1, Math.min(5, rank));
        this.fino = Math.max(1, GsonHelper.getAsInt(def, "fino", 1));
    }

    Tomo build() {
        try {
            return build(256);
        } catch (IllegalStateException tooBig) {
            return build(512);
        }
    }

    private Tomo build(int size) {
        atlas = new Atlas(size);
        atlas.estantes = etapa > 0;
        tomo = new Tomo();
        seed = 17;
        frames.clear();
        local.clear();
        alias.clear();
        legend.clear();
        legend.putAll(Library.LEGEND);
        if (def.has("materiales")) {
            def.getAsJsonObject("materiales").entrySet()
                    .forEach(entry -> local.put(entry.getKey(), Material.read(entry.getValue().getAsJsonObject())));
        }
        if (def.has("leyenda")) {
            def.getAsJsonObject("leyenda").entrySet().forEach(entry -> legend.put(entry.getKey().charAt(0), entry.getValue().getAsString()));
        }
        layers();

        float pages = PAGES[thickness - 1];
        float half = pages / 2;
        float openAngle = GsonHelper.getAsFloat(def, "angulo", 27);
        float inner = Math.max(0.5F, half * (float) Math.tan(Math.toRadians(openAngle)) + 0.15F);
        tomo.id = GsonHelper.getAsString(def, "id", "");
        tomo.thickness = thickness;
        tomo.rank = rank;
        tomo.pages = pages;
        tomo.inner = inner;
        tomo.openAngle = openAngle;
        tomo.sounds = def.has("sonido") ? def.getAsJsonObject("sonido") : new JsonObject();

        Bone root = frame("raiz", null, new Bone("raiz"));
        Bone spine = frame("lomo", root, new Bone("lomo"));
        Bone front = frame("frente", root, new Bone("frente"));
        Bone backHinge = root.child(new Bone("atras_eje"));
        Bone back = frame("atras", backHinge, new Bone("atras").at(0, 0, 20).turned(0, 180, 0));
        Bone frontCover = frame("frente_tapa", front, new Bone("frente_tapa").at(0, -1, 20).turned(180, 0, 0));
        // El mismo lugar, para lo que no sube con la tapa cuando el libro late.
        frame("frente_tapa_quieta", front, new Bone("frente_tapa_quieta").at(0, -1, 20).turned(180, 0, 0));
        Bone frontPage = frame("frente_hoja", front, new Bone("frente_hoja").at(16, 0, 20).turned(0, 180, 0));
        Bone backCover = frame("atras_tapa", back, new Bone("atras_tapa").at(16, -1, 0).turned(0, 0, 180));
        Bone backPage = frame("atras_hoja", back, new Bone("atras_hoja"));
        // «sobre_frente»: como «frente_tapa» con el libro cerrado, pero no gira con la tapa. Para lo que se aparta al abrir.
        tomo.overFront = frame("sobre_frente", root, new Bone("sobre_frente").at(half + 1, 0, 20).turned(180, 0, 90));
        tomo.root = root;
        tomo.quieto = GsonHelper.getAsBoolean(def, "quieto", false);
        tomo.late = GsonHelper.getAsBoolean(def, "late", false);
        // Estos no se abren a medias aunque el Code Cinis desconfíe: no son él.
        tomo.loosePieces = GsonHelper.getAsBoolean(def, "aparte", false);
        tomo.sinCostura = !GsonHelper.getAsBoolean(def, "costura", true);
        tomo.front = front;
        tomo.backHinge = backHinge;

        String frontMaterial = text("tapa_frente", "cuero_a");
        String backMaterial = text("tapa_atras", frontMaterial);
        String liner = text("guarda", "guarda");
        // Un libro con tapas caladas las trae entre sus piezas: pueden tener huecos, o faltarles un pedazo.
        if (!GsonHelper.getAsBoolean(def, "tapas_caladas", false)) {
            Box frontBoard = add(front, frontMaterial, 0, -1, 0, 16, 0, 20, Map.of(3, liner),
                    def.has("portada") ? Map.of(2, Library.rows(def.get("portada"))) : null);
            frontBoard.gridFace = 2;
            Box backBoard = add(back, backMaterial, 0, -1, 0, 16, 0, 20, Map.of(3, liner),
                    def.has("contraportada") ? Map.of(2, turned(Library.rows(def.get("contraportada")))) : null);
            backBoard.gridFace = 2;
        }
        tomo.frontCover = frontCover;

        spine(spine, half, backMaterial);
        if (!GsonHelper.getAsBoolean(def, "hojas_caladas", false)) {
            pages(frontPage, backPage, half, inner);
        }
        glyphs(frontPage, backPage, half, inner);
        vein(root);
        clasp(back, frontCover, pages);
        if (thickness == 4 && GsonHelper.getAsBoolean(def, "cordel", true)) {
            twine(frontCover);
        }
        String corner = text("esquinas", "");
        if (!corner.isEmpty()) {
            corners(frontCover, backCover, corner);
        }
        ribbons(front, back, half);
        int body = tomo.boxCount;
        extras(root, backPage, half, inner);
        tomo.extraCount = tomo.boxCount - body;
        if (def.has("piezas")) {
            for (JsonElement piece : def.getAsJsonArray("piezas")) {
                custom(piece.getAsJsonObject(), null, 0, 0, 0);
            }
        }
        tomo.upload(atlas);
        return tomo;
    }

    /** Las capas que cambian materiales por su papel. El rango enciende lo que ya hay; el quinto lo vuelve ceniza clara. */
    private void layers() {
        if (rank == 3 || rank == 4) {
            alias.put("cantonera", "cantonera_brasa");
            alias.put("hebilla", "hebilla_brasa");
        }
        if (rank == 5) {
            alias.putAll(Library.RANK_FIVE);
            if (def.has("rango5")) {
                def.getAsJsonObject("rango5").entrySet().forEach(entry -> alias.put(entry.getKey(), entry.getValue().getAsString()));
            }
        }
    }

    private void spine(Bone spine, float half, String fallback) {
        String material = text("lomo", fallback);
        String ribMaterial = text("costilla", material);
        add(spine, material, -half - 1, -1.5F, 0.3F, half + 1, 0, 19.7F);
        Bone ribs = spine.child(new Bone("costillas").at(0, -2.1F, 0));
        int count = GsonHelper.getAsInt(def, "costillas", 5);
        float first = GsonHelper.getAsFloat(def, "nervio_pie", 3.6F);
        float deep = GsonHelper.getAsFloat(def, "nervio_fondo", 3.6F);
        float tall = GsonHelper.getAsFloat(def, "nervio_alto", 2.2F) / 2;
        for (int i = 0; i < count; i++) {
            float center = count == 1 ? 10 : first + i * (20 - 2 * first) / (count - 1);
            String own = def.has("nervios") ? def.getAsJsonArray("nervios").get(i).getAsString() : ribMaterial;
            add(ribs, own, -half - 1.6F, 0, center - tall, half + 1.6F, deep, center + tall);
            if (deep < 3) {
                // Nervios que abrazan el lomo sin pisar las tapas: el canto va rebajado, como una faja.
                add(ribs, own, -half - 0.9F, -0.5F, center - tall, half + 0.9F, 0, center + tall);
            }
        }
        tomo.ribs = ribs;
    }

    /** Las páginas van en capas un poco desiguales: así los cantos se ven disparejos y no como un bloque liso. */
    private void pages(Bone left, Bone right, float half, float inner) {
        int layers = thickness <= 2 ? 1 : thickness == 5 ? 3 : 2;
        for (int k = 0; k < layers; k++) {
            float y0 = half * k / layers;
            float y1 = half * (k + 1) / layers;
            boolean top = k == layers - 1;
            float inset = (layers - 1 - k) % 2 == 0 ? 0.45F : 0;
            String edge = k % 2 == 0 ? "canto" : "canto_claro";
            // Por el pie las páginas llegan casi al borde de las tapas: es por donde más se mira el libro cerrado.
            Box a = add(left, edge, 0.8F + inset, y0, 0.9F + inset, 16 - inner, y1, 19.6F - inset, Map.of(3, "pagina"),
                    top ? Map.of(3, art("pagina_izq")) : null);
            Box b = add(right, edge, inner, y0, 0.9F + inset, 15.2F - inset, y1, 19.6F - inset, Map.of(3, "pagina"),
                    top ? Map.of(3, art("pagina_der")) : null);
            a.glow = b.glow = Box.Glow.CANTO;
        }
    }

    /** Los dibujos de las páginas abiertas: planos sobre el papel que cambian de dibujo sin rehacer el libro. */
    private void glyphs(Bone left, Bone right, float half, float inner) {
        // Un libro sin conjuros en sus hojas no gasta textura en ellos.
        List<String> names = GsonHelper.getAsBoolean(def, "glifos", true) ? Library.glyphs() : List.of();
        tomo.glyphFrames = new int[names.size()][][][];
        tomo.glyphWrite = new int[names.size()][][][];
        tomo.glyphRhythm = new int[names.size()];
        for (int i = 0; i < names.size(); i++) {
            String[][][] spell = Library.SPELLS.get(names.get(i));
            tomo.glyphRhythm[i] = Library.RHYTHM.getOrDefault(names.get(i), 6);
            if (spell == null) {
                // El emblema de un libro: un solo dibujo, quieto.
                tomo.glyphFrames[i] = new int[][][] {{paint(art("glifo:" + names.get(i)))}};
                continue;
            }
            tomo.glyphFrames[i] = new int[spell.length][][];
            tomo.glyphWrite[i] = new int[spell.length][][];
            for (int aspect = 0; aspect < spell.length; aspect++) {
                tomo.glyphFrames[i][aspect] = new int[spell[aspect].length][];
                for (int frame = 0; frame < spell[aspect].length; frame++) {
                    tomo.glyphFrames[i][aspect][frame] = paint(spell[aspect][frame]);
                }
                tomo.glyphWrite[i][aspect] = new int[WRITE_STAGES][];
                for (int stage = 0; stage < WRITE_STAGES; stage++) {
                    tomo.glyphWrite[i][aspect][stage] = paintWriting(spell[aspect][0], (stage + 1) / (float) (WRITE_STAGES + 1));
                }
            }
        }
        int[] blank = atlas.reserve(1, 1);
        tomo.glyphLeft = left.child(new Bone("glifo_izq").at((0.8F + 16 - inner) / 2, half + 0.04F, 10));
        tomo.glyphRight = right.child(new Bone("glifo_der").at((inner + 15.2F) / 2, half + 0.04F, 10));
        tomo.glyphLeftBox = sheet(tomo.glyphLeft, -6, -6, 6, 6, blank, Box.Glow.GLIFO);
        tomo.glyphRightBox = sheet(tomo.glyphRight, -6, -6, 6, 6, blank, Box.Glow.GLIFO);

        String[] stub = art("munon");
        tomo.stubLeft = left.child(new Bone("munon_izq").at(16 - inner - 3, half + 0.06F, 1));
        sheet(tomo.stubLeft, 0, 0, 3, 18, paint(mirrored(stub)), Box.Glow.FIJO);
        tomo.stubRight = right.child(new Bone("munon_der").at(inner, half + 0.06F, 1));
        sheet(tomo.stubRight, 0, 0, 3, 18, paint(stub), Box.Glow.FIJO);

        // El destello que cruza la página al lanzar con toda la fuerza.
        tomo.flash = left.child(new Bone("destello").at(0, half + 0.05F, 0));
        add(tomo.flash, "destello", 0.8F, 0, 0.9F, 16 - inner, 0, 19.6F).soft = true;
    }

    /**
     * El mismo dibujo a medio escribir: la tinta avanza trazo por trazo y la punta todavía arde. El orden sale solo, siguiendo
     * los píxeles vecinos desde arriba a la izquierda; así cualquier dibujo nuevo se escribe sin que nadie lo ordene a mano.
     */
    private int[] paintWriting(String[] rows, float fraction) {
        int height = rows.length;
        int width = rows[0].length();
        int[] rect = atlas.reserve(width, height);
        boolean[] ink = new boolean[width * height];
        boolean[] taken = new boolean[width * height];
        int total = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char c = x < rows[y].length() ? rows[y].charAt(x) : '.';
                // Las manchas y los bordes quemados son del papel, no de la tinta: están desde antes.
                ink[y * width + x] = c != '.' && c != ' ' && c != 'm' && c != 'q';
                total += ink[y * width + x] ? 1 : 0;
                atlas.set(rect, x, y, 0, 0);
                if (c == 'm' || c == 'q') {
                    atlas.set(rect, x, y, material(legend.getOrDefault(c, "mancha")).color(x, y, 7), 0);
                }
            }
        }
        int shown = Math.max(1, Math.round(total * fraction));
        int tip = Math.max(2, total / 6);
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        int written = 0;
        for (int start = 0; start < ink.length && written < shown; start++) {
            if (!ink[start] || taken[start]) {
                continue;
            }
            taken[start] = true;
            queue.add(start);
            while (!queue.isEmpty() && written < shown) {
                int at = queue.poll();
                int x = at % width;
                int y = at / width;
                String name = legend.get(rows[y].charAt(x));
                Material material = name == null ? Material.MISSING : material(name);
                atlas.set(rect, x, y, material.color(x, y, 7), written >= shown - tip ? HOT_INK : 0);
                written++;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx;
                        int ny = y + dy;
                        if (nx >= 0 && ny >= 0 && nx < width && ny < height && ink[ny * width + nx] && !taken[ny * width + nx]) {
                            taken[ny * width + nx] = true;
                            queue.add(ny * width + nx);
                        }
                    }
                }
            }
            queue.clear();
        }
        return rect;
    }

    /**
     * La Brasa del lomo, entre las dos páginas: aquí solo se le deja su lugar. Su dibujo es el mismo de la barra de la
     * pantalla ({@link Bars}), y lo pone {@link Tomo} al dibujar.
     */
    private void vein(Bone root) {
        tomo.vein = root.child(new Bone("veta").at(0, 0, 1.5F));
        tomo.veinWidth = VEIN_WIDTH;
        tomo.veinLength = VEIN_LENGTH;
        tomo.bar = def.has("id") ? def.get("id").getAsString() : Bars.NONE;
    }

    /** La correa sale de la tapa de atrás, cruza el canto y cierra sobre la de adelante. */
    private void clasp(Bone back, Bone frontCover, float pages) {
        if (def.has("cierre") && !def.get("cierre").isJsonObject()) {
            return;
        }
        JsonObject json = def.has("cierre") ? def.getAsJsonObject("cierre") : new JsonObject();
        String strap = GsonHelper.getAsString(json, "correa", "correa");
        String buckle = GsonHelper.getAsString(json, "hebilla", "hebilla");
        float z = GsonHelper.getAsFloat(json, "z", 10);
        float length = GsonHelper.getAsFloat(json, "largo", 7.5F);
        Bone a = back.child(new Bone("correa_a").at(16.25F, -1.25F, z));
        add(a, strap, -0.25F, -0.25F, -1, 0.25F, pages + 2.75F, 1);
        Bone b = a.child(new Bone("correa_b").at(0, pages + 2.5F, 0));
        add(b, strap, -length - 0.25F, -0.25F, -1, 0.25F, 0.25F, 1);
        tomo.strapA = a;
        tomo.strapB = b;
        // El libro más delgado todavía no llena su correa: cuelga suelta, sin hebilla.
        tomo.looseStrap = thickness == 1;
        if (!tomo.looseStrap && !buckle.isEmpty()) {
            float x = 16 - length + 1;
            Map<Character, String> saved = new HashMap<>(legend);
            legend.put('h', buckle);
            add(frontCover, buckle, x, 0.45F, z - 2, x + 4, 1.15F, z + 2, null, Map.of(3, art("hebilla")));
            legend.clear();
            legend.putAll(saved);
        }
    }

    /** Con cuarenta páginas el libro ya no cierra solo: lleva un cordel en cruz que se suelta al abrirlo. */
    private void twine(Bone frontCover) {
        Bone twine = frontCover.child(new Bone("cordel").at(8, 0.6F, 7));
        add(twine, "cordel", -8.4F, -0.15F, -0.4F, 8.4F, 0.25F, 0.4F);
        add(twine, "cordel", -0.4F, -0.1F, -7.4F, 0.4F, 0.45F, 13.4F);
        tomo.twine = twine;
    }

    private void corners(Bone frontCover, Bone backCover, String material) {
        for (int foot = 0; foot < 2; foot++) {
            float z0 = foot == 0 ? -0.6F : 18.4F;
            float z1 = foot == 0 ? 1.6F : 20.6F;
            float arm0 = foot == 0 ? 1.6F : 15.8F;
            float arm1 = foot == 0 ? 4.2F : 18.4F;
            float short0 = foot == 0 ? 1.6F : 17.8F;
            float short1 = foot == 0 ? 2.2F : 18.4F;
            // Las de afuera abrazan el canto de la tapa: también se ven con el libro abierto.
            add(frontCover, material, 11.8F, -1.45F, z0, 16.6F, 0.7F, z1);
            add(frontCover, material, 14.4F, -1.45F, arm0, 16.6F, 0.7F, arm1);
            add(backCover, material, -0.6F, -1.45F, z0, 4.2F, 0.7F, z1);
            add(backCover, material, -0.6F, -1.45F, arm0, 1.6F, 0.7F, arm1);
            // Las del lado del lomo van solo por fuera, cortas para no pisar las costillas.
            if (GsonHelper.getAsBoolean(def, "esquinas_lomo", true)) {
                add(frontCover, material, -0.4F, 0, z0, 4.2F, 0.7F, z1);
                add(frontCover, material, -0.4F, 0, short0, 1.6F, 0.7F, short1);
            }
        }
    }

    /**
     * Cada cinta sale de entre las páginas por el pie del libro y desde ahí cuelga: un tramo corto queda fijo dentro y el
     * resto gira en el borde hacia donde esté el suelo.
     */
    private void ribbons(Bone front, Bone back, float half) {
        for (int i = 0; i < 6; i++) {
            boolean onFront = i < 3;
            float inside = Math.max(0.12F, half - 0.25F);
            Bone ribbon = (onFront ? front : back).child(new Bone("cinta_" + i).at(RIBBON_CLOSED[i], inside, onFront ? -0.1F : 20.1F));
            float length = RIBBON_LENGTH[i];
            if (def.has("cintas_rotas")) {
                // De tela y con la punta comida: un solo plano, con el dibujo de su punta.
                String[] rows = Library.rows(def.getAsJsonArray("cintas_rotas").get(i));
                length = rows.length / 2F;
                add(ribbon, "", -0.65F, 0, onFront ? -length : 0, 0.65F, 0, onFront ? 0 : length, null, Map.of(3, onFront ? volcada(rows) : rows));
                tomo.ribbons[i] = ribbon;
                continue;
            }
            if (onFront) {
                add(ribbon, RIBBONS[i], -0.65F, -0.12F, -length, 0.65F, 0.12F, 0.1F);
            } else {
                add(ribbon, RIBBONS[i], -0.65F, -0.12F, -0.1F, 0.65F, 0.12F, length);
            }
            tomo.ribbons[i] = ribbon;
        }
    }

    /** Lo que solo aparece en algunos estados o rangos: la hoja que pasa, las brasas al lanzar, las puntadas al coser. */
    private void extras(Bone root, Bone rightPage, float half, float inner) {
        tomo.leaf = root.child(new Bone("hoja"));
        add(tomo.leaf, "pagina", 0, 0, 0.9F - 10, 7.2F, 0, 19.1F - 10).flat = true;
        tomo.leafTip = tomo.leaf.child(new Bone("hoja_punta").at(7.2F, 0, 0));
        add(tomo.leafTip, "pagina", 0, 0, 0.9F - 10, 7, 0, 19.1F - 10).flat = true;

        tomo.tornPage = root.child(new Bone("pagina_arrancada"));
        Box torn = add(tomo.tornPage, "pagina", -6.5F, 0, -8.5F, 6.5F, 0, 8.5F, null, Map.of(3, art("pagina_ardiendo")));
        torn.glow = Box.Glow.FIJO;
        torn.flat = true;

        tomo.freshPage = rightPage.child(new Bone("pagina_nueva").at(0, half + 0.03F, 0));
        add(tomo.freshPage, "pagina_nueva", inner, 0, 1.35F, 14.75F, 0, 18.65F).soft = true;

        for (int i = 0; i < EMBERS; i++) {
            tomo.embers[i] = root.child(new Bone("brasa_" + i));
            add(tomo.embers[i], i % 3 == 0 ? "brasa_oro" : "brasa_viva", -0.5F, -0.5F, -0.5F, 0.5F, 0.5F, 0.5F).glow = Box.Glow.FIJO;
        }
        for (int i = 0; i < STITCHES; i++) {
            tomo.stitches[i] = root.child(new Bone("costura_" + i));
            add(tomo.stitches[i], "puntada_viva", -1.3F, -0.2F, -0.32F, 1.3F, 0.25F, 0.32F).glow = Box.Glow.FIJO;
        }
        for (int i = 0; i < SPECKS; i++) {
            tomo.specks[i] = root.child(new Bone("ceniza_" + i));
            add(tomo.specks[i], "ceniza", -0.35F, -0.35F, -0.35F, 0.35F, 0.35F, 0.35F);
        }
        if (rank == 4) {
            tomo.arc = new Bone[ARC];
            for (int i = 0; i < ARC; i++) {
                tomo.arc[i] = root.child(new Bone("arco_" + i));
                add(tomo.arc[i], i % 2 == 0 ? "brasa_viva" : "brasa_oro", -0.6F, -0.6F, -0.6F, 0.6F, 0.6F, 0.6F).glow = Box.Glow.FIJO;
            }
        }
        if (rank == 5) {
            tomo.motes = new Bone[MOTES];
            for (int i = 0; i < MOTES; i++) {
                tomo.motes[i] = root.child(new Bone("mota_" + i));
                add(tomo.motes[i], "mota_blanca", -0.6F, -0.6F, -0.6F, 0.6F, 0.6F, 0.6F).glow = Box.Glow.FIJO;
            }
        }
    }

    /** Una pieza propia del libro, con sus cajas, sus movimientos y sus piezas hijas. */
    private void custom(JsonObject json, @Nullable Bone parent, float parentX, float parentY, float parentZ) {
        if (etapa > 0 && (etapa < GsonHelper.getAsInt(json, "desde", 1) || etapa > GsonHelper.getAsInt(json, "hasta", 5))) {
            return;
        }
        float[] pivot = three(json.get("pivote"));
        Bone bone = new Bone(GsonHelper.getAsString(json, "nombre", "pieza")).at(pivot[0] - parentX, pivot[1] - parentY, pivot[2] - parentZ);
        float[] turn = three(json.get("rot"));
        bone.turned(turn[0], turn[1], turn[2]);
        if (parent == null) {
            Bone anchor = frames.get(GsonHelper.getAsString(json, "en", "raiz"));
            if ("sobre_frente".equals(GsonHelper.getAsString(json, "en", "raiz"))) {
                tomo.loosePieces = true;
            }
            if (anchor == null) {
                throw new IllegalArgumentException("No existe el lugar «" + json.get("en") + "»");
            }
            anchor.child(bone);
        } else {
            parent.child(bone);
        }
        if (json.has("cajas")) {
            for (JsonElement element : json.getAsJsonArray("cajas")) {
                JsonObject box = element.getAsJsonObject();
                float[] from = three(box.get("de"));
                float[] to = three(box.get("a"));
                Map<Integer, String[]> rows = null;
                Map<Integer, String> fills = null;
                if (box.has("caras")) {
                    rows = new HashMap<>();
                    for (Map.Entry<String, JsonElement> face : box.getAsJsonObject("caras").entrySet()) {
                        rows.put(Box.face(face.getKey()), face.getValue().isJsonArray() ? Library.rows(face.getValue())
                                : art(face.getValue().getAsString()));
                    }
                }
                if (box.has("rellenos")) {
                    fills = new HashMap<>();
                    for (Map.Entry<String, JsonElement> face : box.getAsJsonObject("rellenos").entrySet()) {
                        fills.put(Box.face(face.getKey()), face.getValue().getAsString());
                    }
                }
                Box made = add(bone, GsonHelper.getAsString(box, "mat", ""), from[0] - pivot[0], from[1] - pivot[1], from[2] - pivot[2],
                        to[0] - pivot[0], to[1] - pivot[1], to[2] - pivot[2], fills, rows);
                if (box.has("brillo")) {
                    made.glow = Box.Glow.valueOf(box.get("brillo").getAsString().toUpperCase(java.util.Locale.ROOT));
                }
                made.soft = GsonHelper.getAsBoolean(box, "suave", false);
            }
        }
        if (json.has("calados")) {
            for (JsonElement element : json.getAsJsonArray("calados")) {
                calado(bone, element.getAsJsonObject(), pivot);
            }
        }
        if (json.has("cuelga")) {
            bone.hang = three(json.get("cuelga"));
            bone.swing = GsonHelper.getAsFloat(json, "vaiven", 0.05F);
        }
        if (json.has("mov")) {
            for (JsonElement track : json.getAsJsonArray("mov")) {
                bone.tracks.add(Track.read(track.getAsJsonObject()));
            }
        }
        if (json.has("hijos")) {
            for (JsonElement child : json.getAsJsonArray("hijos")) {
                custom(child.getAsJsonObject(), bone, pivot[0], pivot[1], pivot[2]);
            }
        }
    }

    /** Puntos de dibujo que ocupa una medida. */
    private int puntos(float size) {
        return Math.max(1, Math.round(size * fino));
    }

    /** Cuánto se aclara o se oscurece cada costado de un calado, en el orden de las caras: la luz viene de arriba a la izquierda. */
    private static final float[] CANTOS = {1.12F, 0.8F, 1, 1, 1.2F, 0.68F};

    /** El calado de ahora lleva el borde de arriba más claro y el de abajo más oscuro, como si la luz le diera de lado. */
    private boolean filo;
    /** Si es un pedazo de algo mayor, el rectángulo del total en celdas: por dentro no lleva costados, porque calza con el resto. */
    @Nullable
    private int[] entero;

    private boolean calza(int x, int y) {
        return entero != null && x >= entero[0] && y >= entero[1] && x < entero[2] && y < entero[3];
    }

    /**
     * Un dibujo con cuerpo: cada letra es una celda que se levanta desde «y» lo que diga «alto». El punto y el espacio no
     * están: así una tapa puede tener un hueco o la esquina comida. La cara de arriba es un solo plano recortado y los
     * costados, una tira por cada tramo recto del borde; por eso un dibujo entero cuesta pocas caras y no una caja por celda.
     * «niveles» (cifras) levanta unas celdas más que otras. Mira hacia +y: sirve en las tapas y en las hojas.
     */
    private void calado(Bone bone, JsonObject json, float[] pivot) {
        String[] rows = json.get("filas").isJsonArray() ? Library.rows(json.get("filas")) : art(json.get("filas").getAsString());
        String[] levels = json.has("niveles") ? Library.rows(json.get("niveles")) : null;
        float[] from = three(json.get("de"));
        float x0 = from[0] - pivot[0];
        float y0 = from[1] - pivot[1];
        float z0 = from[2] - pivot[2];
        float cell = GsonHelper.getAsFloat(json, "celda", 0.5F);
        float step = GsonHelper.getAsFloat(json, "alto", 0.5F);
        boolean sides = GsonHelper.getAsBoolean(json, "lados", true) && step > 0;
        boolean window = GsonHelper.getAsBoolean(json, "ventana", false);
        String side = GsonHelper.getAsString(json, "canto", "");
        String under = GsonHelper.getAsString(json, "abajo", "");
        Box.Glow glow = Box.Glow.valueOf(GsonHelper.getAsString(json, "brillo", "fijo").toUpperCase(java.util.Locale.ROOT));
        float halo = GsonHelper.getAsFloat(json, "halo", 0);
        int h = rows.length;
        int w = 0;
        for (String row : rows) {
            w = Math.max(w, row.length());
        }
        int[][] tall = new int[h][w];
        int top = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char c = rows[y].charAt(x);
                // La O es lo comido de una hoja: ahí va el hueco, no el papel.
                tall[y][x] = c == '.' || c == ' ' || c == 'O' && !window ? 0 : levels == null ? 1 : Math.max(1, levels[y].charAt(x) - '0');
                top = Math.max(top, tall[y][x]);
            }
        }
        if (window) {
            ventana(bone, tall, x0, y0 + step, z0, cell);
            return;
        }
        int own = seed++ * 31;
        filo = GsonHelper.getAsBoolean(json, "filo", false);
        entero = null;
        if (json.has("entero")) {
            entero = new int[4];
            for (int i = 0; i < 4; i++) {
                entero[i] = json.getAsJsonArray("entero").get(i).getAsInt();
            }
        }
        String[] shade = json.has("sombra") ? Library.rows(json.get("sombra")) : null;
        for (int k = 1; k <= top; k++) {
            float low = y0 + (k - 1) * step;
            float high = y0 + k * step;
            cara(bone, rows, tall, k, x0, high, z0, cell, own, glow, halo, shade);
            if (sides) {
                for (int y = 0; y < h; y++) {
                    canto(bone, rows, tall, k, y, true, -1, x0, low, high, z0, cell, own, side, glow);
                    canto(bone, rows, tall, k, y, true, 1, x0, low, high, z0, cell, own, side, glow);
                }
                for (int x = 0; x < w; x++) {
                    canto(bone, rows, tall, k, x, false, -1, x0, low, high, z0, cell, own, side, glow);
                    canto(bone, rows, tall, k, x, false, 1, x0, low, high, z0, cell, own, side, glow);
                }
            }
        }
        if (!under.isEmpty()) {
            // La cara de abajo de una tapa: su guarda, con los mismos huecos.
            Box box = new Box(x0, y0, z0, x0 + w * cell, y0, z0 + h * cell);
            int[] rect = atlas.reserve(w, h);
            Material material = material(under);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    atlas.set(rect, x, y, tall[h - 1 - y][x] > 0 ? material.color(x, y, own + 2) : 0, 0);
                }
            }
            piel(bone, box, 2, rect, false, glow);
        }
        tomo.boxCount++;
    }

    /** Las celdas que toca un resplandor: primero las pegadas y después las que siguen, a media luz. */
    private static final int[][] CERCA = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}};

    /** Lo de arriba de un calado que termina justo en la altura {@code k}, recortado a lo que ocupa. */
    private void cara(Bone bone, String[] rows, int[][] tall, int k, float x0, float high, float z0, float cell, int own, Box.Glow glow,
            float halo, @Nullable String[] shade) {
        int ax = Integer.MAX_VALUE;
        int ay = Integer.MAX_VALUE;
        int bx = -1;
        int by = -1;
        for (int y = 0; y < tall.length; y++) {
            for (int x = 0; x < tall[y].length; x++) {
                if (tall[y][x] == k) {
                    ax = Math.min(ax, x);
                    bx = Math.max(bx, x);
                    ay = Math.min(ay, y);
                    by = Math.max(by, y);
                }
            }
        }
        if (bx < 0) {
            return;
        }
        if (halo > 0) {
            ax = Math.max(0, ax - 2);
            ay = Math.max(0, ay - 2);
            bx = Math.min(tall[0].length - 1, bx + 2);
            by = Math.min(tall.length - 1, by + 2);
        }
        int[] rect = atlas.reserve(bx - ax + 1, by - ay + 1);
        boolean glows = false;
        for (int y = ay; y <= by; y++) {
            for (int x = ax; x <= bx; x++) {
                int color = 0;
                int lit = 0;
                if (tall[y][x] == k) {
                    Material material = letra(rows[y].charAt(x));
                    color = tono(material.color(x, y, own), shade != null && y < shade.length && x < shade[y].length() && shade[y].charAt(x) != '.' ? 0.55F
                            : !filo ? 1 : alto(tall, x, y - 1) < k ? 1.16F : alto(tall, x, y + 1) < k ? 0.84F : alto(tall, x - 1, y) < k ? 1.07F : 1);
                    lit = material.glows() ? material.litColor(x, y, own) : 0;
                } else if (halo > 0 && tall[y][x] == 0) {
                    // El resplandor de un punto encendido: su propio color, apenas, en las celdas que toca.
                    for (int d = 0; d < 12 && lit == 0; d++) {
                        int nx = x + CERCA[d][0];
                        int ny = y + CERCA[d][1];
                        if (ny >= 0 && ny < tall.length && nx >= 0 && nx < tall[ny].length && tall[ny][nx] == k) {
                            Material near = letra(rows[ny].charAt(nx));
                            lit = near.glows() ? near.litColor(nx, ny, own) & 0xFFFFFF | Math.round(255 * halo * (d < 4 ? 1 : 0.5F)) << 24 : 0;
                        }
                    }
                }
                glows |= lit != 0;
                atlas.set(rect, x - ax, y - ay, color, lit);
            }
        }
        piel(bone, new Box(x0 + ax * cell, high, z0 + ay * cell, x0 + (bx + 1) * cell, high, z0 + (by + 1) * cell), 3, rect, glows, glow);
    }

    /** Los costados de una fila o de una columna: una tira por tramo seguido que quede a la vista. */
    private void canto(Bone bone, String[] rows, int[][] tall, int k, int line, boolean row, int toward, float x0, float low, float high,
            float z0, float cell, int own, String side, Box.Glow glow) {
        int length = row ? tall[0].length : tall.length;
        int face = row ? toward < 0 ? 4 : 5 : toward < 0 ? 0 : 1;
        int start = -1;
        for (int i = 0; i <= length; i++) {
            boolean shows = i < length && alto(tall, row ? i : line, row ? line : i) >= k
                    && alto(tall, row ? i : line + toward, row ? line + toward : i) < k
                    && !calza(row ? i : line + toward, row ? line + toward : i);
            if (shows && start < 0) {
                start = i;
            } else if (!shows && start >= 0) {
                int long0 = i - start;
                int deep = puntos(high - low);
                int[] rect = row ? atlas.reserve(long0, deep) : atlas.reserve(deep, long0);
                boolean glows = false;
                for (int a = 0; a < long0; a++) {
                    // La cara de la cabeza y las de los lados se pintan al revés, como manda la orientación de sus dibujos.
                    int at = row && toward > 0 ? start + a : i - 1 - a;
                    int cx = row ? at : line;
                    int cy = row ? line : at;
                    for (int b = 0; b < deep; b++) {
                        Material material = side.isEmpty() ? letra(rows[cy].charAt(cx)) : material(side);
                        int color = tono(material.color(row ? cx : b, row ? b : cy, own + (side.isEmpty() ? 0 : face)),
                                // El papel deja pasar luz: su canto no se oscurece tanto.
                                side.isEmpty() ? CANTOS[face] : 1 + (CANTOS[face] - 1) * 0.3F);
                        int lit = material.glows() ? tono(material.litColor(cx, cy, own), CANTOS[face] * 0.7F) : 0;
                        glows |= lit != 0;
                        atlas.set(rect, row ? a : b, row ? b : a, color, lit);
                    }
                }
                float edge = (line + (toward > 0 ? 1 : 0)) * cell;
                Box box = row ? new Box(x0 + start * cell, low, z0 + edge, x0 + i * cell, high, z0 + edge)
                        : new Box(x0 + edge, low, z0 + start * cell, x0 + edge, high, z0 + i * cell);
                piel(bone, box, face, rect, glows, glow);
                start = -1;
            }
        }
    }

    private static int alto(int[][] tall, int x, int y) {
        return y < 0 || y >= tall.length || x < 0 || x >= tall[y].length ? 0 : tall[y][x];
    }

    private static int tono(int argb, float k) {
        if (k == 1) {
            return argb;
        }
        int r = Math.min(255, Math.round((argb >> 16 & 255) * k));
        int g = Math.min(255, Math.round((argb >> 8 & 255) * k));
        int b = Math.min(255, Math.round((argb & 255) * k));
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private Material letra(char c) {
        String name = legend.get(c);
        return name == null ? Material.MISSING : material(name);
    }

    private void piel(Bone bone, Box box, int face, int[] rect, boolean glows, Box.Glow glow) {
        box.rect[face] = rect;
        box.piel = true;
        box.hasGlow = box.glowFace[face] = glows;
        box.glow = glow;
        bone.boxes.add(box);
    }

    /**
     * El fondo de un hueco, en trozos de a lo más {@link #TROZO} celdas: dentro de cada trozo el dibujo se estira parejo, y
     * con trozos grandes se notaría que sigue al libro.
     */
    private static final int TROZO = 10;

    private void ventana(Bone bone, int[][] tall, float x0, float y, float z0, float cell) {
        boolean[][] used = new boolean[tall.length][tall[0].length];
        for (int r = 0; r < tall.length; r++) {
            for (int c = 0; c < tall[r].length; c++) {
                if (tall[r][c] == 0 || used[r][c]) {
                    continue;
                }
                int w = 1;
                while (w < TROZO && c + w < tall[r].length && tall[r][c + w] > 0 && !used[r][c + w]) {
                    w++;
                }
                int h = 1;
                grow:
                while (h < TROZO && r + h < tall.length) {
                    for (int i = 0; i < w; i++) {
                        if (tall[r + h][c + i] == 0 || used[r + h][c + i]) {
                            break grow;
                        }
                    }
                    h++;
                }
                for (int i = 0; i < h; i++) {
                    java.util.Arrays.fill(used[r + i], c, c + w, true);
                }
                Box box = new Box(x0 + c * cell, y, z0 + r * cell, x0 + (c + w) * cell, y, z0 + (r + h) * cell);
                box.rect[3] = new int[] {0, 0, 1, 1};
                box.piel = box.ventana = true;
                bone.boxes.add(box);
                tomo.ventanas = true;
            }
        }
    }

    private Bone frame(String name, @Nullable Bone parent, Bone bone) {
        frames.put(name, bone);
        if (parent != null) {
            parent.child(bone);
        }
        return bone;
    }

    private Box add(Bone bone, String material, float x0, float y0, float z0, float x1, float y1, float z1) {
        return add(bone, material, x0, y0, z0, x1, y1, z1, null, null);
    }

    /**
     * Suma una caja y pinta sus caras. Cada cara se rellena con su material y, si trae dibujo, cada letra pone el material
     * que le toca en la leyenda; el punto deja el relleno y el espacio deja un hueco. Una caja sin grosor es un plano: se
     * pinta su cara de adelante y la de atrás la repite en espejo.
     */
    private Box add(Bone bone, String material, float x0, float y0, float z0, float x1, float y1, float z1,
            @Nullable Map<Integer, String> fills, @Nullable Map<Integer, String[]> rows) {
        Box box = new Box(x0, y0, z0, x1, y1, z1);
        int thin = box.size(0) == 0 ? 0 : box.size(1) == 0 ? 1 : box.size(2) == 0 ? 2 : -1;
        int boxSeed = seed++;
        for (int face = 0; face < Box.FACES; face++) {
            if (thin >= 0 && face != thin * 2 + 1) {
                continue;
            }
            String fill = fills != null && fills.containsKey(face) ? fills.get(face) : material;
            int[] rect = atlas.reserve(puntos(box.size(Box.axisOf(Box.RIGHT[face]))), puntos(box.size(Box.axisOf(Box.DOWN[face]))));
            if (fill(rect, fill.isEmpty() ? null : material(fill), rows == null ? null : rows.get(face), boxSeed * 31 + face)) {
                box.hasGlow = true;
                box.glowFace[face] = true;
            }
            box.rect[face] = rect;
        }
        // Un plano es una sola cara que se ve por los dos lados: dos caras en el mismo lugar parpadearían. Se ilumina
        // siempre igual: si no, una hoja vista de canto se vería casi negra.
        if (thin < 0) {
            tomo.boxCount++;
        } else {
            box.lit = true;
        }
        bone.boxes.add(box);
        return box;
    }

    /** Un plano que muestra un recorte ya pintado, solo por arriba. */
    private Box sheet(Bone bone, float x0, float z0, float x1, float z1, int[] rect, Box.Glow glow) {
        Box box = new Box(x0, 0, z0, x1, 0, z1);
        box.rect[3] = rect;
        box.hasGlow = true;
        box.glowFace[3] = true;
        box.glow = glow;
        bone.boxes.add(box);
        return box;
    }

    /** Pinta un dibujo suelto, con fondo transparente, y devuelve su recorte. */
    private int[] paint(String[] rows) {
        int width = 1;
        for (String row : rows) {
            width = Math.max(width, row.length());
        }
        int[] rect = atlas.reserve(width, rows.length);
        fill(rect, null, rows, seed++ * 31);
        return rect;
    }

    private boolean fill(int[] rect, @Nullable Material fill, @Nullable String[] rows, int faceSeed) {
        boolean glows = false;
        for (int y = 0; y < rect[3]; y++) {
            for (int x = 0; x < rect[2]; x++) {
                Material material = fill;
                if (rows != null && y < rows.length && x < rows[y].length()) {
                    char c = rows[y].charAt(x);
                    if (c == ' ') {
                        material = null;
                    } else if (c != '.') {
                        String name = legend.get(c);
                        material = name == null ? Material.MISSING : material(name);
                    }
                }
                if (material == null) {
                    atlas.set(rect, x, y, 0, 0);
                } else {
                    atlas.set(rect, x, y, material.color(x, y, faceSeed), material.glows() ? material.litColor(x, y, faceSeed) : 0);
                    glows |= material.glows();
                }
            }
        }
        return glows;
    }

    private Material material(String name) {
        String resolved = alias.getOrDefault(name, name);
        Material material = local.get(resolved);
        if (material == null) {
            material = Library.MATERIALS.get(resolved);
        }
        return material == null ? Material.MISSING : material;
    }

    /** Un dibujo: primero el propio del libro, si lo trae, y si no el común. Así cada libro es distinto por dentro. */
    private String[] art(String name) {
        if (etapa > 0 && Hojas.dibujo(def, name, etapa) != null) {
            return Hojas.dibujo(def, name, etapa);
        }
        if (def.has("dibujos") && def.getAsJsonObject("dibujos").has(name)) {
            return Library.rows(def.getAsJsonObject("dibujos").get(name));
        }
        String[] rows = Library.ART.get(name);
        if (rows == null) {
            throw new IllegalArgumentException("No existe el dibujo «" + name + "»");
        }
        return rows;
    }

    private String text(String key, String fallback) {
        return GsonHelper.getAsString(def, key, fallback);
    }

    private static float[] three(@Nullable JsonElement json) {
        float[] out = new float[3];
        if (json != null) {
            JsonArray array = json.getAsJsonArray();
            for (int i = 0; i < 3; i++) {
                out[i] = array.get(i).getAsFloat();
            }
        }
        return out;
    }

    /** Media vuelta: la tapa de atrás se dibuja mirándola de frente y se pinta girada. */
    private static String[] turned(String[] rows) {
        String[] out = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            out[i] = new StringBuilder(rows[rows.length - 1 - i]).reverse().toString();
        }
        return out;
    }

    /** De cabeza, sin espejo. */
    private static String[] volcada(String[] rows) {
        String[] out = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            out[i] = rows[rows.length - 1 - i];
        }
        return out;
    }

    private static String[] mirrored(String[] rows) {
        String[] out = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            out[i] = new StringBuilder(rows[i]).reverse().toString();
        }
        return out;
    }
}
