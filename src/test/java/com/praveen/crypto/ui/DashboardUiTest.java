package com.praveen.crypto.ui;

import com.praveen.crypto.config.DriverFactory;
import com.praveen.crypto.pages.DashboardPage;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.List;

/**
 * TestNG UI suite for the live Crypto Market Tracker dashboard.
 *
 * Test-design techniques applied (see docs/test-design.md):
 * - Equivalence partitioning: desktop (1280x800) vs mobile (390x844) viewports.
 * - Boundary value analysis: exactly 20 rows, rank-1 row, first/last cells.
 * - Decision table: 24h-change sign -> "up" / "down" CSS class.
 * - State transition: status "Loading…" -> live-data status.
 *
 * Runs against the LIVE dashboard and the LIVE CoinGecko API: no data is
 * mocked, so a CoinGecko outage or rate limit fails the data tests honestly
 * rather than silently passing. Assertions check structure, formatting and
 * internal consistency — not fixed price values, which move constantly.
 */
public class DashboardUiTest {

    private WebDriver driver;
    private DashboardPage page;

    @BeforeMethod
    public void setUp() {
        driver = DriverFactory.newDesktopDriver();
        page = new DashboardPage(driver).open();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        DriverFactory.quit(driver);
        driver = null;
    }

    @Test(description = "Page title names the Crypto Market Tracker")
    public void titleNamesCryptoMarketTracker() {
        Assert.assertTrue(page.title().contains("Crypto Market Tracker"),
                "Unexpected title: " + page.title());
    }

    @Test(description = "H1 heading is present and names the tracker")
    public void headingIsVisible() {
        String heading = page.heading();
        Assert.assertFalse(heading.isBlank(), "H1 heading is empty");
        Assert.assertTrue(heading.contains("Crypto Market Tracker"),
                "Unexpected heading: " + heading);
    }

    @Test(description = "Table has exactly the 7 expected column headers, in order")
    public void tableHeadersMatchExpectedSeven() {
        Assert.assertEquals(page.tableHeaders(), DashboardPage.EXPECTED_HEADERS);
    }

    @Test(description = "State transition: status leaves 'Loading…' once data (or an error) arrives")
    public void statusLeavesLoading() {
        String status = page.waitForStatusUpdate(30);
        Assert.assertNotEquals(status, "Loading…", "Status never left 'Loading…'");
        Assert.assertTrue(status.startsWith("Live data fetched"),
                "Expected live-data status, got: " + status);
    }

    @Test(description = "Boundary value: exactly 20 asset rows render (top 20 by market cap)")
    public void exactlyTwentyRowsRender() {
        List<WebElement> rows = page.waitForRows(30);
        Assert.assertEquals(rows.size(), 20, "Expected exactly 20 rows, got " + rows.size());
    }

    @Test(description = "Boundary value: rank-1 row has 7 cells and a USD price")
    public void rankOneRowHasSevenCellsAndDollarPrice() {
        List<WebElement> rows = page.waitForRows(30);
        List<String> cells = DashboardPage.rowCells(rows.get(0));
        Assert.assertEquals(cells.size(), 7, "Rank-1 row cells: " + cells);
        Assert.assertEquals(cells.get(0), "1", "Rank-1 row should start with rank 1");
        Assert.assertTrue(cells.get(2).startsWith("$"),
                "Rank-1 price should start with $: " + cells.get(2));
    }

    @Test(description = "Decision table: every row's 24h-change sign matches its up/down class")
    public void changeDirectionClassMatchesSign() {
        List<WebElement> rows = page.waitForRows(30);
        for (WebElement row : rows) {
            double change = DashboardPage.rowChangeValue(row);
            // Edge case: a raw change of e.g. -0.004 displays as "-0", which
            // parses as -0.0, while the dashboard styles it from the raw
            // value. A displayed zero is therefore consistent with either
            // class; only non-zero displayed values pin the class down.
            if (change == 0.0) {
                continue;
            }
            String cssClass = DashboardPage.rowChangeClass(row);
            if (change > 0) {
                Assert.assertEquals(cssClass, "up",
                        "Positive change must be class 'up': " + change);
            } else {
                Assert.assertEquals(cssClass, "down",
                        "Negative change must be class 'down': " + change);
            }
        }
    }

    @Test(description = "All 4 summary cards render with a non-empty value")
    public void summaryCardsRenderWithValues() {
        page.waitForRows(30);
        List<WebElement> cards = page.cards();
        Assert.assertEquals(cards.size(), 4, "Expected 4 summary cards, got " + cards.size());
        for (String value : page.cardValues()) {
            Assert.assertFalse(value.isBlank(), "A summary card value is empty");
        }
    }

    @Test(description = "Daily summary names a top gainer and a top loser")
    public void dailySummaryNamesGainerAndLoser() {
        page.waitForRows(30);
        String summary = page.summaryText();
        Assert.assertTrue(summary.contains("Top gainer:"), "Summary: " + summary);
        Assert.assertTrue(summary.contains("Top loser:"), "Summary: " + summary);
    }

    @Test(description = "Alerts section is present and states the big-movers rule")
    public void alertsSectionIsPresent() {
        page.waitForRows(30);
        String alerts = page.alertsText();
        Assert.assertFalse(alerts.isBlank(), "Alerts section is empty");
        Assert.assertTrue(alerts.contains("No asset moved") || alerts.contains("% in 24h"),
                "Unexpected alerts text: " + alerts);
    }

    @Test(description = "Footer attributes the data to the CoinGecko public API")
    public void footerAttributesCoinGecko() {
        Assert.assertTrue(page.footerText().contains("CoinGecko"),
                "Footer: " + page.footerText());
    }

    @Test(description = "No horizontal overflow on the desktop viewport")
    public void noHorizontalOverflowOnDesktop() {
        page.waitForRows(30);
        // scrollWidth - innerWidth is 0 with no overflow; it goes negative
        // when a vertical scrollbar is present (innerWidth counts the
        // scrollbar, scrollWidth does not). Only a positive value is overflow.
        Assert.assertTrue(page.horizontalOverflowPx() <= 0,
                "Page overflows the desktop viewport by "
                        + page.horizontalOverflowPx() + "px");
    }

    @Test(description = "Liquidity column parses as a number on every row")
    public void liquidityRatiosAreNumeric() {
        List<WebElement> rows = page.waitForRows(30);
        for (WebElement row : rows) {
            String liquidity = DashboardPage.rowCells(row).get(6);
            try {
                double value = Double.parseDouble(liquidity);
                Assert.assertTrue(value >= 0, "Liquidity must be >= 0: " + liquidity);
            } catch (NumberFormatException e) {
                Assert.fail("Liquidity cell is not numeric: '" + liquidity + "'");
            }
        }
    }

    @Test(description = "Equivalence partition: rows still render on the 390px mobile viewport")
    public void rowsRenderOnMobileViewport() {
        DriverFactory.quit(driver);
        driver = DriverFactory.newMobileDriver();
        page = new DashboardPage(driver).open();
        List<WebElement> rows = page.waitForRows(30);
        Assert.assertEquals(rows.size(), 20, "Expected 20 rows on mobile, got " + rows.size());
    }
}
