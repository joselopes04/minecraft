package jogo.inventory;

import java.util.Arrays;

import jogo.gameobject.item.Item;

/**
 * Contentor genérico de itens (inventário, baú, fornalha, etc.).
 */
public class Container implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    private final String title;
    private final Item[] slots;

    public Container(String title, int size) {
        this.title = title != null ? title : "Inventário";
        this.slots = new Item[Math.max(1, size)];
    }

    public String getTitle() {
        return title;
    }

    public int getSize() {
        return slots.length;
    }

    public Item getItem(int slot) {
        if (slot < 0 || slot >= slots.length) return null;
        return slots[slot];
    }

    public void setItem(int slot, Item item) {
        if (slot >= 0 && slot < slots.length) {
            slots[slot] = item;
        }
    }

    // Tenta empilhar em slots já existentes antes de procurar um slot vazio
    public boolean addItem(Item item) {
        return addItem(item, slots.length);
    }

    // Igual ao addItem, mas só procura até slotLimit
    public boolean addItem(Item item, int slotLimit) {
        if (item == null || item.getQuantity() <= 0) return false;
        int limit = Math.min(Math.max(0, slotLimit), slots.length);

        // 1ª passagem: empilhar em slots existentes do mesmo tipo
        for (int i = 0; i < limit; i++) {
            Item existing = slots[i];
            if (existing != null && existing.canStackWith(item)) {
                int space = existing.getMaxStackSize() - existing.getQuantity();
                if (space > 0) {
                    int toMove = Math.min(space, item.getQuantity());
                    existing.addQuantity(toMove);
                    item.addQuantity(-toMove);
                    if (item.getQuantity() <= 0) {
                        return true;
                    }
                }
            }
        }

        // 2ª passagem: colocar o restante em slots vazios
        for (int i = 0; i < limit; i++) {
            if (slots[i] == null) {
                if (item.getQuantity() <= item.getMaxStackSize()) {
                    slots[i] = item;
                    return true;
                } else {
                    Item split = item.copyWithQuantity(item.getMaxStackSize());
                    slots[i] = split;
                    item.addQuantity(-item.getMaxStackSize());
                }
            }
        }

        return item.getQuantity() <= 0;
    }


    /**
     * Esvazia todos os slots do contentor.
     */
    public void clear() {
        Arrays.fill(slots, null);
    }
}
