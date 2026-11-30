package org.example.pages;

import org.example.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends BasePage {

    // DOM: inputs found by placeholder ("Enter Your Email" / "Enter Your Password").
    private static final By EMAIL = By.cssSelector("input[placeholder='Enter Your Email']");
    private static final By PASSWORD = By.cssSelector("input[placeholder='Enter Your Password']");
    // DOM: <button type="submit" class="button sign-in-button is-primary"><span>Sign in</span></button>
    private static final By SIGN_IN = By.cssSelector("button.sign-in-button");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        driver.get(Config.BASE_URL + "/sign-in");
        visible(EMAIL);
        return this;
    }

    public RecipesPage loginAs(String email, String password) {
        clearAndType(EMAIL, email);
        clearAndType(PASSWORD, password);
        click(SIGN_IN);
        wait.until(ExpectedConditions.urlContains("/recipes"));
        return new RecipesPage(driver);
    }
}


