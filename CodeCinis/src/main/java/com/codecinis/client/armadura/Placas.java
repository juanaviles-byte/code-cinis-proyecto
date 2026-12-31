package com.codecinis.client.armadura;

import com.codecinis.client.viva.DibujoVivo;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/**
 * Una armadura cualquiera cuando la lleva alguien con traje propio: deja de ser una cascara y se vuelve placas sobre el traje. El
 * color sale de la hoja de esa armadura, asi que sirve para las de cualquier mod; la forma, del traje y del material.
 */
public final class Placas {
    private enum En { CABEZA, TORSO, BRAZO, PIERNA }
    /** x, y, z, ancho, alto, fondo, tono (0 oscuro, 1 medio, 2 claro, 3 la luz de la clase). En brazos y piernas, la derecha; la otra es su espejo. */
    private record Caja(En en, float x, float y, float z, float w, float h, float d, int tono) { }
    private static final Map<String, int[]> TONOS = new HashMap<>();
    private static final RenderType TELA = RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/veta.png"));
    private Placas() { }
    static void olvida() { TONOS.clear(); }

    private static Caja c(En e, double x, double y, double z, double w, double h, double d, int t) { return new Caja(e, (float) x, (float) y, (float) z, (float) w, (float) h, (float) d, t); }
    private static final Map<Integer, Caja[][]> FORMAS = Map.of(
        // La tela y la mascara mandan: las placas van por afuera, en sienes, hombros y canto, con puntas.
        42, new Caja[][] {
            {c(En.CABEZA, -6.4, -7.6, -3.4, 1.2, 5.4, 4.6, 1), c(En.CABEZA, 5.2, -7.6, -3.4, 1.2, 5.4, 4.6, 1), c(En.CABEZA, -6.9, -6.6, -2.2, .6, 3.2, 2, 2), c(En.CABEZA, 6.3, -6.6, -2.2, .6, 3.2, 2, 2), c(En.CABEZA, -4.4, -10.4, -4.9, 8.8, 1.2, 1.4, 1), c(En.CABEZA, -4.2, -12.4, -4.7, 1.1, 2.2, 1.1, 2), c(En.CABEZA, 3.1, -12.4, -4.7, 1.1, 2.2, 1.1, 2), c(En.CABEZA, -.7, -11.9, -5.1, 1.4, 1.8, 1.4, 3)},
            {c(En.TORSO, -4.2, 1.6, -3.7, 3.4, 2.6, 1, 1), c(En.TORSO, .8, 1.6, -3.7, 3.4, 2.6, 1, 1), c(En.TORSO, -3.2, 4.6, -3.6, 2.6, 1.6, .9, 0), c(En.TORSO, .6, 4.6, -3.6, 2.6, 1.6, .9, 0), c(En.TORSO, -.6, 2, -4.1, 1.2, 4.6, .8, 3), c(En.TORSO, -2.4, 7, -3.5, 4.8, 1.2, .8, 1), c(En.BRAZO, -4.6, -3.4, -3, 4.6, 1.6, 6, 1), c(En.BRAZO, -5, -2, -2.6, 1.4, 3.2, 5.2, 0), c(En.BRAZO, -5.6, -4.8, -.8, 1.2, 2.4, 1.6, 2), c(En.BRAZO, -4.4, 5, -2.8, 1, 3.6, 5.6, 1)},
            {c(En.TORSO, -4.6, 10.4, -3.1, 9.2, 1.6, 6.2, 0), c(En.TORSO, -1, 10.1, -3.7, 2, 2.2, .8, 3), c(En.PIERNA, -3.1, 1.4, -2.9, 1.1, 5, 5.8, 1), c(En.PIERNA, -2.2, 1.8, -3.3, 3.8, 3.4, .9, 1), c(En.PIERNA, -1.6, 5.4, -3.4, 2.6, 1.6, 1, 2)},
            {c(En.PIERNA, -2.9, 9.6, -3.4, 5.4, 2.8, 6.2, 0), c(En.PIERNA, -1.9, 7, -3.2, 3.4, 2.8, .9, 1), c(En.PIERNA, -.7, 6.2, -3.9, 1, 3.4, .8, 2)}},
        // La piel del Ingeniero: planchas remachadas y simetricas, con su luz en las junturas.
        43, new Caja[][] {
            {c(En.CABEZA, -5, -8.9, -5, 10, 1.3, 10, 1), c(En.CABEZA, -.9, -10, -5.2, 1.8, 1.4, 10.4, 2), c(En.CABEZA, -5.6, -6.4, -1.8, 1, 4.6, 4.2, 1), c(En.CABEZA, 4.6, -6.4, -1.8, 1, 4.6, 4.2, 1), c(En.CABEZA, -5.9, -4.8, -.6, .5, 1.4, 1.4, 3), c(En.CABEZA, 5.4, -4.8, -.6, .5, 1.4, 1.4, 3), c(En.CABEZA, -4.4, -2.2, 4.4, 8.8, 1.6, .9, 0)},
            {c(En.TORSO, -4.6, .6, -4, 3.7, 3.6, 1.2, 1), c(En.TORSO, .9, .6, -4, 3.7, 3.6, 1.2, 1), c(En.TORSO, -4.2, 1, -4.3, .8, .8, .5, 2), c(En.TORSO, 3.4, 1, -4.3, .8, .8, .5, 2), c(En.TORSO, -3.4, 5.6, -3.8, 6.8, 1.3, 1, 0), c(En.TORSO, -2.9, 7.4, -3.7, 5.8, 1.3, .9, 1), c(En.TORSO, -4.7, 4.6, -2.4, .9, 4.4, 4.8, 1), c(En.TORSO, 3.8, 4.6, -2.4, .9, 4.4, 4.8, 1), c(En.BRAZO, -4.7, -3.6, -3.2, 5, 1.5, 6.4, 1), c(En.BRAZO, -4.9, -2.1, -2.9, 1.1, 2.6, 5.8, 1), c(En.BRAZO, -5.2, -1.4, -.8, .5, 1.4, 1.6, 3), c(En.BRAZO, -4.4, 4.4, -2.9, 1, 4, 5.8, 0), c(En.BRAZO, -4.7, 5, -1.9, .5, .8, 3.8, 2)},
            {c(En.TORSO, -4.8, 10, -3.2, 9.6, 1.9, 6.4, 1), c(En.TORSO, -1.2, 9.8, -3.8, 2.4, 2.3, .8, 2), c(En.PIERNA, -2.4, 1, -3.4, 4.2, 4, 1, 1), c(En.PIERNA, -3.3, 1, -2.5, 1, 5, 5, 1), c(En.PIERNA, -1.4, 5.4, -3.7, 2.4, 2, 1.2, 0), c(En.PIERNA, -.8, 5.9, -4, 1.2, .9, .5, 3)},
            {c(En.PIERNA, -2.9, 10, -3.8, 5.4, 2.4, 6.8, 1), c(En.PIERNA, -2, 7.4, -3.4, 3.6, 2.7, 1, 1), c(En.PIERNA, -2, 9.4, -4.1, 3.6, .8, .7, 2)}},
        // El metal vivo la bebe: escamas que siguen al musculo y dejan libre el corazon.
        44, new Caja[][] {
            {c(En.CABEZA, -5.4, -7.8, -3.2, .9, 3, 6, 1), c(En.CABEZA, 4.5, -7.8, -3.2, .9, 3, 6, 1), c(En.CABEZA, -5.2, -4.8, -1.4, .7, 2, 3.8, 0), c(En.CABEZA, 4.5, -4.8, -1.4, .7, 2, 3.8, 0), c(En.CABEZA, -1.6, -9.4, -3.8, 3.2, .8, 3, 1), c(En.CABEZA, -1.2, -9.7, -.8, 2.4, .8, 3, 2), c(En.CABEZA, -.8, -9.9, 2, 1.6, .8, 2.4, 1), c(En.CABEZA, -3.8, -7.6, 4.4, 7.6, 1.2, .8, 0)},
            {c(En.TORSO, -4.5, .8, -3.6, 2.4, 1.5, 1, 1), c(En.TORSO, 2.1, .8, -3.6, 2.4, 1.5, 1, 1), c(En.TORSO, -4.6, 2.5, -3.4, 1.8, 2.2, .9, 2), c(En.TORSO, 2.8, 2.5, -3.4, 1.8, 2.2, .9, 2), c(En.TORSO, -4.3, 5, -3.2, 2.4, 1.6, .8, 1), c(En.TORSO, 1.9, 5, -3.2, 2.4, 1.6, .8, 1), c(En.TORSO, -3.4, 7, -3.1, 2.4, 1.4, .7, 0), c(En.TORSO, 1, 7, -3.1, 2.4, 1.4, .7, 0), c(En.TORSO, -1, 1, 2.6, 2, 2, .9, 2), c(En.TORSO, -1, 3.4, 2.6, 2, 2, .9, 1), c(En.TORSO, -1, 5.8, 2.6, 2, 2, .9, 0), c(En.TORSO, -4, 1.4, 2.4, 2.4, 3, .8, 1), c(En.TORSO, 1.6, 1.4, 2.4, 2.4, 3, .8, 1),
             c(En.BRAZO, -4.3, -3.2, -2.7, 4.2, 1.1, 5.4, 1), c(En.BRAZO, -4.5, -2.1, -2.3, .9, 1.7, 4.6, 2), c(En.BRAZO, -4.3, -.2, -1.9, .8, 1.6, 3.8, 1), c(En.BRAZO, -4.2, 1.6, -1.5, .7, 1.4, 3, 0), c(En.BRAZO, -4.1, 5, -1.9, .8, 3.2, 3.8, 1)},
            {c(En.TORSO, -4.5, 10.2, -2.9, 2.4, 1.3, .9, 1), c(En.TORSO, 2.1, 10.2, -2.9, 2.4, 1.3, .9, 1), c(En.PIERNA, -2.9, .8, -2, .8, 2, 4, 1), c(En.PIERNA, -2.8, 3, -1.7, .7, 1.8, 3.4, 2), c(En.PIERNA, -1.8, 1.2, -3, 3.2, 1.8, .8, 1), c(En.PIERNA, -1.5, 3.2, -3, 2.6, 1.6, .8, 0), c(En.PIERNA, -1.1, 5.6, -3.2, 1.8, 1.4, .9, 3)},
            {c(En.PIERNA, -2.5, 10.4, -3.4, 4.6, 1.8, 1.8, 1), c(En.PIERNA, -2.7, 9, -2.2, .8, 3, 4.4, 1), c(En.PIERNA, -1.6, 7.4, -3, 2.8, 1.6, .8, 2), c(En.PIERNA, -1.3, 9.2, -3, 2.2, 1.1, .8, 0)}});
    /** Lo que suma cada material, por lugar. */
    private static Caja[] extra(String m, int lugar) {
        return switch (m) {
            case "gold" -> lugar == 0 ? new Caja[] {c(En.CABEZA, -1.1, -11.6, -5.4, 2.2, 1.6, .9, 2), c(En.CABEZA, -3.4, -10.9, -5.3, 1.4, 1.2, .8, 2), c(En.CABEZA, 2, -10.9, -5.3, 1.4, 1.2, .8, 2)} : lugar == 1 ? new Caja[] {c(En.TORSO, -1.4, .2, -4.4, 2.8, 1, .7, 2), c(En.BRAZO, -4.9, -4.1, -3.3, 5.3, .7, 6.6, 2)} : NADA;
            case "diamond" -> lugar == 0 ? new Caja[] {c(En.CABEZA, -.7, -9.2, -5.8, 1.4, 1.6, .8, 2)} : lugar == 1 ? new Caja[] {c(En.BRAZO, -4.4, -5, -1, 2, 1.7, 2, 2), c(En.BRAZO, -2.4, -4.5, 1, 1.4, 1.2, 1.4, 2)} : lugar == 3 ? new Caja[] {c(En.PIERNA, -.6, 8.6, -4.2, 1.2, 1.3, .8, 2)} : NADA;
            case "netherite" -> lugar == 0 ? new Caja[] {c(En.CABEZA, -6.4, -4.4, -5.4, 1.5, 1.5, 3.4, 0), c(En.CABEZA, 4.9, -4.4, -5.4, 1.5, 1.5, 3.4, 0)} : lugar == 1 ? new Caja[] {c(En.BRAZO, -5.6, -4.3, -2.2, 1.5, 3.2, 4.4, 0), c(En.TORSO, -4.8, 0, -3.2, 9.6, .9, 6.4, 0)} : lugar == 2 ? new Caja[] {c(En.PIERNA, -3.6, 1.2, -1.6, .8, 3.4, 3.2, 0)} : NADA;
            case "turtle" -> lugar == 0 ? new Caja[] {c(En.CABEZA, -3.6, -10, -3.6, 7.2, .9, 7.2, 1), c(En.CABEZA, -2.2, -10.7, -2.2, 4.4, .8, 4.4, 2)} : NADA;
            default -> NADA;
        };
    }
    private static final Caja[] NADA = {};
    /** Las siete de los pilares tienen silueta propia: unas pocas cajas encima, por lugar. */
    private static final Map<String, Caja[][]> PILAR = Map.of(
        "codecinis:alquimia", new Caja[][] {{c(En.CABEZA, -6, -5.2, -4.4, 1, 2.6, 2.6, 0), c(En.CABEZA, 5, -5.2, -4.4, 1, 2.6, 2.6, 0), c(En.CABEZA, -1, -10.2, -1, 2, 1.2, 2, 2), c(En.CABEZA, 1.6, -11.4, -.6, 1.2, 2.4, 1.2, 1)}, {c(En.TORSO, -3.6, 1.4, 3, 2.6, 7, 2, 1), c(En.TORSO, 1, 1.4, 3, 2.6, 7, 2, 1), c(En.TORSO, -3.2, .2, 3.4, 1.8, 1.3, 1.2, 2), c(En.TORSO, 1.4, .2, 3.4, 1.8, 1.3, 1.2, 2)}, NADA, NADA},
        "codecinis:vigilia", new Caja[][] {{c(En.CABEZA, -.6, -11.4, -4.6, 1.2, 2.4, 6.4, 2), c(En.CABEZA, -.6, -10.6, 1.8, 1.2, 2.6, 3.6, 1), c(En.CABEZA, -1.2, -7.4, -5.6, 2.4, 1.6, .7, 2)}, {c(En.BRAZO, -4.6, -3.7, -2.4, 2.4, 1.2, 4.8, 2), c(En.TORSO, -4.4, -.4, 2.6, 8.8, 1.8, .9, 0)}, NADA, NADA},
        "codecinis:sombras", new Caja[][] {{c(En.CABEZA, -5.4, -9.5, -5.6, 10.8, 1, 4, 0), c(En.CABEZA, -5.6, -8.8, -5.4, 1, 7.2, 3, 0), c(En.CABEZA, 4.6, -8.8, -5.4, 1, 7.2, 3, 0), c(En.CABEZA, -2.4, -9, 4.8, 4.8, 4, 1.8, 1)}, {c(En.TORSO, -5, -.6, -3.2, 10, 1.6, 6.8, 0), c(En.TORSO, -3.4, 1, 3, 6.8, 10, .6, 1)}, NADA, NADA},
        "codecinis:corrupcion", new Caja[][] {{c(En.CABEZA, -6.4, -9.4, -2, 1.4, 3.6, 1.6, 2), c(En.CABEZA, 5, -8.4, -2, 1.4, 2.2, 1.6, 2), c(En.CABEZA, -7, -11.4, -1.8, 1.1, 2.4, 1.2, 2)}, {c(En.BRAZO, -5, -4.4, -.9, 1.2, 3, 1.8, 2), c(En.BRAZO, -2.6, -4.8, -.8, 1.1, 1.9, 1.6, 2), c(En.TORSO, -.8, 1, 2.8, 1.6, 1.4, 1.6, 2), c(En.TORSO, -.8, 3.8, 2.8, 1.6, 1.4, 1.6, 2), c(En.TORSO, -.8, 6.6, 2.8, 1.6, 1.4, 1.6, 2)}, NADA, NADA},
        "codecinis:virtud", new Caja[][] {{c(En.CABEZA, -.6, -12, -5, 1.2, 3.4, 1, 2), c(En.CABEZA, -3.6, -11, -5, 1, 2.2, 1, 2), c(En.CABEZA, 2.6, -11, -5, 1, 2.2, 1, 2), c(En.CABEZA, -5.4, -8.8, -5.4, 10.8, 1, 1, 1)}, {c(En.BRAZO, -4.8, -3.6, -2.8, 4.6, 1, 5.6, 2), c(En.TORSO, -1.4, 10.6, -3.4, 2.8, 5, .5, 2)}, NADA, NADA},
        "codecinis:oficio", new Caja[][] {{c(En.CABEZA, -6.6, -7.2, -6.6, 13.2, .9, 13.2, 1), c(En.CABEZA, 4.8, -10.2, .4, .6, 3.4, 1.6, 2)}, {c(En.TORSO, -4.8, 9.2, -3.2, 9.6, 1.2, 6.4, 0), c(En.TORSO, 2, 9, -4, 2.2, 2.4, 1, 2), c(En.TORSO, -3.4, 1.6, 2.8, 6.8, 5.4, 2.2, 1)}, NADA, NADA},
        "codecinis:temple", new Caja[][] {{c(En.CABEZA, -.7, -8.6, -5.8, 1.4, 6, .9, 2), c(En.CABEZA, -5.5, -9.6, -5.5, 11, 1, 11, 0)}, {c(En.BRAZO, -5.4, -4.2, -3.2, 5.4, 2, 6.4, 1), c(En.BRAZO, -5.6, -2.4, -3, 1.4, 2.4, 6, 0), c(En.TORSO, -4.2, .4, -3.8, 8.4, 2, 1, 1)}, {c(En.PIERNA, -1.8, 4.4, -3.6, 3.4, 2.4, 1, 2)}, NADA});
    /** Rodillas, caderas y canilleras para los trajes por partes: una forma por pilar. */
    private static final Caja[][][] BAJO = {
        {{c(En.PIERNA, -2.2, 3.6, -3.4, 3.6, 2.2, 1.1, 1), c(En.PIERNA, -3.4, .6, -1.6, 1.2, 4.6, 3.2, 0), c(En.PIERNA, -3.7, 1.6, -.6, .5, 1.6, 1.2, 2)}, {c(En.PIERNA, -2.8, 7.2, -2.8, 5.2, 1.1, 5.6, 1), c(En.PIERNA, -2.2, 10.2, -4, 4, 2, 1.4, 0), c(En.PIERNA, -.6, 7.8, -3.4, 1.2, 2.2, .7, 2)}},
        {{c(En.PIERNA, -1.6, 3, -3.5, 2.6, 3.4, 1.1, 1), c(En.PIERNA, -.7, 2, -3.7, .9, 5.6, .7, 2)}, {c(En.PIERNA, -2.8, 6.6, -2.8, 5.2, .9, 5.6, 2), c(En.PIERNA, -1.8, 7.6, -3.3, 3.2, 3.6, .8, 1), c(En.PIERNA, -3.4, 6.8, .4, .8, 2.6, 2.6, 2)}},
        {{c(En.PIERNA, -3.3, -.2, -2.9, 1, 6.6, 5.8, 0), c(En.PIERNA, -2.6, 5.4, 2.1, 4.6, 2.2, .8, 1)}, {c(En.PIERNA, -2.7, 8.2, -2.7, 5, .7, 5.4, 2), c(En.PIERNA, -2.7, 9.8, -2.7, 5, .7, 5.4, 1), c(En.PIERNA, -1.8, 11, -3.9, 3.2, 1.2, 1.4, 0)}},
        {{c(En.PIERNA, -1.9, 3.8, -3.5, 3.2, 1.8, 1.2, 2), c(En.PIERNA, -.6, 3, -4.7, .9, .9, 1.6, 2), c(En.PIERNA, -3.3, 1, -1.8, 1, 3.6, 3.6, 1)}, {c(En.PIERNA, -2.8, 7.4, -2.8, 5.2, 1, 5.6, 0), c(En.PIERNA, -2.2, 10.8, -4.2, 1, 1.2, 1.8, 2), c(En.PIERNA, -.7, 10.8, -4.6, 1, 1.2, 2.2, 2), c(En.PIERNA, .8, 10.8, -4.2, 1, 1.2, 1.8, 2)}},
        {{c(En.PIERNA, -2, 3.4, -3.4, 3.4, 2.4, 1, 1), c(En.PIERNA, -.8, 2.6, -3.8, 1.1, 3.8, .7, 2), c(En.TORSO, -4.7, 10.4, -3, 9.4, 1.2, 6, 2)}, {c(En.PIERNA, -2.8, 6.8, -2.8, 5.2, 1, 5.6, 2), c(En.PIERNA, -1.4, 7.8, -3.3, 2.2, 3, .7, 1), c(En.PIERNA, -2.2, 10.6, -3.9, 4, 1.6, 1.3, 1)}},
        {{c(En.PIERNA, -2, 3.8, -3.2, 3.4, 2, .9, 1), c(En.TORSO, -4.8, 10, -3.1, 9.6, 1.4, 6.2, 0), c(En.PIERNA, -3.7, 1.2, -1.2, 1.3, 3.2, 2.6, 1)}, {c(En.PIERNA, -2.9, 6.6, -2.9, 5.4, 1.8, 5.8, 2), c(En.PIERNA, -2.1, 10.4, -3.7, 3.8, 1.9, 1.2, 0)}},
        {{c(En.PIERNA, -2.4, 3, -3.6, 4.2, 3.2, 1.3, 1), c(En.PIERNA, -3.6, .2, -2.6, 1.2, 5, 5.2, 0), c(En.PIERNA, -1.4, 3.8, -4, 2.2, 1.4, .6, 2)}, {c(En.PIERNA, -2.9, 7, -3.3, 5.4, 3, 1, 1), c(En.PIERNA, -2.9, 10, -4, 5.4, 2.3, 7, 0), c(En.PIERNA, -2.1, 9.2, -4.2, 3.8, .8, .9, 2)}}};
    /** La 41 no tenía figura: sombrero, orejas de hongo en los hombros y musgo en las botas. */
    private static final Caja[][] HONGO = {{c(En.CABEZA, -6.4, -9.6, -6.4, 12.8, 1.8, 12.8, 1), c(En.CABEZA, -4.8, -11.4, -4.8, 9.6, 1.9, 9.6, 1), c(En.CABEZA, -2.8, -12.4, -2.8, 5.6, 1.1, 5.6, 0), c(En.CABEZA, -5, -7.9, -5, 10, .5, 10, 2), c(En.CABEZA, 1.8, -10.9, -5.1, 1.8, 1, .5, 2), c(En.CABEZA, -4, -9.1, -6.7, 1.8, 1, .5, 2)},
        {c(En.BRAZO, -5.8, -3.4, -2.4, 3, .9, 4.8, 1), c(En.BRAZO, -5.2, -1.4, -1.9, 2.2, .8, 3.8, 1), c(En.BRAZO, -4.8, .4, -1.3, 1.6, .7, 2.6, 2), c(En.TORSO, -3.8, .6, -3.1, 7.6, 2.2, .8, 0), c(En.TORSO, -.9, 2.6, -3.5, 1.8, 1.8, .7, 2)}};

