package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/**
 * Itens simples: só mudam o nome (que dá também a textura) e, se se puderem colocar, o bloco.
 * Cada constante substitui uma subclasse de Item que era igual às outras (#118).
 */
public enum SimpleItemType {
    // Recursos (não se colocam no mundo)
    /** Pau (cabo das ferramentas). */
    STICK("stick"),
    /** Carvão (combustível). */
    COAL("coal"),
    /** Carvão vegetal, de fundir troncos (combustível). */
    CHARCOAL("charcoal"),
    /** Diamante. */
    DIAMOND("diamond"),
    /** Esmeralda. */
    EMERALD("emerald"),
    /** Lingote de ferro. */
    IRON_INGOT("iron_ingot"),
    /** Lingote de ouro. */
    GOLD_INGOT("gold_ingot"),

    // Blocos que se colocam no mundo
    /** Bloco de terra. */
    DIRT("dirt", VoxelPalette.DIRT_ID),
    /** Bloco de areia. */
    SAND("sand", VoxelPalette.SAND_ID),
    /** Bloco de gravilha. */
    GRAVEL("gravel", VoxelPalette.GRAVEL_ID),
    /** Bloco de neve. */
    SNOW("snow", VoxelPalette.SNOW_ID),
    /** Bloco de gelo. */
    ICE("ice", VoxelPalette.ICE_ID),
    /** Cato. */
    CACTUS("cactus", VoxelPalette.CACTUS_ID),
    /** Baú. */
    CHEST("chest", VoxelPalette.CHEST_ID),
    /** Mesa de crafting. */
    CRAFTING_TABLE("crafting_table", VoxelPalette.CRAFTING_TABLE_ID),
    /** Fornalha. */
    FURNACE("furnace", VoxelPalette.FURNACE_ID);

    private final String itemName;
    private final byte blockId;

    SimpleItemType(String itemName) {
        this(itemName, (byte) -1);
    }

    SimpleItemType(String itemName, byte blockId) {
        this.itemName = itemName;
        this.blockId = blockId;
    }

    /**
     * Nome do item, usado também na textura e nas receitas.
     *
     * @return o nome (ex.: "iron_ingot")
     */
    public String itemName() {
        return itemName;
    }

    /**
     * Id do bloco que o item coloca.
     *
     * @return o id do bloco, ou -1 se não se puder colocar
     */
    public byte blockId() {
        return blockId;
    }

    /**
     * Verifica se um item é um SimpleItem de um dos tipos indicados.
     *
     * @param item  item a testar (pode ser null)
     * @param types tipos aceites
     * @return true se item é um SimpleItem de um dos tipos indicados
     */
    public static boolean isAnyOf(Item item, SimpleItemType... types) {
        if (!(item instanceof SimpleItem simple)) return false;
        for (SimpleItemType type : types) {
            if (simple.getType() == type) return true;
        }
        return false;
    }
}
