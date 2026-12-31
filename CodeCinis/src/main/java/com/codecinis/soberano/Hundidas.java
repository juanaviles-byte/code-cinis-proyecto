package com.codecinis.soberano;

import com.codecinis.CodeCinis;
import com.codecinis.core.herreria.Forjada;
import com.codecinis.core.soberano.Empunada;
import com.codecinis.core.soberano.Forma;
import com.codecinis.core.soberano.Silueta;
import com.codecinis.core.soberano.Sima;
import com.codecinis.herreria.ArmaForjadaItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import org.jetbrains.annotations.Nullable;

/**
 * Las piezas que un jugador hundió en la materia viva. Existe en el servidor, donde manda, y una copia de lo que sirve ahora
 * va al juego de su dueño, porque picar se calcula en los dos lados.
 *
 * <p>Ninguna se pierde ni se repite: cada cambio se escribe en el mismo instante en lo que el juego guarda del jugador y
 * conserva al morir, junto a su inventario. Una pieza está en la mano o está aquí, nunca en los dos lugares. Si trae algo que
 * esta versión no entiende, un objeto de un mod que falta o un formato más nuevo, se conserva tal cual.
 */
public final class Hundidas {
    /** Cuántas caben en esta versión. La regla de {@link Sima} permite más según el rango. */
    public static final int LUGARES = 2;
    /**
     * Prestar una pieza a un corrupto, agachado y R2. Está hecho y probado, pero apagado: nadie lo pidió para esta versión y
     * cambiaría lo que hoy hace ese botón. Con {@code false}, el pedido vale como un golpe común.
     */
    public static final boolean PRESTAR = false;
    private static final String CLAVE = "codecinis_hundidas";
    private static final byte VERSION = 1;
    /** Para que {@link Sima} no ofrezca una pieza gastada: queda apartada hasta que se saca. */
    private static final long SIEMPRE = Long.MAX_VALUE / 4;

    /** Lo del jugador de este juego, o nulo si no lleva la clase. Solo en el cliente. */
    @Nullable public static Hundidas mias;

    /** Una pieza: el objeto entero y su clase. */
    static final class Una {
        final ItemStack objeto;
        final int clase;
        boolean gastada, prestada;

        Una(ItemStack objeto, int clase) {
            this.objeto = objeto;
            this.clase = clase;
        }

        /** Para el dibujo: qué silueta y de qué color. */
        int silueta() { return Silueta.junta(clase, color(objeto)); }
    }

    /** En el mismo orden que en {@link #fondo}. */
    private final List<Una> piezas = new ArrayList<>(LUGARES);
    /** Lo que se guardó y aquí no se entiende. Ocupa lugar y se vuelve a guardar igual. */
    private final List<CompoundTag> ajenas = new ArrayList<>(0);
    private final Sima fondo = new Sima();
    /** Lo escribió una versión más nueva: no se toca nada. */
    private boolean nueva;

    // ---------------------------------------------------------------- qué es cada objeto

