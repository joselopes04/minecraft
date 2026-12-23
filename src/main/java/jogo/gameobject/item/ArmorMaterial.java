package jogo.gameobject.item;

import java.util.function.Predicate;

/**
 * Materiais disponíveis para armaduras (equivalente a ToolMaterial nas ferramentas).
 * A durabilidade base é multiplicada pelo fator de cada peça em ArmorType.
 */
public enum ArmorMaterial {
    /** Ferro: feito com lingotes de ferro. */
    IRON("iron", CraftingRecipe.named("iron_ingot"), 15, 2.0f),
    /** Ouro: pouca durabilidade e defesa. */
    GOLD("gold", CraftingRecipe.named("gold_ingot"), 7, 1.5f),
    /** Diamante: o mais durável e o que mais protege. */
    DIAMOND("diamond", CraftingRecipe.named("diamond"), 33, 3.0f);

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

    /**
     * Prefixo usado no nome do item e da textura (ex.: "iron" -&gt; "iron_helmet").
     *
     * @return o prefixo
     */
    public String id() {
        return id;
    }

    /**
     * Regra de validação do ingrediente principal na receita.
     *
     * @return a regra do ingrediente
     */
    public Predicate<Item> ingredient() {
        return ingredient;
    }

    /**
     * Fator que multiplica a durabilidade base de cada peça.
     *
     * @return o fator de durabilidade
     */
    public int durabilityFactor() {
        return durabilityFactor;
    }

    /**
     * Multiplicador da redução de dano base de cada peça.
     *
     * @return o multiplicador de defesa
     */
    public float defenseMultiplier() {
        return defenseMultiplier;
    }
}
