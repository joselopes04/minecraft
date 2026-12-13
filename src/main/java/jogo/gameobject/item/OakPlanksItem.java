package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class OakPlanksItem extends Item {
    public OakPlanksItem() { this(1); }
    public OakPlanksItem(int quantity) { super("oak_planks", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.planksId(WoodType.OAK); }

    @Override
    public Item copyWithQuantity(int quantity) { return new OakPlanksItem(quantity); }
}
