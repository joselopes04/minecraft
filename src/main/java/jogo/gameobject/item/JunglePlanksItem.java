package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class JunglePlanksItem extends Item {
    public JunglePlanksItem() { this(1); }
    public JunglePlanksItem(int quantity) { super("jungle_planks", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.planksId(WoodType.JUNGLE); }

    @Override
    public Item copyWithQuantity(int quantity) { return new JunglePlanksItem(quantity); }
}
