package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;
import jogo.voxel.Wood;
import jogo.voxel.WoodPart;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.WoodItem;

public class LogBlockType extends VoxelBlockType implements WoodBlock {
    private final Wood wood;

    public LogBlockType(Wood wood) {
        super(wood.id() + "_log", true); // ex. birch_log_top.png e birch_log_side.png
        this.wood = wood;
    }

    @Override public Wood getWood() { return wood; }
    @Override public WoodPart getPart() { return WoodPart.LOG; }

    /** Ao partir um tronco, o jogador recebe o item de tronco desta madeira. */
    @Override
    public Item createDrop() {
        return new WoodItem(getWood(), getPart());
    }
}
