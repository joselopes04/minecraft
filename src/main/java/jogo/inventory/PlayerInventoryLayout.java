package jogo.inventory;

/**
 * Layout dos slots do inventário pessoal do jogador: 27 slots principais, a grelha de crafting 2x2,
 * o resultado e as 4 peças de armadura. Fica em jogo.inventory para que tanto o Player como o
 * CraftingManager o possam usar sem dependerem um do outro.
 */
public final class PlayerInventoryLayout {
    private PlayerInventoryLayout() {} // só constantes

    /** Slots da hotbar. */
    public static final int HOTBAR_SIZE = 9;
    /** Slots principais do inventário (0 a 26). */
    public static final int INV_SIZE = 27;
    /** Primeiro slot da grelha de crafting 2x2 (27 a 30). */
    public static final int CRAFT_GRID_START = 27;
    /** Número de slots da grelha de crafting (2x2). */
    public static final int CRAFT_GRID_SIZE = 4;
    /** Slot do resultado do crafting. */
    public static final int CRAFT_RESULT_SLOT = 31;
    /** Primeiro slot da armadura (32 a 35). */
    public static final int ARMOR_SLOT_START = 32;
    /** Número de slots de armadura (capacete, peitoral, calças, botas). */
    public static final int ARMOR_SLOT_COUNT = 4;
    /** Slot do capacete. */
    public static final int HELMET_SLOT = 32;
    /** Slot do peitoral. */
    public static final int CHESTPLATE_SLOT = 33;
    /** Slot das calças. */
    public static final int LEGGINGS_SLOT = 34;
    /** Slot das botas. */
    public static final int BOOTS_SLOT = 35;
    /** Total de slots do contentor do inventário pessoal. */
    public static final int PERSONAL_INV_TOTAL_SIZE = 36;
}