    /** La pieza vestida para la clase, cuando su figura no trae nada para ese lugar: la forma de su pilar con los colores de la clase. */
    static void traje(PoseStack pila, PlayerModel<?> m, net.minecraft.world.entity.player.Player p, int clase, MultiBufferSource b, int luz) {
        boolean[] z = com.codecinis.armadura.Traje.zonas(p, clase); if (!z[0] && !z[1] && !z[2] && !z[3]) return; int pi = 0; for (com.codecinis.core.Pillar q : com.codecinis.core.Pillar.values()) if (com.codecinis.armadura.Armaduras.suyo(clase, q)) { pi = q.ordinal(); break; } int a = Vetas.color(clase, false), lu = Vetas.color(clase, true); int[] t = {0xFF000000 | mezcla(a, .55F), 0xFF000000 | a, 0xFF000000 | mezcla(lu, .92F)}; VertexConsumer vc = b.getBuffer(TELA); String n = "codecinis:" + com.codecinis.core.Pillar.values()[pi].getSerializedName();
        EquipmentSlot[] l = {EquipmentSlot.HEAD, EquipmentSlot.CHEST}; for (int k = 0; k < 2; k++) if (z[k] && !DibujoVivo.trae(clase, l[k])) for (Caja c : clase == 41 ? HONGO[k] : PILAR.get(n)[k]) una(pila, m, vc, c, t[c.tono % 3], luz); for (int k = 2; k < 4; k++) if (z[k]) for (Caja c : BAJO[pi][k - 2]) una(pila, m, vc, c, t[c.tono % 3], luz);
    }
    /** El traje completo sobre un cuerpo de persona que no es un jugador. */
    public static void viste(PoseStack pila, PlayerModel<?> m, int clase, MultiBufferSource b, int luz) {
        int pi = 0; for (com.codecinis.core.Pillar q : com.codecinis.core.Pillar.values()) if (com.codecinis.armadura.Armaduras.suyo(clase, q)) { pi = q.ordinal(); break; } int a = Vetas.color(clase, false), lu = Vetas.color(clase, true); int[] t = {0xFF000000 | mezcla(a, .55F), 0xFF000000 | a, 0xFF000000 | mezcla(lu, .92F)}; VertexConsumer vc = b.getBuffer(TELA); String n = "codecinis:" + com.codecinis.core.Pillar.values()[pi].getSerializedName(); Caja[][] f = clase == 43 ? FORMAS.get(43) : null;
        EquipmentSlot[] l = {EquipmentSlot.HEAD, EquipmentSlot.CHEST}; for (int k = 0; k < 2; k++) if (f != null || !DibujoVivo.trae(clase, l[k])) for (Caja c : f != null ? f[k] : PILAR.get(n)[k]) una(pila, m, vc, c, t[c.tono % 3], luz); for (int k = 2; k < 4; k++) for (Caja c : f != null ? f[k] : BAJO[pi][k - 2]) una(pila, m, vc, c, t[c.tono % 3], luz);
    }
    /** Con la armadura a la vista, solo la silueta. */
    static void adorna(PoseStack pila, PlayerModel<?> m, net.minecraft.world.entity.player.Player p, MultiBufferSource b, int luz) {
        for (int k = 0; k < 4; k++) { ItemStack s = p.getInventory().armor.get(3 - k); if (!(s.getItem() instanceof ArmorItem a) || !PILAR.containsKey(a.getMaterial().getName())) continue; int[] t = tonos(s, a); VertexConsumer vc = b.getBuffer(TELA); for (Caja c : PILAR.get(a.getMaterial().getName())[k]) una(pila, m, vc, c, t[c.tono % 3], luz); }
    }
    private static void una(PoseStack pila, PlayerModel<?> m, VertexConsumer vc, Caja c, int col, int luz) {
        float[] q = new float[6]; for (int lado = 0; lado < (c.en == En.BRAZO || c.en == En.PIERNA ? 2 : 1); lado++) { ModelPart p = switch (c.en) { case CABEZA -> m.head; case TORSO -> m.body; case BRAZO -> lado == 0 ? m.rightArm : m.leftArm; case PIERNA -> lado == 0 ? m.rightLeg : m.leftLeg; }; pila.pushPose(); p.translateAndRotate(pila); pila.scale(1 / 16F, 1 / 16F, 1 / 16F); q[0] = lado == 0 ? c.x : -c.x - c.w; q[1] = c.y; q[2] = c.z; q[3] = c.w; q[4] = c.h; q[5] = c.d; DibujoVivo.caja(vc, pila.last().pose(), pila.last().normal(), q, col, luz); pila.popPose(); }
    }

