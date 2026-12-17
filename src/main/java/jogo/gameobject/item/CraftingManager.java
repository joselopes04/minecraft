package jogo.gameobject.item;

import java.util.ArrayList;
import java.util.List;

import jogo.inventory.Container;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;
import jogo.voxel.WoodPart;
import jogo.voxel.WoodType;

public class CraftingManager {

    private static final List<CraftingRecipe> RECIPES = new ArrayList<>();

    // É aqui que são definidas as receitas de crafting. Cada receita é uma instância de CraftingRecipe.
    //Na versão atual, como não existe o bloco de madeira gerado no mundo, é utilizada a terra (dirt).
    //A grass é como se fosse o tronco de madeira.

    static {
        // Receita 1: 4 Tábuas de Madeira -> 1 Mesa de Crafting
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "dirt", "dirt", null,
                "dirt", "dirt", null,
                null,   null,   null
            },
            CraftingTableItem::new,
            1
        ));

        // Receita 2: 8 Tábuas de Madeira -> 1 Baú (Chest)
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "dirt", "dirt", "dirt",
                "dirt", null, "dirt",
                "dirt", "dirt", "dirt"
            },
            ChestItem::new,
            1
        ));

        // Receita 3: 8 Pedras -> 1 Fornalha (Furnace)
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "stone", "stone", "stone",
                "stone", null, "stone",
                "stone", "stone", "stone"
            },
            FurnaceItem::new,
            1
        ));

        // Receita 4: 1 Tronco de Madeira -> 4 Tábuas de Madeira
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "grass", null, null,
                null, null, null,
                null,   null,   null
            },
            () -> new VariantItem<>(WoodType.OAK, WoodPart.PLANKS),
            4
        ));

        // Receita 6: 2 Tábuas de Madeira na vertical -> 4 Paus (Sticks)
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "dirt", null, null,
                "dirt", null, null,
                null,   null, null
            },
            StickItem::new,
            4
        ));

        // Receita 7: Picareta de Pedra
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "stone", "stone", "stone",
                null,    "stick", null,
                null,    "stick", null
            },
            StonePickaxeItem::new,
            1
        ));

        // Receita 8: Espada de Pedra
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "stone", null, null,
                "stone", null, null,
                "stick", null, null
            },
            StoneSwordItem::new,
            1
        ));
    }

    // Variantes de pedra: 2x2 de natural -> 4 polidas; 2x2 de polida (ou natural, se não houver polida) -> 4 tijolos
    static {
        for (StoneType s : StoneType.values()) {
            if (s.hasPart(StonePart.POLISHED)) {
                addSquare2x2(s.blockName(StonePart.RAW), () -> new VariantItem<>(s, StonePart.POLISHED));
            }
            if (s.hasPart(StonePart.BRICKS)) {
                StonePart from = s.hasPart(StonePart.POLISHED) ? StonePart.POLISHED : StonePart.RAW;
                addSquare2x2(s.blockName(from), () -> new VariantItem<>(s, StonePart.BRICKS));
            }
        }
    }

    /** Receita 2x2 com o mesmo ingrediente nos 4 slots, que dá 4 unidades do resultado. */
    private static void addSquare2x2(String ingredient, java.util.function.Supplier<Item> result) {
        RECIPES.add(new CraftingRecipe(
            new String[] {
                ingredient, ingredient, null,
                ingredient, ingredient, null,
                null,       null,       null
            },
            result,
            4
        ));
    }

    public static void registerRecipe(CraftingRecipe recipe) {
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    /** Devolve o resultado correspondente aos slots 0..8, ou null se não houver receita válida. */
    public static Item findMatch(Container grid) {
        for (CraftingRecipe recipe : RECIPES) {
            if (recipe.matches(grid)) {
                return recipe.createResult();
            }
        }
        return null;
    }

    /** Consome 1 unidade de cada slot ocupado em 0..8 e devolve o item criado. */
    public static Item craft(Container grid) {
        Item result = findMatch(grid);
        if (result == null) return null;

        for (int i = 0; i < 9; i++) {
            Item ingredient = grid.getItem(i);
            if (ingredient != null) {
                ingredient.addQuantity(-1);
                if (ingredient.getQuantity() <= 0) {
                    grid.setItem(i, null);
                }
            }
        }
        return result;
    }

    /** Converte os 4 slots da grelha 2x2 do inventário para o formato 3x3 (canto superior esquerdo). */
    private static Container extract2x2Grid(Container inventory) {
        Container tempGrid = new Container("Temp2x2", 9);
        tempGrid.setItem(0, inventory.getItem(27));
        tempGrid.setItem(1, inventory.getItem(28));
        tempGrid.setItem(3, inventory.getItem(29));
        tempGrid.setItem(4, inventory.getItem(30));
        return tempGrid;
    }

    public static Item findInventoryMatch(Container inventory) {
        return findMatch(extract2x2Grid(inventory));
    }

    public static Item craftFromInventory(Container inventory) {
        Item result = findInventoryMatch(inventory);
        if (result == null) return null;

        for (int i = 27; i <= 30; i++) {
            Item ingredient = inventory.getItem(i);
            if (ingredient != null) {
                ingredient.addQuantity(-1);
                if (ingredient.getQuantity() <= 0) {
                    inventory.setItem(i, null);
                }
            }
        }
        return result;
    }
}