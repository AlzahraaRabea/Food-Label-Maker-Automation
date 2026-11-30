package org.example.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.time.Duration;

/**
 * The "free demo" popup. This class deliberately has NO method that clicks Subscribe:
 * the assessment forbids subscribing, so the suite cannot do it by accident.
 */
public class FreeDemoPopup extends BasePage {

    public static final String EXPECTED_TEXT =
            "You are using the free demo version, Subscribe to unlock your recipe and create many more!";

    // DOM: div.modal.is-active > ... > section.modal-card-body > div.mx-auto >
    //        <div class="size-24 green-text bold"> You are using the free demo version, ... </div>
    private static final String MODAL = "//div[contains(@class,'modal') and contains(@class,'is-active')]";

    private static final By MESSAGE = By.xpath(
            MODAL + "//div[contains(@class,'green-text') and contains(normalize-space(.), 'free demo version')]");

    // The popup offers "Continue Demo Recipe" (closes it, stays in the free demo) and "Subscribe To A Plan".
    // We only ever use the first one.
    private static final By CONTINUE_DEMO_RECIPE = By.xpath(
            MODAL + "//button[normalize-space(.)='Continue Demo Recipe']");

    public FreeDemoPopup(WebDriver driver) {
        super(driver);
    }

    public boolean appearsWithin(Duration timeout) {
        return appearsWithin(MESSAGE, timeout);
    }

    public boolean isVisibleNow() {
        return !driver.findElements(MESSAGE).isEmpty() && driver.findElement(MESSAGE).isDisplayed();
    }

    public String text() {
        return visible(MESSAGE).getText().replaceAll("\\s+", " ").trim();
    }

    public void close() {
        click(CONTINUE_DEMO_RECIPE);
    }

    public boolean isGone() {
        return disappears(MESSAGE);
    }
}