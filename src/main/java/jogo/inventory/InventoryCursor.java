package jogo.inventory;

import static jogo.inventory.PlayerInventoryLayout.ARMOR_SLOT_START;
import static jogo.inventory.PlayerInventoryLayout.BOOTS_SLOT;
import static jogo.inventory.PlayerInventoryLayout.CHESTPLATE_SLOT;
import static jogo.inventory.PlayerInventoryLayout.CRAFT_RESULT_SLOT;
import static jogo.inventory.PlayerInventoryLayout.HELMET_SLOT;
import static jogo.inventory.PlayerInventoryLayout.LEGGINGS_SLOT;

import java.util.function.Function;
import java.util.function.Predicate;

import jogo.gameobject.item.ArmorItem;
import jogo.gameobject.item.ArmorType;
import jogo.gameobject.item.CraftingManager;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SmeltingManager;
import jogo.voxel.blocks.CraftingTableBlockType;
import jogo.voxel.blocks.FurnaceBlockType;

/**
 * O item "agarrado" pelo rato numa janela de contentor e as regras dos cliques nos slots
 * (pegar, pousar, dividir, empilhar e trocar, ao estilo Minecraft). Não conhece o jME:
 * o HUD só descobre em que slot se clicou e depois redesenha.
 */
public class InventoryCursor {

    private Item cursorItem;

    /** Cria um cursor sem nenhum item na mão. */
    public InventoryCursor() {}

    /**
     * Devolve o item agarrado pelo rato.
     *
     * @return o item na mão, ou null
     */
    public Item getCursorItem() {
        return cursorItem;
    }

    /**
     * Diz se o cursor está vazio.
     *
     * @return true se não há nenhum item na mão
     */
    public boolean isEmpty() {
        return cursorItem == null;
    }

    /**
     * Clique num slot com uma janela aberta.
     *
     * @param open   o contentor aberto (os seus slots de resultado, armadura e combustível têm regras próprias)
     * @param target o contentor do slot clicado (o aberto, o inventário por baixo ou a hotbar)
     * @param slot   o índice do slot em target
     * @param left   true para o botão esquerdo, false para o direito
     */
    public void click(Container open, Container target, int slot, boolean left) {
        if (target == open && handleSpecialSlot(open, slot)) {
            return;
        }
        if (left) {
            leftClick(target, slot);
        } else {
            rightClick(target, slot);
        }
        updateCraftingResult(open);
    }

    /**
     * Ao fechar a janela, devolve o item na mão ao inventário ou, se não couber, ao contentor
     * que estava aberto (nunca para o slot de resultado da mesa ou da fornalha).
     *
     * @param collect  guarda o item no inventário do jogador; true se coube todo
     * @param previous o contentor que estava aberto, ou null
     * @return true se o item foi todo guardado (a mão fica vazia)
     */
    public boolean putBack(Predicate<Item> collect, Container previous) {
        if (cursorItem == null) return true;
        boolean collectedAll = collect.test(cursorItem);
        if (!collectedAll && previous != null && previous.getKind() != ContainerKind.INVENTORY) {
            collectedAll = switch (previous.getKind()) {
                case CRAFTING_TABLE -> previous.addItem(cursorItem, CraftingTableBlockType.RESULT_SLOT);
                case FURNACE -> previous.addItem(cursorItem, FurnaceBlockType.RESULT_SLOT);
                default -> previous.addItem(cursorItem);
            };
        }
        if (collectedAll) {
            cursorItem = null;
        }
        return collectedAll;
    }

    /**
     * Slots do contentor aberto com regras próprias: os resultados de crafting e da
     * fornalha (só se tiram, não se põem itens lá), a armadura (só a peça certa) e o
     * combustível (só combustíveis).
     * @return true se o clique já foi tratado ou foi recusado
     */
    private boolean handleSpecialSlot(Container open, int slot) {
        Item slotItem = open.getItem(slot);
        switch (open.getKind()) {
            case CRAFTING_TABLE -> {
                if (slot == CraftingTableBlockType.RESULT_SLOT) {
                    takeCraftingResult(open, slotItem, slot, CraftingManager::craft, CraftingManager::findMatch);
                    return true;
                }
            }
            case INVENTORY -> {
                if (slot == CRAFT_RESULT_SLOT) {
                    takeCraftingResult(open, slotItem, slot,
                            CraftingManager::craftFromInventory, CraftingManager::findInventoryMatch);
                    return true;
                }
                return isArmorSlotRejected(slot);
            }
            case FURNACE -> {
                if (slot == FurnaceBlockType.RESULT_SLOT) {
                    takeFurnaceResult(open, slotItem);
                    return true;
                }
                return slot == FurnaceBlockType.FUEL_SLOT && cursorItem != null && !SmeltingManager.isFuel(cursorItem);
            }
            default -> {
            }
        }
        return false;
    }

