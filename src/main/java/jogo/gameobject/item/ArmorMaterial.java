package jogo.gameobject.item;

import java.util.function.Predicate;

/**
 * Materiais disponíveis para armaduras (equivalente a ToolMaterial nas ferramentas).
 * A durabilidade base é multiplicada pelo fator de cada peça em ArmorType.
 */
public enum ArmorMaterial {
    IRON("iron", CraftingRecipe.exact("iron_ingot"), 15, 2.0f),
    GOLD("gold", CraftingRecipe.exact("gold_ingot"), 7, 1.5f),
    DIAMOND("diamond", CraftingRecipe.exact("diamond"), 33, 3.0f);

    private final String id;
    private final Predicate<Item> ingredient;
    private final int durabilityFactor;
    private final float defenseMultiplier;

    ArmorMaterial(String id, Predicate<Item> ingredient, int durabilityFactor, float defenseMultiplier) {
        this.id = id;
        this.ingredient = ingredient;
        this.durabilityFactor = durabilityFactor;
        this.defenseMultiplier = defenseMultiplier;
    }

    /** Prefixo usado no nome do item e da textura (ex.: "iron" -> "iron_helmet"). */
    public String id() {
        return id;
    }

    /** Regra de validação do ingrediente principal na receita. */
    public Predicate<Item> ingredient() {
        return ingredient;
    }

    public int durabilityFactor() {
        return durabilityFactor;
    }

    public float defenseMultiplier() {
        return defenseMultiplier;
    }
}
