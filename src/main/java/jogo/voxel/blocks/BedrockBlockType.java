package jogo.voxel.blocks;

import jogo.voxel.VoxelBlockType;

/** Bedrock: bloco sólido que não pode ser partido por nenhuma ferramenta. */
public class BedrockBlockType extends VoxelBlockType {
    /** Cria o tipo de bloco "bedrock". */
    public BedrockBlockType() {
        super("bedrock"); // textura: Textures/Blocos/bedrock.png
    }

    @Override
    public boolean isBreakable() {
        return false;
    }
}
