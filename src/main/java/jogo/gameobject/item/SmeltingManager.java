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

/**
 * Gere as receitas de fusão (Input -> Result) e a duração dos combustíveis da Fornalha.
 * Reutiliza a mesma lógica de Predicate<Item> usada em CraftingRecipe.
 */
public class SmeltingManager {

    public static final float SMELT_TIME_SECONDS = 5.0f; // Tempo para fundir 1 unidade 

    private record SmeltRecipe(Predicate<Item> input, Supplier<Item> resultFactory) { }
    private record FuelEntry(Predicate<Item> fuel, float burnSeconds) { }

    private static final List<SmeltRecipe> RECIPES = new ArrayList<>();
    private static final List<FuelEntry> FUELS = new ArrayList<>();

    static {
        // --- RECEITAS---
        // Exemplo 1: Qualquer tronco de madeira (LOG) -> 1 carvão vegetal (CharcoalItem)
        RECIPES.add(new SmeltRecipe(
            item -> item instanceof FamilyItem<?> f && f.getPart() == WoodPart.LOG,
            () -> new CharcoalItem()
        ));

        // Exemplo 2: Pedra natural -> pedra polida (ajusta/adiciona minérios e areia conforme os teus Items)
        RECIPES.add(new SmeltRecipe(
            item -> item instanceof FamilyItem<?> f && f.getPart() == StonePart.RAW,
            () -> new FamilyItem<>(StoneType.STONE, StonePart.POLISHED)
        ));

        // Minérios (OrePart.ORE e DEEPSLATE_ORE) -> quantidade aleatória do recurso quando fundido
        addOreRecipe(OreType.COAL, CoalItem::new, 2, 8);
        addOreRecipe(OreType.IRON, IronIngotItem::new, 2, 6);
        addOreRecipe(OreType.GOLD, GoldIngotItem::new, 1, 6);
        addOreRecipe(OreType.EMERALD, EmeraldItem::new, 1, 4);
        addOreRecipe(OreType.DIAMOND, DiamondItem::new, 1, 3);

        

        // --- COMBUSTÍVEIS (tempo em segundos que 1 unidade mantém a fornalha acesa) ---
        // Paus: 0.5x de uma fundição
        FUELS.add(new FuelEntry(item -> "stick".equals(item.getName()), SMELT_TIME_SECONDS * 0.5f));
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
        FUELS.add(new FuelEntry(
            item -> "coal".equals(item.getName()) || "charcoal".equals(item.getName()),
            SMELT_TIME_SECONDS * 8.0f
));
        FUELS.add(new FuelEntry(
            item -> "coal_block".equals(item.getName()) || "charcoal_block".equals(item.getName()),
            SMELT_TIME_SECONDS * 32.0f
        ));
    }

    private static void addOreRecipe(OreType ore, Supplier<Item> factory, int min, int max) {
        RECIPES.add(new SmeltRecipe(
            item -> item instanceof FamilyItem<?> f && f.getFamily() == ore
                    && (f.getPart() == OrePart.ORE || f.getPart() == OrePart.DEEPSLATE_ORE),
            () -> {
                Item result = factory.get();
                result.setQuantity(ThreadLocalRandom.current().nextInt(min, max + 1));
                return result;
            }
        ));
    }

    /** Devolve o resultado correspondente ao item no INPUT_SLOT, ou null se não for fundível. */
    public static Item findSmeltResult(Item input) {
        if (input == null) return null;
        for (SmeltRecipe recipe : RECIPES) {
            if (recipe.input().test(input)) {
                return recipe.resultFactory().get();
            }
        }
        return null;
    }

    /** Devolve a duração em segundos do combustível, ou 0f se o item não arder. */
    public static float getFuelDuration(Item item) {
        if (item == null) return 0f;
        for (FuelEntry entry : FUELS) {
            if (entry.fuel().test(item)) {
                return entry.burnSeconds();
            }
        }
        return 0f;
    }

    public static boolean isFuel(Item item) {
        return getFuelDuration(item) > 0f;
    }
}
