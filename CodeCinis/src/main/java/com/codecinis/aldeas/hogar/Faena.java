package com.codecinis.aldeas.hogar;

import com.codecinis.aldeas.*;
import com.codecinis.core.hogar.*;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * El trabajo de amoblar una casa, de a pasos chicos. Mirar y poner, en el juego y con el tiempo contado; pensar, en otro hilo, porque las
 * reglas no tocan el mundo. Si algo cambio entre que se miro y que se puso, esa celda se deja como esta.
 */
final class Faena {
    enum Que { NUEVA, VIEJA, OTRA_VEZ, SUMA }
    private static final java.lang.reflect.Field PALETAS = ObfuscationReflectionHelper.findField(StructureTemplate.class, "f_74482_");
    private static final ExecutorService PIENSA = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "Code Cinis hogar"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; });
    final ServerLevel l; final Guarda g; final Casita c; final Hogar h; final Que que; final String grupo; private final List<String> hace;
    private int paso, va; private BlockState[] visto; private int X, Y, Z; private BlockPos o; private Future<Resultado> piensa; private Resultado r; private Quien q; private Map<String, Integer> vistos; private final List<int[]> puso = new ArrayList<>(); private long espera, otra; private List<BlockPos> camas; /** Donde cuelga un cuadro o un marco: ahi no hay bloque, pero tampoco lugar. */ private final Set<BlockPos> cuelgan = new HashSet<>();
    /** Lo que penso el otro hilo. {@code cambia}: lo que jamas habria ahi, y por que se cambia. */
    private record Resultado(Plan plan, boolean intacta, Map<BlockPos, String> cambia, Casa casa) { }

    Faena(ServerLevel l, Guarda g, Casita c, Hogar h, Que que, String grupo, List<String> hace) { this.l = l; this.g = g; this.c = c; this.h = h; this.que = que; this.grupo = grupo; this.hace = hace; }

    /** Avanza hasta que se acabe el tiempo. Verdadero cuando termino. */
    boolean sigue(long hasta) { if (hasta != Long.MAX_VALUE && !Hogares.cargada(l, c)) return paso < 4 && (que == Que.NUEVA || que == Que.VIEJA); /* sin empezar a poner, se suelta y se vuelve a tomar despues */ if (!mide) return anda(hasta); int k = paso; long t = cpu(); boolean b = anda(hasta); t = cpu() - t; PEOR[k] = Math.max(PEOR[k], t); if (t > 1_000_000) PASADOS[k]++; return b; }
    /** Para medir: el peor paso de cada clase, en nanos, y cuantos pasaron de un milisegundo. */ static final long[] PEOR = new long[6]; static boolean mide; static final Map<String, long[]> CARO = new TreeMap<>(); private static long cpu() { return java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime(); }
    static final int[] PASADOS = new int[6];
    private boolean anda(long hasta) {
        while (true) { switch (paso) {
            case 0 -> { if (que == Que.OTRA_VEZ && h.donde.length > 0 && !desarma(hasta)) return false; if (!h.ancha && que != Que.SUMA) { Ensancha.hace(l, c); h.ancha = true; g.setDirty(); } int[] k = c.caja(); o = c.min().offset(k[0] - 1, k[1] - 1, k[2] - 1); X = k[3] - k[0] + 3; Y = k[4] - k[1] + 3; Z = k[5] - k[2] + 3; visto = new BlockState[X * Y * Z]; va = 0; paso = 1; }
            case 1 -> { BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); while (va < visto.length) { visto[va] = l.getBlockState(p.set(o.getX() + va % X, o.getY() + va / (X * Z), o.getZ() + va / X % Z)); if ((++va & 63) == 0 && System.nanoTime() > hasta) return false; } paso = 2; }
            case 2 -> { if (l.getGameTime() < otra) return false; otra = l.getGameTime() + 10; q = quien(); if (q == null) return false; vistos = g.vistos(h.aldea); for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, new net.minecraft.world.phys.AABB(o, o.offset(X, Y, Z)))) BlockPos.betweenClosedStream(e.getBoundingBox().deflate(.05)).forEach(b -> cuelgan.add(b.immutable())); StructureTemplateManager tm = l.getStructureManager(); int bodega = nivel(); /* leer la plantilla del disco tambien va aparte */ piensa = PIENSA.submit(() -> piensa(tm.get(c.plantilla()).orElse(null), bodega)); paso = 3; return false; }
            case 3 -> { if (!piensa.isDone()) return false; try { r = piensa.get(); } catch (Exception e) { LogUtils.getLogger().error("Hogar: no se pudo pensar {}", c.plantilla(), e); h.estado = Hogar.AJENA; g.setDirty(); return true; }
                if (!r.intacta) { h.estado = que == Que.SUMA ? h.estado : Hogar.AJENA; g.setDirty(); Hogares.CUENTA[1]++; return true; } for (var e : r.cambia.entrySet()) if (l.getBlockState(e.getKey()) == visto[i(e.getKey())]) { l.setBlock(e.getKey(), e.getValue().isEmpty() ? Blocks.AIR.defaultBlockState() : Pone.estado(e.getValue()), 18); visto[i(e.getKey())] = l.getBlockState(e.getKey()); } va = 0; paso = 4; }
            case 4 -> { List<Plan.Puesto> ps = r.plan.puestos; while (va < ps.size()) { Plan.Puesto p = ps.get(va++); BlockPos b = o.offset(p.x(), p.y(), p.z()); BlockState hay = l.getBlockState(b); if (hay != visto[i(b)]) continue; if (!hay.isAir() && !(p.bloque().contains("part=") && hay.getBlock() instanceof BedBlock && que != Que.VIEJA)) continue; long t9 = mide ? cpu() : 0; boolean bien = Pone.pone(l, b, p.bloque(), p.extra(), q.semilla()); if (mide) { t9 = cpu() - t9; long[] w = CARO.computeIfAbsent(Bloque.corto(p.bloque()), x -> new long[3]); w[0] += t9; w[1]++; w[2] = Math.max(w[2], t9); } if (bien) { BlockPos d = b.subtract(h.o); puso.add(new int[]{Hogar.junta(d.getX(), d.getY(), d.getZ()), g.numero(p.extra() == null ? p.bloque() : p.bloque() + "|" + p.extra())}); } if (System.nanoTime() > hasta) return false; } va = 0; paso = 5; }
            case 5 -> { while (va < puso.size()) { int[] p = puso.get(va); String b = g.nombre(p[1]); if (!Pone.une(l, h.lugar(p[0]), Hogares.bloque(b))) { Hogares.cae(b, r.plan, h.lugar(p[0]).subtract(o)); puso.remove(va); continue; } va++; if (System.nanoTime() > hasta) return false; } cierra(); return true; }
            default -> { return true; }
        } }
    }
    /** Si el mundo se cierra a medias, se termina de una vez: nunca queda una casa a medio amoblar. */
    void acaba() { if (paso >= 3) { try { piensa.get(5, TimeUnit.SECONDS); } catch (Exception e) { return; } while (!sigue(Long.MAX_VALUE)) { } } }
    private int i(BlockPos b) { return ((b.getY() - o.getY()) * Z + b.getZ() - o.getZ()) * X + b.getX() - o.getX(); }

    private void cierra() {
        h.suma(puso); Plan p = r.plan; if (que == Que.SUMA) { if (hace != null) Cambia.arregla(l, g, h, hace); h.veces++; } else { h.estado = Hogar.HECHA; h.cuenta = p.cuenta; h.vistos = p.vistos(); h.rol = q.oficio(); h.nivel = nivel(); }
        if (!p.accesos.isEmpty()) { int[] a = new int[p.accesos.size()]; for (int i = 0; i < a.length; i++) { int[] x = p.accesos.get(i); BlockPos d = o.offset(x[0], x[1], x[2]).subtract(h.o); a[i] = Hogar.junta(d.getX(), d.getY(), d.getZ()); } h.accesos = Arrays.stream(a).distinct().toArray(); } g.setDirty(); Hogares.CUENTA[0]++; Hogares.CUENTA[2] += puso.size();
    }
    /** Saca lo que puso antes y nadie toco. Lo demas se queda. */
    private boolean desarma(long hasta) { for (int k = h.donde.length - 1; k >= 0; k--) { String n = g.nombre(h.que[k]), b = Hogares.bloque(n), e = Hogares.extra(n); BlockPos p = h.lugar(h.donde[k]); if (!b.contains("part=") && Pone.suyo(l, p, b, e)) Pone.saca(l, p, b, e); h.donde = Arrays.copyOf(h.donde, k); h.que = Arrays.copyOf(h.que, k); g.setDirty(); if (System.nanoTime() > hasta) return k == 0; } return true; }

    // ------------------------------------------------------------------ quien vive ahi

    /** A quien se le arma la casa. Nulo: todavia no se sabe y vale la pena esperar. */
    private Quien quien() {
        if (Hogares.prueba != null) { Quien x = Hogares.prueba.apply(c.min()); if (x != null) { h.deMuestra = false; return x; } }
        if (camas == null) { camas = new ArrayList<>(); for (int k = 0; k < visto.length; k++) if (visto[k].getBlock() instanceof BedBlock && visto[k].getValue(BedBlock.PART) == BedPart.HEAD) camas.add(o.offset(k % X, k / (X * Z), k / X % Z)); }
        List<Persona> ps = new ArrayList<>(); for (BlockPos b : camas) { Persona p = Persona.deCama(l, b); if (p != null && !p.como().isEmpty() && ps.stream().noneMatch(x -> x.id.equals(p.id))) ps.add(p); }
        String es = c.plano().es(); boolean casa = es.equals("casa"); if (ps.isEmpty() && !casa) { Persona p = Hogares.deRol(l, h, es); if (p != null) ps.add(p); }
        if (ps.isEmpty()) { if (espera == 0) espera = l.getGameTime(); if (casa && l.getGameTime() - espera < 300 && !Hogares.cerca(l, c, 26)) return null; h.deMuestra = casa; h.quien = null; return Hogares.cualquiera(h.clave, h.tipo, Math.max(1, c.plano().camas())); }
        int ad = 0, ni = 0, ab = 0; Persona yo = null; int peso = -1; for (Persona p : ps) { String s = p.rol(); if (s.equals("nino")) ni++; else if (s.equals("abuelo")) ab++; else ad++; int w = s.equals("nino") ? 0 : 1 + (p.pasado().isEmpty() ? 0 : p.pasado().get(0).startsWith("perdio") ? 3 : p.pasado().get(0).startsWith("sobrevivio") ? 2 : 1); if (w > peso) { peso = w; yo = p; } }
        List<String> otros = new ArrayList<>(); for (Persona p : ps) if (p != yo && !p.rol().equals("nino") && !p.rol().equals("abuelo") && !p.rol().isEmpty()) otros.add(p.rol()); h.deMuestra = false; h.quien = yo.id; h.animo = yo.animo() <= -40 ? -1 : yo.animo() >= 50 ? 1 : 0; return new Quien(yo.rol().isEmpty() ? "nino" : yo.rol(), yo.como(), ad, ni, ab, yo.pasado(), yo.animo(), yo.semilla ^ h.clave * 31, otros);
    }
    private int nivel() { if (!c.plano().es().equals("bodega")) return -1; Pueblo p = Pueblo.de(l, c.min()); return p == null ? 2 : p.nivel(Cosa.COMIDA); }

    // ------------------------------------------------------------------ en el otro hilo

    private Resultado piensa(StructureTemplate t, int bodega) {
        Map<BlockPos, BlockState> debia = t == null ? Map.of() : plantilla(t); Libro li = Datos.libro; Tipo ti = li.tipo(h.tipo); Datos.Plano d = c.plano(); Map<BlockPos, String> cambia = new HashMap<>(); boolean intacta = true;
        // Una casa vieja solo se completa si esta igual a como nacio. En una nueva, lo que este fuera de lista se cambia, si nadie lo puso.
        if (que == Que.VIEJA) { if (debia.isEmpty()) return new Resultado(null, false, cambia, null); Casa m = c.busca() ? casa(cambia) : null; for (int k = 0; k < visto.length; k++) { BlockPos p = o.offset(k % X, k / (X * Z), k / X % Z); BlockState e = debia.get(p); if (m == null ? !c.cerca(p) : !junto(m, k)) continue; if (e == null) { if (c.adentro(p) && !visto[k].isAir()) intacta = false; } else if (!nacio(e, visto[k])) intacta = false; } if (!intacta) return new Resultado(null, false, cambia, null); }
        else if (que == Que.NUEVA) for (int k = 0; k < visto.length; k++) { if (visto[k].isAir() || visto[k].getBlock() instanceof DoorBlock) continue; BlockPos p = o.offset(k % X, k / (X * Z), k / X % Z); BlockState e = debia.get(p); if (e == null || e.getBlock() != visto[k].getBlock()) continue; String n = nombre(e); boolean ad = c.adentro(p); if (!(ad ? ti.prohibe(n) : ajeno(n))) continue; String v = ti.cambio(n); cambia.put(p, v == null ? "" : v.startsWith("$") || v.contains("{") ? Hogares.uno(ti, v, h.clave) : v); }
        Casa k = casa(cambia); if (k.cuartos.isEmpty()) return new Resultado(new Plan(), que == Que.SUMA, cambia, k); Predicado ex = Datos::existe; Plan p; String es = d.es();
        if (que == Que.SUMA) p = Amoblador.suma(k, q, ti, li, ex, vistos, grupo.replace("{o}", q.oficio()));
        else if (que == Que.VIEJA) p = Amoblador.completa(k, q, ti, li, ex, vistos);
        else if (es.equals("casa") || !li.lugares.containsKey(es)) p = Amoblador.casa(k, q, ti, li, ex, vistos, d.camas());
        else p = Amoblador.edificio(k, es.equals("bodega") && bodega <= 0 ? "bodega_poca" : es, q, ti, li, ex, vistos, d.camas());
        for (Plan.Puesto x : p.puestos) if (!Pone.marco(x.bloque())) Pone.estado(x.bloque()); return new Resultado(p, true, cambia, k);
    }
    /** En un cuarto encontrado, o en su muro. Lo de afuera lo cambian el pasto y los vecinos. */ private boolean junto(Casa m, int k) { int x = k % X, y = k / (X * Z), z = k / X % Z; for (Casa.Cuarto q : m.cuartos) if (x >= q.x1() - 1 && x <= q.x2() + 1 && y >= q.y1() - 1 && y <= q.y2() + 1 && z >= q.z1() - 1 && z <= q.z2() + 1) return true; return false; }
    private interface Predicado extends java.util.function.Predicate<String> { }
    /** En los muros solo se cambia lo que no es de este mundo: hormigon, pantallas. */ private static boolean ajeno(String n) { String s = Bloque.corto(n); return s.endsWith("_concrete") || s.startsWith("refurbished_furniture:"); }
    static String nombre(BlockState e) { ResourceLocation r = BuiltInRegistries.BLOCK.getKey(e.getBlock()); return r.getNamespace().equals("minecraft") ? r.getPath() : r.toString(); }
    /** Igual a como nacio, dejando pasar lo que cambia solo: musgo que ponen los procesadores, cultivos, puertas abiertas. */
    static boolean nacio(BlockState e, BlockState h) { if (e.getBlock() == h.getBlock() || e.getBlock() instanceof StructureVoidBlock || e.getBlock() instanceof JigsawBlock) return true; if (e.isAir()) return h.isAir(); String a = nombre(e).replace("mossy_", ""), b = nombre(h).replace("mossy_", ""); return a.equals(b) || e.getBlock() instanceof CropBlock && h.getBlock() instanceof CropBlock || e.is(BlockTags.CAMPFIRES) && h.is(BlockTags.CAMPFIRES) || e.getBlock() instanceof AbstractCauldronBlock && h.getBlock() instanceof AbstractCauldronBlock; }
    @SuppressWarnings("unchecked") private Map<BlockPos, BlockState> plantilla(StructureTemplate t) {
        Map<BlockPos, BlockState> m = new HashMap<>(); try { List<StructureTemplate.Palette> ps = (List<StructureTemplate.Palette>) PALETAS.get(t); if (ps.isEmpty()) return m; for (StructureTemplate.StructureBlockInfo b : ps.get(0).blocks()) m.put(StructureTemplate.transform(b.pos(), Mirror.NONE, c.giro(), BlockPos.ZERO).offset(c.lugar()), b.state().rotate(c.giro())); } catch (IllegalAccessException e) { LogUtils.getLogger().warn("Hogar: no se pudo leer la plantilla {}", c.plantilla()); } return m;
    }
    private Casa casa(Map<BlockPos, String> cambia) {
        Casa k = new Casa(X, Y, Z); int[] b = c.caja(); for (int n = 0; n < c.cajas().size(); n++) { int[] v = c.cajas().get(n); k.cuartos.add(new Casa.Cuarto(v[0] - b[0] + 1, v[1] - b[1] + 1, v[2] - b[2] + 1, v[3] - b[0] + 1, v[4] - b[1] + 1, v[5] - b[2] + 1, c.plano().usos().get(n))); }
        for (int n = 0; n < visto.length; n++) { int x = n % X, y = n / (X * Z), z = n / X % Z; BlockState s = visto[n]; String v = cambia.isEmpty() ? null : cambia.get(o.offset(x, y, z)); if (v != null) s = v.isEmpty() ? Blocks.AIR.defaultBlockState() : Pone.estado(v); byte q = clase(s); if (q == Casa.AIRE && !cuelgan.isEmpty() && cuelgan.contains(o.offset(x, y, z))) q = Casa.SUAVE; k.pon(x, y, z, q); if (s.getLightEmission() > 0) k.luces.add(new int[]{x, y, z, s.getLightEmission()}); if (q == Casa.CAMA && s.getValue(BedBlock.PART) == BedPart.HEAD && que != Que.SUMA) k.camas.add(new Casa.Cama(x, y, z, Math.floorMod(s.getValue(BedBlock.FACING).get2DDataValue() + 2, 4))); }
        if (c.busca()) Cuartos.busca(k); if (c.plano().punto() != null) { BlockPos p = StructureTemplate.transform(c.plano().punto(), Mirror.NONE, c.giro(), BlockPos.ZERO).offset(c.lugar()).subtract(o); k.puntos.add(new int[]{p.getX(), p.getY(), p.getZ()}); } if (que == Que.SUMA) for (int a : h.accesos) { BlockPos p = h.lugar(a).subtract(o); k.puntos.add(new int[]{p.getX(), p.getY(), p.getZ()}); } return k;
    }
    private static final Map<BlockState, Byte> CLASE = new ConcurrentHashMap<>();
    private static byte clase(BlockState s) { return CLASE.computeIfAbsent(s, e -> {
        Block b = e.getBlock(); if (e.isAir()) return Casa.AIRE; if (b instanceof DoorBlock) return Casa.PUERTA; if (b instanceof BedBlock) return Casa.CAMA; if (b instanceof LadderBlock || b instanceof StairBlock || b instanceof ScaffoldingBlock || b instanceof TrapDoorBlock && e.getValue(TrapDoorBlock.OPEN)) return b instanceof TrapDoorBlock ? Casa.ESTORBO : Casa.PASO;
        if (b instanceof AbstractGlassBlock || b instanceof IronBarsBlock || e.is(BlockTags.IMPERMEABLE)) return Casa.VENTANA; if (!e.getFluidState().isEmpty()) return Casa.ESTORBO; if (e.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) return Casa.LLENO; if (e.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() || b instanceof CarpetBlock) return Casa.SUAVE; return Casa.ESTORBO; }); }
}
