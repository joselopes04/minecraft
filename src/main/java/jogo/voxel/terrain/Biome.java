package jogo.voxel.terrain;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

/**
 * Biomas do mundo. Cada um tem um "centro" no espaço (temperatura, humidade),
 * um relevo próprio (altura média e amplitude), os blocos da superfície
 * e a árvore que nasce nele (com a respetiva densidade).
 */
public enum Biome {

    /** Planície de relva com carvalhos espalhados. */
    PLAINS(0.1,0.05,72,15,VoxelPalette.GRASS_ID,VoxelPalette.DIRT_ID, WoodType.OAK, 0.08),
    /** Deserto de areia; sem árvores: cactos. */
    DESERT(0.5, -0.4,70,10,VoxelPalette.SAND_ID,VoxelPalette.SAND_ID, null, 0.1),
    /** Montanhas altas com abetos. */
    MOUNTAINS(-0.1, -0.3,150,90,VoxelPalette.GRASS_ID,VoxelPalette.DIRT_ID, WoodType.SPRUCE, 0.15),
    /** Terreno nevado com abetos. */
    SNOW(-0.5,0.2,76,30,VoxelPalette.SNOW_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.SPRUCE, 0.35),
    /** Floresta de bétulas em colinas suaves. */
    FOREST(-0.1,0.5,73,18,VoxelPalette.FOREST_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.BIRCH, 0.7),
    /** Savana quente e plana, com acácias. */
    SAVANNA(0.3, -0.05,71,8,VoxelPalette.SAVANNA_GRASS_ID, VoxelPalette.DIRT_ID, WoodType.ACACIA, 0.15),
    /** Selva quente, húmida e acidentada. */
    JUNGLE(0.5,0.5,74,22,VoxelPalette.JUNGLE_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.JUNGLE, 0.8),
    /** Pântano rente ao nível do mar (poças), com carvalhos escuros. */
    SWAMP(0.25, 0.6,65,3,VoxelPalette.SWAMP_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.DARK_OAK, 0.3);

    /** Centro do bioma no eixo da temperatura. */
    public final double temperature;
    /** Centro do bioma no eixo da humidade. */
    public final double humidity;
    /** Altura média do terreno neste bioma. */
    public final int medianHeight;
    /** Variação máxima (+-) da altura em relação à média. */
    public final int amplitude;
    /** Bloco da superfície (depth 0). */
    public final byte surfaceBlock;
    /** Blocos logo abaixo da superfície (depth 1..4). */
    public final byte subsurfaceBlock;
    /** Árvore do bioma (null = cactos). */
    public final WoodType tree;
    /** Probabilidade de cada célula de árvores ter uma árvore. */
    public final double treeDensity;

    Biome(double temperature, double humidity, int medianHeight, int amplitude, byte surfaceBlock, byte subsurfaceBlock,
          WoodType tree, double treeDensity) {
        this.temperature = temperature;
        this.humidity = humidity;
        this.medianHeight = medianHeight;
        this.amplitude = amplitude;
        this.surfaceBlock = surfaceBlock;
        this.subsurfaceBlock = subsurfaceBlock;
        this.tree = tree;
        this.treeDensity = treeDensity;
    }
}
