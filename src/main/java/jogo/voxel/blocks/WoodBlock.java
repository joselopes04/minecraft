package jogo.voxel.blocks;

import jogo.voxel.Wood;
import jogo.voxel.WoodPart;

/** Implementada pelos blocos de madeira, para saber de que madeira e parte são (ex. que item dão ao partir). */
public interface WoodBlock {
    Wood getWood();
    WoodPart getPart();
}
