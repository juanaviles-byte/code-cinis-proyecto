package com.codecinis.herreria;

import com.codecinis.CodeCinis;
import com.codecinis.core.herreria.Forjada;
import com.codecinis.core.herreria.Moldes;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

/**
 * El arma hecha en el Fogón. Es un solo objeto: lo que la distingue va guardado en ella, en unos 35 bytes, y de ahí salen su
 * dibujo y sus números. Rehacer una pieza desde sus golpes cuesta varios milisegundos, así que se hace una vez por pieza
 * distinta y se recuerda.
 */
public final class ArmaForjadaItem extends Item {
    public static final String PIEZA = "pieza";
    /**
     * Con qué se templó, como número y no como sí o no: 0 agua, 1 nieve, 2 lava y 3 reservado. Hoy solo existe el agua.
     */
    public static final String TEMPLE = "temple";
    public static final byte AGUA = 0;
    /**
     * Una casilla reservada para más adelante. Hoy va vacía: no se escribe. Cuando exista, trae su versión, hasta 15 bytes
     * y un contador de usos. Este objeto nunca reescribe lo que lleva guardado, así que si llega con un sello que esta
     * versión no conoce, lo conserva tal cual.
     */
    public static final String SELLO = "sello";
    private static final UUID ALCANCE = UUID.fromString("c0dec1a1-f090-4a11-8a1c-a11ca11ca11c"), EMPUJE = UUID.fromString("c0dec1a1-f090-4a11-8a1c-e3b03e3b03e3");
    private static final int RECUERDA = 64;
    private static final Map<ByteBuffer, Optional<Forjada>> PIEZAS = Collections.synchronizedMap(new LinkedHashMap<>(32, .75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<ByteBuffer, Optional<Forjada>> e) { return size() > RECUERDA; }
    });
    private static final Map<ByteBuffer, Multimap<Attribute, AttributeModifier>> NUMEROS = Collections.synchronizedMap(new LinkedHashMap<>(32, .75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<ByteBuffer, Multimap<Attribute, AttributeModifier>> e) { return size() > RECUERDA; }
    });

    public ArmaForjadaItem() {
        super(new Properties().stacksTo(1).durability(384));
    }

    public static ItemStack de(Forjada f) {
        ItemStack s = new ItemStack(CodeCinis.FORJADA.get());
        s.getOrCreateTag().putByteArray(PIEZA, f.bytes());
        s.getTag().putByte(TEMPLE, AGUA);
        return s;
    }

    /** La pieza de ese objeto, o nulo si no trae una que valga. */
    @Nullable
    public static Forjada pieza(ItemStack s) {
        if (!s.hasTag() || !s.getTag().contains(PIEZA)) return null;
        byte[] b = s.getTag().getByteArray(PIEZA);
        return PIEZAS.computeIfAbsent(ByteBuffer.wrap(b.clone()), k -> Optional.ofNullable(Forjada.lee(b))).orElse(null);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        Forjada f = slot == EquipmentSlot.MAINHAND ? pieza(stack) : null;
        if (f == null) return ImmutableMultimap.of();
        return NUMEROS.computeIfAbsent(ByteBuffer.wrap(f.bytes()), k -> {
            Forjada.Numeros n = f.numeros();
            // El jugador pega 1, golpea 4 veces por segundo y alcanza 3 bloques con la mano: el arma pone lo que falta o sobra.
            return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                    .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "arma forjada", n.dano() - 1, AttributeModifier.Operation.ADDITION))
                    .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "arma forjada", n.rapidez() - 4, AttributeModifier.Operation.ADDITION))
                    .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ALCANCE, "arma forjada", n.alcance() - 3, AttributeModifier.Operation.ADDITION))
                    .put(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(EMPUJE, "arma forjada", n.empuje(), AttributeModifier.Operation.ADDITION)).build();
        });
    }

    /** «Espada de hierro»: el molde de la punta y su metal. */
    @Override
    public Component getName(ItemStack stack) {
        Forjada f = pieza(stack);
        if (f == null) return super.getName(stack);
        return Component.translatable("item.codecinis.arma_forjada." + Moldes.PARTES[Moldes.ARMA][0][f.punta],
                Component.translatable("codecinis.metal." + com.codecinis.core.herreria.Aleacion.MATERIAL[f.metal(0)]));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.codecinis.client.herreria.DibujoForjada.unico();
            }
        });
    }
}
