package com.codecinis.carga;

import com.codecinis.core.carga.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Lo que se ve al abrir. Las casillas solo muestran: cada movimiento lo decide el servidor sobre la carga de verdad. */
public final class CargaMenu extends AbstractContainerMenu {
    public static final int CASILLAS = 54, PENDIENTES = 9, TODAS = CASILLAS + PENDIENTES, ORDENA = 1, SUELTA = 2, MARCA = 100, CONDENA = 200;
    /** Solo en la pantalla: la clase, o −1 con la bolsa; el rango y cómo se reparten las casillas. */
    public final int clase, rango;
    public final int[] parte;
    public final int activas;
    public final boolean recibe, marca, condena, suelta, ordena;
    private final SimpleContainer vista = new SimpleContainer(TODAS);
    private final ContainerData cuentas;
    private final ServerPlayer p;
    private final Cargas.S s;
    int abierta;
    boolean aviso;

    static void escribe(FriendlyByteBuf b, Cargas.S s) {
        b.writeVarInt(s.tiene() ? s.clase : 99); b.writeVarInt(s.rango); b.writeBoolean(s.recibe); b.writeBoolean(s.marca()); b.writeBoolean(s.ventaja("condena")); b.writeBoolean(s.ventaja("suelta")); b.writeBoolean(s.rango >= Cargas.ORDENA); b.writeVarIntArray(partes(s));
    }
    private static int[] partes(Cargas.S s) { int[] n = new int[s.c.secciones().size()]; for (int i = 0; i < n.length; i++) n[i] = s.c.secciones().get(i).topeDeFilas(); return n; }
    /** En la pantalla. */
    public CargaMenu(int id, Inventory v, FriendlyByteBuf b) { this(id, v, null, null, b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readVarIntArray(), new SimpleContainerData(TODAS + 1)); }
    /** En el servidor. */
    CargaMenu(int id, Inventory v, ServerPlayer p, Cargas.S s) { this(id, v, p, s, s.tiene() ? s.clase : 99, s.rango, s.recibe, s.marca(), s.ventaja("condena"), s.ventaja("suelta"), s.rango >= Cargas.ORDENA, partes(s), new SimpleContainerData(TODAS + 1)); refresca(); }

    private CargaMenu(int id, Inventory v, ServerPlayer p, Cargas.S s, int clase, int rango, boolean recibe, boolean marca, boolean condena, boolean suelta, boolean ordena, int[] partes, ContainerData c) {
        super(Cargas.MENU.get(), id); this.p = p; this.s = s; this.clase = clase == 99 ? -1 : clase; this.rango = rango; this.recibe = recibe; this.marca = marca; this.condena = condena; this.suelta = suelta; this.ordena = ordena; cuentas = c; parte = new int[CASILLAS]; java.util.Arrays.fill(parte, -1); int n = 0; for (int i = 0; i < partes.length; i++) for (int k = 0; k < partes[i] && n < CASILLAS; k++) parte[n++] = i; activas = n;
        for (int i = 0; i < CASILLAS; i++) addSlot(new Fila(vista, i, 8 + i % 9 * 18, 30 + i / 9 * 18)); for (int i = 0; i < PENDIENTES; i++) addSlot(new Fila(vista, CASILLAS + i, 182, 30 + i * 18)); int y = 30 + filas() * 18 + 16;
        for (int i = 0; i < 27; i++) addSlot(new Slot(v, 9 + i, 8 + i % 9 * 18, y + i / 9 * 18)); for (int i = 0; i < 9; i++) addSlot(new Slot(v, i, 8 + i * 18, y + 58)); addDataSlots(c);
    }
    public int filas() { return (activas + 8) / 9; }
    public int cuantas(int casilla) { return cuentas.get(casilla) & 0xFFFF; }
    public int pendientes() { return cuentas.get(TODAS); }

    public final class Fila extends Slot {
        Fila(Container c, int i, int x, int y) { super(c, i, x, y); }
        @Override public boolean mayPlace(ItemStack i) { return false; }
        @Override public boolean mayPickup(Player q) { return false; }
        @Override public boolean isActive() { return getContainerSlot() < CASILLAS ? getContainerSlot() < activas : getContainerSlot() - CASILLAS < pendientes(); }
    }

    // ------------------------------------------------------------------ en el servidor