    /** La clase de pieza, en los números de {@link Sima}, o −1 si la materia no sabe tomarla. */
    public static int clase(ItemStack s) {
        if (s.isEmpty() || s.getCount() != 1 || s.getMaxStackSize() != 1) return -1;
        if (s.getItem() instanceof ArmaForjadaItem) {
            Forjada f = ArmaForjadaItem.pieza(s);
            // Las cuatro puntas del Fogón van en el mismo orden: espada, mazo, hacha y lanza.
            return f == null ? -1 : f.punta;
        }
        if (s.canPerformAction(ToolActions.PICKAXE_DIG)) return Sima.PICO;
        if (s.canPerformAction(ToolActions.AXE_DIG)) return Sima.HACHA;
        if (s.canPerformAction(ToolActions.SHOVEL_DIG)) return Sima.PALA;
        if (s.canPerformAction(ToolActions.HOE_DIG)) return Sima.HOZ;
        if (s.getItem() instanceof TridentItem) return Sima.LANZA;
        return s.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE) ? Sima.ESPADA : -1;
    }

    /** Un arma que se reconoce como tal, pero que en esta versión no se puede hundir. */
    static boolean deOtraClase(ItemStack s) { return s.getItem() instanceof ProjectileWeaponItem || s.canPerformAction(ToolActions.SHIELD_BLOCK); }

    private static int color(ItemStack s) {
        if (s.getItem() instanceof ArmaForjadaItem) {
            Forjada f = ArmaForjadaItem.pieza(s);
            int metal = f == null ? 0 : f.metal(0);
            return metal == 1 ? 0xE07C53 : metal == 2 ? 0xFFD23C : 0xD8DCE0;
        }
        if (s.getItem() instanceof TieredItem t && t.getTier() instanceof Tiers tier) {
            return switch (tier) {
                case WOOD -> 0x9C7A48;
                case STONE -> 0x9A9A9A;
                case IRON -> 0xD8DCE0;
                case GOLD -> 0xFFD23C;
                case DIAMOND -> 0x4AEDD9;
                case NETHERITE -> 0x6A5F63;
            };
        }
        return s.getItem() instanceof TridentItem ? 0x5FA89A : 0xC4C8D0;
    }

    /** Lo que ese objeto le suma a la mano vacía, sin encantamientos: su daño de siempre menos uno. */
    static float arma(ItemStack s) { return (float) con(s, Attributes.ATTACK_DAMAGE, 1) - 1; }
    /** Golpes por segundo con ese objeto. */
    static float rapidez(ItemStack s) { return (float) con(s, Attributes.ATTACK_SPEED, 4); }
    static float empuja(ItemStack s) { return (float) con(s, Attributes.ATTACK_KNOCKBACK, 0) + s.getEnchantmentLevel(Enchantments.KNOCKBACK); }

    /** Un atributo del jugador con ese objeto en la mano y nada más, sumado como lo suma Minecraft. */
    private static double con(ItemStack s, Attribute cual, double base) {
        double suma = base, parte = 0, por = 1;
        for (AttributeModifier m : s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(cual)) {
            switch (m.getOperation()) {
                case ADDITION -> suma += m.getAmount();
                case MULTIPLY_BASE -> parte += m.getAmount();
                case MULTIPLY_TOTAL -> por *= 1 + m.getAmount();
            }
        }
        return suma * (1 + parte) * por;
    }

    /** Lo que pega la materia con esa pieza a ese enemigo, con Filo, Golpeo o lo que lleve. */
    static float dano(Una u, Forma f, MobType tipo) { return Empunada.dano(f, arma(u.objeto) + EnchantmentHelper.getDamageBonus(u.objeto, tipo)); }

    // ---------------------------------------------------------------- guardar y leer

    static Hundidas lee(ServerPlayer p) {
        Hundidas h = new Hundidas();
        CompoundTag todo = EnchufeDelJuego.guardado(p);
        // Los mundos de antes no lo traen: nada hundido.
        if (!todo.contains(CLAVE, Tag.TAG_COMPOUND)) return h;
        CompoundTag t = todo.getCompound(CLAVE);
        h.nueva = t.getByte("v") > VERSION;
        if (h.nueva) return h;
        for (Tag x : t.getList("p", Tag.TAG_COMPOUND)) {
            CompoundTag uno = (CompoundTag) x;
            ItemStack s = ItemStack.of(uno);
            int clase = clase(s);
            // Si el objeto existe pero ya no se reconoce como arma, la materia no lo toma, pero se puede sacar.
            if (s.isEmpty() || !h.suma(s, clase < 0 ? Sima.ESCUDO : clase)) h.ajenas.add(uno.copy());
        }
        return h;
    }

    private void escribe(ServerPlayer p) {
        if (nueva) return;
        CompoundTag todo = EnchufeDelJuego.guardado(p);
        if (piezas.isEmpty() && ajenas.isEmpty()) {
            todo.remove(CLAVE);
            return;
        }
        ListTag l = new ListTag();
        for (Una u : piezas) l.add(u.objeto.save(new CompoundTag()));
        for (CompoundTag a : ajenas) l.add(a.copy());
        CompoundTag t = new CompoundTag();
        t.putByte("v", VERSION);
        t.put("p", l);
        todo.put(CLAVE, t);
    }

    private boolean suma(ItemStack s, int clase) {
        // El 4 es el rango más alto: aquí el tope lo pone LUGARES, y nunca se descarta algo que ya estaba guardado.
        if (!fondo.hunde(clase, 4)) return false;
        piezas.add(new Una(s, clase));
        revisaGasto(piezas.size() - 1);
        return true;
    }

    /** Aparta una pieza a punto de romperse. Verdadero si recién ahora. */
    private boolean revisaGasto(int i) {
        Una u = piezas.get(i);
        if (u.gastada || !Empunada.gastada(u.objeto.isDamageableItem() ? u.objeto.getMaxDamage() : 0, u.objeto.getDamageValue())) return false;
        u.gastada = true;
        if (!u.prestada) fondo.clava(i, SIEMPRE);
        return true;
    }

    private Una quita(int i) {
        Una u = piezas.get(i);
        if (u.gastada || u.prestada) fondo.vuelve(i, 0, false);
        fondo.saca(i);
        return piezas.remove(i);
    }

    // ---------------------------------------------------------------- lo que la materia toma

    public int cuantas() { return piezas.size() + ajenas.size(); }

    /** La pieza que sirve para lo que hay enfrente, o nulo: entonces la materia toma la forma de siempre. */
    @Nullable
    Una toma(int enfrente, long ahora) {
        int i = enfrente < 0 ? -1 : fondo.toma(enfrente, ahora);
        return i < 0 ? null : piezas.get(i);
    }

    /** La herramienta con que la materia picaría ese bloque, si ese jugador tiene la mano vacía. Vale igual en los dos lados. */
    @Nullable
    static Una paraPicar(Player p, BlockState b) {
        if (!com.codecinis.manos.Manos.libre(p)) return null;
        Hundidas h = p instanceof ServerPlayer s ? Soberano.es(s) ? Soberano.de(s).hundidas : null : p.isLocalPlayer() ? mias : null;
        if (h == null || h.piezas.isEmpty()) return null;
        int de = b.is(BlockTags.MINEABLE_WITH_PICKAXE) ? Sima.PIEDRA : b.is(BlockTags.MINEABLE_WITH_AXE) ? Sima.MADERA : b.is(BlockTags.MINEABLE_WITH_SHOVEL) ? Sima.TIERRA : -1;
        Una u = h.toma(de, p.level().getGameTime());
        return u != null && u.objeto.getDestroySpeed(b) > 1 ? u : null;
    }

    /** El dibujo de la herramienta que sirve para ese bloque, o cero. Para el juego de quien pica. */
    public static int siluetaParaPicar(Player p, BlockState b) {
        Una u = paraPicar(p, b);
        return u == null ? 0 : u.silueta();
    }

    /** Cuántas veces más rápido que la mano, con Eficiencia. */
    static float pica(Una u, BlockState b) {
        int e = u.objeto.getEnchantmentLevel(Enchantments.BLOCK_EFFICIENCY);
        return u.objeto.getDestroySpeed(b) + (e > 0 ? e * e + 1 : 0);
    }

    // ---------------------------------------------------------------- usarla gasta

    /** Después de un golpe de verdad: el gasto de siempre y lo que hagan sus encantamientos. */
    void golpeo(ServerPlayer p, Una u, LivingEntity q) {
        ItemStack antes = u.objeto.copy();
        float empuja = empuja(u.objeto);
        int fuego = u.objeto.getEnchantmentLevel(Enchantments.FIRE_ASPECT);
        if (fuego > 0) q.setSecondsOnFire(fuego * 4);
        if (empuja > 0) q.knockback(empuja * .5, p.getX() - q.getX(), p.getZ() - q.getZ());
        EnchantmentHelper.getEnchantments(antes).forEach((en, nivel) -> en.doPostAttack(p, q, nivel));
        u.objeto.hurtEnemy(q, p);
        gasto(p, u, antes);
    }

    /** Anota el gasto. Si un mod la rompió igual, sale de aquí; si le queda un golpe, la materia la suelta y avisa. */
    void gasto(ServerPlayer p, Una u, ItemStack antes) {
        int i = piezas.indexOf(u);
        if (i < 0) return;
        if (u.objeto.isEmpty()) {
            quita(i);
            net.minecraftforge.event.ForgeEventFactory.onPlayerDestroyItem(p, antes, InteractionHand.MAIN_HAND);
            escribe(p);
            manda(p);
            return;
        }
        escribe(p);
        if (revisaGasto(i)) {
            p.displayClientMessage(Component.translatable("codecinis.soberano.hundida.gastada", u.objeto.getHoverName()), true);
            manda(p);
        }
    }

    // ---------------------------------------------------------------- junto al Pedestal

    /** Lo que se tiene en la mano se hunde; con la mano vacía, la última vuelve a ella. */
    void usa(ServerPlayer p, Vec3 en) {
        ItemStack mano = p.getMainHandItem();
        if (com.codecinis.manos.Manos.libre(mano)) {
            int i = piezas.size() - 1;
            while (i >= 0 && piezas.get(i).prestada) i--;
            if (i < 0) {
                no(p, null);
                return;
            }
            Una u = quita(i);
            escribe(p);
            if (mano.isEmpty()) p.setItemInHand(InteractionHand.MAIN_HAND, u.objeto); else p.getInventory().placeItemBackInInventory(u.objeto);
            cambio(p, u, en, true);
            return;
        }
        int clase = clase(mano);
        if (nueva || clase < 0) {
            no(p, Component.translatable("codecinis.soberano.hundida.no_sirve"));
        } else if (cuantas() >= LUGARES) {
            no(p, Component.translatable("codecinis.soberano.hundida.lleno", cuantas(), LUGARES));
        } else {
            // Primero se guarda una copia entera y recién entonces se vacía la mano, en el mismo instante.
            ItemStack s = mano.copy();
            if (!suma(s, clase)) return;
            escribe(p);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            cambio(p, piezas.get(piezas.size() - 1), en, false);
        }
    }

    private static void no(ServerPlayer p, @Nullable Component dice) {
        if (!com.codecinis.sonido.Sonidos.solo(p, "clase.soberano_de_la_sima.objeto")) Soberano.suena(p, SoundEvents.SOUL_ESCAPE, .5F, .5F);
        if (dice != null) p.displayClientMessage(dice, true);
    }

    private void cambio(ServerPlayer p, Una u, Vec3 en, boolean sale) {
        p.inventoryMenu.broadcastChanges();
        manda(p);
        RedSoberano.brota(p.serverLevel(), en, com.codecinis.core.soberano.Brote.HUNDE, -1, sale ? Silueta.saliendo(u.silueta()) : u.silueta());
        if (!com.codecinis.sonido.Sonidos.suena(p, sale ? "clase.soberano_de_la_sima.termina" : "clase.soberano_de_la_sima.oficio")) Soberano.suena(p, sale ? SoundEvents.SAND_BREAK : SoundEvents.SAND_PLACE, .8F, .5F);
        p.displayClientMessage(Component.translatable(sale ? "codecinis.soberano.hundida.vuelve" : "codecinis.soberano.hundida.entra", u.objeto.getHoverName(), cuantas(), LUGARES), true);
    }

    /** Dejó la clase: todo vuelve al inventario o, si no cabe, al suelo a sus pies, donde no desaparece. */
    void devuelve(ServerPlayer p) {
        for (int i = piezas.size() - 1; i >= 0; i--) {
            ItemStack s = piezas.get(i).objeto;
            Inventory inv = p.getInventory();
            // No se usa «add»: en modo creativo borra lo que no cabe.
            int libre = inv.getFreeSlot();
            if (libre >= 0) {
                quita(i);
                escribe(p);
                inv.setItem(libre, s);
            } else {
                ItemEntity suelo = new ItemEntity(p.level(), p.getX(), p.getY() + .2, p.getZ(), s.copy(), 0, .1, 0);
                suelo.setUnlimitedLifetime();
                suelo.setDefaultPickUpDelay();
                // Si otro mod no la deja caer, se queda guardada y se intenta después.
                if (!p.level().addFreshEntity(suelo)) continue;
                quita(i);
                escribe(p);
            }
        }
        p.inventoryMenu.broadcastChanges();
    }

    /** Si queda algo que se pueda devolver a quien ya no lleva la clase. No lee las piezas: solo mira si hay. */
    static boolean quedan(ServerPlayer p) { return EnchufeDelJuego.guardado(p).contains(CLAVE, Tag.TAG_COMPOUND); }

    // ---------------------------------------------------------------- prestarla a la corte

    /** La que se prestaría ahora: la que la materia tomaría o, si ninguna, la primera que esté libre. */
    @Nullable
    Una paraPrestar(int enfrente, long ahora) {
        Una u = toma(enfrente, ahora);
        for (int k = 0; u == null && k <= Sima.TIERRA; k++) u = toma(k, ahora);
        return u;
    }

    /** Ya la empuña un corrupto. No sale de aquí: solo queda apartada, así que no hay nada que perder. */
    float presta(Una u, long ahora) {
        int i = piezas.indexOf(u);
        if (i < 0 || !fondo.clava(i, ahora)) return 1;
        u.prestada = true;
        return fondo.empunada(i);
    }

    /** El corrupto se deshizo: la pieza se hunde sola y descansa. */
    void vuelve(Una u, long ahora) {
        int i = piezas.indexOf(u);
        if (i < 0 || !u.prestada) return;
        u.prestada = false;
        fondo.vuelve(i, ahora, false);
        if (u.gastada) fondo.clava(i, SIEMPRE);
    }

    // ---------------------------------------------------------------- la copia de su dueño

    /** Solo viaja lo que la materia puede tomar ahora, y solo cuando cambia. */
    void manda(ServerPlayer p) {
        List<ItemStack> l = new ArrayList<>(LUGARES);
        for (Una u : piezas) if (!u.gastada && !u.prestada) l.add(u.objeto);
        RedSoberano.hundidas(p, true, l);
    }

    /** Lo que llegó del servidor. {@code es} falso: ya no lleva la clase. */
    static void recibe(boolean es, List<ItemStack> l) {
        if (!es) {
            mias = null;
            return;
        }
        Hundidas h = new Hundidas();
        for (ItemStack s : l) {
            int c = clase(s);
            if (c >= 0) h.suma(s, c);
        }
        mias = h;
    }

    /** En el juego de quien juega: si tiene algo hundido que la materia pueda tomar. */
    public static boolean tengo() { return mias != null && !mias.piezas.isEmpty(); }
    /** Lo que se mira es el Pedestal. */
    public static boolean pedestal(BlockState b) { return b.is(CodeCinis.PEDESTAL.get()); }
}
