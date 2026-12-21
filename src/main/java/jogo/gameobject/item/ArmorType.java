package jogo.gameobject.item;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Tipos de peça de armadura e a respetiva receita.
 */
public enum ArmorType {
    HELMET("helmet", 11, 2f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> m) {
            return Arrays.asList(
                m,    m,    m,
                m,    null, m,
                null, null, null
            );
        }
    },
    CHESTPLATE("chestplate", 16, 5f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> m) {
            return Arrays.asList(
                m, null, m,
                m, m,    m,
                m, m,    m
            );
        }
    },
    LEGGINGS("leggings", 15, 4f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> m) {
            return Arrays.asList(
                m, m,    m,
                m, null, m,
                m, null, m
            );
        }
    },
    BOOTS("boots", 13, 1.5f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> m) {
            return Arrays.asList(
                m,    null, m,
                m,    null, m,
                null, null, null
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

    /** Sufixo usado no nome do item e da textura (ex.: "iron" + "helmet" -> "iron_helmet"). */
    public String suffix() {
        return suffix;
    }

    /** Durabilidade máxima = fator do material * durabilidade base da peça. */
    public int maxDurability(ArmorMaterial material) {
        return material.durabilityFactor() * baseDurability;
    }

    public float baseDamageReduction() {
        return baseDamageReduction;
    }

    /** Constrói o padrão 3x3 (9 slots) da receita para o material indicado. */
    public abstract List<Predicate<Item>> pattern(Predicate<Item> material);
}
