package jogo.gameobject.character;

/**
 * Som que um NPC quer tocar no próximo frame. A lógica de jogo só o marca; a camada de
 * rendering/áudio lê-o e limpa-o com {@link #consume()}. Antes, cada NPC com sons repetia isto (#118).
 */
public class PendingSound implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private String path; // null = nenhum som

    /** Marca o som, substituindo o que estiver pendente. */
    public void set(String path) {
        this.path = path;
    }

    /** Marca o som só se não houver outro pendente (ex.: o gemido não tapa um ataque). */
    public void setIfEmpty(String path) {
        if (this.path == null) this.path = path;
    }

    /** @return o som pendente (ou null) e limpa-o */
    public String consume() {
        String sound = path;
        path = null;
        return sound;
    }

    public void clear() {
        path = null;
    }
}