    /** Tres tonos sacados de la hoja de esa armadura, con su tinte si es de cuero. */
    private static int[] tonos(ItemStack s, ArmorItem a) {
        String m = a.getMaterial().getName(); int tinte = s.getItem() instanceof DyeableLeatherItem d ? d.getColor(s) : 0xFFFFFF; return TONOS.computeIfAbsent(m + tinte, k -> {
            String[] q = m.contains(":") ? m.split(":") : new String[] {"minecraft", m}; List<int[]> l = new ArrayList<>();
            try (InputStream en = Minecraft.getInstance().getResourceManager().open(new ResourceLocation(q[0], "textures/models/armor/" + q[1] + "_layer_1.png")); NativeImage i = NativeImage.read(en)) { for (int y = i.getHeight() / 2; y < i.getHeight(); y++) for (int x = i.getWidth() / 4; x < i.getWidth() * 5 / 8; x++) { int c = i.getPixelRGBA(x, y); if ((c >>> 24) > 100) l.add(new int[] {(c & 255) * (tinte >> 16 & 255) / 255, (c >> 8 & 255) * (tinte >> 8 & 255) / 255, (c >> 16 & 255) * (tinte & 255) / 255}); } } catch (IOException | RuntimeException e) { l.clear(); }
            if (l.size() < 8) return new int[] {0xFF5A5E64, 0xFF8C9096, 0xFFC4C8CE}; l.sort(Comparator.comparingInt(c -> c[0] * 3 + c[1] * 6 + c[2])); int[] r = new int[3]; float[] en = {.18F, .55F, .92F}; for (int i = 0; i < 3; i++) { int[] c = l.get((int) (en[i] * (l.size() - 1))); r[i] = 0xFF000000 | c[0] << 16 | c[1] << 8 | c[2]; } return r; });
    }

