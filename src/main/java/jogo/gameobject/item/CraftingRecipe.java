package jogo.gameobject.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import jogo.inventory.Container;
import jogo.voxel.WoodPart;
/**
 * Representa uma receita de crafting numa grelha 3x3 (9 slots).
 * Cada posição do array/lista 'pattern' guarda uma regra (Predicate) para o item necessário (ou null para slot vazio).
 * Suporta receitas com formato deslocável (ou seja, em qualquer posição válida e livre da grelha)
 * assim como receitas sem formato fixo (shapeless).
 */
public class CraftingRecipe {

    private final List<Predicate<Item>> pattern; // 9 posições (grelha 3x3)
    private final Supplier<Item> resultFactory;
    private final int resultQuantity;

    // Define se a receita ignora o formato/posição dos itens (true) ou se exige uma ordem específica (false).
    private final boolean shapeless;

    // Coordenadas mínimas e máximas ocupadas pelos itens no array 3x3 (caixa delimitadora / bounding box).
    // Permitem isolar o "desenho" real da receita ignorando linhas ou colunas vazias à volta.
    private int minX = 3, minY = 3, maxX = -1, maxY = -1;

    // Lista com as regras de todos os itens exigidos (usada para validação rápida e no modo shapeless).
    private final List<Predicate<Item>> requiredItems = new ArrayList<>();

    /**
     * Assume por defeito que a receita tem um formato fixo (shapeless = false).
     *
     * @param pattern nomes dos 9 itens, linha a linha (null = slot vazio)
     * @param resultFactory cria o item resultado
     * @param resultQuantity quantidade criada
     * @throws InvalidRecipeException se o padrão não tiver 9 posições, faltar o resultado ou a quantidade não for positiva
     */
    public CraftingRecipe(String[] pattern, Supplier<Item> resultFactory, int resultQuantity) {
        this(toPredicates(pattern), resultFactory, resultQuantity, false);
    }

    /**
     * Permite criar receitas onde a posição dos itens não importa (shapeless = true).
     *
     * @param pattern nomes dos 9 itens, linha a linha (null = slot vazio)
     * @param resultFactory cria o item resultado
     * @param resultQuantity quantidade criada
     * @param shapeless true se a posição dos itens não importa
     * @throws InvalidRecipeException se o padrão não tiver 9 posições, faltar o resultado ou a quantidade não for positiva
     */
    public CraftingRecipe(String[] pattern, Supplier<Item> resultFactory, int resultQuantity, boolean shapeless) {
        this(toPredicates(pattern), resultFactory, resultQuantity, shapeless);
    }

    /**
     * Permite criar receitas com regras flexíveis ({@code Predicate<Item>}) e formato fixo por defeito.
     *
     * @param pattern 9 regras, linha a linha (null = slot vazio)
     * @param resultFactory cria o item resultado
     * @param resultQuantity quantidade criada
     * @throws InvalidRecipeException se o padrão não tiver 9 posições, faltar o resultado ou a quantidade não for positiva
     */
    public CraftingRecipe(List<Predicate<Item>> pattern, Supplier<Item> resultFactory, int resultQuantity) {
        this(pattern, resultFactory, resultQuantity, false);
    }

    /**
     * Construtor principal: recebe uma lista de 9 regras (uma por slot da grelha 3x3) e indica se é shapeless.
     * Usar {@code Predicate<Item>} em vez de String permite aceitar categorias de itens (ex.: qualquer tábua de madeira).
     *
     * @param pattern 9 regras, linha a linha (null = slot vazio)
     * @param resultFactory cria o item resultado
     * @param resultQuantity quantidade criada
     * @param shapeless true se a posição dos itens não importa
     * @throws InvalidRecipeException se o padrão não tiver 9 posições, faltar o resultado ou a quantidade não for positiva
     */
    public CraftingRecipe(List<Predicate<Item>> pattern, Supplier<Item> resultFactory, int resultQuantity, boolean shapeless) {
        if (pattern == null || pattern.size() != 9) {
            throw new InvalidRecipeException("A receita 3x3 deve ter exatamente 9 posições.");
        }
        if (resultFactory == null) throw new InvalidRecipeException("A receita não tem resultado.");
        if (resultQuantity <= 0) throw new InvalidRecipeException("A quantidade do resultado tem de ser positiva.");
        this.pattern = new ArrayList<>(pattern);
        this.resultFactory = resultFactory;
        this.resultQuantity = resultQuantity;
        this.shapeless = shapeless;

        // Calcula automaticamente a área útil da receita assim que ela é criada
        calculateBounds();
    }

    /**
     * Cria uma regra que exige um item com exatamente o nome indicado.
     *
     * @param name nome do item
     * @return a regra
     */
    public static Predicate<Item> exact(String name) {
        return item -> item != null && name.equals(item.getName());
    }

    /**
     * Cria uma regra que aceita qualquer tábua de madeira (OAK, BIRCH, SPRUCE, JUNGLE, ACACIA, DARK_OAK).
     * Verifica se o item pertence a uma família (FamilyItem) e se a parte correspondente é PLANKS.
     *
     * @return a regra
     */
    public static Predicate<Item> anyPlanks() {
        return item -> item instanceof FamilyItem<?> f && f.getPart() == WoodPart.PLANKS;
    }

