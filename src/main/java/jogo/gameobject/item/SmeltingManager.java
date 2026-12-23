package jogo.gameobject.item;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.Supplier;

import jogo.voxel.OrePart;
import jogo.voxel.OreType;
import jogo.voxel.StonePart;
import jogo.voxel.StoneType;
import jogo.voxel.WoodPart;

import static jogo.config.WorldConfig.Crafting.SMELT_TIME_SECONDS;

/**
 * Gere as receitas de fusão (Input -&gt; Result) e a duração dos combustíveis da Fornalha.
 * Reutiliza a mesma lógica de {@code Predicate<Item>} usada em {@link CraftingRecipe}.
 */
public class SmeltingManager {

    /** Cria o gestor (as receitas e os métodos são estáticos). */
    public SmeltingManager() {}

    private record SmeltRecipe(Predicate<Item> input, Supplier<Item> resultFactory) { }
    /** remainder: o que fica no slot depois de gasto o combustível (null = nada). */
    private record FuelEntry(Predicate<Item> fuel, float burnSeconds, Supplier<Item> remainder) {
        FuelEntry(Predicate<Item> fuel, float burnSeconds) { this(fuel, burnSeconds, () -> null); }
    }

    private static final List<SmeltRecipe> RECIPES = new ArrayList<>();
    private static final List<FuelEntry> FUELS = new ArrayList<>();

    static {
        // --- RECEITAS---
        // Qualquer tronco de madeira (LOG) -> 1 carvão vegetal (CHARCOAL)
        RECIPES.add(new SmeltRecipe(
            item -> item instanceof FamilyItem<?> f && f.getPart() == WoodPart.LOG,
            () -> new SimpleItem(SimpleItemType.CHARCOAL)
        ));

        // Pedra natural -> versão polida da mesma pedra (ex. granito -> granito polido).
        // Pedras sem versão polida (tufo, calcite) não se fundem.
        for (StoneType stone : StoneType.values()) {
            if (!stone.hasPart(StonePart.POLISHED)) continue;
            RECIPES.add(new SmeltRecipe(
                item -> item instanceof FamilyItem<?> f && f.getFamily() == stone && f.getPart() == StonePart.RAW,
                () -> new FamilyItem<>(stone, StonePart.POLISHED)
            ));
        }

        // Minérios (OrePart.ORE e DEEPSLATE_ORE) -> quantidade aleatória do recurso quando fundido
        addOreRecipe(OreType.COAL, SimpleItemType.COAL, OreType.COAL_DROP_MIN, OreType.COAL_DROP_MAX);
        addOreRecipe(OreType.IRON, SimpleItemType.IRON_INGOT, 2, 6);
        addOreRecipe(OreType.GOLD, SimpleItemType.GOLD_INGOT, 1, 6);
        addOreRecipe(OreType.EMERALD, SimpleItemType.EMERALD, 1, 4);
        addOreRecipe(OreType.DIAMOND, SimpleItemType.DIAMOND, 1, 3);

        // --- COMBUSTÍVEIS (tempo em segundos que 1 unidade mantém a fornalha acesa) ---
        // Paus: 0.5x de uma fundição
        FUELS.add(new FuelEntry(item -> SimpleItemType.is(item, SimpleItemType.STICK), SMELT_TIME_SECONDS * 0.5f));
        // Qualquer tábua de madeira: 1.5x
        FUELS.add(new FuelEntry(
            item -> item instanceof FamilyItem<?> f && f.getPart() == WoodPart.PLANKS,
            SMELT_TIME_SECONDS * 1.5f
        ));
        // Qualquer tronco de madeira: 1.5x
        FUELS.add(new FuelEntry(
            item -> item instanceof FamilyItem<?> f && f.getPart() == WoodPart.LOG,
            SMELT_TIME_SECONDS * 1.5f
        ));
        // Carvão e carvão vegetal: 8x
        FUELS.add(new FuelEntry(
            item -> SimpleItemType.is(item, SimpleItemType.COAL, SimpleItemType.CHARCOAL),
            SMELT_TIME_SECONDS * 8.0f
        ));
        // Bloco de carvão: 32x
        FUELS.add(new FuelEntry(
            item -> item instanceof FamilyItem<?> f && f.getFamily() == OreType.COAL && f.getPart() == OrePart.BLOCK,
            SMELT_TIME_SECONDS * 32.0f
        ));
        // Balde de lava: 20x, e devolve o balde vazio
        FUELS.add(new FuelEntry(
            item -> item instanceof BucketItem b && b.getContent() == BucketItem.Content.LAVA_ID,
            SMELT_TIME_SECONDS * 20.0f,
            () -> new BucketItem(BucketItem.Content.EMPTY)
        ));
    }

    private static void addOreRecipe(OreType ore, SimpleItemType resource, int min, int max) {
        RECIPES.add(new SmeltRecipe(
            item -> item instanceof FamilyItem<?> f && f.getFamily() == ore
                    && f.getPart() instanceof OrePart p && p.isRawOre(),
            () -> new SimpleItem(resource, ThreadLocalRandom.current().nextInt(min, max + 1))
        ));
    }

    /**
     * Devolve o resultado correspondente ao item no INPUT_SLOT.
     *
     * @param input item a fundir (pode ser null)
     * @return novo item resultado, ou null se não for fundível
     */
    public static Item findSmeltResult(Item input) {
        if (input == null) return null;
        for (SmeltRecipe recipe : RECIPES) {
            if (recipe.input().test(input)) {
                return recipe.resultFactory().get();
            }
        }
        return null;
    }

    /**
     * Devolve a duração do combustível.
     *
     * @param item item a queimar (pode ser null)
     * @return segundos que uma unidade arde, ou 0f se o item não arder
     */
    public static float getFuelDuration(Item item) {
        if (item == null) return 0f;
        for (FuelEntry entry : FUELS) {
            if (entry.fuel().test(item)) {
                return entry.burnSeconds();
            }
        }
        return 0f;
    }

    /**
     * Devolve o item que sobra ao gastar o combustível (ex. balde vazio).
     *
     * @param item combustível gasto (pode ser null)
     * @return o item que sobra, ou null se não sobrar nada
     */
    public static Item getFuelRemainder(Item item) {
        if (item == null) return null;
        for (FuelEntry entry : FUELS) {
            if (entry.fuel().test(item)) {
                return entry.remainder().get();
            }
        }
        return null;
    }

    /**
     * Diz se um item serve de combustível na fornalha.
     *
     * @param item item a testar (pode ser null)
     * @return true se o item arde
     */
    public static boolean isFuel(Item item) {
        return getFuelDuration(item) > 0f;
    }
}
