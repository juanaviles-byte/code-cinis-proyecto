package com.codecinis.client.soberano;

import com.codecinis.CodeCinis;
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
 * Una forma hecha de cajas, leída de {@code assets/codecinis/soberano/<nombre>.txt}. La escribe {@code hacer/formas.py}: no
 * editar a mano. Trae dos juegos: todas las cajas, y solo las que brillan, para no dibujar dos veces lo que no hace falta.
 */
public final class Cajas {
    private static final Map<String, Cajas> LEIDAS = new HashMap<>();
    public final ModelPart todo, brillo;
    public final RenderType tipo, luz;
    private final Map<String, ModelPart> partes = new HashMap<>(), brillos = new HashMap<>();
    public int cajas;

    public static ResourceLocation dibujo(String nombre) { return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/soberano/" + nombre + ".png"); }

    public static Cajas de(String nombre) { return LEIDAS.computeIfAbsent(nombre, Cajas::new); }

    private Cajas(String nombre) {
        MeshDefinition a = new MeshDefinition(), b = new MeshDefinition();
        List<String> grupos = new ArrayList<>(), conLuz = new ArrayList<>();
        int w = 64, h = 64;
        try (InputStream en = Cajas.class.getResourceAsStream("/assets/codecinis/soberano/" + nombre + ".txt"); BufferedReader r = new BufferedReader(new InputStreamReader(Objects.requireNonNull(en, nombre), StandardCharsets.UTF_8))) {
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
        tipo = RenderType.entityCutoutNoCull(dibujo(nombre));
        luz = RenderType.eyes(dibujo(nombre + "_luz"));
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
}
