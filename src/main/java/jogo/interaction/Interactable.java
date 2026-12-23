package jogo.interaction;

/**
 * Qualquer entidade do mundo (ex: Item caído, NPC) ou bloco voxel (ex: BlocoInteragivel)
 * que implemente esta interface pode ser ativado quando o jogador olha para esse bloco e
 * pressiona a tecla de interação ('E').
 */
public interface Interactable {

    /**
     * Executa a lógica de interação com base no contexto fornecido.
     * 
     * @param ctx posição do bloco (se houver) e o jogador (contexto que inclui o mundo, inventário, etc.)
     * @return CONSUME se a interação foi tratada com sucesso; PASS se deve permitir outras interações
     */
    InteractionResult interact(InteractionContext ctx);
}
