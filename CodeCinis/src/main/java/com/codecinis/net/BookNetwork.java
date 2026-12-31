package com.codecinis.net;

import com.codecinis.CodeCinis;
import com.codecinis.book.BookSync;
import com.codecinis.client.ClientBook;
import com.codecinis.magic.Spells;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Dos mensajes: lo que el jugador pide hacer con el libro y el estado del libro. */
public final class BookNetwork {
    private static final String VERSION = "7";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "libro"), () -> VERSION, VERSION::equals, VERSION::equals);

    private static final double FX_RANGE = 48;

    public enum Act {
        CAST, OPEN_PAIR, TEAR, RESTORE,
        /** Abrió o guardó su libro: 1 o 0. Solo cambia cómo lo ven los demás. Va al final: el orden viaja por la red. */
        ACTIVE,
        /** Cuánto conversa el libro, elegido en la Contratapa: 0 callado, 1 normal, 2 conversador. */
        TALK,
        /**
         * Solo para pruebas, desde el muestrario: pone un conjuro en el cuarto par, con otra página enfrente. El valor es la
         * página más 1.024 veces la de enfrente. Sin el muestrario en el JAR, el servidor no hace nada.
         */
        TRY_PAGE,
        /** Solo para pruebas, desde el muestrario: entra a una clase de prueba o vuelve a lo que era. Valor 1: el Ingeniero. Sin él, no hace nada. */
        TRY_CLASS
    }

    /** El libro dice algo o hace un gesto. El servidor ya eligió; el cliente solo lo muestra. Texto vacío: solo el gesto. */
    public record Said(String text, int gesture) {
        void write(FriendlyByteBuf out) {
            out.writeUtf(text, 256);
            out.writeByte(gesture);
        }

        static Said read(FriendlyByteBuf in) {
            return new Said(in.readUtf(256), in.readUnsignedByte());
        }
    }

    /**
     * Cómo está el libro con su portador: etapa de la confianza (0 a 3), cuánto conversa, si hoy anda distante y lo que
     * dijo hoy, para la cinta Hoy. Va al entrar y cuando cambia; nunca por tick.
     */
    public record Voice(int stage, int talk, boolean away, java.util.List<String> today) {
        public static final int TODAY = 12;

        void write(FriendlyByteBuf out) {
            out.writeByte(stage);
            out.writeByte(talk);
            out.writeBoolean(away);
            out.writeCollection(today, (buffer, line) -> buffer.writeUtf(line, 256));
        }

        static Voice read(FriendlyByteBuf in) {
            return new Voice(in.readUnsignedByte(), in.readUnsignedByte(), in.readBoolean(), in.readList(buffer -> buffer.readUtf(256)));
        }
    }

    /** El libro de otro jugador hace un gesto: 0 lanza esa página, 1 se niega. */
    public record Gesture(int entity, int kind, int page, int uses) {
        void write(FriendlyByteBuf out) {
            out.writeVarInt(entity);
            out.writeByte(kind);
            out.writeVarInt(page);
            out.writeByte(Math.max(0, Math.min(255, uses)));
        }

        static Gesture read(FriendlyByteBuf in) {
            return new Gesture(in.readVarInt(), in.readUnsignedByte(), in.readVarInt(), in.readUnsignedByte());
        }
    }

    /** @param value el par o la página; en CAST no se usa */
    private record Request(Act act, int value) {
        void write(FriendlyByteBuf out) {
            out.writeEnum(act);
            out.writeVarInt(value);
        }

        static Request read(FriendlyByteBuf in) {
            return new Request(in.readEnum(Act.class), in.readVarInt());
        }
    }

    /** Lo que ese jugador todavía no debe ver en JEI ni en Jade: objetos, bloques y criaturas, por su nombre. */
    public record Hidden(java.util.List<ResourceLocation> items, java.util.List<ResourceLocation> blocks, java.util.List<ResourceLocation> entities) {
        void write(FriendlyByteBuf out) {
            out.writeCollection(items, FriendlyByteBuf::writeResourceLocation);
            out.writeCollection(blocks, FriendlyByteBuf::writeResourceLocation);
            out.writeCollection(entities, FriendlyByteBuf::writeResourceLocation);
        }

        static Hidden read(FriendlyByteBuf in) {
            return new Hidden(in.readList(FriendlyByteBuf::readResourceLocation), in.readList(FriendlyByteBuf::readResourceLocation),
                    in.readList(FriendlyByteBuf::readResourceLocation));
        }
    }

    /** Lo último que se le dijo a cada jugador: solo se vuelve a enviar si cambió. Al reaparecer es otro objeto y se reenvía. */
    private static final java.util.Map<ServerPlayer, Hidden> TOLD = new java.util.WeakHashMap<>();

    private BookNetwork() {
    }

    /** Le dice a ese jugador qué sigue oculto para él. El servidor decide; su juego solo obedece. */
    public static void sendHidden(ServerPlayer player, int archetype, java.util.function.Predicate<ResourceLocation> hasPage) {
        if (player.connection == null) {
            return;
        }
        java.util.List<ResourceLocation> items = new java.util.ArrayList<>();
        java.util.List<ResourceLocation> blocks = new java.util.ArrayList<>();
        java.util.List<ResourceLocation> entities = new java.util.ArrayList<>();
        for (com.codecinis.core.Secrets.Entry entry : com.codecinis.core.Secrets.hiddenFor(com.codecinis.core.Secrets.all(), hasPage, archetype)) {
            (switch (entry.kind()) {
                case OBJETO -> items;
                case BLOQUE -> blocks;
                case CRIATURA -> entities;
            }).add(entry.id());
        }
        Hidden now = new Hidden(items, blocks, entities);
        Hidden before = TOLD.get(player);
        if (before == null ? items.isEmpty() && blocks.isEmpty() && entities.isEmpty() : before.equals(now)) {
            return;
        }
        TOLD.put(player, now);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), now);
    }

    public static void register() {
        CHANNEL.registerMessage(0, Request.class, Request::write, Request::read, BookNetwork::onRequest,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, BookState.class, BookState::write, BookState::read, BookNetwork::onState,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, BookFx.class, BookFx::write, BookFx::read, BookNetwork::onFx,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, com.codecinis.book.BookLooks.Look.class, com.codecinis.book.BookLooks.Look::write,
                com.codecinis.book.BookLooks.Look::read, BookNetwork::onLook, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(5, Gesture.class, Gesture::write, Gesture::read, BookNetwork::onGesture, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, Hidden.class, Hidden::write, Hidden::read, BookNetwork::onHidden, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6, Said.class, Said::write, Said::read, BookNetwork::onSaid, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(7, Voice.class, Voice::write, Voice::read, BookNetwork::onVoice, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** Solo a su portador: lo que el libro le dice no lo oye nadie más. */
    public static void said(ServerPlayer player, String text, int gesture) {
        if (player.connection != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Said(text, gesture));
        }
    }

    public static void voice(ServerPlayer player, Voice voice) {
        if (player.connection != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), voice);
        }
    }

    private static void onSaid(Said said, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.codecinis.client.ClientVoice.said(said.text(), said.gesture())));
        context.get().setPacketHandled(true);
    }

    private static void onVoice(Voice voice, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.codecinis.client.ClientVoice.accept(voice.stage(), voice.talk(), voice.away(), voice.today())));
        context.get().setPacketHandled(true);
    }

    /** A quienes tienen a ese jugador a la vista (no a él mismo): cómo está su libro. */
    public static void look(ServerPlayer player, com.codecinis.book.BookLooks.Look look) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), look);
    }

    public static void lookTo(ServerPlayer viewer, com.codecinis.book.BookLooks.Look look) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), look);
    }

    /** A quienes tienen a ese jugador a la vista: su libro lanza o se niega. */
    public static void gesture(ServerPlayer player, int kind, int page, int uses) {
        if (player.connection != null) {
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), new Gesture(player.getId(), kind, page, uses));
        }
    }

    private static void onLook(com.codecinis.book.BookLooks.Look look, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.RemoteBooks.accept(look)));
        context.get().setPacketHandled(true);
    }

    private static void onGesture(Gesture gesture, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.codecinis.client.RemoteBooks.gesture(gesture.entity(), gesture.kind(), gesture.page(), gesture.uses())));
        context.get().setPacketHandled(true);
    }

    private static void onHidden(Hidden hidden, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.codecinis.client.ClientSecrets.accept(hidden.items(), hidden.blocks(), hidden.entities())));
        context.get().setPacketHandled(true);
    }

    /** A todos los que están a la vista de ese punto. */
    public static void fx(net.minecraft.world.level.Level level, BookFx fx) {
        if (level instanceof net.minecraft.server.level.ServerLevel) {
            CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(fx.x(), fx.y(), fx.z(), FX_RANGE,
                    level.dimension())), fx);
        }
    }

    public static void fxTo(ServerPlayer player, BookFx fx) {
        if (player.connection != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), fx);
        }
    }

    private static void onFx(BookFx fx, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.fx.Fx.accept(fx)));
        context.get().setPacketHandled(true);
    }

    public static void ask(Act act, int value) {
        CHANNEL.sendToServer(new Request(act, value));
    }

    public static void send(ServerPlayer player, BookState state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), state);
    }

    private static void onRequest(Request request, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        context.get().enqueueWork(() -> {
            if (player != null) {
                handle(player, request.act, request.value);
            }
        });
        context.get().setPacketHandled(true);
    }

    public static void handle(ServerPlayer player, Act act, int value) {
        switch (act) {
            case CAST -> Spells.cast(player);
            case OPEN_PAIR -> BookSync.openPair(player, value);
            case TEAR -> Spells.tear(player, value);
            case RESTORE -> Spells.restore(player, value);
            case ACTIVE -> {
                com.codecinis.book.BookLooks.setActive(player, value != 0);
                com.codecinis.mind.Mente.libroAbierto(player, value != 0);
            }
            case TALK -> com.codecinis.mind.Mente.charla(player, value);
            case TRY_PAGE -> Spells.tryPage(player, value % 1024, value / 1024);
            case TRY_CLASS -> com.codecinis.soberano.ClaseDePrueba.prueba(player,
                    value >= 100 ? value - 100 : value == 2 ? com.codecinis.maestro.Maestro.NUMERO : value == 1 ? com.codecinis.soberano.ClaseDePrueba.INGENIERO
                            : com.codecinis.soberano.ClaseDePrueba.NUMERO);
        }
    }

    private static void onState(BookState state, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBook.accept(state)));
        context.get().setPacketHandled(true);
    }
}
