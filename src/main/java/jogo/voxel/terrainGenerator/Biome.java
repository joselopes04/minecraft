package jogo.voxel.terrainGenerator;

import jogo.voxel.VoxelPalette;

// Biomas do mundo. Cada um tem um "centro" no espaço (temperatura, humidade),
// um relevo próprio (altura média e amplitude) e os blocos da superfície.
public enum Biome {

    //        temp   humid  altura ampl  superfície                     subsuperfície
    PLAINS   ( 0.1,  0.05,  72,   15,   VoxelPalette.GRASS_ID,         VoxelPalette.DIRT_ID),
    DESERT   ( 0.5, -0.4,   70,   10,   VoxelPalette.SAND_ID,          VoxelPalette.SAND_ID),
    MOUNTAINS(-0.1, -0.3,   90,   60,   VoxelPalette.GRASS_ID,         VoxelPalette.DIRT_ID),
    SNOW     (-0.5,  0.2,   76,   30,   VoxelPalette.SNOW_GRASS_ID,    VoxelPalette.DIRT_ID),
    FOREST   (-0.1,  0.5,   73,   18,   VoxelPalette.FOREST_GRASS_ID,  VoxelPalette.DIRT_ID),  // colinas suaves
    SAVANNA  ( 0.3, -0.05,  71,    8,   VoxelPalette.SAVANNA_GRASS_ID, VoxelPalette.DIRT_ID),  // quente e plana
    JUNGLE   ( 0.5,  0.5,   74,   22,   VoxelPalette.JUNGLE_GRASS_ID,  VoxelPalette.DIRT_ID),  // quente, húmida e acidentada
    SWAMP    ( 0.25, 0.6,   65,    3,   VoxelPalette.SWAMP_GRASS_ID,   VoxelPalette.DIRT_ID);  // rente ao nível do mar (poças)
    
    public final double temperature;   // centro do bioma no eixo da temperatura
    public final double humidity;      // centro do bioma no eixo da humidade
    public final int medianHeight;     // altura média do terreno neste bioma
    public final int amplitude;        // variação máxima (+-) da altura em relação à média
    public final byte surfaceBlock;    // bloco da superfície (depth 0)
    public final byte subsurfaceBlock; // blocos logo abaixo da superfície (depth 1..4)

    Biome(double temperature, double humidity, int medianHeight, int amplitude, byte surfaceBlock, byte subsurfaceBlock) {
        this.temperature = temperature;
        this.humidity = humidity;
        this.medianHeight = medianHeight;
        this.amplitude = amplitude;
        this.surfaceBlock = surfaceBlock;
        this.subsurfaceBlock = subsurfaceBlock;
    }
}
