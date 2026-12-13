package jogo.gameobject.item;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

public class AcaciaPlanksItem extends Item {
    public AcaciaPlanksItem() { this(1); }
    public AcaciaPlanksItem(int quantity) { super("acacia_planks", DEFAULT_MAX_STACK, quantity); }

    @Override
    public byte getBlockId() { return VoxelPalette.planksId(WoodType.ACACIA); }

    @Override
    public Item copyWithQuantity(int quantity) { return new AcaciaPlanksItem(quantity); }
}
