package jogo.gameobject.item;
import jogo.voxel.VoxelPalette;

public class BucketItem extends Item {
    /**
     * O que o balde tem dentro.
     * <p>
     * Os nomes WATER_ID / LAVA_ID ficam assim de propósito: a serialização guarda os enums pelo nome,
     * e mudá-los impedia os saves existentes com baldes de carregar.
     */
    public enum Content {
        EMPTY("bucket", -1),
        WATER_ID("water_bucket", VoxelPalette.WATER_ID),
        LAVA_ID("lava_bucket", VoxelPalette.LAVA_ID);

        private final String itemName;
        private final int blockId;

        Content(String itemName, int blockId) {
            this.itemName = itemName;
            this.blockId = blockId;
        }

        /** @return nome do item balde com este conteúdo (ex.: "water_bucket") */
        public String getItemName() { return itemName; }

        /** @return id do bloco líquido que o balde despeja, ou -1 se estiver vazio */
        public int getBlockId() { return blockId; }

        /** Conteúdo que corresponde ao bloco líquido indicado, ou EMPTY se o balde não o puder apanhar. */
        public static Content fromBlockId(int blockId) {
            for (Content content : values()) {
                if (content != EMPTY && content.getBlockId() == blockId) return content;
            }
            return EMPTY;
        }
    }

    private final Content content;

    public BucketItem(Content content) {
        super(content.getItemName(), content == Content.EMPTY ? 16 : 1, 1);
        this.content = content;
    }

    public Content getContent() { return content; }

    @Override
    public Item copyWithQuantity(int quantity) {
        BucketItem copy = new BucketItem(content);
        copy.setQuantity(quantity);
        return copy;
    }
}

