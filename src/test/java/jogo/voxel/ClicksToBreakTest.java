package jogo.voxel;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import jogo.config.BlockConfig;
import jogo.gameobject.item.ToolItem;
import jogo.gameobject.item.ToolMaterial;
import jogo.gameobject.item.ToolType;
import jogo.voxel.blocks.BedrockBlockType;
import jogo.voxel.blocks.DirtBlockType;
import jogo.voxel.blocks.FamilyBlockType;

/** Testa VoxelBlockType.clicksToBreak sem arrancar o jME (nenhum caso carrega materiais). */
class ClicksToBreakTest {

    private static ToolItem tool(ToolMaterial material, ToolType type) {
        return new ToolItem(material, type);
    }

    @Test
    void bedrockNaoParteNemComDiamante() {
        assertEquals(VoxelBlockType.CANNOT_BREAK,
                new BedrockBlockType().clicksToBreak(tool(ToolMaterial.DIAMOND, ToolType.PICKAXE)));
    }

    @Test
    void espadaNaoParteBlocos() {
        VoxelBlockType stone = new FamilyBlockType<>(StoneType.STONE, StonePart.RAW);
        assertEquals(VoxelBlockType.CANNOT_BREAK, stone.clicksToBreak(tool(ToolMaterial.DIAMOND, ToolType.SWORD)));
    }

    @Test
    void minerioDeOuroExigePicaretaDeFerro() {
        VoxelBlockType goldOre = new FamilyBlockType<>(OreType.GOLD, OrePart.ORE);
        assertEquals(VoxelBlockType.CANNOT_BREAK, goldOre.clicksToBreak(tool(ToolMaterial.STONE, ToolType.PICKAXE)));
        assertEquals(VoxelBlockType.CANNOT_BREAK, goldOre.clicksToBreak(null));

        int expected = (int) Math.ceil(BlockConfig.Mining.CLICKS_ORE / ToolMaterial.IRON.miningSpeed());
        assertEquals(expected, goldOre.clicksToBreak(tool(ToolMaterial.IRON, ToolType.PICKAXE)));
    }

    @Test
    void terraComPaDeFerroEMaisRapida() {
        VoxelBlockType dirt = new DirtBlockType();
        int expected = (int) Math.ceil(BlockConfig.Mining.CLICKS_SOFT / ToolMaterial.IRON.miningSpeed()); // 3 / 2 -> 2
        assertEquals(expected, dirt.clicksToBreak(tool(ToolMaterial.IRON, ToolType.SHOVEL)));
    }

    @Test
    void terraAMaoUsaADurezaNormal() {
        assertEquals(BlockConfig.Mining.CLICKS_SOFT, new DirtBlockType().clicksToBreak(null));
    }

    @Test
    void folhasNaoTemFerramentaPreferida() {
        VoxelBlockType leaves = new FamilyBlockType<>(WoodType.OAK, WoodPart.LEAVES);
        assertEquals(BlockConfig.Mining.CLICKS_OTHER, leaves.clicksToBreak(tool(ToolMaterial.IRON, ToolType.AXE)));
    }

    @Test
    void todosOsBlocosRegistadosSaoValidos() {
        // register() recusa blocos com tier exigido mas sem ferramenta preferida
        assertDoesNotThrow(VoxelPalette::defaultPalette);
    }
}
