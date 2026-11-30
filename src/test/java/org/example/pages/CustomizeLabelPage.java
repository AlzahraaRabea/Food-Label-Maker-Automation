package org.example.pages;

import org.example.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Customize Label tab, "Allergen Compliance Map" section. */
public class CustomizeLabelPage extends BasePage {

    // DOM (verified): the section is a tab/button with this text.
    private static final By ALLERGEN_MAP_TAB = By.xpath("//*[normalize-space(text())='Allergen Compliance Map']");
    // DOM (verified): table.ac-table, one tr per allergen, name in td.ac-col-original span.ac-original-name.
    private static final By MAP_TABLE = By.cssSelector("table.ac-table");

    public CustomizeLabelPage(WebDriver driver) {
        super(driver);
    }

    public CustomizeLabelPage openAllergenMap() {
        click(ALLERGEN_MAP_TAB);
        visible(MAP_TABLE);
        return this;
    }

    private static By row(String allergen) {
        return By.xpath("//table[contains(@class,'ac-table')]//tr[td[contains(@class,'ac-col-original')]"
                + "//span[contains(@class,'ac-original-name')][normalize-space(.)=" + lit(allergen) + "]]");
    }

    /** Waits (bounded) for the allergen's row, because the map loads after the tab opens. */
    public boolean listsAllergen(String allergen) {
        return appearsWithin(row(allergen), Config.timeout());
    }

    /** "Shown" or "Hidden", as written in the row's Visibility column. */
    public String visibilityOf(String allergen) {
        String text = visible(row(allergen)).getText();
        if (text.contains("Hidden")) return "Hidden";
        if (text.contains("Shown")) return "Shown";
        return "unknown (" + text.replaceAll("\\s+", " ").trim() + ")";
    }
}
