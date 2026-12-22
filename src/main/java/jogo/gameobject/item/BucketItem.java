package jogo.gameobject.item;
import jogo.voxel.VoxelPalette;

public class BucketItem extends Item {
    public enum Content {
        EMPTY("bucket", -1),
        WATER_ID("water_bucket", VoxelPalette.WATER_ID),
        LAVA_ID("lava_bucket", VoxelPalette.LAVA_ID);

        public final String itemName;
        public final int blockId;

        Content(String itemName, int blockId) {
            this.itemName = itemName;
            this.blockId = blockId;
        }

        /** Conteúdo que corresponde ao bloco líquido indicado, ou EMPTY se o balde não o puder apanhar. */
        public static Content fromBlockId(int blockId) {
            for (Content content : values()) {
                if (content != EMPTY && content.blockId == blockId) return content;
            }
            return EMPTY;
        }
    }

    private final Content content;

    public BucketItem(Content content) {
        super(content.itemName, content == Content.EMPTY ? 16 : 1, 1);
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

