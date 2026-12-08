package com.praveen.crypto.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Page Object for the live Crypto Market Tracker dashboard.
 *
 * Target under test: https://praveens0310.github.io/crypto-market-tracker/
 * (the static GitHub Pages dashboard from the crypto-market-tracker repo).
 * Data loads asynchronously from the CoinGecko public API, so every
 * data-dependent accessor waits for rows to appear first.
 */
public class DashboardPage {

    public static final String URL = "https://praveens0310.github.io/crypto-market-tracker/";

    public static final List<String> EXPECTED_HEADERS = List.of(
            "#",
            "Asset",
            "Price (USD)",
            "24h change",
            "24h volume (USD)",
            "Market cap (USD)",
            "Liquidity: 24h vol / mkt cap"
    );

    private final WebDriver driver;

    public DashboardPage(WebDriver driver) {
        this.driver = driver;
    }

    public DashboardPage open() {
        driver.get(URL);
        return this;
    }

    public String title() {
        return driver.getTitle();
    }

    public String heading() {
        return driver.findElement(By.tagName("h1")).getText();
    }

    public String statusText() {
        return driver.findElement(By.id("status")).getText();
    }

    /** Waits until the "Loading…" status is replaced (live data or an error). */
    public String waitForStatusUpdate(int timeoutSeconds) {
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds)).until(
                d -> !d.findElement(By.id("status")).getText().equals("Loading…"));
        return statusText();
    }

    /** Waits until at least one asset row has rendered, then returns all rows. */
    public List<WebElement> waitForRows(int timeoutSeconds) {
        new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds)).until(
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("#rows tr")));
        return rows();
    }

    public List<String> tableHeaders() {
        return driver.findElements(By.cssSelector("table thead th"))
                .stream().map(WebElement::getText).toList();
    }

    public List<WebElement> rows() {
        return driver.findElements(By.cssSelector("#rows tr"));
    }

    public static List<String> rowCells(WebElement row) {
        return row.findElements(By.tagName("td"))
                .stream().map(WebElement::getText).toList();
    }

    /** The CSS class ("up" / "down") of the 24h-change cell of a row. */
    public static String rowChangeClass(WebElement row) {
        return row.findElements(By.tagName("td")).get(3).getAttribute("class");
    }

    /** The numeric 24h-change value (without the trailing %) of a row. */
    public static double rowChangeValue(WebElement row) {
        String text = row.findElements(By.tagName("td")).get(3).getText()
                .replace("%", "").replace(",", "").trim();
        return Double.parseDouble(text);
    }

    public List<WebElement> cards() {
        return driver.findElements(By.cssSelector("#cards .card"));
    }

    public List<String> cardValues() {
        return cards().stream()
                .map(c -> c.findElement(By.tagName("b")).getText())
                .toList();
    }

    public String summaryText() {
        return driver.findElement(By.id("summary")).getText();
    }

    public String alertsText() {
        return driver.findElement(By.id("alerts")).getText();
    }

    public String footerText() {
        List<WebElement> muted = driver.findElements(By.cssSelector("p.muted"));
        return muted.get(muted.size() - 1).getText();
    }

    /** Pixels the document overflows the viewport by (0 = no overflow). */
    public long horizontalOverflowPx() {
        Object result = ((org.openqa.selenium.JavascriptExecutor) driver)
                .executeScript("return document.documentElement.scrollWidth - window.innerWidth;");
        return ((Number) result).longValue();
    }
}
