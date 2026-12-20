package jogo.voxel.blocks;
import jogo.gameobject.item.IronOreItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;

public class IronOreBlockType extends VoxelBlockType {
    public IronOreBlockType() {
        super("iron_ore");
    }

    /** Ao partir bloco de minério de ferro, o jogador recebe um item de minério de ferro. */
    @Override
    public Item createDrop() {
        return new IronOreItem();
    }
    
}
