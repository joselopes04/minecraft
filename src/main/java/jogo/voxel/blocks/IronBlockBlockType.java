package jogo.voxel.blocks;
import jogo.gameobject.item.IronBlockItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;

public class IronBlockBlockType extends VoxelBlockType {
    public IronBlockBlockType() {
        super("iron_block");
    }

    /** Ao partir bloco de ferro, o jogador recebe um item de bloco de ferro. */
    @Override
    public Item createDrop() {
        return new IronBlockItem();
    }
    
}
