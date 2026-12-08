package com.praveen.crypto.bdd.steps;

import com.praveen.crypto.config.DriverFactory;
import com.praveen.crypto.pages.DashboardPage;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;

import java.util.List;

/**
 * Cucumber glue for the dashboard features. Reuses the same DashboardPage
 * Page Object as the TestNG UI suite — one page object, two runners.
 */
public class DashboardSteps {

    private WebDriver driver;
    private DashboardPage page;

    @Before
    public void setUp() {
        driver = DriverFactory.newDesktopDriver();
        page = new DashboardPage(driver);
    }

    @After
    public void tearDown() {
        DriverFactory.quit(driver);
        driver = null;
    }

    @Given("I open the Crypto Market Tracker dashboard")
    public void openDashboard() {
        page.open();
    }

    @When("the live data arrives")
    public void liveDataArrives() {
        page.waitForRows(30);
    }

    @Then("the page title contains {string}")
    public void titleContains(String expected) {
        Assert.assertTrue(page.title().contains(expected),
                "Title: " + page.title());
    }

    @Then("the table has the 7 expected column headers")
    public void tableHasExpectedHeaders() {
        Assert.assertEquals(page.tableHeaders(), DashboardPage.EXPECTED_HEADERS);
    }

    @Then("the status no longer says {string}")
    public void statusNoLongerSays(String text) {
        String status = page.waitForStatusUpdate(30);
        Assert.assertNotEquals(status, text, "Status never changed");
    }

    @Then("exactly {int} asset rows are shown")
    public void exactlyRowsShown(int expected) {
        Assert.assertEquals(page.rows().size(), expected);
    }

    @Then("{int} summary cards are shown with non-empty values")
    public void summaryCardsShown(int expected) {
        Assert.assertEquals(page.cards().size(), expected);
        for (String value : page.cardValues()) {
            Assert.assertFalse(value.isBlank(), "A summary card value is empty");
        }
    }

    @Then("the rank-1 row has {int} cells")
    public void rankOneRowHasCells(int expected) {
        List<WebElement> rows = page.rows();
        Assert.assertFalse(rows.isEmpty(), "No rows rendered");
        Assert.assertEquals(DashboardPage.rowCells(rows.get(0)).size(), expected);
    }

    @Then("the rank-1 price starts with {string}")
    public void rankOnePriceStartsWith(String prefix) {
        String price = DashboardPage.rowCells(page.rows().get(0)).get(2);
        Assert.assertTrue(price.startsWith(prefix), "Rank-1 price: " + price);
    }

    @Then("every row's 24h-change sign matches its up-or-down class")
    public void changeSignMatchesClass() {
        for (WebElement row : page.rows()) {
            double change = DashboardPage.rowChangeValue(row);
            // See DashboardUiTest: a displayed zero is consistent with
            // either class because the dashboard styles from the raw value.
            if (change == 0.0) {
                continue;
            }
            String cssClass = DashboardPage.rowChangeClass(row);
            Assert.assertEquals(cssClass, change > 0 ? "up" : "down",
                    "Change " + change + " has class " + cssClass);
        }
    }

    @Then("every row's liquidity value is a number greater than or equal to 0")
    public void liquidityValuesAreNumbers() {
        for (WebElement row : page.rows()) {
            double value = Double.parseDouble(DashboardPage.rowCells(row).get(6));
            Assert.assertTrue(value >= 0, "Liquidity: " + value);
        }
    }

    @Then("the daily summary names a top gainer and a top loser")
    public void summaryNamesGainerAndLoser() {
        String summary = page.summaryText();
        Assert.assertTrue(summary.contains("Top gainer:"), "Summary: " + summary);
        Assert.assertTrue(summary.contains("Top loser:"), "Summary: " + summary);
    }
}
