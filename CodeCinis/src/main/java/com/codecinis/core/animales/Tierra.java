package com.codecinis.core.animales;

/**
 * Lo que cada lugar le hace al cuerpo de un animal: los tonos del pelo, de oscuro a claro; cuanto manda el lugar sobre el color de la especie;
 * el trazo del dibujo; el segundo tono; lo que brilla solo; y lo que le crece encima. El morado no esta: es solo de lo corrupto.
 */
public enum Tierra {
    PRADERA(new int[] {0x5E4426, 0x94703E, 0xC9A662, 0xEFDDAA}, .42F, Traza.PARCHES, 0xF2E8CC, 0, Brote.PASTO, 0x7FA347, 0xE8C84A),
    FLORES(new int[] {0x6A4A3A, 0xA67C62, 0xDDB99A, 0xF8E8D8}, .50F, Traza.MOTAS, 0xF0A8B0, 0, Brote.FLOR, 0xE0566A, 0xF2C93C),
    BOSQUE(new int[] {0x3A2415, 0x6B4326, 0x99653A, 0xC9955E}, .58F, Traza.MOTAS, 0xE2C692, 0, Brote.HOJA, 0x5F8A34, 0x8A6A34),
    ABEDUL(new int[] {0x3A3834, 0x9C978A, 0xD6D1C2, 0xF4F1E6}, .68F, Traza.CORTEZA, 0x35322E, 0, Brote.HOJA, 0x8FB04C, 0xC9C04A),
    OSCURO(new int[] {0x17110C, 0x33241A, 0x543C29, 0x7C5C40}, .72F, Traza.LOMO, 0x9A8262, 0, Brote.HONGO, 0xA83A2C, 0xB08A60),
    TAIGA(new int[] {0x241F1A, 0x4A3F33, 0x776650, 0xAE9A7C}, .62F, Traza.CAPA, 0xC9BCA2, 0, Brote.PELO, 0x6E5E49, 0x4E6A48),
    NIEVE(new int[] {0x6E7F92, 0xA9BCCB, 0xDCE8EF, 0xFFFFFF}, .84F, Traza.CAPA, 0x8FA6BA, 0, Brote.HIELO, 0xF6FBFF, 0xA9D8F0),
    MONTANA(new int[] {0x35363A, 0x5E6064, 0x8C8E90, 0xBCBDBB}, .68F, Traza.PARCHES, 0x9AA36C, 0, Brote.PIEDRA, 0x7A7C80, 0x8C9A5A),
    DESIERTO(new int[] {0x8A6A3C, 0xBE9C62, 0xE2C78E, 0xF7E8C0}, .74F, Traza.LOMO, 0xA06E3C, 0, Brote.ESPINA, 0x6E8C3E, 0xD8C890),
    ROJIZA(new int[] {0x5A2A1A, 0x97492A, 0xC9753E, 0xE6B27C}, .78F, Traza.ESTRATOS, 0xEAD6B4, 0, Brote.PIEDRA, 0xA8502C, 0xD89A60),
    SABANA(new int[] {0x5C3E1C, 0x9A6E30, 0xCF9F4E, 0xEFD08A}, .66F, Traza.RAYAS, 0x3A2614, 0, Brote.PASTO, 0xB89A48, 0x8A7436),
    JUNGLA(new int[] {0x22200F, 0x4E4A1E, 0x86782F, 0xB9A24C}, .66F, Traza.ROSETAS, 0x1E1A0C, 0, Brote.LIANA, 0x3F8A2C, 0x6FB43A),
    PANTANO(new int[] {0x1F2414, 0x3E4526, 0x66683A, 0x969256}, .70F, Traza.CALCETIN, 0x2A2618, 0, Brote.LIANA, 0x56702C, 0x3E5A2E),
    PLAYA(new int[] {0x8C7C60, 0xC2B08C, 0xE6D9B6, 0xFAF4E2}, .58F, Traza.CAPA, 0x7FA9B4, 0, Brote.CONCHA, 0xF2E2D2, 0xE8A28C),
    OCEANO(new int[] {0x14304A, 0x2C5E82, 0x6298B4, 0xC4E2E6}, .60F, Traza.CAPA, 0xE6F2EC, 0, Brote.CORAL, 0xE8705C, 0xF0B04A),
    RIO(new int[] {0x3C463E, 0x67756A, 0x98A596, 0xCBD2BE}, .48F, Traza.MOTAS, 0x5E7E86, 0, Brote.MUSGO, 0x6E8C48, 0x58783E),
    CEREZAL(new int[] {0x4A2C30, 0x8E6064, 0xD6A4A6, 0xFBE2E0}, .64F, Traza.CORTEZA, 0x4E3238, 0, Brote.FLOR, 0xF4A6BC, 0xFCD3DE),
    HONGAL(new int[] {0x3E3836, 0x6E6561, 0x9E9590, 0xCFC8C0}, .70F, Traza.MOTAS, 0xE8E0D4, 0, Brote.HONGO, 0xC23A30, 0xB98C66),
    FRONDOSA(new int[] {0x24341A, 0x46662C, 0x759444, 0xB2C272}, .68F, Traza.PARCHES, 0x8C6A3E, 0xF0A83C, Brote.MUSGO, 0x6C9A34, 0x4E7A2A),
    GOTEO(new int[] {0x3A2A22, 0x67503F, 0x927460, 0xBDA18A}, .70F, Traza.ESTRATOS, 0x4E3A2E, 0, Brote.PIEDRA, 0x86695A, 0xA88A76),
    PROFUNDA(new int[] {0x06121A, 0x0E2630, 0x1E424C, 0x4A7478}, .84F, Traza.MOTAS, 0x0A1A22, 0x2FC4CC, Brote.PIEDRA, 0x12323C, 0x1C4A52),
    YERMO(new int[] {0x1E0E0C, 0x42201C, 0x6E342C, 0xA05A48}, .80F, Traza.GRIETAS, 0x160A08, 0xFF7A24, Brote.BRASA, 0x3A1612, 0xFF9A34),
    CARMESI(new int[] {0x2A0A0E, 0x5C1620, 0x922A30, 0xC85A4E}, .80F, Traza.ROSETAS, 0x24070A, 0xFFB04A, Brote.HONGO, 0xA81C22, 0xE8862E),
    TORCIDO(new int[] {0x06201E, 0x0E4640, 0x1E7A6C, 0x66B89E}, .80F, Traza.RAYAS, 0x3A1E20, 0x4CF0D0, Brote.LIANA, 0x16A088, 0x0E6E62),
    ALMAS(new int[] {0x241C16, 0x46382E, 0x6E5C4C, 0xA39280}, .78F, Traza.GRIETAS, 0x17110D, 0x4ADCE8, Brote.BRASA, 0x3E3228, 0x6AE8F0),
    BASALTO(new int[] {0x18181B, 0x343438, 0x58585E, 0x8C8C90}, .82F, Traza.CORTEZA, 0x101012, 0xFF8A30, Brote.PIEDRA, 0x3A3A40, 0x58585E),
    FIN(new int[] {0x3A3A2A, 0x8E8E66, 0xD2D29A, 0xF6F6D2}, .80F, Traza.GRIETAS, 0x14121A, 0, Brote.PIEDRA, 0xDCDCA4, 0x1A1622),
    CREPUSCULO(new int[] {0x10201C, 0x26443A, 0x4A6E58, 0x92A886}, .68F, Traza.MOTAS, 0x1A2C38, 0xF4DC6A, Brote.MUSGO, 0x3E6E48, 0x2C5640),
    CIELO(new int[] {0x8C90A0, 0xC2C8D4, 0xEAEEF4, 0xFFFFFF}, .74F, Traza.CAPA, 0xF0CF7C, 0, Brote.PELO, 0xFFFFFF, 0xF4DE9C);

