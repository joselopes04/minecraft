package jogo.gameobject.item;

import java.util.function.Predicate;

/**
 * Materiais disponíveis para ferramentas (equivalente a WoodType/StoneType nas famílias de blocos).
 */
public enum ToolMaterial {
    WOOD("wood", CraftingRecipe.anyPlanks(), 2f, 1.0f),
    STONE("stone", CraftingRecipe.exact("stone"), 4f, 1.5f),
    IRON("iron", CraftingRecipe.exact("iron_ingot"), 6f, 2.0f),
    GOLD("gold", CraftingRecipe.exact("gold_ingot"), 4f, 12.0f),
    DIAMOND("diamond", CraftingRecipe.exact("diamond"), 8f, 8.0f);

    private final String id;
    private final Predicate<Item> ingredient;
    private final float baseDamage;
    private final float miningSpeed;

    ToolMaterial(String id, Predicate<Item> ingredient, float baseDamage, float miningSpeed) {
        this.id = id;
        this.ingredient = ingredient;
        this.baseDamage = baseDamage;
        this.miningSpeed = miningSpeed;
    }

    /** Prefixo usado no nome do item e da textura (ex.: "stone" -> "stone_pickaxe"). */
    public String id() {
        return id;
    }

    /** Regra de validação do ingrediente principal na receita (ex.: qualquer tábua ou pedra exata). */
    public Predicate<Item> ingredient() {
        return ingredient;
    }

    public float baseDamage() {
        return baseDamage;
    }

    public float miningSpeed() {
        return miningSpeed;
    }
}
