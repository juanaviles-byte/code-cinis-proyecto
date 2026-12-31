package nexo.nuevo;

/** El número manda desde la 25, llegue antes o después que el libro. */
public final class PruebaClases {
    private static int mal; private static void ver(String q, String sale, String va) { boolean b = sale.equals(va); if (!b) mal++; System.out.println((b ? "bien " : "MAL ") + q + ": «" + sale + "»"); }
    public static void main(String[] x) {
        Clases c = new Clases(); ver("sin datos", c.toca(), ""); c.suma("# nota\r\n5|cinco\r\n43|cuarenta_y_tres"); c.suma("44|otra\n"); c.llega("libro=cinco"); ver("solo el libro, como antes", c.toca(), "cinco");
        c.llega("clase=44"); ver("la 44, por su número", c.toca(), "otra"); c.llega("libro=cambio_de_nombre"); ver("aunque el nombre cambie", c.toca(), "otra"); c.llega("clase=30"); ver("una que la app no trae", c.toca(), "-");
        c.llega("clase=0"); c.llega("libro=inicial"); ver("sin clase, el libro", c.toca(), "inicial"); c.llega("clase=43"); c.llega("libro=cuarenta_y_tres"); ver("la 43 es común", c.toca(), "cuarenta_y_tres"); if (c.llega("brasa=1")) { mal++; System.out.println("MAL otro dato"); }
        Clases p = new Clases(); p.suma("44|otra|dato"); p.llega("libro=raro"); p.pista("dato=1|2"); ver("sin número, la delata su dato", p.toca(), "otra"); p.pista("dato="); ver("al irse el dato, vuelve el libro", p.toca(), "raro"); p.pista("dato=1"); p.llega("clase=0"); ver("con número, manda el número", p.toca(), "raro");
        int[] t = Tonos.de("Uno|303030,101010,202020,ff0000,00ff00"); ver("fondos y acentos no se mezclan", String.format("%06x %06x %06x %06x %06x", t[0], t[1], t[2], t[3], t[4]), "101010 202020 303030 ff0000 00ff00"); if (Tonos.de("Uno|1,2") != null) { mal++; System.out.println("MAL colores de menos"); }
        System.out.println(mal == 0 ? "Clases: todo bien." : "Clases: " + mal + " mal"); if (mal > 0) System.exit(1);
    }
}
