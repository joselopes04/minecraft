package jogo.voxel;

import java.util.EnumSet;
import java.util.Set;

import static jogo.voxel.StonePart.BRICKS;
import static jogo.voxel.StonePart.POLISHED;
import static jogo.voxel.StonePart.RAW;

/**
 * Tipos de pedra. Cada pedra tem um índice FIXO (que define os ids dos blocos)
 * e a lista das variantes que tem.
 * Para acrescentar uma pedra: uma linha aqui (com o próximo índice livre, máx. 9) + as texturas
 * Textures/Blocos/<nome>.png de cada variante (ex. basalt.png, polished_basalt.png).
 */
public enum StoneType implements Stone {
    STONE(0, RAW, POLISHED, BRICKS),
    GRANITE(1, RAW, POLISHED),
    DIORITE(2, RAW, POLISHED),
    ANDESITE(3, RAW, POLISHED),
    DEEPSLATE(4, RAW, POLISHED, BRICKS),
    TUFF(5, RAW, BRICKS),
    CALCITE(6, RAW);

    private final int index;
    private final Set<StonePart> parts;

    StoneType(int index, StonePart first, StonePart... rest) {
        this.index = index;
        this.parts = EnumSet.of(first, rest);
    }

    /** Índice fixo (não depende da ordem das constantes no enum). */
    @Override
    public int index() {
        return index;
    }

    /** Nome base, ex. GRANITE -> "granite". */
    @Override
    public String id() {
        return name().toLowerCase();
    }

    @Override
    public boolean hasPart(StonePart part) {
        return parts.contains(part);
    }

    /** Igual ao da interface, exceto a pedra normal polida, que se chama "smooth_stone". */
    @Override
    public String blockName(StonePart part) {
        if (this == STONE && part == POLISHED) return "smooth_stone";
        return Stone.super.blockName(part);
    }
}