    /**
     * @param pieza en el orden del inventario: botas, pantalones, peto, casco
     * @param crece de 0 a 1, cuanto salieron ya las placas
     * @param piernas falso si esas piernas ahora son de otro cuerpo
     */
    public static void pinta(PoseStack pila, PlayerModel<?> m, ItemStack[] pieza, MultiBufferSource b, int luz, int clase, float edad, float crece, boolean piernas) {
        Caja[][] f = FORMAS.get(clase); if (f == null || crece <= .02F) return; VertexConsumer vc = b.getBuffer(TELA); int luzDe = Vetas.color(clase, true); float[] q = new float[6];
        for (int k = 0; k < 4; k++) {
            ItemStack s = pieza[3 - k]; if (!(s.getItem() instanceof ArmorItem a)) continue; int[] t = tonos(s, a); String mat = a.getMaterial().getName(); float late = .72F + .28F * Mth.sin(edad * (s.isEnchanted() ? .22F : .09F)), fino = mat.equals("leather") ? .62F : mat.equals("chainmail") ? .8F : 1;
            for (int v = 0; v < 2; v++) for (Caja c : v == 0 ? f[k] : extra(mat, k)) for (int lado = 0; lado < (c.en == En.BRAZO || c.en == En.PIERNA ? 2 : 1); lado++) {
                if (c.en == En.PIERNA && !piernas) continue; ModelPart p = switch (c.en) { case CABEZA -> m.head; case TORSO -> m.body; case BRAZO -> lado == 0 ? m.rightArm : m.leftArm; case PIERNA -> lado == 0 ? m.rightLeg : m.leftLeg; };
                pila.pushPose(); p.translateAndRotate(pila); pila.scale(1 / 16F, 1 / 16F, 1 / 16F); float x = lado == 0 ? c.x : -c.x - c.w, g = crece * fino, cx = x + c.w / 2, cy = c.y + c.h / 2, cz = c.z + c.d / 2, w = c.w * Math.min(1, crece), h = c.h * Math.min(1, crece), d = c.d * Math.min(1, crece);
                // Las finas se pegan al traje: se acercan al eje de ese miembro.
                float ex = c.en == En.BRAZO ? lado == 0 ? -1 : 1 : 0, junta = 1 - .10F * (1 - fino) * 2; cx = ex + (cx - ex) * junta; cz *= junta;
                q[0] = cx - w / 2; q[1] = cy - h / 2; q[2] = cz - d / 2; q[3] = w; q[4] = h; q[5] = d; int col = c.tono == 3 ? 0xFF000000 | mezcla(luzDe, late) : t[c.tono];
                DibujoVivo.caja(vc, pila.last().pose(), pila.last().normal(), q, col, c.tono == 3 ? LightTexture.FULL_BRIGHT : luz); pila.popPose();
            }
        }
    }
    private static int mezcla(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
}
