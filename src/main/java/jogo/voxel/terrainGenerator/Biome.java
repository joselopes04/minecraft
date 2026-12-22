package jogo.voxel.terrainGenerator;

import jogo.voxel.VoxelPalette;
import jogo.voxel.WoodType;

// Biomas do mundo. Cada um tem um "centro" no espaço (temperatura, humidade),
// um relevo próprio (altura média e amplitude), os blocos da superfície
// e a árvore que nasce nele (com a respetiva densidade).
public enum Biome {

    PLAINS(0.1,0.05,72,15,VoxelPalette.GRASS_ID,VoxelPalette.DIRT_ID, WoodType.OAK, 0.08),
    DESERT(0.5, -0.4,70,10,VoxelPalette.SAND_ID,VoxelPalette.SAND_ID, null, 0.1),           // sem árvores: cactos
    MOUNTAINS(-0.1, -0.3,150,90,VoxelPalette.GRASS_ID,VoxelPalette.DIRT_ID, WoodType.SPRUCE, 0.15),
    SNOW(-0.5,0.2,76,30,VoxelPalette.SNOW_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.SPRUCE, 0.35),
    FOREST(-0.1,0.5,73,18,VoxelPalette.FOREST_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.BIRCH, 0.7),  // colinas suaves
    SAVANNA(0.3, -0.05,71,8,VoxelPalette.SAVANNA_GRASS_ID, VoxelPalette.DIRT_ID, WoodType.ACACIA, 0.15),  // quente e plana
    JUNGLE(0.5,0.5,74,22,VoxelPalette.JUNGLE_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.JUNGLE, 0.8),  // quente, húmida e acidentada
    SWAMP(0.25, 0.6,65,3,VoxelPalette.SWAMP_GRASS_ID,VoxelPalette.DIRT_ID, WoodType.DARK_OAK, 0.3);  // rente ao nível do mar (poças)

    public final double temperature;   // centro do bioma no eixo da temperatura
    public final double humidity;      // centro do bioma no eixo da humidade
    public final int medianHeight;     // altura média do terreno neste bioma
    public final int amplitude;        // variação máxima (+-) da altura em relação à média
    public final byte surfaceBlock;    // bloco da superfície (depth 0)
    public final byte subsurfaceBlock; // blocos logo abaixo da superfície (depth 1..4)
    public final WoodType tree;        // árvore do bioma (null = cactos)
    public final double treeDensity;   // probabilidade de cada célula de árvores ter uma árvore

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
