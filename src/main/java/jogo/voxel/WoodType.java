package jogo.voxel;

import jogo.config.BlockConfig;
import jogo.gameobject.item.ToolType;

/**
 * Tipos de madeira. Cada madeira tem um índice FIXO que define os ids dos seus blocos:
 *   log    = 50 + index
 *   planks = 60 + index
 *   leaves = 70 + index
 * Para acrescentar uma madeira: uma linha aqui (com o próximo índice livre, máx. 8) + as texturas.
 */
public enum WoodType implements BlockFamily<WoodPart> {
    /** Carvalho. */
    OAK(0),
    /** Bétula. */
    BIRCH(1),
    /** Abeto. */
    SPRUCE(2),
    /** Madeira da selva. */
    JUNGLE(3),
    /** Acácia. */
    ACACIA(4),
    /** Carvalho escuro. */
    DARK_OAK(5);

    private final int index;

    WoodType(int index) {
        this.index = index;
    }

    /**
     * Índice fixo (não depende da ordem das constantes no enum).
     *
     * @return o índice, que define os ids dos blocos
     */
    public int index() {
        return index;
    }

    /** Prefixo usado nos nomes dos blocos e das texturas, ex. DARK_OAK -> "dark_oak". */
    @Override
    public String id() {
        return name().toLowerCase();
    }

    /** Ex. BIRCH + PLANKS -> "birch_planks". */
    @Override
    public String blockName(WoodPart part) {
        return id() + "_" + part.suffix();
    }

    @Override
    public byte blockId(WoodPart part) {
        return VoxelPalette.woodId(this, part);
    }

    /** Todas as madeiras têm as três partes. */
    @Override
    public boolean hasPart(WoodPart part) {
        return true;
    }

    /** Só o tronco tem _top/_side. */
    @Override
    public boolean isMultiTexture(WoodPart part) {
        return part == WoodPart.LOG;
    }

    /** As folhas são transparentes. */
    @Override
    public boolean isOpaque(WoodPart part) {
        return part != WoodPart.LEAVES;
    }

    /** Tronco e tábuas são madeira; as folhas ficam com a dureza por omissão. */
    @Override
    public int getHardness(WoodPart part) {
        return part == WoodPart.LEAVES ? BlockConfig.Mining.CLICKS_OTHER : BlockConfig.Mining.CLICKS_WOOD;
    }

    @Override
    public ToolType getPreferredTool(WoodPart part) {
        return part == WoodPart.LEAVES ? null : ToolType.AXE;
    }
}
