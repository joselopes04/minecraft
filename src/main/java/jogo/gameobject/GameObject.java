package jogo.gameobject;

import jogo.framework.math.Vec3;

/**
 * Engine-neutral base for all game objects used by students.
 * Stores only identity and logical position; rendering/physics is handled by engine AppStates.
 */
public abstract class GameObject implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;               // nenhuma subclasse o usa diretamente: getName()
    protected Vec3 position = new Vec3();    // as subclasses movem-se através dele (IA, física)

    protected GameObject(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /**
     * Devolve a posição lógica do objeto.
     *
     * @return uma cópia da posição; alterá-la não move o objeto (use {@link #setPosition})
     */
    public Vec3 getPosition() {
        return new Vec3(position.x, position.y, position.z);
    }

    public void setPosition(Vec3 pos) {
        this.position.set(pos);
    }

    public void setPosition(float x, float y, float z) {
        this.position.set(x, y, z);
    }
}
