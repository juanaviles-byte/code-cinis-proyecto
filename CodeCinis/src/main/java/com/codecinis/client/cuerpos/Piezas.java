package com.codecinis.client.cuerpos;

import com.codecinis.CodeCinis;
import com.codecinis.core.cuerpos.Cambio;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Una forma hecha de cajas, leída de {@code assets/codecinis/cuerpos/<nombre>.txt}. La escribe {@code hacer.py}: no
 * editar a mano. Trae dos juegos: todas las cajas, y solo las que brillan, para no dibujar dos veces lo que no hace falta.
 */
public final class Piezas {
    private static final Map<String, Piezas> LEIDAS = new HashMap<>();
    public final ModelPart todo, brillo;
    public final RenderType tipo, luz;
    /** Como se llama su dibujo. */
    final String titulo;
    private final Map<String, ModelPart> partes = new LinkedHashMap<>(), brillos = new HashMap<>();
    private final Set<String> tieneLuz = new HashSet<>();
    public int cajas;
    /** Los mismos grupos en fila, con su zona del cambio, para no buscarlos por nombre en cada cuadro. */
    final String[] nombre;
    final ModelPart[] parte, luces;
    final int[] zona;
    final boolean[] conBrillo;

    public static ResourceLocation dibujo(String nombre) { return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/cuerpos/" + nombre + ".png"); }

    public static Piezas de(String nombre) { return LEIDAS.computeIfAbsent(nombre, Piezas::new); }

    private Piezas(String nombre) {
        MeshDefinition a = new MeshDefinition(), b = new MeshDefinition();
        List<String> grupos = new ArrayList<>(), conLuz = new ArrayList<>();
        int w = 64, h = 64;
        try (InputStream en = Piezas.class.getResourceAsStream("/assets/codecinis/cuerpos/" + nombre + ".txt"); BufferedReader r = new BufferedReader(new InputStreamReader(Objects.requireNonNull(en, nombre), StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) {
                String[] p = l.split(" ");
                switch (p[0]) {
                    case "textura" -> { w = Integer.parseInt(p[1]); h = Integer.parseInt(p[2]); }
                    case "grupo" -> {
                        grupos.add(p[1]);
                        for (MeshDefinition m : new MeshDefinition[] {a, b}) m.getRoot().addOrReplaceChild(p[1], CubeListBuilder.create(), PartPose.offset(f(p[2]), f(p[3]), f(p[4])));
                    }
                    case "caja" -> {
                        CubeListBuilder c = CubeListBuilder.create().texOffs((int) f(p[2]), (int) f(p[3])).addBox(f(p[10]), f(p[11]), f(p[12]), f(p[4]), f(p[5]), f(p[6]), new CubeDeformation(f(p[7]), f(p[8]), f(p[9])));
                        PartPose q = PartPose.offsetAndRotation(f(p[13]), f(p[14]), f(p[15]), f(p[16]), f(p[17]), f(p[18]));
                        a.getRoot().getChild(p[1]).addOrReplaceChild("c" + cajas, c, q);
                        if (p[19].equals("1")) {
                            b.getRoot().getChild(p[1]).addOrReplaceChild("c" + cajas, c, q);
                            conLuz.add(p[1]);
                        }
                        cajas++;
                    }
                    default -> { }
                }
            }
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("Code Cinis: no se pudo leer la forma {}", nombre, e);
        }
        todo = LayerDefinition.create(a, w, h).bakeRoot();
        brillo = LayerDefinition.create(b, w, h).bakeRoot();
        for (String g : grupos) {
            partes.put(g, todo.getChild(g));
            brillos.put(g, brillo.getChild(g));
            brillo.getChild(g).visible = conLuz.contains(g);
        }
        tieneLuz.addAll(conLuz);
        int n = grupos.size();
        this.nombre = grupos.toArray(String[]::new);
        parte = new ModelPart[n];
        luces = new ModelPart[n];
        zona = new int[n];
        conBrillo = new boolean[n];
        for (int i = 0; i < n; i++) {
            parte[i] = partes.get(this.nombre[i]);
            luces[i] = brillos.get(this.nombre[i]);
            zona[i] = Cambio.zonaDe(this.nombre[i]);
            conBrillo[i] = tieneLuz.contains(this.nombre[i]);
        }
        tipo = RenderType.entityCutoutNoCull(dibujo(nombre));
        luz = RenderType.eyes(dibujo(nombre + "_luz"));
        titulo = nombre;
    }

    private static float f(String s) { return Float.parseFloat(s); }

    public boolean tiene(String g) { return partes.containsKey(g); }

    /** Gira un grupo, igual en los dos juegos. */
    public void gira(String g, float x, float y, float z) {
        ModelPart a = partes.get(g);
        if (a == null) return;
        a.setRotation(x, y, z);
        brillos.get(g).setRotation(x, y, z);
    }

    public void sube(String g, float y) {
        ModelPart a = partes.get(g);
        if (a == null) return;
        a.y = a.getInitialPose().y + y;
        brillos.get(g).y = a.y;
    }

    public void muestra(String g, boolean si) {
        ModelPart a = partes.get(g);
        if (a != null) a.visible = brillos.get(g).visible = si;
    }

    public Set<String> grupos() { return partes.keySet(); }
    public ModelPart parte(String g) { return partes.get(g); }
    public ModelPart luzDe(String g) { return brillos.get(g); }

    /** Todo como lo escribió hacer.py: sin giros, sin escala y a la vista. */
    public void limpia() {
        for (int i = 0; i < parte.length; i++) {
            suelta(parte[i], true);
            suelta(luces[i], conBrillo[i]);
        }
    }

    private static void suelta(ModelPart a, boolean ver) {
        a.resetPose();
        a.xScale = a.yScale = a.zScale = 1;
        a.visible = ver;
    }

    public void mueve(String g, float x, float y, float z) {
        corre(partes.get(g), x, y, z);
        corre(brillos.get(g), x, y, z);
    }

    private static void corre(ModelPart a, float x, float y, float z) {
        if (a == null) return;
        PartPose q = a.getInitialPose();
        a.setPos(q.x + x, q.y + y, q.z + z);
    }
}
