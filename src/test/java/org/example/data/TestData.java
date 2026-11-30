package org.example.data;

import org.example.config.Config;

import java.util.List;

public final class TestData {

    private TestData() {
    }

    // IDs/names were taken from the live search dropdown (USDA list).
    // The last argument is the allergen name as the US label prints it in its "Contains:" line.
    public static final Ingredient ALMONDS =
            new Ingredient("almonds", "12061", "Nuts, almonds", "100", "g", "Almond");
    public static final Ingredient WHEAT_FLOUR =
            new Ingredient("flour", "20080", "Wheat flour, whole-grain", "100", "g", "Wheat");
    public static final Ingredient COCONUT_MILK =
            new Ingredient("coconut milk", "12117", "Nuts, coconut milk, raw", "100", "g", "Coconut");

    /** The three allergen ingredients the suite adds (order matters: 1st, 2nd, 3rd ingredient). */
    public static final List<Ingredient> ALLERGEN_INGREDIENTS = List.of(ALMONDS, WHEAT_FLOUR, COCONUT_MILK);

    /** Name prefixes the cleanup is allowed to delete: only the ingredients this suite adds. */
    public static final List<String> CLEANUP_PREFIXES = List.of(
            ALMONDS.namePrefix(),
            WHEAT_FLOUR.namePrefix(),
            COCONUT_MILK.namePrefix()
    );

    /**
     * The 9 original ingredients of the sample recipe. Cleanup NEVER deletes these and the suite
     * verifies they are all still there after cleanup. Only checked for the demo recipe.
     */
    private static final List<String> DEMO_BASELINE = List.of(
            "Butter, without salt",
            "Sugars, granulated",
            "Sugars, brown",
            "Egg, whole, raw, fresh",
            "Vanilla extract",
            "Wheat flour, white, all-purpose",
            "Leavening agents, baking soda",
            "Leavening agents, baking powder",
            "Semi Sweet Chocolate Chips"
    );

    public static List<String> baselinePrefixes() {
        return Config.recipeName().equals(Config.DEMO_RECIPE_NAME) ? DEMO_BASELINE : List.of();
    }
}
