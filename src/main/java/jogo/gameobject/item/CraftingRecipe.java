package jogo.gameobject.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import jogo.inventory.Container;

/**
 * Representa uma receita de crafting numa grelha 3x3 (9 slots).
 * Cada posição do array 'pattern' guarda o nome do item necessário (ou null para slot vazio).
 *Suporta receitas com formato deslocável (ou seja, em qualquer posição válida e livre da grelha)
 * assim como receitas sem formato fixo (shapeless).
 */
public class CraftingRecipe {

    private final String[] pattern; // 9 posições (grelha 3x3)
    private final Supplier<Item> resultFactory;
    private final int resultQuantity;

    // Define se a receita ignora o formato/posição dos itens (true) ou se exige uma ordem específica (false).
    private final boolean shapeless;

    //Coordenadas mínimas e máximas ocupadas pelos itens no array 3x3 (caixa delimitadora / bounding box).
    // Permitem isolar o "desenho" real da receita ignorando linhas ou colunas vazias à volta.
    private int minX = 3, minY = 3, maxX = -1, maxY = -1;

    //Lista com os nomes de todos os itens exigidos (usada para validação rápida e no modo shapeless).
    private final List<String> requiredItems = new ArrayList<>();

    /**
     * Assume por defeito que a receita tem um formato fixo (shapeless = false).
     */
    public CraftingRecipe(String[] pattern, Supplier<Item> resultFactory, int resultQuantity) {
        this(pattern, resultFactory, resultQuantity, false);
    }

    /**
     *Permite criar receitas onde a posição dos itens não importa (shapeless = true).
     */
    public CraftingRecipe(String[] pattern, Supplier<Item> resultFactory, int resultQuantity, boolean shapeless) {
        if (pattern == null || pattern.length != 9) {
            throw new IllegalArgumentException("A receita 3x3 deve ter exatamente 9 posições.");
        }
        this.pattern = pattern;
        this.resultFactory = resultFactory;
        this.resultQuantity = resultQuantity;
        this.shapeless = shapeless;

        // Calcula automaticamente a área útil da receita assim que ela é criada
        calculateBounds();
    }

    /**
     * Analisa o array de 9 posições e determina os limites mínimos e máximos (posição na grelha) ocupados pelos itens.
     * Exemplo: Se uma receita tiver 2 blocos na vertical no canto superior esquerdo (indices 0 e 3),
     * os limites serão minX=0, maxX=0, minY=0, maxY=1 (largura 1, altura 2).
     */
    private void calculateBounds() {
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                // Converte coordenadas 2D (x, y) no índice 1D do array (0..8)
                String item = pattern[x + y * 3];
                if (item != null) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                    requiredItems.add(item);
                }
            }
        }
    }

    /**
     *Verifica se os 9 slots do contentor correspondem a esta receita.
     * Em vez de exigir posições fixas, testa todas as posições válidas onde o desenho cabe na grelha.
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
     *Compara a grelha do jogador com a receita deslocada para a posição (offsetX, offsetY).
     * Garante também que todos os restantes slots fora da área da receita estão completamente vazios.
     */
    private boolean matchesAtOffset(Container grid, int offsetX, int offsetY, int width, int height) {
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                // Converte a posição atual da grelha para a coordenada relativa dentro do desenho da receita
                int subX = x - offsetX;
                int subY = y - offsetY;
                String expectedName = null;

                // Se (x, y) estiver dentro da área ocupada pela receita deslocada, obtém o item esperado do pattern
                if (subX >= 0 && subY >= 0 && subX < width && subY < height) {
                    expectedName = pattern[(minX + subX) + (minY + subY) * 3];
                }

                Item inSlot = grid.getItem(x + y * 3);

                // Validação: se não era esperado item (seja espaço vazio no desenho ou fora dele), o slot tem de ser null
                if (expectedName == null) {
                    if (inSlot != null) return false;
                } else {
                    if (inSlot == null || !expectedName.equals(inSlot.getName())) {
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
        List<String> gridItems = new ArrayList<>();

        // Recolhe o nome de todos os itens presentes na grelha
        for (int i = 0; i < 9; i++) {
            Item inSlot = grid.getItem(i);
            if (inSlot != null) {
                gridItems.add(inSlot.getName());
            }
        }

        // Se o número total de slots ocupados for diferente do número de ingredientes, falha logo
        if (gridItems.size() != requiredItems.size()) return false;

        // Vai removendo um a um da lista temporária; se algum ingrediente faltar, a receita é inválida
        for (String req : requiredItems) {
            if (!gridItems.remove(req)) {
                return false;
            }
        }
        return gridItems.isEmpty();
    }

    /** Cria uma nova instância do item resultante com a quantidade definida na receita. */
    public Item createResult() {
        Item item = resultFactory.get();
        item.setQuantity(resultQuantity);
        return item;
    }
}
