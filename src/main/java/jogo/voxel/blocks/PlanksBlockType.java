package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.voxel.Wood;
import jogo.voxel.WoodPart;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.WoodItem;

public class PlanksBlockType extends VoxelBlockType implements WoodBlock {
    private final Wood wood;

    public PlanksBlockType(Wood wood) {
        super(wood.id() + "_planks"); // ex. birch_planks.png
        this.wood = wood;
    }

    @Override public Wood getWood() { return wood; }
    @Override public WoodPart getPart() { return WoodPart.PLANKS; }

    /** Ao partir tábuas, o jogador recebe o item de tábuas desta madeira. */
    @Override
    public Item createDrop() {
        return new WoodItem(getWood(), getPart());
    }
}
