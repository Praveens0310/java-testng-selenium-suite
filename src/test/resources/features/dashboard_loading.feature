Feature: Dashboard loading
  The Crypto Market Tracker dashboard should load its structure and live
  data for a visitor.

  Background:
    Given I open the Crypto Market Tracker dashboard

  Scenario: Page structure loads
    Then the page title contains "Crypto Market Tracker"
    And the table has the 7 expected column headers

  Scenario: Live data replaces the loading status
    When the live data arrives
    Then the status no longer says "Loading…"
    And exactly 20 asset rows are shown

  Scenario: Summary cards appear with values
    When the live data arrives
    Then 4 summary cards are shown with non-empty values
