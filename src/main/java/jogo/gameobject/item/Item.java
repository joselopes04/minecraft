package jogo.gameobject.item;

import java.util.Objects;

import jogo.gameobject.GameObject;
import jogo.interaction.Interactable;
import jogo.interaction.InteractionContext;
import jogo.interaction.InteractionResult;

/**
 * Classe base para todos os itens representáveis no jogo.
 * Estende GameObject e implementa Interactable para permitir que qualquer item
 * largado ou posicionado no cenário 3D responda a interações quando mirado pelo jogador.
 * Suporta empilhamento (stacking estilo Minecraft), textura de inventário e associação opcional a um bloco.
 */
public abstract class Item extends GameObject implements Interactable {

    /** Quantidade máxima padrão de itens numa mesma pilha (stack), estilo Minecraft. */
    public static final int DEFAULT_MAX_STACK = 64;

    /** Unidades nesta pilha (entre 0 e maxStackSize). */
    private int quantity;
    /** Máximo de unidades numa pilha (1 = não empilha). */
    private final int maxStackSize;

    /**
     * Cria 1 unidade de um item que empilha até DEFAULT_MAX_STACK.
     *
     * @param name nome do item (e da textura)
     */
    protected Item(String name) {
        this(name, DEFAULT_MAX_STACK, 1);
    }

    /**
     * Cria uma pilha de itens.
     *
     * @param name nome do item (e da textura)
     * @param maxStackSize máximo por pilha (pelo menos 1)
     * @param quantity quantidade inicial, limitada entre 0 e maxStackSize
     */
    protected Item(String name, int maxStackSize, int quantity) {
        super(name);
        this.maxStackSize = Math.max(1, maxStackSize);
        this.quantity = Math.max(0, Math.min(quantity, this.maxStackSize));
    }

    /**
     * Retorna a quantidade atual nesta pilha de itens.
     *
     * @return número de unidades
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Define a quantidade nesta pilha, limitada entre 0 e o máximo permitido.
     *
     * @param quantity nova quantidade
     */
    public void setQuantity(int quantity) {
        this.quantity = Math.max(0, Math.min(quantity, maxStackSize));
    }

    /**
     * Adiciona (ou subtrai, se negativo) unidades à pilha atual.
     *
     * @param delta unidades a somar (negativo para tirar)
     */
    public void addQuantity(int delta) {
        setQuantity(this.quantity + delta);
    }

    /**
     * Retorna o limite máximo de empilhamento deste tipo de item.
     *
     * @return máximo de unidades por pilha
     */
    public int getMaxStackSize() {
        return maxStackSize;
    }

    /**
     * Verifica se este item pode ser empilhado (stacked) com outro item.
     * Requer que sejam da mesma classe e tenham o mesmo nome identificador.
     *
     * @param other o outro item (pode ser null)
     * @return true se podem ficar na mesma pilha
     */
    public boolean canStackWith(Item other) {
        if (other == null || this.maxStackSize <= 1) return false;
        return this.getClass().equals(other.getClass())
                && Objects.equals(this.getName(), other.getName());
    }

    /**
     * Caminho da textura 3D usada para representar o item em qualquer container (inventário, baús, entre outros).
     *
     * @return caminho da textura ({@code Textures/Items/<nome>.png})
     */
    public String getTexturePath() {
        return "Textures/Items/" + getName().toLowerCase() + ".png";
    }

    /**
     * Retorna o ID do bloco correspondente na VoxelPalette caso este item possa ser colocado no mundo.
     *
     * @return o id do bloco, ou -1 se não for um item colocável
     */
    public byte getBlockId() {
        return -1;
    }

    /**
     * Cria uma nova instância do mesmo tipo de item com a quantidade especificada
     * (útil para dividir pilhas no inventário).
     *
     * @param quantity quantidade da cópia
     * @return o novo item
     */
    public abstract Item copyWithQuantity(int quantity);

    /**
     * Por omissão o item não reage (PASS), deixando a interação seguir para o bloco
     * atrás ou para o inventário pessoal. Subclasses com lógica própria
     * (ex: apanhar o item) redefinem este método e devolvem CONSUME.
     */
    @Override
    public InteractionResult interact(InteractionContext ctx) {
        return InteractionResult.PASS;
    }
}
