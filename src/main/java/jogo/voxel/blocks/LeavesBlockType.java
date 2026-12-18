package jogo.voxel.blocks;

import jogo.voxel.Wood;
import jogo.voxel.WoodPart;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.WoodItem;

public class LeavesBlockType extends CutoutBlockType implements WoodBlock {
    private final Wood wood;

    public LeavesBlockType(Wood wood) {
        super(wood.id() + "_leaves", false); // ex. birch_leaves.png (fundo transparente)
        this.wood = wood;
    }

    @Override public Wood getWood() { return wood; }
    @Override public WoodPart getPart() { return WoodPart.LEAVES; }

    /** Ao partir folhas, o jogador recebe o item de folhas desta madeira. */
    @Override
    public Item createDrop() {
        return new WoodItem(getWood(), getPart());
    }
}
