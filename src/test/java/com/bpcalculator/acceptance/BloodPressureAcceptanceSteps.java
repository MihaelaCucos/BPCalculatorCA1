package com.bpcalculator.acceptance;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.junit.jupiter.api.Assertions;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;

import java.time.Duration;

public class BloodPressureAcceptanceSteps {
    @Value("${local.server.port}")
    private int port;

    @Value("${e2e.base-url:}")
    private String configuredBaseUrl;

    private WebDriver browser;

    @Before
    public void startBrowser() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage");
        String chromeBinary = System.getenv("CHROME_BIN");
        if (chromeBinary != null && !chromeBinary.isBlank()) {
            options.setBinary(chromeBinary);
        }
        browser = new ChromeDriver(options);
        String baseUrl = configuredBaseUrl.isBlank()
                ? "http://127.0.0.1:" + port
                : configuredBaseUrl;
        browser.get(baseUrl);
    }

    @Given("I have opened the blood pressure calculator")
    public void calculatorIsOpen() {
        Assertions.assertTrue(browser.getTitle().contains("BPCalculator"));
    }

    @When("I submit a reading with systolic {int} and diastolic {int}")
    public void submitReading(int systolic, int diastolic) {
        WebElement systolicInput = browser.findElement(By.id("systolic"));
        systolicInput.clear();
        systolicInput.sendKeys(Integer.toString(systolic));

        WebElement diastolicInput = browser.findElement(By.id("diastolic"));
        diastolicInput.clear();
        diastolicInput.sendKeys(Integer.toString(diastolic));

        Assertions.assertEquals(Integer.toString(systolic), systolicInput.getDomProperty("value"));
        Assertions.assertEquals(Integer.toString(diastolic), diastolicInput.getDomProperty("value"));
        browser.findElement(By.id("form1")).submit();
    }

    @Then("the calculator displays category {string}")
    public void categoryIsDisplayed(String category) {
        new WebDriverWait(browser, Duration.ofSeconds(5))
                .until(driver -> driver.getPageSource().contains(category));
    }

    @Then("the calculator displays validation message {string}")
    public void validationMessageIsDisplayed(String message) {
        new WebDriverWait(browser, Duration.ofSeconds(5))
                .until(driver -> driver.getPageSource().contains(message));
    }

    @After
    public void stopBrowser() {
        if (browser != null) {
            browser.quit();
        }
    }
}