    /**
     * Clique no slot de resultado de uma grelha de crafting (mesa ou inventário pessoal):
     * fabrica o item para a mão, ou junta-o ao que já está na mão se for do mesmo tipo e couber.
     * @param craft     consome os ingredientes e devolve o item fabricado
     * @param findMatch calcula o próximo resultado com o que sobrou na grelha
     */
    private void takeCraftingResult(Container grid, Item slotItem, int resultSlot,
            Function<Container, Item> craft, Function<Container, Item> findMatch) {
        if (slotItem == null) return;
        if (cursorItem == null) {
            cursorItem = craft.apply(grid);
        } else if (cursorItem.canStackWith(slotItem)
                && cursorItem.getQuantity() + slotItem.getQuantity() <= cursorItem.getMaxStackSize()) {
            Item crafted = craft.apply(grid);
            if (crafted != null) {
                cursorItem.addQuantity(crafted.getQuantity());
            }
        }
        // Recalcula o próximo resultado caso ainda sobrem ingredientes na grelha
        grid.setItem(resultSlot, findMatch.apply(grid));
    }

    /** Tira o resultado da fornalha para a mão, ou junta-o ao que já está na mão até ao limite da pilha. */
    private void takeFurnaceResult(Container furnace, Item slotItem) {
        if (slotItem == null) return;
        if (cursorItem == null) {
            cursorItem = slotItem;
            furnace.setItem(FurnaceBlockType.RESULT_SLOT, null);
        } else if (cursorItem.canStackWith(slotItem)) {
            int space = cursorItem.getMaxStackSize() - cursorItem.getQuantity();
            int toMove = Math.min(space, slotItem.getQuantity());
            if (toMove > 0) {
                cursorItem.addQuantity(toMove);
                slotItem.addQuantity(-toMove);
                if (slotItem.getQuantity() <= 0) {
                    furnace.setItem(FurnaceBlockType.RESULT_SLOT, null);
                }
            }
        }
    }

    /** Nos slots de armadura só se pode pousar a peça correspondente. */
    private boolean isArmorSlotRejected(int slot) {
        boolean isArmorSlot = slot >= ARMOR_SLOT_START && slot <= BOOTS_SLOT;
        return isArmorSlot && cursorItem != null
                && !(cursorItem instanceof ArmorItem armor && isMatchingArmorSlot(armor, slot));
    }

    private static boolean isMatchingArmorSlot(ArmorItem armor, int slot) {
        return switch (slot) {
            case HELMET_SLOT -> armor.getType() == ArmorType.HELMET;
            case CHESTPLATE_SLOT -> armor.getType() == ArmorType.CHESTPLATE;
            case LEGGINGS_SLOT -> armor.getType() == ArmorType.LEGGINGS;
            case BOOTS_SLOT -> armor.getType() == ArmorType.BOOTS;
            default -> false;
        };
    }

    /** Botão esquerdo: pega na pilha, pousa-a, junta-a à do slot ou troca as duas. */
    private void leftClick(Container target, int slot) {
        Item slotItem = target.getItem(slot);
        if (cursorItem == null) {
            if (slotItem != null) { // Pegar na pilha inteira do slot
                cursorItem = slotItem;
                target.setItem(slot, null);
            }
        } else if (slotItem == null) { // Colocar a pilha agarrada no slot vazio
            target.setItem(slot, cursorItem);
            cursorItem = null;
        } else if (canStackHeldInto(slotItem)) { // Empilhar no slot existente até ao limite máximo
            int space = slotItem.getMaxStackSize() - slotItem.getQuantity();
            int toMove = Math.min(space, cursorItem.getQuantity());
            slotItem.addQuantity(toMove);
            decrementHeld(toMove);
        } else { // Trocar o item agarrado com o item do slot
            target.setItem(slot, cursorItem);
            cursorItem = slotItem;
        }
    }

    /** Botão direito: com a mão vazia tira metade da pilha; com um item na mão pousa 1 unidade. */
    private void rightClick(Container target, int slot) {
        Item slotItem = target.getItem(slot);
        if (cursorItem == null) {
            if (slotItem != null) {
                takeHalf(target, slot, slotItem);
            }
        } else if (slotItem == null) {
            target.setItem(slot, cursorItem.copyWithQuantity(1));
            decrementHeld(1);
        } else if (canStackHeldInto(slotItem)) {
            slotItem.addQuantity(1);
            decrementHeld(1);
        }
    }

    /** Põe na mão metade da pilha do slot (arredondada para cima). */
    private void takeHalf(Container target, int slot, Item slotItem) {
        int total = slotItem.getQuantity();
        int take = (total + 1) / 2;
        int remain = total - take;
        cursorItem = slotItem.copyWithQuantity(take);
        if (remain > 0) {
            slotItem.setQuantity(remain);
        } else {
            target.setItem(slot, null);
        }
    }

    /** O item na mão pode juntar-se à pilha do slot, e esta ainda não está cheia? */
    private boolean canStackHeldInto(Item slotItem) {
        return slotItem.canStackWith(cursorItem) && slotItem.getQuantity() < slotItem.getMaxStackSize();
    }

    /** Tira unidades do item na mão; a mão fica vazia quando chega a 0. */
    private void decrementHeld(int amount) {
        cursorItem.addQuantity(-amount);
        if (cursorItem.getQuantity() <= 0) {
            cursorItem = null;
        }
    }

    /** Recalcula o resultado da grelha de crafting (mesa ou inventário) depois de mexer nos ingredientes. */
    private static void updateCraftingResult(Container open) {
        switch (open.getKind()) {
            case CRAFTING_TABLE -> open.setItem(CraftingTableBlockType.RESULT_SLOT, CraftingManager.findMatch(open));
            case INVENTORY -> open.setItem(CRAFT_RESULT_SLOT, CraftingManager.findInventoryMatch(open));
            default -> {
            }
        }
    }
}
