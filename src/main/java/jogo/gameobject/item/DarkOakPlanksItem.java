package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class DarkOakPlanksItem extends Item {
    public DarkOakPlanksItem() { this(1); }
    public DarkOakPlanksItem(int quantity) { super("dark_oak_planks", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.planksId(WoodType.DARK_OAK); }

    @Override
    public Item copyWithQuantity(int quantity) { return new DarkOakPlanksItem(quantity); }
}