    /** Lo que hay en una casilla: sección, o −1 si es pendiente, y su clave; o nulo. */
    private String clave(int k) { int[] q = donde(k); if (k >= CASILLAS) return k - CASILLAS < s.c.cuantasPendientes() ? s.c.cosaPendiente(k - CASILLAS).clave : null; if (q == null) return null; Seccion x = s.c.secciones().get(q[0]); return q[1] < x.cuantasFilas() ? x.cosa(q[1]).clave : null; }
    private int[] donde(int k) { if (k >= activas) return null; int d = 0; while (d < k && parte[k - d - 1] == parte[k]) d++; return new int[] {parte[k], d}; }
    void refresca() {
        for (int k = 0; k < TODAS; k++) {
            String c = clave(k); int n = 0; ItemStack i = ItemStack.EMPTY; if (c != null) { if (k >= CASILLAS) n = s.c.cuantasPendiente(k - CASILLAS); else { int[] q = donde(k); n = s.c.secciones().get(q[0]).cuantas(q[1]); } i = s.cosa(c, 1); CompoundTag f = s.que.get(c), t = new CompoundTag(); boolean m = s.marcas.contains(c), x = s.condena.contains(c), mal = s.ventaja("maldito") && Cargas.maldita(i); if (m) t.putBoolean("m", true); if (x) t.putBoolean("x", true); if (mal) t.putBoolean("q", true); if (f != null && (s.ventaja("registro") || s.ventaja("marca"))) { t.putInt("d", f.getInt("d")); t.putString("b", f.getString("b")); } if (!t.isEmpty() && !i.isEmpty()) i.getOrCreateTag().put("cc_carga", t); }
            vista.setItem(k, i); cuentas.set(k, Math.min(n, 65535));
        }
        cuentas.set(TODAS, Math.min(PENDIENTES, s.c.cuantasPendientes()));
    }
    private void listo() { s.c.acomoda(); Cargas.guarda(p, s); refresca(); }

    @Override public void clicked(int k, int boton, ClickType tipo, Player q) {
        boolean propia = k >= 0 && k < TODAS; if (!propia && tipo != ClickType.QUICK_MOVE && tipo != ClickType.PICKUP_ALL) { super.clicked(k, boton, tipo, q); return; } if (s == null || k < 0) return;
        if (!propia) { if (tipo == ClickType.QUICK_MOVE) { ItemStack i = slots.get(k).getItem(); if (Cargas.mete(p, s, i, -1, i.getCount()) > 0) { slots.get(k).setChanged(); listo(); } } return; }
        String c = clave(k); ItemStack mano = getCarried(); int sec = k >= CASILLAS ? -1 : k < activas ? parte[k] : -2; if (sec == -2) return;
        if (tipo == ClickType.QUICK_MOVE) { if (c == null) return; ItemStack u = s.cosa(c, 1); int cabe = 0; for (int j = TODAS; j < TODAS + 36; j++) { ItemStack x = slots.get(j).getItem(); cabe += x.isEmpty() ? u.getMaxStackSize() : ItemStack.isSameItemSameTags(x, u) ? Math.max(0, x.getMaxStackSize() - x.getCount()) : 0; }
            ItemStack i = Cargas.saca(s, sec, c, Math.min(cabe, u.getMaxStackSize())); if (!i.isEmpty()) { moveItemStackTo(i, TODAS, TODAS + 36, false); if (!i.isEmpty()) p.drop(i, false); } listo(); return; }
        if (tipo != ClickType.PICKUP) return;
        if (mano.isEmpty()) { if (c == null) return; int hay = Math.min(cuantas(k), s.cosa(c, 1).getMaxStackSize()); setCarried(Cargas.saca(s, sec, c, boton == 1 ? (hay + 1) / 2 : hay)); listo(); return; }
        if (sec < 0) return; ItemStack i = mano; int n = boton == 1 ? 1 : i.getCount(); if (Cargas.mete(p, s, i, sec, n) == 0 && boton == 0) Cargas.mete(p, s, i, -1, n); setCarried(i.isEmpty() ? ItemStack.EMPTY : i); listo();
    }
    @Override public boolean clickMenuButton(Player q, int b) {
        if (s == null) return false; b &= 255; if (b == ORDENA && ordena) s.c.ordena(Cargas.orden(s)); else if (b == SUELTA && suelta) Cargas.suelta(p, s); else if (b >= CONDENA && b < CONDENA + CASILLAS && condena) { alterna(s.condena, clave(b - CONDENA), 99); s.cae = Cargas.noches(p.serverLevel().getDayTime()); } else if (b >= MARCA && b < MARCA + CASILLAS && marca) alterna(s.marcas, clave(b - MARCA), Cargas.MARCAS); else return false; listo(); return true;
    }
    private static void alterna(java.util.Set<String> l, String c, int tope) { if (c != null && !l.remove(c) && l.size() < tope) l.add(c); }
    @Override public ItemStack quickMoveStack(Player q, int k) { return ItemStack.EMPTY; }
    @Override public boolean canTakeItemForPickAll(ItemStack i, Slot x) { return !(x instanceof Fila); }
    @Override public boolean canDragTo(Slot x) { return !(x instanceof Fila); }
    @Override public boolean stillValid(Player q) { return q.isAlive(); }
    @Override public void removed(Player q) { super.removed(q); if (s != null) { Cargas.guarda(p, s); if (!s.ventaja("disimulo")) Cargas.suena(p, s.d().suena(), .85F); } }
}
