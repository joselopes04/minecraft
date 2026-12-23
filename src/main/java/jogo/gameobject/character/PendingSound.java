package jogo.gameobject.character;

/**
 * Som que um NPC quer tocar no próximo frame. A lógica de jogo só o marca; a camada de
 * rendering/áudio lê-o e limpa-o com {@link #consume()}. Antes, cada NPC com sons repetia isto (#118).
 */
public class PendingSound implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    /** Caminho do som pendente; null = nenhum som. */
    private String path;

    /** Cria sem nenhum som pendente. */
    public PendingSound() {}

    /**
     * Marca o som, substituindo o que estiver pendente.
     *
     * @param path caminho do som nos assets
     */
    public void set(String path) {
        this.path = path;
    }

    /**
     * Marca o som só se não houver outro pendente (ex.: o gemido não tapa um ataque).
     *
     * @param path caminho do som nos assets
     */
    public void setIfEmpty(String path) {
        if (this.path == null) this.path = path;
    }

    /**
     * Lê o som pendente e limpa-o.
     *
     * @return o som pendente, ou null se não houver
     */
    public String consume() {
        String sound = path;
        path = null;
        return sound;
    }

    /** Esquece o som pendente sem o tocar. */
    public void clear() {
        path = null;
    }
}
