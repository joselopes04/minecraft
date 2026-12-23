package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;

/**
 * Itens simples: só mudam o nome (que dá também a textura) e, se se puderem colocar, o bloco.
 * Cada constante substitui uma subclasse de Item que era igual às outras (#118).
 */
public enum SimpleItemType {
    // Recursos (não se colocam no mundo)
    STICK("stick"),
    COAL("coal"),
    CHARCOAL("charcoal"),
    DIAMOND("diamond"),
    EMERALD("emerald"),
    IRON_INGOT("iron_ingot"),
    GOLD_INGOT("gold_ingot"),

    // Blocos que se colocam no mundo
    DIRT("dirt", VoxelPalette.DIRT_ID),
    SAND("sand", VoxelPalette.SAND_ID),
    GRAVEL("gravel", VoxelPalette.GRAVEL_ID),
    SNOW("snow", VoxelPalette.SNOW_ID),
    ICE("ice", VoxelPalette.ICE_ID),
    CACTUS("cactus", VoxelPalette.CACTUS_ID),
    CHEST("chest", VoxelPalette.CHEST_ID),
    CRAFTING_TABLE("crafting_table", VoxelPalette.CRAFTING_TABLE_ID),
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

    /** @return nome do item, usado também na textura e nas receitas (ex.: "iron_ingot") */
    public String itemName() {
        return itemName;
    }

    /** @return id do bloco que o item coloca, ou -1 se não se puder colocar */
    public byte blockId() {
        return blockId;
    }

    /**
     * @param item  item a testar (pode ser null)
     * @param types tipos aceites
     * @return true se item é um SimpleItem de um dos tipos indicados
     */
    public static boolean is(Item item, SimpleItemType... types) {
        if (!(item instanceof SimpleItem simple)) return false;
        for (SimpleItemType type : types) {
            if (simple.getType() == type) return true;
        }
        return false;
    }
}
