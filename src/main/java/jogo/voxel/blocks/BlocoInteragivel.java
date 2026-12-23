package jogo.voxel.blocks;

import jogo.interaction.Interactable;
import jogo.voxel.VoxelBlockType;

/**
 * Classe base abstrata para blocos voxel que suportam interação.
 * Combina a definição de tipo de bloco do mundo (VoxelBlockType) com o contrato
 * polimórfico de interação (Interactable).
 * Subclasses como Baú ou Fornalha devem estender esta classe e implementar
 * o método interact(InteractionContext ctx).
 */
public abstract class BlocoInteragivel extends VoxelBlockType implements Interactable {

    /**
     * Cria um bloco interagível com a mesma textura em todas as faces.
     *
     * @param name nome identificador do tipo de bloco (usado para localizar texturas, como "bau" ou "fornalha")
     */
    protected BlocoInteragivel(String name) {
        super(name);
    }

    /**
     * Permite texturas diferentes por face (_top, _side, _front, _bottom).
     *
     * @param name nome identificador do tipo de bloco (usado para localizar texturas)
     * @param multiTexture true para usar uma textura por face
     */
    protected BlocoInteragivel(String name, boolean multiTexture) {
        super(name, multiTexture);
    }
}
