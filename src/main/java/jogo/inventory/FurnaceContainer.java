package jogo.inventory;

import jogo.config.WorldConfig;
import jogo.gameobject.item.Item;
import jogo.gameobject.item.SmeltingManager;
import jogo.voxel.blocks.FurnaceBlockType;

/**
 * Contentor da fornalha: além dos 3 slots, guarda o estado da queima e da fundição.
 * Cada fornalha tem o seu, por isso continua a trabalhar com a janela fechada
 * e o progresso é gravado com o mundo.
 */
public class FurnaceContainer extends Container {
    private static final long serialVersionUID = 1L;

    /** Segundos de combustível que ainda restam. */
    private float burnRemaining = 0f;
    /** Duração total do combustível atual, em segundos (para a barra). */
    private float maxBurn = 0f;
    /** Segundos de fundição do item atual. */
    private float smeltProgress = 0f;

    // Muda sempre que os itens mudam por causa da fundição, para a interface saber quando redesenhar
    private transient int revision = 0;

    /** Cria uma fornalha vazia e apagada. */
    public FurnaceContainer() {
        super(ContainerKind.FURNACE, FurnaceBlockType.CONTAINER_TITLE,FurnaceBlockType.SIZE);
    }

    /**
     * Converte uma fornalha de um save antigo (Container simples), mantendo os itens.
     *
     * @param old o contentor antigo
     * @return nova fornalha com os mesmos itens
     */
    public static FurnaceContainer from(Container old) {
        FurnaceContainer furnace = new FurnaceContainer();
        for (int i = 0; i < furnace.getSize(); i++) {
            furnace.setItem(i, old.getItem(i));
        }
        return furnace;
    }

    /**
     * Avança a combustão e a fundição.
     *
     * @param tpf tempo desde o último frame, em segundos
     */
    public void tick(float tpf) {
        burnRemaining = Math.max(0f, burnRemaining - tpf);

        Item input = getItem(FurnaceBlockType.INPUT_SLOT);
        Item result = getItem(FurnaceBlockType.RESULT_SLOT);
        Item expected = SmeltingManager.findSmeltResult(input);
        boolean canOutput = expected != null && (result == null
                || (result.canStackWith(expected)
                    && result.getQuantity() + expected.getQuantity() <= result.getMaxStackSize()));

        // Só gasta combustível se houver algo válido para fundir
        if (canOutput && !isLit()) igniteFuel();

        if (!canOutput || !isLit()) {
            smeltProgress = 0f;
            return;
        }

        smeltProgress += tpf;
        if (smeltProgress >= WorldConfig.Crafting.SMELT_TIME_SECONDS) {
            smeltProgress = 0f;
            consumeOne(FurnaceBlockType.INPUT_SLOT, null);
            if (result == null) {
                setItem(FurnaceBlockType.RESULT_SLOT, expected);
            } else {
                result.addQuantity(expected.getQuantity());
            }
            revision++;
        }
    }

    private void igniteFuel() {
        Item fuel = getItem(FurnaceBlockType.FUEL_SLOT);
        float duration = SmeltingManager.getFuelDuration(fuel);
        if (duration <= 0f) return;

        burnRemaining = duration;
        maxBurn = duration;
        consumeOne(FurnaceBlockType.FUEL_SLOT, SmeltingManager.getFuelRemainder(fuel));
        revision++;
    }

    /** Gasta 1 unidade do slot; quando a pilha acaba, fica lá o resto (ou nada, se for null). */
    private void consumeOne(int slot, Item remainder) {
        Item item = getItem(slot);
        item.addQuantity(-1);
        if (item.getQuantity() <= 0) setItem(slot, remainder);
    }

    /**
     * Diz se a fornalha está a arder.
     *
     * @return true se ainda tem combustível a queimar
     */
    public boolean isLit() { return burnRemaining > 0f; }

    /**
     * Combustível restante.
     *
     * @return fração de 0 a 1
     */
    public float getBurnRatio() { return maxBurn > 0f ? burnRemaining / maxBurn : 0f; }

    /**
     * Progresso da fundição atual.
     *
     * @return fração de 0 a 1
     */
    public float getSmeltRatio() { return smeltProgress / WorldConfig.Crafting.SMELT_TIME_SECONDS; }

    /**
     * Contador que muda quando a fundição altera os itens (a interface redesenha quando muda).
     *
     * @return a revisão atual
     */
    public int getRevision() { return revision; }
}
