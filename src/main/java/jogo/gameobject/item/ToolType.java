package jogo.gameobject.item;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * Tipos de ferramenta e respetivo padrão 3x3 de crafting.
 * Cada entrada sabe o seu sufixo (usado no nome/textura) e como montar a lista de 9 regras.
 */
public enum ToolType {
    /** Picareta: parte pedra e minérios. */
    PICKAXE("pickaxe", 0f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material, Predicate<Item> stick) {
            return Arrays.asList(
                material, material, material,
                null,     stick,    null,
                null,     stick,    null
            );
        }
    },
    /** Espada: arma de combate. */
    SWORD("sword", 3f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material, Predicate<Item> stick) {
            return Arrays.asList(
                material, null,     null,
                material, null,     null,
                stick,    null,     null
            );
        }
    },
    /** Pá: parte terra, areia e gravilha. */
    SHOVEL("shovel", 1.5f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material, Predicate<Item> stick) {
            return Arrays.asList(
                material, null,     null,
                stick,    null,     null,
                stick,    null,     null
            );
        }
    },
    /** Machado: parte madeira. */
    AXE("axe", 3f) {
        @Override
        public List<Predicate<Item>> pattern(Predicate<Item> material, Predicate<Item> stick) {
            return Arrays.asList(
                material, material, null,
                material, stick,    null,
                null,     stick,    null
            );
        }
    };

    private final String suffix;
    private final float bonusDamage;

    ToolType(String suffix, float bonusDamage) {
        this.suffix = suffix;
        this.bonusDamage = bonusDamage;
    }

    /**
     * Sufixo usado no nome do item e da textura (ex.: "stone" + "pickaxe" -&gt; "stone_pickaxe").
     *
     * @return o sufixo
     */
    public String suffix() {
        return suffix;
    }

    /**
     * Dano extra deste tipo de ferramenta, somado ao dano base do material.
     *
     * @return o bónus de dano
     */
    public float bonusDamage() {
        return bonusDamage;
    }

    /**
     * Constrói o padrão 3x3 (9 slots) da receita para o material e o cabo (stick) indicados.
     *
     * @param material regra do ingrediente principal (ver {@link ToolMaterial#ingredient()})
     * @param stick regra do cabo
     * @return 9 regras, linha a linha (null = slot vazio)
     */
    public abstract List<Predicate<Item>> pattern(Predicate<Item> material, Predicate<Item> stick);
}
