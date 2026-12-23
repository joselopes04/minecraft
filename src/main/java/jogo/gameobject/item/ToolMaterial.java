package jogo.gameobject.item;

import java.util.function.Predicate;

/**
 * Materiais disponíveis para ferramentas (equivalente a WoodType/StoneType nas famílias de blocos).
 */
public enum ToolMaterial {
    /** Madeira: feita com qualquer tábua; nível 0. */
    WOOD("wood", CraftingRecipe.anyPlanks(), 2f, 1.0f, 59, 0),
    /** Pedra: nível 1. */
    STONE("stone", CraftingRecipe.exact("stone"), 4f, 1.5f, 131, 1),
    /** Ferro: nível 2. */
    IRON("iron", CraftingRecipe.exact("iron_ingot"), 6f, 2.0f, 250, 2),
    /** Ouro: muito rápido mas pouco durável; nível 0. */
    GOLD("gold", CraftingRecipe.exact("gold_ingot"), 4f, 12.0f, 32, 0),
    /** Diamante: nível 3. */
    DIAMOND("diamond", CraftingRecipe.exact("diamond"), 8f, 8.0f, 1561, 3);

    private final String id;
    private final Predicate<Item> ingredient;
    private final float baseDamage;
    private final float miningSpeed;
    private final int maxDurability;
    private final int miningTier;

    ToolMaterial(String id, Predicate<Item> ingredient, float baseDamage, float miningSpeed,
                 int maxDurability, int miningTier) {
        this.id = id;
        this.ingredient = ingredient;
        this.baseDamage = baseDamage;
        this.miningSpeed = miningSpeed;
        this.maxDurability = maxDurability;
        this.miningTier = miningTier;
    }

    /**
     * Prefixo usado no nome do item e da textura (ex.: "stone" -&gt; "stone_pickaxe").
     *
     * @return o prefixo
     */
    public String id() {
        return id;
    }

    /**
     * Regra de validação do ingrediente principal na receita (ex.: qualquer tábua ou pedra exata).
     *
     * @return a regra do ingrediente
     */
    public Predicate<Item> ingredient() {
        return ingredient;
    }

    /**
     * Dano base das ferramentas deste material.
     *
     * @return o dano base
     */
    public float baseDamage() {
        return baseDamage;
    }

    /**
     * Velocidade de mineração das ferramentas deste material.
     *
     * @return a velocidade
     */
    public float miningSpeed() {
        return miningSpeed;
    }

    /**
     * Durabilidade de uma ferramenta nova deste material.
     *
     * @return a durabilidade máxima
     */
    public int maxDurability() {
        return maxDurability;
    }

    /**
     * Nível de mineração: 0 = madeira/ouro, 1 = pedra, 2 = ferro, 3 = diamante.
     *
     * @return o nível
     */
    public int miningTier() {
        return miningTier;
    }
}
