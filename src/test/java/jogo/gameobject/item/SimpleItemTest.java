package jogo.gameobject.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jogo.voxel.VoxelPalette;
import org.junit.jupiter.api.Test;

/** Itens simples num só SimpleItem com o tipo (#118). */
class SimpleItemTest {

    @Test
    void nomeETexturaVemDoTipo() {
        Item item = new SimpleItem(SimpleItemType.IRON_INGOT);
        assertEquals("iron_ingot", item.getName());
        assertEquals("Textures/Items/iron_ingot.png", item.getTexturePath());
    }

    @Test
    void soOsBlocosSeColocam() {
        assertEquals(VoxelPalette.DIRT_ID, new SimpleItem(SimpleItemType.DIRT).getBlockId());
        assertEquals(VoxelPalette.FURNACE_ID, new SimpleItem(SimpleItemType.FURNACE).getBlockId());
        assertEquals(-1, new SimpleItem(SimpleItemType.STICK).getBlockId());
    }

    @Test
    void empilhaSoComOMesmoTipo() {
        Item coal = new SimpleItem(SimpleItemType.COAL, 3);
        assertTrue(coal.canStackWith(new SimpleItem(SimpleItemType.COAL)));
        assertFalse(coal.canStackWith(new SimpleItem(SimpleItemType.CHARCOAL)));
    }

    @Test
    void copiaMantemOTipo() {
        Item copy = new SimpleItem(SimpleItemType.SAND, 10).copyWithQuantity(4);
        assertTrue(SimpleItemType.isAnyOf(copy, SimpleItemType.SAND));
        assertEquals(4, copy.getQuantity());
    }

    @Test
    void isAceitaVariosTiposENull() {
        Item charcoal = new SimpleItem(SimpleItemType.CHARCOAL);
        assertTrue(SimpleItemType.isAnyOf(charcoal, SimpleItemType.COAL, SimpleItemType.CHARCOAL));
        assertFalse(SimpleItemType.isAnyOf(null, SimpleItemType.COAL));
    }
}
