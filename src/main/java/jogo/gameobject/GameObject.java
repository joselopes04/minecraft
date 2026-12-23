package jogo.gameobject;

import jogo.framework.math.Vec3;

/**
 * Engine-neutral base for all game objects used by students.
 * Stores only identity and logical position; rendering/physics is handled by engine AppStates.
 */
public abstract class GameObject implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    /** Nome do objeto; nenhuma subclasse o usa diretamente: getName(). */
    private final String name;
    /** Posição lógica; as subclasses movem-se através dela (IA, física). */
    protected Vec3 position = new Vec3();

    /**
     * Cria o objeto na origem.
     *
     * @param name nome do objeto (ex.: "Player", "Zombie")
     */
    protected GameObject(String name) {
        this.name = name;
    }

    /**
     * Devolve o nome do objeto.
     *
     * @return o nome dado na criação
     */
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

    /**
     * Move o objeto para a posição dada (copia as coordenadas).
     *
     * @param pos nova posição
     */
    public void setPosition(Vec3 pos) {
        this.position.set(pos);
    }

    /**
     * Move o objeto para as coordenadas dadas.
     *
     * @param x nova coordenada x
     * @param y nova coordenada y
     * @param z nova coordenada z
     */
    public void setPosition(float x, float y, float z) {
        this.position.set(x, y, z);
    }
}
