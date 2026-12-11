package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class SprucePlanksItem extends Item {
    public SprucePlanksItem() { this(1); }
    public SprucePlanksItem(int quantity) { super("spruce_planks", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.planksId(WoodType.SPRUCE); }

    @Override
    public Item copyWithQuantity(int quantity) { return new SprucePlanksItem(quantity); }
}
