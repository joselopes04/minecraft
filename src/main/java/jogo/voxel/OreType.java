package jogo.voxel;

import jogo.gameobject.item.SimpleItem;
import jogo.gameobject.item.SimpleItemType;
import java.util.concurrent.ThreadLocalRandom;

import jogo.config.BlockConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.ToolMaterial;
import jogo.gameobject.item.ToolType;

/**
 * Minérios e respetivos blocos de recurso.
 * Os ids seguem o mesmo esquema das pedras e madeiras:
 *   30 + index() -> minério (ex. 30 = coal_ore, 31 = iron_ore)
 *   35 + index() -> minério de deepslate (ex. 35 = deepslate_coal_ore, 36 = deepslate_iron_ore)
 *   40 + index() -> bloco de recurso (ex. 40 = coal_block, 41 = iron_block)
 * Como o deepslate começa no 35, só cabem 5 tipos de minério (index 0–4).
 */
public enum OreType implements BlockFamily<OrePart> {
    /** Carvão. */
    COAL(0),
    /** Ferro. */
    IRON(1),
    /** Ouro. */
    GOLD(2),
    /** Diamante. */
    DIAMOND(3),
    /** Esmeralda. */
    EMERALD(4);

    /** Mínimo de carvões que um minério de carvão dá, ao ser partido ou fundido. */
    public static final int COAL_DROP_MIN = 2;
    /** Máximo de carvões que um minério de carvão dá, ao ser partido ou fundido. */
    public static final int COAL_DROP_MAX = 8;

    private final int index;

    OreType(int index) { this.index = index; }

    /**
     * Índice fixo (não depende da ordem das constantes no enum).
     *
     * @return o índice, que define os ids dos blocos
     */
    public int index() { return index; }

    @Override
    public String id() { return name().toLowerCase(); }

    /** Ex. IRON + ORE -> "iron_ore", IRON + DEEPSLATE_ORE -> "deepslate_iron_ore", IRON + BLOCK -> "iron_block". */
    @Override
    public String blockName(OrePart part) {
        return switch (part) {
            case DEEPSLATE_ORE -> "deepslate_" + id() + "_ore";
            default            -> id() + "_" + part.suffix();
        };
    }

    @Override
    public byte blockId(OrePart part) { return VoxelPalette.oreId(this, part); }

    @Override
    public boolean hasPart(OrePart part) { return true; }

    @Override
    public boolean isMultiTexture(OrePart part) { return false; }

    @Override
    public boolean isOpaque(OrePart part) { return true; }

    /** O minério de carvão (normal ou deepslate) dá logo carvão; os restantes dão o próprio bloco. */
    @Override
    public Item createDrop(OrePart part) {
        if (this == COAL && part != OrePart.BLOCK) {
            return new SimpleItem(SimpleItemType.COAL, ThreadLocalRandom.current().nextInt(COAL_DROP_MIN, COAL_DROP_MAX + 1));
        }
        return BlockFamily.super.createDrop(part);
    }

    /** O carvão é tão duro como a pedra; os outros minérios são mais duros. */
    @Override
    public int getHardness(OrePart part) {
        return this == COAL ? BlockConfig.Mining.CLICKS_STONE : BlockConfig.Mining.CLICKS_ORE;
    }

    @Override
    public ToolType getPreferredTool(OrePart part) { return ToolType.PICKAXE; }

    /** Carvão: qualquer picareta. Ferro: pedra ou melhor. Ouro/diamante/esmeralda: ferro ou melhor. */
    @Override
    public int getRequiredTier(OrePart part) {
        return switch (this) {
            case COAL -> ToolMaterial.WOOD.miningTier();
            case IRON -> ToolMaterial.STONE.miningTier();
            default   -> ToolMaterial.IRON.miningTier();
        };
    }
}
