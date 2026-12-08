# Java TestNG Selenium Suite — Crypto Market Tracker

A Java + Selenium + TestNG + Maven UI suite (Page Object Model) for the live
Crypto Market Tracker dashboard, Rest Assured API tests against
JSONPlaceholder, and Cucumber-JVM BDD features over the same flows — with a
Jenkins pipeline that runs the whole suite.

Built to close a real skill gap: the author had a Python/pytest Selenium
suite ([selenium-automation-crypto-dashboard](https://github.com/Praveens0310/selenium-automation-crypto-dashboard))
and Postman API evidence, but no Java/TestNG/Maven, Rest Assured, Cucumber
or Jenkins evidence. This repo is that evidence.

**Target under test:** https://praveens0310.github.io/crypto-market-tracker/
(live dashboard; data from the CoinGecko public API)

## What it covers

| Layer | Tests | Runner |
|---|---|---|
| UI (TestNG + Selenium + POM) | 14 tests — structure, live data, decision-table change classes, summary cards, overflow, mobile viewport | `DashboardUiTest` |
| API (Rest Assured) | 7 tests — GET single/list/filtered, nested user objects, POST create (201), 404 negative case | `JsonPlaceholderApiTest` |
| BDD (Cucumber-JVM) | 10 scenarios across 3 feature files, reusing the same Page Object | `RunCucumberTest` |

See [docs/test-design.md](docs/test-design.md) for the test-design
techniques applied (equivalence partitioning, boundary values, decision
table, state transition, negative testing, schema checks).

## Latest run

**31 passed, 0 failed, 0 skipped** (8 Dec 2026, 87.85s, BUILD SUCCESS).
Per-test results: [`docs/test-run-2026-12-08.md`](docs/test-run-2026-12-08.md).
Jenkins run: [`docs/jenkins-run.md`](docs/jenkins-run.md).

## How to run

```bash
./run-tests.sh        # starts the sandbox proxy forwarder if needed, then mvn test
```

Requirements: Java 17, Maven 3.9+, Google Chrome or Chromium (Selenium
Manager downloads the matching ChromeDriver automatically).

### In this sandbox only

Two environment helpers are needed here and nowhere else:

1. **Egress proxy auth** — Chromium will not send pre-emptive
   Proxy-Authorization, so browsers go through the localhost CONNECT
   forwarder in `tools/local_proxy.py` (credentials are read from the
   `https_proxy` environment variable, never stored). `run-tests.sh`
   starts it automatically when it is not already listening on
   127.0.0.1:18080.
2. **TLS interception** — sandbox egress is MITM'd with a custom CA, so the
   suite passes `--ignore-certificate-errors` to Chrome and uses relaxed
   HTTPS validation for Rest Assured. The suite tests the dashboard DOM
   and API responses, not TLS.

## Jenkins CI

`Jenkinsfile` defines a pipeline: checkout (git pull) -> `./run-tests.sh`
-> publish JUnit results and archive the Surefire + Cucumber reports.
A local Jenkins run is documented in [docs/jenkins-run.md](docs/jenkins-run.md).

## Stack

- Java 17, Selenium 4.27, TestNG 7.10.2, Maven 3.9.9
- Rest Assured 5.5.0, Cucumber-JVM 7.18.0
- Page Object Model (`pages/DashboardPage.java`)

## Honest limits

- Runs against the **live** dashboard and the **live** CoinGecko API: no
  data is mocked, so a CoinGecko outage or rate limit fails the data tests
  honestly rather than silently passing.
- Assertions check structure, formatting and internal consistency — not
  fixed price values, which move constantly.
- Jenkins runs locally in this sandbox (see `docs/jenkins-run.md`); there
  is no cloud-hosted Jenkins for this repo.
- Desktop + one phone width only (1280x800, 390x844); no tablet viewport,
  no Firefox run in this suite.
- Known open defect (from the dashboard, not the suite): at 390x844 the
  7-column table overflows the viewport — recorded as BUG-001 in the
  Python companion suite. This suite asserts rows still render on mobile
  rather than asserting no-overflow there.
- Authored with Muse's help; the author wrote the test plan and cases with
  Muse and ran the suite himself.