    /**
     * Converte o formato antigo (array de 9 Strings) para uma lista de 9 regras {@code Predicate<Item>}.
     * Mantém compatibilidade com receitas definidas apenas pelo nome do item (como pedra e paus).
     */
    private static List<Predicate<Item>> toPredicates(String[] names) {
        if (names == null || names.length != 9) {
            throw new InvalidRecipeException("A receita 3x3 deve ter exatamente 9 posições.");
        }
        List<Predicate<Item>> predicates = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            predicates.add(names[i] == null ? null : exact(names[i]));
        }
        return predicates;
    }

    /**
     * Analisa as 9 posições e determina os limites mínimos e máximos (posição na grelha) ocupados pelos itens.
     * Exemplo: Se uma receita tiver 2 blocos na vertical no canto superior esquerdo (indices 0 e 3),
     * os limites serão minX=0, maxX=0, minY=0, maxY=1 (largura 1, altura 2).
     */
    private void calculateBounds() {
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                // Converte coordenadas 2D (x, y) no índice 1D da lista (0..8)
                Predicate<Item> requirement = pattern.get(x + y * 3);
                if (requirement != null) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                    requiredItems.add(requirement);
                }
            }
        }
    }

    /**
     * Verifica se os 9 slots do contentor correspondem a esta receita.
     * Em vez de exigir posições fixas, testa todas as posições válidas onde o desenho cabe na grelha.
     *
     * @param grid contentor com a grelha 3x3 nos slots 0..8
     * @return true se a grelha faz esta receita
     */
    public boolean matches(Container grid) {
        if (grid.getSize() < 9) return false;
        if (requiredItems.isEmpty()) return false; // Evita validar receitas totalmente vazias

        // Se for uma receita sem formato, usa a verificação por contagem simples de itens
        if (shapeless) {
            return matchesShapeless(grid);
        }

        // Calcula a largura e altura reais do desenho da receita
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;

        // Desliza o retângulo da receita por todos os deslocamentos (offsets) possíveis dentro da grelha 3x3.
        // Exemplo: Um desenho 1x2 (paus) será testado em 3 colunas (offsetX: 0, 1, 2) e 2 linhas (offsetY: 0, 1).
        for (int offsetX = 0; offsetX <= 3 - width; offsetX++) {
            for (int offsetY = 0; offsetY <= 3 - height; offsetY++) {
                if (matchesAtOffset(grid, offsetX, offsetY, width, height)) {
                    return true; // Encontrou uma posição válida!
                }
            }
        }
        return false;
    }

    /**
     * Compara a grelha do jogador com a receita deslocada para a posição (offsetX, offsetY).
     * Garante também que todos os restantes slots fora da área da receita estão completamente vazios.
     */
    private boolean matchesAtOffset(Container grid, int offsetX, int offsetY, int width, int height) {
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                // Converte a posição atual da grelha para a coordenada relativa dentro do desenho da receita
                int subX = x - offsetX;
                int subY = y - offsetY;
                Predicate<Item> expected = null;

                // Se (x, y) estiver dentro da área ocupada pela receita deslocada, obtém a regra esperada do pattern
                if (subX >= 0 && subY >= 0 && subX < width && subY < height) {
                    expected = pattern.get((minX + subX) + (minY + subY) * 3);
                }

                Item inSlot = grid.getItem(x + y * 3);

                // Validação: se não era esperado item (seja espaço vazio no desenho ou fora dele), o slot tem de ser null
                if (expected == null) {
                    if (inSlot != null) return false;
                } else {
                    // Testa se o item do slot cumpre a regra (ex.: nome exato ou qualquer tábua de madeira)
                    if (inSlot == null || !expected.test(inSlot)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Valida receitas onde a posição dos ingredientes na grelha é irrelevante.
     * Compara apenas se existem exatamente os mesmos itens e nas mesmas quantidades.
     */
    private boolean matchesShapeless(Container grid) {
        List<Item> gridItems = new ArrayList<>();

        // Recolhe todos os itens presentes na grelha
        for (int i = 0; i < 9; i++) {
            Item inSlot = grid.getItem(i);
            if (inSlot != null) {
                gridItems.add(inSlot);
            }
        }

        // Se o número total de slots ocupados for diferente do número de ingredientes, falha logo
        if (gridItems.size() != requiredItems.size()) return false;

        // Vai testando cada regra contra os itens da grelha e remove o primeiro que corresponder;
        // se nenhuma opção servir para alguma regra, a receita é inválida.
        for (Predicate<Item> req : requiredItems) {
            boolean matched = false;
            for (int i = 0; i < gridItems.size(); i++) {
                if (req.test(gridItems.get(i))) {
                    gridItems.remove(i);
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }
        return gridItems.isEmpty();
    }

    /**
     * Cria uma nova instância do item resultante com a quantidade definida na receita.
     *
     * @return o item criado
     */
    public Item createResult() {
        Item item = resultFactory.get();
        item.setQuantity(resultQuantity);
        return item;
    }
}
