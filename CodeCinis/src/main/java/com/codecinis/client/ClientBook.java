package com.codecinis.client;

import com.codecinis.book.CodeCinisItem;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.magic.Spells;
import com.codecinis.net.BookNetwork;
import com.codecinis.net.BookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** El libro de quien juega, visto desde su pantalla: lo que envió el servidor, si está activo y cuánto se ha abierto. */
public final class ClientBook {
    private static final int CARRY_CHECK = 10;

    private static BookState state = BookState.EMPTY;
    private static boolean active;
    private static boolean toldActive;
    private static boolean carried;
    /** Cuánto se espera a que el libro vuelva a su ranura para seguir activo. */
    private static final int RESUME_TICKS = 100;
    private static int resumeLeft;

    private ClientBook() {
    }

    public static void accept(BookState fresh) {
        BookState old = state;
        state = fresh;
        LiveBook.changed(old, fresh);
    }

    public static BookState state() {
        return state;
    }

    public static boolean isKept() {
        return state.kept();
    }

    public static boolean isActive() {
        return active;
    }

    static boolean isCarried() {
        return carried;
    }

    public static int ember() {
        return Minecraft.getInstance().level == null ? state.ember() : state.emberAt(Minecraft.getInstance().level.getGameTime());
    }

    /** Al salir del mundo no queda nada del anterior. */
    static void forget() {
        state = BookState.EMPTY;
        active = carried = toldActive = false;
        RemoteBooks.forget();
        resumeLeft = 0;
        LiveBook.forget();
        ClientVoice.forget();
    }

    static void tick(LocalPlayer player) {
        if (player.tickCount % CARRY_CHECK == 0) {
            carried = CodeCinisItem.isCarriedBy(player);
        }
        boolean able = player.isAlive() && !player.isSpectator();
        if (active && !able) {
            active = false;
            resumeLeft = 0;
        } else if (active && !carried) {
            // Salió de su ranura (lo tomaron con el cursor, lo soltaron, lo guardaron): vuelve solo en un segundo a lo
            // más. Si estaba activo, al volver sigue activo; no hay que traerlo de nuevo.
            active = false;
            resumeLeft = RESUME_TICKS;
        } else if (resumeLeft > 0) {
            if (!able) {
                resumeLeft = 0;
            } else if (carried) {
                active = true;
                resumeLeft = 0;
            } else {
                resumeLeft--;
            }
        }
        if (active != toldActive) {
            // Los demás ven el libro abierto o guardado: se le avisa al servidor, que lo comprueba y lo reparte.
            toldActive = active;
            com.codecinis.net.BookNetwork.ask(com.codecinis.net.BookNetwork.Act.ACTIVE, active ? 1 : 0);
        }
        LiveBook.tick(player);
    }

    /** Lo guarda si estaba afuera. */ public static void guarda() { LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player; if (active && p != null) toggle(p); }
    static void toggle(LocalPlayer player) {
        resumeLeft = 0;
        carried = CodeCinisItem.isCarriedBy(player);
        if (!carried) {
            BookLine.say(Component.translatable("codecinis.book.not_with_you"));
            return;
        }
        active = !active;
        if (active) {
            showPair(player, state.openPair());
        }
    }

    /** Pasa al par siguiente o anterior de los que tienen algo que lanzar. */
    static void nextPair(LocalPlayer player, int step) {
        int[] pairs = state.usablePairs();
        for (int i = 0; i < pairs.length; i++) {
            if (pairs[i] == state.openPair()) {
                openPair(player, pairs[Math.floorMod(i + step, pairs.length)]);
                return;
            }
        }
        if (pairs.length > 0) {
            openPair(player, pairs[0]);
        }
    }

    /** Se ve al instante; el servidor confirma. */
    static void openPair(LocalPlayer player, int pair) {
        if (pair != state.openPair()) {
            boolean back = pair < state.openPair();
            state = new BookState(state.ember(), state.emberTime(), state.debt(), pair, state.bookmarks(), state.pages(),
                    state.torn(), state.kept(), state.uses());
            BookNetwork.ask(BookNetwork.Act.OPEN_PAIR, pair);
            LiveBook.turned(back);
        }
        showPair(player, pair);
    }

    /**
     * Pide algo que sale hacia donde se mira. Antes envía la mirada de este instante, como hace Minecraft al usar un
     * objeto: el servidor solo conoce la del tick anterior y al girar el conjuro saldría desviado.
     */
    static void askAimed(LocalPlayer player, BookNetwork.Act act, int value) {
        player.connection.send(new ServerboundMovePlayerPacket.PosRot(player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(), player.onGround()));
        BookNetwork.ask(act, value);
    }

    private static void showPair(LocalPlayer player, int pair) {
        // Con la línea del conjuro a la vista, ella ya dice qué se lanza y qué hace. Sin ella, lo dice aquí.
        if (!com.codecinis.client.claro.Ajustes.linea()) {
            int left = state.bookmark(pair, false);
            BookLine.say(Spells.page(left).map(page -> pageName(left).append(": " + com.codecinis.client.claro.Claro.hace(page.id().getPath())))
                    .orElseGet(() -> pairName(pair)));
        }
    }

    static MutableComponent pairName(int pair) {
        int right = state.bookmark(pair, true);
        MutableComponent name = pageName(state.bookmark(pair, false));
        return right == CodeCinisPlayerData.NO_PAGE ? name : name.append(" · ").append(pageName(right));
    }

    static MutableComponent pageName(int index) {
        return Spells.page(index).map(page -> Component.translatable("codecinis.page." + page.id().getPath()))
                .orElseGet(() -> Component.literal("—"));
    }
}
