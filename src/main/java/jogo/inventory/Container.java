package jogo.inventory;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.Arrays;

import jogo.gameobject.item.Item;

/**
 * Modelo de dados genérico para inventários no jogo.
 * Encapsula o título do contentor e um conjunto fixo de slots que armazenam instâncias de Item.
 * Segue o Princípio da Responsabilidade Única (SRP): apenas armazena e manipula itens,
 * sem qualquer dependência ou lógica gráfica da interface.
 */
public class Container implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String title;
    private final Item[] slots;
    private ContainerKind kind; // não é final: nos saves antigos é preenchido em readObject

    /**
     * Cria um novo contentor com um tipo, um título e número de slots definido.
     *
     * @param kind  Tipo do contentor (decide o comportamento e o layout na interface).
     * @param title Nome visível do contentor (ex: "Baú", "Fornalha").
     * @param size  Quantidade total de compartimentos (mínimo 1).
     */
    public Container(ContainerKind kind, String title, int size) {
        this.kind = kind != null ? kind : ContainerKind.GENERIC;
        this.title = title != null ? title : "Inventário";
        this.slots = new Item[Math.max(1, size)];
    }

    /** Saves antigos não têm o campo kind: deduz-se do título uma única vez, ao carregar. */
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (kind == null) kind = ContainerKind.fromLegacyTitle(title);
    }

    /** Retorna o tipo do contentor. */
    public ContainerKind getKind() {
        return kind;
    }

    /** Retorna o título do contentor. */
    public String getTitle() {
        return title;
    }

    /** Retorna o número total de slots disponíveis. */
    public int getSize() {
        return slots.length;
    }

    /**
     * Obtém o item armazenado no slot indicado.
     * 
     * @param slot Índice do compartimento (0 a size - 1).
     * @return O Item no slot ou null se estiver vazio ou fora dos limites.
     */
    public Item getItem(int slot) {
        if (slot < 0 || slot >= slots.length) return null;
        return slots[slot];
    }

    /**
     * Define ou substitui o item no slot especificado.
     * 
     * @param slot Índice do compartimento.
     * @param item Item a guardar (ou null para esvaziar).
     */
    public void setItem(int slot, Item item) {
        if (slot >= 0 && slot < slots.length) {
            slots[slot] = item;
        }
    }

    /**
     * Insere o item fornecido no contentor com suporte a empilhamento (stacking):
     * 1. Tenta primeiro juntar a quantidade a pilhas existentes do mesmo tipo que ainda tenham espaço.
     * 2. Caso sobre quantidade, procura o primeiro slot vazio.
     *
     * @param item Item (ou pilha) a adicionar.
     * @return true se toda a quantidade foi guardada; false se não coube tudo (a quantidade restante fica em {@code item}).
     */
    public boolean addItem(Item item) {
        return addItem(item, slots.length);
    }

    /**
     * Tenta adicionar um item ao contentor, limitando a inserção aos primeiros {@code slotLimit} slots.
     *
     * @param item      Item (ou pilha) a adicionar.
     * @param slotLimit Número máximo de slots a considerar (a partir do índice 0).
     * @return true se toda a quantidade foi guardada; false se não coube tudo.
     */
    public boolean addItem(Item item, int slotLimit) {
        if (item == null || item.getQuantity() <= 0) return false;
        int limit = Math.min(Math.max(0, slotLimit), slots.length);

        // 1ª passagem: empilhar em slots existentes do mesmo tipo
        for (int i = 0; i < limit; i++) {
            Item existing = slots[i];
            if (existing != null && existing.canStackWith(item)) {
                int space = existing.getMaxStackSize() - existing.getQuantity();
                if (space > 0) {
                    int toMove = Math.min(space, item.getQuantity());
                    existing.addQuantity(toMove);
                    item.addQuantity(-toMove);
                    if (item.getQuantity() <= 0) {
                        return true;
                    }
                }
            }
        }

        // 2ª passagem: colocar o restante em slots vazios
        for (int i = 0; i < limit; i++) {
            if (slots[i] == null) {
                if (item.getQuantity() <= item.getMaxStackSize()) {
                    slots[i] = item;
                    return true;
                } else {
                    Item split = item.copyWithQuantity(item.getMaxStackSize());
                    slots[i] = split;
                    item.addQuantity(-item.getMaxStackSize());
                }
            }
        }

        return item.getQuantity() <= 0;
    }

    /** Retorna true se nenhum slot tiver itens. */
    public boolean isEmpty() {
        for (Item item : slots) {
            if (item != null && item.getQuantity() > 0) return false;
        }
        return true;
    }

    /**
     * Esvazia todos os slots do contentor.
     */
    public void clear() {
        Arrays.fill(slots, null);
    }
}
