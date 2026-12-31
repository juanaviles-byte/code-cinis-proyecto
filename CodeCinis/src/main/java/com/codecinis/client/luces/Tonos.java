package com.codecinis.client.luces;

import com.codecinis.client.lugares.VistaLugares;
import com.codecinis.core.lugares.Zona;
import com.google.gson.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Que tono le toca al lugar. Se calcula una vez por tick con lo que ya se sabe, y se acerca de a poco: nunca salta. */
final class Tonos {
    /** Los numeros de un tono, en este orden. */ static final int SOMBRA = 0, SAT = 3, LUZ = 4, CONTRASTE = 7, EXPO = 8, PISO = 9, BORDE = 10, NIEBLA = 11, MEZCLA = 14, ESPESOR = 15, UMBRAL = 16, BRILLO = 17, COLOR = 18, CIELO = 19, BAJA = 20, GRUESO = 21, N = 22;
    private static final String[] SUELTOS = {null, null, null, "saturacion", null, null, null, "contraste", "exposicion", "piso", "borde", null, null, null, "mezcla", "espesor", "umbral", "brillo", "color", "cielo", "baja", "grueso"};
    private record Mundo(String lugar, boolean relieve, boolean astro) { }
    private static final Map<String, float[]> LUGARES = new HashMap<>(); private static final Map<String, Mundo> MUNDOS = new HashMap<>(); /** Por bioma, cuanto se inclinan la sombra y la luz: rojo, verde y azul de cada una. */ private static final Map<String, float[]> BIOMAS = new HashMap<>(); private static final float[] PAREJO = {1, 1, 1, 1, 1, 1}, inclina = PAREJO.clone(); private static float[] hacia = PAREJO; private static final Mundo COMUN = new Mundo("", true, true);
    static final float[] AIRE = new float[N], HONDO = new float[N]; private static final float[] meta = new float[N]; private static boolean nuevo = true; private static CompoundTag visto, aqui = new CompoundTag();
    static Mundo donde = COMUN; static float lluvia, humedad;
    private Tonos() { }

    static boolean lee(ResourceManager m) {
        LUGARES.clear(); MUNDOS.clear(); BIOMAS.clear(); nuevo = true; visto = null;
        try (Reader r = m.openAsReader(ResourceLocation.fromNamespaceAndPath("codecinis", "luces.json"))) {
            JsonObject j = JsonParser.parseReader(r).getAsJsonObject(); for (var e : j.getAsJsonObject("lugares").entrySet()) { JsonObject o = e.getValue().getAsJsonObject(); float[] t = new float[N]; for (int i = 0; i < N; i++) if (SUELTOS[i] != null) t[i] = o.get(SUELTOS[i]).getAsFloat(); for (int i = 0; i < 3; i++) { t[SOMBRA + i] = o.getAsJsonArray("sombra").get(i).getAsFloat(); t[LUZ + i] = o.getAsJsonArray("luz").get(i).getAsFloat(); float c = (Integer.parseInt(o.get("niebla").getAsString().substring(1), 16) >> 16 - 8 * i & 255) / 255F; t[NIEBLA + i] = c * c; } LUGARES.put(e.getKey(), t); }
            for (var e : j.getAsJsonObject("mundos").entrySet()) { JsonObject o = e.getValue().getAsJsonObject(); MUNDOS.put(e.getKey(), new Mundo(o.get("lugar").getAsString(), o.has("relieve"), o.has("astro"))); } if (j.has("biomas")) for (var e : j.getAsJsonObject("biomas").entrySet()) { JsonObject o = e.getValue().getAsJsonObject(); float[] t = new float[6]; for (int i = 0; i < 3; i++) { t[i] = o.getAsJsonArray("sombra").get(i).getAsFloat(); t[3 + i] = o.getAsJsonArray("luz").get(i).getAsFloat(); } BIOMAS.put(e.getKey(), t); } Focos.reglas(j.getAsJsonArray("focos")); return LUGARES.keySet().containsAll(List.of("dia", "ocaso", "noche", "lluvia", "hondo"));
        } catch (IOException | RuntimeException e) { com.mojang.logging.LogUtils.getLogger().error("Code Cinis: no se pudo leer luces.json; la luz del mundo queda apagada", e); return false; }
    }
    static void olvida() { nuevo = true; visto = null; aqui = new CompoundTag(); humedad = lluvia = 0; }
    static boolean relieve() { return donde.relieve; } static boolean astro() { return donde.astro; }
    private static void suma(float[] t, float k) { if (k > 0) for (int i = 0; i < N; i++) meta[i] += t[i] * k; }

