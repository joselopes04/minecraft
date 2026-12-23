package jogo.voxel;

import java.util.EnumSet;
import java.util.Set;

import static jogo.voxel.StonePart.BRICKS;
import static jogo.voxel.StonePart.POLISHED;
import static jogo.voxel.StonePart.RAW;

import jogo.config.BlockConfig;
import jogo.gameobject.item.ToolMaterial;
import jogo.gameobject.item.ToolType;

/**
 * Tipos de pedra. Cada pedra tem um índice FIXO (que define os ids dos blocos)
 * e a lista das variantes que tem.
 * Para acrescentar uma pedra: uma linha aqui (com o próximo índice livre, máx. 9) + as texturas
 * {@code Textures/Blocos/<nome>.png} de cada variante (ex. basalt.png, polished_basalt.png).
 */
public enum StoneType implements BlockFamily<StonePart> {
    /** Pedra normal: natural, polida e tijolos. */
    STONE(0, RAW, POLISHED, BRICKS),
    /** Granito: natural e polido. */
    GRANITE(1, RAW, POLISHED),
    /** Diorito: natural e polido. */
    DIORITE(2, RAW, POLISHED),
    /** Andesito: natural e polido. */
    ANDESITE(3, RAW, POLISHED),
    /** Deepslate (pedra funda): natural, polida e tijolos. */
    DEEPSLATE(4, RAW, POLISHED, BRICKS),
    /** Tufo: natural e tijolos. */
    TUFF(5, RAW, BRICKS),
    /** Calcite: só natural. */
    CALCITE(6, RAW);

    private final int index;
    private final Set<StonePart> parts;

    StoneType(int index, StonePart first, StonePart... rest) {
        this.index = index;
        this.parts = EnumSet.of(first, rest);
    }

    /**
     * Índice fixo (não depende da ordem das constantes no enum).
     *
     * @return o índice, que define os ids dos blocos
     */
    public int index() {
        return index;
    }

    /** Nome base, ex. GRANITE -> "granite". */
    @Override
    public String id() {
        return name().toLowerCase();
    }

    /**
     * RAW -> "granite", POLISHED -> "polished_granite", BRICKS -> "granite_bricks".
     * A pedra normal polida chama-se "smooth_stone".
     */
    @Override
    public String blockName(StonePart part) {
        return switch (part) {
            case RAW      -> id();
            case POLISHED -> "polished_" + id();
            case BRICKS   -> id() + "_bricks";
        };
    }

    @Override
    public byte blockId(StonePart part) {
        return VoxelPalette.stoneId(this, part);
    }

    /** Esta pedra tem esta variante? (ex. o granito não tem tijolos) */
    @Override
    public boolean hasPart(StonePart part) {
        return parts.contains(part);
    }

    @Override
    public boolean isMultiTexture(StonePart part) {
        return false;
    }

    @Override
    public boolean isOpaque(StonePart part) {
        return true;
    }

    /** O deepslate é mais duro do que as outras pedras. */
    @Override
    public int getHardness(StonePart part) {
        return this == DEEPSLATE ? BlockConfig.Mining.CLICKS_DEEPSLATE : BlockConfig.Mining.CLICKS_STONE;
    }

    @Override
    public ToolType getPreferredTool(StonePart part) { return ToolType.PICKAXE; }

    /** Qualquer picareta serve. */
    @Override
    public int getRequiredTier(StonePart part) { return ToolMaterial.WOOD.miningTier(); }
}
