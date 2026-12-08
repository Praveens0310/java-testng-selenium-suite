# Test-design techniques used in this suite

The suite is built around the live Crypto Market Tracker dashboard, so the
techniques below are applied to real, observable behaviour — not to mocked
data. Each technique maps to named tests.

## 1. Equivalence partitioning

| Partition | Representative | Tests |
|---|---|---|
| Desktop viewport (1280x800) | Default driver | All `DashboardUiTest` tests except the mobile one |
| Mobile viewport (390x844) | `newMobileDriver()` | `rowsRenderOnMobileViewport` |

The mobile partition is where the known defect lives: at 390px the
7-column table overflows the viewport (BUG-001, already recorded by the
Python suite). This suite asserts rows still render on mobile; it does not
assert no-overflow on mobile, because that would fail against the open bug.

## 2. Boundary value analysis

- **Exactly 20 rows** — the dashboard promises "top 20"; `exactlyTwentyRowsRender`
  asserts the count is 20, not "at least 1".
- **Rank-1 row** — first row: 7 cells, rank cell "1", price starts with "$".
- **Liquidity = 0** — `liquidityRatiosAreNumeric` asserts every ratio parses
  and is >= 0 (a ratio can legitimately be 0.0000 for an illiquid asset).

## 3. Decision table — 24h-change sign vs CSS class

| Condition | Expected class |
|---|---|
| change > 0 (displayed) | `up` (green) |
| change < 0 (displayed) | `down` (red) |
| change displays as 0 / -0 | either — the dashboard styles from the raw, unrounded value, so a raw -0.004 displays as "-0" with class `down`; the test skips displayed-zero rows rather than asserting the wrong rule |

`changeDirectionClassMatchesSign` checks the rule on **every** row, and the
Cucumber scenario "Change direction matches the styling on every row" states
the same rule in Gherkin. A null change renders "—"; the dashboard's JS
treats null as `>= 0` (`'up'`), and the Java accessor would fail loudly on
"—" rather than silently passing — an honest failure if the API ever
returns a null change.

## 4. State transition — status text

`Loading…` -> `Live data fetched <date>` (or the CoinGecko error message).
`statusLeavesLoading` waits for the transition and asserts the end state.
A CoinGecko outage makes this test fail honestly instead of passing on
stale data.

## 5. Negative testing (API layer)

- `GET /posts/999999` -> **404** (`getMissingPostReturns404`).
- POST returns **201** with an echoed body and a generated id.
- Query-parameter filtering: `userId=1` returns exactly 10 posts, all
  belonging to user 1; `completed=false` returns only open todos.

## 6. Schema / contract checks (API layer)

Field presence and types are asserted on every response (`id`,
`userId`, `title`, `body` non-empty; nested `address.city` and
`company.name` on users). No fixed price or content values are asserted
on the live dashboard — prices move constantly, so the UI tests assert
structure, formatting and internal consistency instead.