    /** {@code alto} es la altura del sol, de -1 a 1; {@code llueve}, si donde esta quien juega cae agua y no nieve ni nada. */
    static void pasa(ClientLevel l, Vec3 p, float alto, boolean llueve) {
        donde = MUNDOS.getOrDefault(l.dimension().location().toString(), COMUN); lluvia = Mth.approach(lluvia, donde.astro && llueve ? l.getRainLevel(1) : 0, .01F); humedad = lluvia > .2F ? Math.min(1, humedad + .004F * lluvia) : Math.max(0, humedad - .0008F); // Un minuto en secarse.
        Arrays.fill(meta, 0); float[] fijo = LUGARES.get(donde.lugar);
        if (fijo != null) suma(fijo, 1); else { float dia = Mth.clamp((alto - .10F) / .28F, 0, 1), noche = Mth.clamp((-alto - .04F) / .20F, 0, 1), ll = lluvia * .85F; float luna = l.getMoonBrightness(); suma(LUGARES.get("dia"), dia * (1 - ll)); suma(LUGARES.get("lluvia"), (1 - noche) * ll); suma(LUGARES.get("ocaso"), (1 - dia - noche) * (1 - ll)); suma(LUGARES.get("noche"), noche); meta[SAT] -= noche * .10F * (1 - luna); if (noche > 0) { meta[ESPESOR] += noche * ll * .004F; for (int i = 0; i < 3; i++) meta[NIEBLA + i] *= 1 + noche * (luna - .4F) * .7F; } }
        zona(p); lugar(l, p); mezcla(AIRE);
        System.arraycopy(LUGARES.get(fijo != null && !donde.relieve ? donde.lugar : "hondo"), 0, meta, 0, N); mezcla(HONDO); nuevo = false;
    }
    /** Lo arcano enfria la sombra y aclara el brillo; lo tecnico marca el contraste y entibia; lo corrupto se come el color y deja morado en lo oscuro. */
    private static void mezcla(float[] a) {
        float ar = Focos.PRESENCIA[0], te = Focos.PRESENCIA[1], co = Focos.PRESENCIA[2]; meta[BRILLO] *= 1 + .35F * ar; meta[SOMBRA] *= 1 - .06F * ar; meta[SOMBRA + 2] *= 1 + .08F * ar; meta[CONTRASTE] += .10F * te; meta[LUZ] *= 1 + .05F * te; meta[LUZ + 2] *= 1 - .07F * te; meta[SOMBRA] *= 1 - .05F * te;
        meta[SAT] *= 1 - .28F * co; meta[SOMBRA] *= 1 + .10F * co; meta[SOMBRA + 1] *= 1 - .14F * co; meta[SOMBRA + 2] *= 1 + .16F * co; meta[BORDE] += .12F * co; for (int i = 0; i < N; i++) a[i] = nuevo ? meta[i] : a[i] + (meta[i] - a[i]) * .04F;
    }
    /** Lo cuidado se ve vivo y lo gastado, palido y con polvo. Sale de la memoria del lugar, que el servidor ya manda. */
    private static void zona(Vec3 p) {
        CompoundTag s = VistaLugares.son(); if (s != visto) { visto = s; aqui = new CompoundTag(); for (Tag x : s.getList("son", Tag.TAG_COMPOUND)) if (((CompoundTag) x).getBoolean("aqui")) aqui = (CompoundTag) x; } int e = aqui.getInt("etapa"); if (e == Zona.NADA || !aqui.getBoolean("medio")) return;
        float k = (float) Mth.clamp(1.4 - Math.hypot(p.x - aqui.getInt("x"), p.z - aqui.getInt("z")) / 60, 0, 1) * (e == Zona.HERIDA ? .6F : .4F + .2F * aqui.getInt("grado"));
        switch (e) {
            case Zona.SANA -> { meta[SAT] += .16F * k; meta[LUZ] *= 1 + .05F * k; meta[LUZ + 1] *= 1 + .04F * k; meta[BRILLO] *= 1 + .25F * k; meta[BORDE] *= 1 - .4F * k; }
            case Zona.SECA -> { meta[SAT] -= .26F * k; meta[LUZ] *= 1 + .07F * k; meta[LUZ + 2] *= 1 - .14F * k; meta[ESPESOR] += .005F * k; meta[MEZCLA] += .15F * k; meta[NIEBLA] += meta[NIEBLA] * .35F * k; meta[NIEBLA + 2] *= 1 - .3F * k; meta[CONTRASTE] += .08F * k; }
            case Zona.SOLA -> { meta[SAT] -= .06F * k; meta[SOMBRA + 1] *= 1 + .06F * k; meta[SOMBRA] *= 1 - .06F * k; meta[BAJA] += .014F * k; meta[ESPESOR] += .002F * k; }
            default -> { meta[SAT] -= .12F * k; meta[EXPO] *= 1 - .03F * k; }
        }
    }
    /** El bioma apenas inclina: lo frio enfria y lo seco entibia. */
    private static float frio, seco; private static int cada;
    private static void lugar(ClientLevel l, Vec3 p) { if (cada++ % 20 == 0) { var h = l.getBiome(net.minecraft.core.BlockPos.containing(p)); var b = h.value(); hacia = h.unwrapKey().map(k -> BIOMAS.get(k.location().toString())).orElse(null); if (hacia == null) hacia = PAREJO; frio = Mth.clamp((.45F - b.getBaseTemperature()) * 1.2F, 0, 1); seco = b.getBaseTemperature() > 1.2F ? 1 : 0; } for (int i = 0; i < 3; i++) { inclina[i] += (hacia[i] - inclina[i]) * .05F; inclina[3 + i] += (hacia[3 + i] - inclina[3 + i]) * .05F; meta[SOMBRA + i] *= inclina[i]; meta[LUZ + i] *= inclina[3 + i]; } meta[SAT] -= .10F * frio; meta[LUZ] *= 1 - .04F * frio + .03F * seco; meta[LUZ + 2] *= 1 + .03F * frio - .06F * seco; }
}
