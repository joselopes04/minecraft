package jogo.gameobject.item;
import jogo.voxel.VoxelPalette;

/**
 * Balde: vazio apanha água ou lava; cheio despeja o líquido no mundo.
 */
public class BucketItem extends Item {
    /**
     * O que o balde tem dentro.
     * <p>
     * Os nomes WATER_ID / LAVA_ID ficam assim de propósito: a serialização guarda os enums pelo nome,
     * e mudá-los impedia os saves existentes com baldes de carregar.
     */
    public enum Content {
        /** Balde vazio (empilha até 16). */
        EMPTY("bucket", -1),
        /** Balde de água. */
        WATER_ID("water_bucket", VoxelPalette.WATER_ID),
        /** Balde de lava. */
        LAVA_ID("lava_bucket", VoxelPalette.LAVA_ID);

        private final String itemName;
        private final int blockId;

        Content(String itemName, int blockId) {
            this.itemName = itemName;
            this.blockId = blockId;
        }

        /**
         * Nome do item balde com este conteúdo.
         *
         * @return o nome (ex.: "water_bucket")
         */
        public String getItemName() { return itemName; }

        /**
         * Id do bloco líquido que o balde despeja.
         *
         * @return o id do bloco, ou -1 se estiver vazio
         */
        public int getBlockId() { return blockId; }

        /**
         * Conteúdo que corresponde ao bloco líquido indicado.
         *
         * @param blockId id do bloco
         * @return o conteúdo, ou EMPTY se o balde não o puder apanhar
         */
        public static Content fromBlockId(int blockId) {
            for (Content content : values()) {
                if (content != EMPTY && content.getBlockId() == blockId) return content;
            }
            return EMPTY;
        }
    }

    /** O que o balde tem dentro. */
    private final Content content;

    /**
     * Cria um balde (1 unidade).
     *
     * @param content o que o balde tem dentro
     */
    public BucketItem(Content content) {
        super(content.getItemName(), content == Content.EMPTY ? 16 : 1, 1);
        this.content = content;
    }

    /**
     * Devolve o que o balde tem dentro.
     *
     * @return o conteúdo
     */
    public Content getContent() { return content; }

    @Override
    public Item copyWithQuantity(int quantity) {
        BucketItem copy = new BucketItem(content);
        copy.setQuantity(quantity);
        return copy;
    }
}

