package jogo.gameobject.item;

/**
 * Uma receita de crafting está mal definida (por exemplo, não tem 9 posições).
 * Herda de IllegalArgumentException, por isso os catch existentes continuam a funcionar.
 * Uma grelha que não corresponde a nenhuma receita não é um erro: aí devolve-se null.
 */
public class InvalidRecipeException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    /**
     * Cria a exceção com a descrição do erro na receita.
     *
     * @param message o que está mal na receita (ex.: "A receita não tem resultado.")
     */
    public InvalidRecipeException(String message) {
        super(message);
    }
}
