package com.codecinis.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Algo para ver, del servidor a quienes están cerca: el servidor decide qué pasó y cada cliente lo dibuja. No cambia nada
 * del mundo. {@code a}, {@code b} y {@code c} dependen del tipo: la cara golpeada o hacia dónde iba la línea. {@code uses} es
 * cuánto ha usado ese conjuro quien lo lanzó: con eso cada cliente elige si lo dibuja intenso o espectacular.
 */
public record BookFx(Kind kind, double x, double y, double z, float a, float b, float c, int uses) {
    public BookFx(Kind kind, double x, double y, double z, float a, float b, float c) {
        this(kind, x, y, z, a, b, c, 0);
    }

    public enum Kind {
        /** Solo a quien lanzó: su libro reacciona. */
        CAST,
        /** Chispa golpeó: en un bloque trae la cara; en una criatura, ceros. */
        SPARK_HIT,
        /** Golpeó la repetición, más débil: revienta menos. */
        SPARK_HIT_SMALL,
        /** Chispa se apagó en el aire o en el agua; trae hacia dónde iba. */
        SPARK_FIZZLE,
        /** Candil encendió una luz; {@code a} distinto de cero si es la luz débil. */
        CANDLE_LIT,
        /** Una luz de Candil se apagó. */
        CANDLE_OUT,
        /** Solo a quien lanzó: el libro se niega y se cierra un poco. Va al final: el orden viaja por la red. */
        REFUSE,
        /** Candil se lanzó donde ya había una luz: un destello breve, sin gastar nada. */
        CANDLE_FLASH,
        /**
         * Aliento de Brasa: el abanico sale de los pies. {@code a} es hacia dónde mira, en radianes; {@code b} el largo
         * (negativo si salió débil) y {@code c} la mitad del ancho, en grados.
         */
        EMBER_BREATH,
        /**
         * Rocío empezó a caer sobre una criatura. {@code a} trae el número de esa criatura, entero, para que las gotas la
         * sigan ({@link #entity} lo guarda y {@link #entity()} lo lee); {@code b} su altura y {@code c} distinto de cero si
         * salió débil.
         */
        DEW,
        /** Un golpe cortó el Rocío: las gotas se sueltan. */
        DEW_BROKEN,
        /**
         * Raíz: el surco sale de los pies. {@code a} es hacia dónde va, en radianes; {@code b} cuántos bloques avanza (negativo
         * si salió débil) y {@code c} cuántos ticks duran las raíces, más 1.000 si el surco es ancho y más 2.000 si salieron dos surcos.
         */
        ROOT,
        /**
         * La raíz sujetó a una criatura: {@code a} es su ancho, {@code b} cuántos ticks duran sus raíces y {@code c} cuántas la
         * rodean, más 10 si la sujetó al salir el conjuro: entonces sus raíces se dibujan cuando el surco llega.
         */
        ROOT_HOLD,
        /** Vaho: la nube se hincha ahí. {@code a} es su radio, {@code b} cuántos ticks dura y {@code c} distinto de cero si salió débil. */
        MIST,
        /** Brote: el ramillete nace ahí. {@code a} es hasta dónde llegan las plantas, {@code b} uno si un cultivo creció y {@code c} distinto de cero si salió débil. */
        SPROUT,
        /** Llamado: las ondas salen de quien llama. {@code a} es hasta dónde llegan, {@code b} cuántos animales responden y {@code c} distinto de cero si salió débil. */
        CALL,
        /** Un animal responde al Llamado. {@code a} y {@code c} son hacia dónde queda quien llamó; {@code b}, cuántos responden en total. */
        CALL_ANSWER
    }

    /**
     * El número de una criatura para llevar en {@code a}, sin perder nada: los mismos 32 bits, leídos como decimal. Como
     * número decimal corriente se redondearía pasados los 16 millones de criaturas creadas.
     */
    public static float entity(int id) {
        return Float.intBitsToFloat(id);
    }

    /** El número de criatura que trae {@code a}. */
    public int entity() {
        return Float.floatToRawIntBits(a);
    }

    public void write(FriendlyByteBuf out) {
        out.writeEnum(kind);
        out.writeDouble(x);
        out.writeDouble(y);
        out.writeDouble(z);
        out.writeFloat(a);
        out.writeFloat(b);
        out.writeFloat(c);
        out.writeByte(Math.max(0, Math.min(255, uses)));
    }

    public static BookFx read(FriendlyByteBuf in) {
        return new BookFx(in.readEnum(Kind.class), in.readDouble(), in.readDouble(), in.readDouble(), in.readFloat(), in.readFloat(),
                in.readFloat(), in.readUnsignedByte());
    }
}
