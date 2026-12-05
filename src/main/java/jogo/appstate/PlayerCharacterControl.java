package jogo.appstate; // ADICIONADO: mesmo package do PlayerAppState

import com.jme3.bullet.collision.shapes.BoxCollisionShape; // ADICIONADO: forma de caixa do Bullet
import com.jme3.bullet.collision.shapes.CollisionShape; // ADICIONADO: tipo base das formas de colisão
import com.jme3.bullet.collision.shapes.CompoundCollisionShape; // ADICIONADO: permite deslocar a caixa para cima
import com.jme3.bullet.control.BetterCharacterControl; // ADICIONADO: classe original que vamos estender

/**
 * BetterCharacterControl com uma caixa em vez de cápsula (como no Minecraft).
 * Sem pés redondos, o jogador não é empurrado para cima ao saltar encostado a um bloco.
 */
public class PlayerCharacterControl extends BetterCharacterControl { // ADICIONADO: herda andar, saltar, gravidade, chão... só muda a forma

    public PlayerCharacterControl(float halfWidth, float height, float mass) { // ADICIONADO: halfWidth = metade da largura do jogador
        super(halfWidth, height, mass); // ADICIONADO: o construtor original chama o getShape() de baixo
    }

    @Override
    protected CollisionShape getShape() { // ADICIONADO: substitui a cápsula pela caixa
        float halfWidth = getFinalRadius(); // ADICIONADO: metade da largura (o "raio" passado no construtor)
        float height = getFinalHeight(); // ADICIONADO: altura total do jogador
        BoxCollisionShape box = new BoxCollisionShape(halfWidth, height / 2f, halfWidth); // ADICIONADO: caixa de 0.6 x 1.8 x 0.6 (valores são metades)
        CompoundCollisionShape result = new CompoundCollisionShape(1); // ADICIONADO: forma composta para poder deslocar a caixa
        result.addChildShape(box, 0f, height / 2f, 0f); // ADICIONADO: sobe a caixa para os pés ficarem na posição do jogador (como a cápsula original)
        return result; // ADICIONADO: o BetterCharacterControl passa a usar esta caixa
    }
}