    /** Como se reparte el segundo tono. */ public enum Traza { PARCHES, MOTAS, ROSETAS, RAYAS, ESTRATOS, CORTEZA, CAPA, LOMO, CALCETIN, GRIETAS }
    /** Lo que le crece: con volumen, de a cuadraditos. */ public enum Brote { PASTO, FLOR, HOJA, HONGO, PELO, HIELO, PIEDRA, ESPINA, LIANA, MUSGO, CONCHA, CORAL, BRASA }

    public final int[] pelo; public final float manda; public final Traza traza; public final int otro, brilla; public final Brote brote; public final int a, b;
    Tierra(int[] pelo, float manda, Traza traza, int otro, int brilla, Brote brote, int a, int b) { this.pelo = pelo; this.manda = manda; this.traza = traza; this.otro = otro; this.brilla = brilla; this.brote = brote; this.a = a; this.b = b; }
    private static final Tierra[] SON = values(); public static Tierra de(int n) { return n < 0 || n >= SON.length ? PRADERA : SON[n]; }
    public static Tierra de(String n) { for (Tierra t : SON) if (t.name().equals(n)) return t; return null; }
    /** Lugares donde el pelo se pone largo y sale vapor al respirar. */ public boolean fria() { return this == NIEVE || this == TAIGA || this == MONTANA; }
    public boolean ardiente() { return this == YERMO || this == CARMESI || this == BASALTO; }
    public boolean seca() { return this == DESIERTO || this == ROJIZA || this == SABANA || this == PLAYA || ardiente(); }
}
