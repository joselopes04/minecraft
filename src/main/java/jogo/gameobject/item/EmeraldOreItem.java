package jogo.gameobject.item;

public class EmeraldOreItem extends Item {
    public EmeraldOreItem() { this(1); }

    public EmeraldOreItem(int quantity) {
        super("emerald_ore", DEFAULT_MAX_STACK, quantity);
    }

    @Override
    public byte getBlockId() { return jogo.voxel.VoxelPalette.EMERALD_ORE_ID; }

    @Override
    public Item copyWithQuantity(int quantity) { return new EmeraldOreItem(quantity); }
    
}
