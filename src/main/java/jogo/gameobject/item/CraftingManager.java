package jogo.gameobject.item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static jogo.inventory.PlayerInventoryLayout.CRAFT_GRID_SIZE;
import static jogo.inventory.PlayerInventoryLayout.CRAFT_GRID_START;

import jogo.inventory.Container;
import jogo.inventory.ContainerKind;
import jogo.inventory.PlayerInventoryLayout;
import jogo.voxel.OrePart;
import jogo.voxel.OreType;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;
import jogo.voxel.WoodPart;
import jogo.voxel.WoodType;

/**
 * Registo das receitas de crafting (definidas no bloco static) e operações sobre a grelha 3x3.
 */
public class CraftingManager {

    /** Cria o gestor (as receitas e os métodos são estáticos). */
    public CraftingManager() {}

    private static final List<CraftingRecipe> RECIPES = new ArrayList<>();

    // É aqui que são definidas as receitas de crafting. Cada receita é uma instância de CraftingRecipe.
    // Na versão atual, como não existe o bloco de madeira gerado no mundo, é utilizada a terra (dirt).
    // A grass é como se fosse o tronco de madeira.

    static {
        // Regra reutilizável que aceita qualquer tipo de tábua de madeira (mesmo misturadas na mesma receita)
        Predicate<Item> planks = CraftingRecipe.anyPlanks();
        Predicate<Item> stick = CraftingRecipe.exact("stick");

        // Receita 1: 4 Tábuas de Madeira (quaisquer) -> 1 Mesa de Crafting
        RECIPES.add(new CraftingRecipe(
            Arrays.asList(
                planks, planks, null,
                planks, planks, null,
                null,   null,   null
            ),
            () -> new SimpleItem(SimpleItemType.CRAFTING_TABLE),
            1
        ));

        // Receita 2: 8 Tábuas de Madeira (quaisquer) -> 1 Baú (Chest)
        RECIPES.add(new CraftingRecipe(
            Arrays.asList(
                planks, planks, planks,
                planks, null,   planks,
                planks, planks, planks
            ),
            () -> new SimpleItem(SimpleItemType.CHEST),
            1
        ));

        // Receita 3: 8 Pedras -> 1 Fornalha (Furnace)
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "stone", "stone", "stone",
                "stone", null, "stone",
                "stone", "stone", "stone"
            },
            () -> new SimpleItem(SimpleItemType.FURNACE),
            1
        ));

        // Blocos de minérios (9 recursos -> 1 bloco)
        addOreBlockRecipes(SimpleItemType.DIAMOND, OreType.DIAMOND);
        addOreBlockRecipes(SimpleItemType.IRON_INGOT, OreType.IRON);
        addOreBlockRecipes(SimpleItemType.EMERALD, OreType.EMERALD);
        addOreBlockRecipes(SimpleItemType.GOLD_INGOT, OreType.GOLD);
        addOreBlockRecipes(SimpleItemType.COAL, OreType.COAL);

        // Receita 4: 1 Tronco de Madeira -> 4 Tábuas de Madeira (da mesma madeira)
        // Percorre todos os WoodType para gerar automaticamente uma receita única por tipo de tronco.
        for (WoodType w : WoodType.values()) {
            if (w.hasPart(WoodPart.LOG) && w.hasPart(WoodPart.PLANKS)) {
                RECIPES.add(new CraftingRecipe(
                    new String[] {
                        w.blockName(WoodPart.LOG), null, null,
                        null, null, null,
                        null, null, null
                    },
                    () -> new FamilyItem<>(w, WoodPart.PLANKS),
                    4,
                    true // shapeless: funciona em qualquer slot da grelha 2x2 ou 3x3
                ));
            }
        }

        // Receita 6: 2 Tábuas de Madeira (quaisquer) na vertical -> 4 Paus (Sticks)
        RECIPES.add(new CraftingRecipe(
            Arrays.asList(
                planks, null, null,
                planks, null, null,
                null,   null, null
            ),
            () -> new SimpleItem(SimpleItemType.STICK),
            4
        ));

        // Receita 7: Balde (3 barras de ferro em V -> 1 balde vazio)
        RECIPES.add(new CraftingRecipe(
            new String[] {
                "iron_ingot", null,         "iron_ingot",
                null,         "iron_ingot", null,
                null,         null,         null
            },
            () -> new BucketItem(BucketItem.Content.EMPTY),
            1
        ));


        // Ferramentas (Picareta, Espada, etc.) geradas automaticamente para cada combinação material x tipo
        for (ToolMaterial mat : ToolMaterial.values()) {
            for (ToolType type : ToolType.values()) {
                RECIPES.add(new CraftingRecipe(
                    type.pattern(mat.ingredient(), stick),
                    () -> new ToolItem(mat, type),
                    1
                ));
            }
        }

        // Armaduras (Capacete, Peitoral, Calças, Botas) geradas automaticamente para cada combinação material x tipo
        for (ArmorMaterial mat : ArmorMaterial.values()) {
            for (ArmorType type : ArmorType.values()) {
                RECIPES.add(new CraftingRecipe(
                    type.pattern(mat.ingredient()),
                    () -> new ArmorItem(mat, type),
                    1
                ));
            }
        }


        // Variantes de pedra: 2x2 de natural -> 4 polidas; 2x2 de polida (ou natural, se não houver polida) -> 4 tijolos
        for (StoneType s : StoneType.values()) {
            if (s.hasPart(StonePart.POLISHED)) {
                addSquare2x2(s.blockName(StonePart.RAW), () -> new FamilyItem<>(s, StonePart.POLISHED));
            }
            if (s.hasPart(StonePart.BRICKS)) {
                StonePart from = s.hasPart(StonePart.POLISHED) ? StonePart.POLISHED : StonePart.RAW;
                addSquare2x2(s.blockName(from), () -> new FamilyItem<>(s, StonePart.BRICKS));
            }
        }
    }

    /** Receita 2x2 com o mesmo ingrediente nos 4 slots, que dá 4 unidades do resultado. */
    private static void addSquare2x2(String ingredient, Supplier<Item> result) {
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

    /**
     * Acrescenta uma receita às registadas.
     *
     * @param recipe a receita (null é ignorado)
     */
    public static void registerRecipe(CraftingRecipe recipe) {
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    /**
     * Devolve o resultado correspondente aos slots 0..8, sem consumir nada.
     *
     * @param grid contentor com a grelha 3x3 nos slots 0..8
     * @return novo item resultado, ou null se não houver receita válida
     */
    public static Item findMatch(Container grid) {
        for (CraftingRecipe recipe : RECIPES) {
            if (recipe.matches(grid)) {
                return recipe.createResult();
            }
        }
        return null;
    }

    /**
     * Consome 1 unidade de cada slot ocupado em 0..8 e devolve o item criado.
     *
     * @param grid contentor com a grelha 3x3 nos slots 0..8
     * @return o item criado, ou null se não houver receita (e nada é consumido)
     */
    public static Item craft(Container grid) {
        Item result = findMatch(grid);
        if (result == null) return null;

        consumeRange(grid, 0, 8);
        return result;
    }

    /** Adiciona as receitas para blocos de minérios (9 recursos -> 1 bloco) e inversa (1 bloco -> 9 recursos). */
    private static void addOreBlockRecipes(SimpleItemType resource, OreType ore) {
        String itemName = resource.itemName();
        RECIPES.add(new CraftingRecipe(
            new String[] {
                itemName, itemName, itemName,
                itemName, itemName, itemName,
                itemName, itemName, itemName
            },
            () -> new FamilyItem<>(ore, OrePart.BLOCK),
            1
        ));
        Predicate<Item> blockPred = item -> item instanceof FamilyItem<?> f && f.getFamily() == ore && f.getPart() == OrePart.BLOCK;
        RECIPES.add(new CraftingRecipe(
            Arrays.asList(
                blockPred, null, null,
                null,      null, null,
                null,      null, null
            ),
            () -> new SimpleItem(resource),
            9,
            true
        ));
    }

    /** Converte os 4 slots da grelha 2x2 do inventário para o formato 3x3 (canto superior esquerdo). */
    private static Container extract2x2Grid(Container inventory) {
        Container tempGrid = new Container(ContainerKind.GENERIC, "Temp2x2", 9);
        // Grelha 2x2 do inventário -> canto superior esquerdo da grelha 3x3 (posições 0, 1, 3, 4)
        for (int i = 0; i < CRAFT_GRID_SIZE; i++) {
            int row = i / 2, col = i % 2;
            tempGrid.setItem(row * 3 + col, inventory.getItem(CRAFT_GRID_START + i));
        }
        return tempGrid;
    }

    /**
     * Procura a receita que corresponde à grelha 2x2 do inventário do jogador.
     *
     * @param inventory inventário pessoal do jogador (com a grelha a partir de {@link PlayerInventoryLayout#CRAFT_GRID_START})
     * @return o item resultante, ou {@code null} se nenhuma receita corresponder
     */
    public static Item findInventoryMatch(Container inventory) {
        return findMatch(extract2x2Grid(inventory));
    }

    /**
     * Faz o crafting da grelha 2x2 do inventário: gasta 1 unidade de cada slot ocupado da grelha.
     *
     * @param inventory inventário pessoal do jogador
     * @return o item resultante, ou {@code null} se nenhuma receita corresponder (nada é gasto)
     */
    public static Item craftFromInventory(Container inventory) {
        Item result = findInventoryMatch(inventory);
        if (result == null) return null;

        consumeRange(inventory, CRAFT_GRID_START, CRAFT_GRID_START + CRAFT_GRID_SIZE - 1);
        return result;
    }

    /** Consome 1 unidade de cada slot ocupado entre start e end (inclusive), limpando o slot se chegar a zero. */
    private static void consumeRange(Container container, int start, int end) {
        for (int i = start; i <= end; i++) {
            Item ingredient = container.getItem(i);
            if (ingredient != null) {
                ingredient.addQuantity(-1);
                if (ingredient.getQuantity() <= 0) {
                    container.setItem(i, null);
                }
            }
        }
    }
}
