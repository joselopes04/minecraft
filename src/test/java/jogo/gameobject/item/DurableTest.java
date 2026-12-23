package jogo.gameobject.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Ferramentas e armaduras partilham a interface Durable (usada pela HUD para a barra de desgaste). */
class DurableTest {

    @Test
    void ferramentaEArmaduraSaoDurable() {
        Item tool = new ToolItem(ToolMaterial.WOOD, ToolType.PICKAXE);
        Item armor = new ArmorItem(ArmorMaterial.IRON, ArmorType.HELMET);
        assertTrue(tool instanceof Durable);
        assertTrue(armor instanceof Durable);
        assertFalse(new SimpleItem(SimpleItemType.COAL, 1) instanceof Durable);
    }

    @Test
    void comecaCheiaEGastaAteMeio() {
        Durable tool = new ToolItem(ToolMaterial.WOOD, ToolType.PICKAXE);
        assertEquals(1f, tool.getDurabilityRatio(), 1e-6f);
        assertEquals(tool.getMaxDurability(), tool.getDurability());

        Durable armor = new ArmorItem(ArmorMaterial.IRON, ArmorType.HELMET);
        assertEquals(1f, armor.getDurabilityRatio(), 1e-6f);
        assertFalse(armor.consumeDurability(1));
        assertTrue(armor.getDurabilityRatio() < 1f);
    }

    @Test
    void partirDevolveTrue() {
        Durable tool = new ToolItem(ToolMaterial.WOOD, ToolType.PICKAXE);
        assertTrue(tool.consumeDurability(tool.getMaxDurability()));
        assertEquals(0, tool.getDurability());
    }
}
