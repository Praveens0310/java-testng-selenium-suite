Feature: Dashboard data correctness
  Live market data on the dashboard should be internally consistent:
  prices in USD, change direction matching its styling, liquidity numeric.

  Background:
    Given I open the Crypto Market Tracker dashboard
    And the live data arrives

  Scenario: Rank-1 asset row is well formed
    Then the rank-1 row has 7 cells
    And the rank-1 price starts with "$"

  Scenario: Change direction matches the styling on every row
    Then every row's 24h-change sign matches its up-or-down class

  Scenario: Liquidity ratios are numbers
    Then every row's liquidity value is a number greater than or equal to 0

  Scenario: Daily summary names a gainer and a loser
    Then the daily summary names a top gainer and a top loser
