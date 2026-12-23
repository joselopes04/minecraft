package jogo.appstate; // ADICIONADO: mesmo package do PlayerAppState

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.BoxCollisionShape; // ADICIONADO: forma de caixa do Bullet
import com.jme3.bullet.collision.shapes.CollisionShape; // ADICIONADO: tipo base das formas de colisão
import com.jme3.bullet.collision.shapes.CompoundCollisionShape; // ADICIONADO: permite deslocar a caixa para cima
import com.jme3.bullet.control.BetterCharacterControl; // ADICIONADO: classe original que vamos estender
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

/**
 * BetterCharacterControl com uma caixa em vez de cápsula (como no Minecraft).
 * Sem pés redondos, o jogador não é empurrado para cima ao saltar encostado a um bloco.
 */
public class PlayerCharacterControl extends BetterCharacterControl { // ADICIONADO: herda andar, saltar, gravidade, chão... só muda a forma

    /**
     * Cria o controlo com uma caixa de colisão.
     *
     * @param halfWidth metade da largura do jogador
     * @param height altura total do jogador
     * @param mass massa do corpo (kg)
     */
    public PlayerCharacterControl(float halfWidth, float height, float mass) { // ADICIONADO: halfWidth = metade da largura do jogador
        super(halfWidth, height, mass); // ADICIONADO: o construtor original chama o getShape() de baixo
    }

    private static final float FLOAT_ACCELERATION = 30f; // m/s², para não mudar de velocidade de repente

    private volatile boolean floating = false;
    private volatile float floatSpeed = 0f;
    private final Vector3f tmpVelocity = new Vector3f();
    private final Vector3f tmpGravity = new Vector3f();

    /**
     * Faz o jogador flutuar com esta velocidade vertical, sem precisar de chão como o jump().
     *
     * @param verticalSpeed velocidade vertical pretendida (m/s)
     */
    public void startFloating(float verticalSpeed) {
        floatSpeed = verticalSpeed;
        floating = true;
    }

    /** Volta a deixar a gravidade atuar normalmente. */
    public void stopFloating() {
        floating = false;
    }

    @Override
    public void prePhysicsTick(PhysicsSpace space, float timeStep) {
        super.prePhysicsTick(space, timeStep);
        if (!floating) return;
        // Tem de ser depois do super: ao andar, ele repõe a velocidade do passo anterior
        getRigidBody().getLinearVelocity(tmpVelocity);
        float maxChange = FLOAT_ACCELERATION * timeStep;
        tmpVelocity.y += FastMath.clamp(floatSpeed - tmpVelocity.y, -maxChange, maxChange);
        tmpVelocity.y -= getGravity(tmpGravity).y * timeStep; // anula a gravidade deste passo
        getRigidBody().setLinearVelocity(tmpVelocity);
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
