package jogo.inventory;

/**
 * Tipo de um contentor. A interface e a lógica decidem por aqui, e não pelo título
 * (que é só texto mostrado no ecrã e pode mudar ou ser traduzido).
 */
public enum ContainerKind {
    /** Inventário do jogador. */
    INVENTORY,
    /** Baú. */
    CHEST,
    /** Mesa de crafting (grelha 3x3 e resultado). */
    CRAFTING_TABLE,
    /** Fornalha (entrada, combustível e resultado). */
    FURNACE,
    /** Outro contentor, sem comportamento próprio. */
    GENERIC;

    /** Só para saves antigos, que não guardavam o tipo: deduz-o do título original. */
    static ContainerKind fromLegacyTitle(String title) {
        if (title == null) return GENERIC;
        return switch (title) {
            case "Inventário" -> INVENTORY;
            case "Baú" -> CHEST;
            case "Mesa de Crafting" -> CRAFTING_TABLE;
            case "Fornalha" -> FURNACE;
            default -> GENERIC;
        };
    }
}
