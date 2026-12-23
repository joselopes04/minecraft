package jogo.gameobject.item;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Tipos de peça de armadura e a respetiva receita.
 */
public enum ArmorType {
    /** Capacete. */
    HELMET("helmet", 11, 2f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material) {
            return Arrays.asList(
                material, material, material,
                material, null,     material,
                null,     null,     null
            );
        }
    },
    /** Peitoral (a peça que mais protege). */
    CHESTPLATE("chestplate", 16, 5f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material) {
            return Arrays.asList(
                material, null,     material,
                material, material, material,
                material, material, material
            );
        }
    },
    /** Calças. */
    LEGGINGS("leggings", 15, 4f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material) {
            return Arrays.asList(
                material, material, material,
                material, null,     material,
                material, null,     material
            );
        }
    },
    /** Botas. */
    BOOTS("boots", 13, 1.5f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material) {
            return Arrays.asList(
                material, null,     material,
                material, null,     material,
                null,     null,     null
            );
        }
    };

    private final String suffix;
    private final int baseDurability;
    private final float baseDamageReduction;

    ArmorType(String suffix, int baseDurability, float baseDamageReduction) {
        this.suffix = suffix;
        this.baseDurability = baseDurability;
        this.baseDamageReduction = baseDamageReduction;
    }

    /**
     * Sufixo usado no nome do item e da textura (ex.: "iron" + "helmet" -&gt; "iron_helmet").
     *
     * @return o sufixo
     */
    public String suffix() {
        return suffix;
    }

    /**
     * Durabilidade máxima = fator do material * durabilidade base da peça.
     *
     * @param material material da peça
     * @return a durabilidade máxima
     */
    public int maxDurability(ArmorMaterial material) {
        return material.durabilityFactor() * baseDurability;
    }

    /**
     * Redução de dano da peça antes do multiplicador do material.
     *
     * @return a redução de dano base
     */
    public float baseDamageReduction() {
        return baseDamageReduction;
    }

    /**
     * Constrói o padrão 3x3 (9 slots) da receita para o material indicado.
     *
     * @param material regra do ingrediente (ver {@link ArmorMaterial#ingredient()})
     * @return 9 regras, linha a linha (null = slot vazio)
     */
    public abstract List<Predicate<Item>> pattern(Predicate<Item> material);
}
