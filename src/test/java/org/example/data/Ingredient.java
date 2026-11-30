package org.example.data;

import java.math.BigDecimal;

/**
 * @param searchTerm  what we type in the "Add Ingredient" box
 * @param id          the number shown in front of the result (stable, unlike the long name)
 * @param namePrefix  how the ingredient name starts once it is in the recipe (UI truncates long names)
 * @param amount      quantity to type
 * @param unit        expected unit (new rows default to g)
 * @param allergen    allergen this ingredient is expected to bring (for the optional allergen check)
 */
public record Ingredient(String searchTerm, String id, String namePrefix, String amount, String unit, String allergen) {

    /** Only valid for unit g with 0% waste: grams == amount, shown with 2 decimals. */
    public String expectedGrams() {
        return new BigDecimal(amount).setScale(2).toPlainString();
    }
}
