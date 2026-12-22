package jogo.appstate; // ADICIONADO: mesmo package do PlayerAppState

import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.PhysicsRayTestResult;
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

    public PlayerCharacterControl(float halfWidth, float height, float mass) { // ADICIONADO: halfWidth = metade da largura do jogador
        super(halfWidth, height, mass); // ADICIONADO: o construtor original chama o getShape() de baixo
    }

    private static final float FLOAT_ACCELERATION = 30f; // m/s², para não mudar de velocidade de repente

    private volatile boolean floating = false;
    private volatile float floatSpeed = 0f;
    private final Vector3f tmpVelocity = new Vector3f();
    private final Vector3f tmpGravity = new Vector3f();

    /** Faz o jogador flutuar com esta velocidade vertical (m/s), sem precisar de chão como o jump(). */
    public void startFloating(float verticalSpeed) {
        floatSpeed = verticalSpeed;
        floating = true;
    }

    /** Volta a deixar a gravidade atuar normalmente. */
    public void stopFloating() {
        floating = false;
    }

    // ---------- Deteção de chão nos cantos da caixa ----------
    // O BetterCharacterControl deteta o chão com uma esfera a descer do centro, pensada para a cápsula.
    // Com a caixa, na beira de um bloco o canto está apoiado mas a esfera não toca em nada,
    // e o jogador não conseguia saltar. Aqui lançam-se 5 raios (centro + 4 cantos) para baixo.
    private static final float GROUND_RAY_UP = 0.1f;    // os raios começam um pouco acima dos pés (dentro da caixa)
    private static final float GROUND_RAY_DOWN = 0.1f;  // e acabam um pouco abaixo dos pés
    private static final float CORNER_INSET = 0.02f;    // cantos ligeiramente para dentro, para não apanhar paredes encostadas

    private volatile boolean cornerSupported = false; // algum dos 5 raios tocou no chão
    private volatile boolean jumpRequested = false;
    private final Vector3f feet = new Vector3f();
    private final Vector3f rayFrom = new Vector3f();
    private final Vector3f rayTo = new Vector3f();
    private final Vector3f tmpImpulse = new Vector3f();

    /** No chão se a esfera original ou qualquer canto da caixa estiver apoiado. */
    @Override
    public boolean isOnGround() {
        return super.isOnGround() || cornerSupported;
    }

    @Override
    public void jump() {
        jumpRequested = true;
        super.jump();
    }

    // Lança um raio vertical em (x, z) junto aos pés; true se tocar em algo que não seja o próprio jogador
    private boolean rayHitsGround(PhysicsSpace space, float x, float z) {
        rayFrom.set(x, feet.y + GROUND_RAY_UP, z);
        rayTo.set(x, feet.y - GROUND_RAY_DOWN, z);
        for (PhysicsRayTestResult r : space.rayTest(rayFrom, rayTo)) {
            if (r.getCollisionObject() != getRigidBody()) return true;
        }
        return false;
    }

    private boolean checkCornersOnGround(PhysicsSpace space) {
        getRigidBody().getPhysicsLocation(feet); // a posição do corpo é a dos pés (a caixa está deslocada para cima)
        float h = getFinalRadius() - CORNER_INSET;
        return rayHitsGround(space, feet.x, feet.z)
                || rayHitsGround(space, feet.x + h, feet.z + h)
                || rayHitsGround(space, feet.x + h, feet.z - h)
                || rayHitsGround(space, feet.x - h, feet.z + h)
                || rayHitsGround(space, feet.x - h, feet.z - h);
    }

    @Override
    public void prePhysicsTick(PhysicsSpace space, float timeStep) {
        cornerSupported = checkCornersOnGround(space);
        boolean wantJump = jumpRequested;
        jumpRequested = false;

        super.prePhysicsTick(space, timeStep); // salta sozinho se a esfera original detetar chão

        // Na beira de um bloco só os cantos estão apoiados: o super não salta, por isso aplica-se aqui o impulso
        if (wantJump && cornerSupported && !super.isOnGround() && getRigidBody().isDynamic()) {
            getRigidBody().applyCentralImpulse(getJumpForce(tmpImpulse));
        }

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
