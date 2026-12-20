package jogo.voxel.blocks;
import jogo.gameobject.item.EmeraldOreItem;
import jogo.gameobject.item.Item;
import jogo.voxel.VoxelBlockType;

public class EmeraldOreBlockType extends VoxelBlockType {
    public EmeraldOreBlockType() {
        super("emerald_ore");
    }

    /** Ao partir bloco de minério de esmeralda, o jogador recebe um item de minério de esmeralda. */
    @Override
    public Item createDrop() {
        return new EmeraldOreItem();
    }
    
}
