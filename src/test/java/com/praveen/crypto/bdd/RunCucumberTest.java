package com.praveen.crypto.bdd;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

/**
 * TestNG runner for the Cucumber features. The features and glue live under
 * src/test/resources/features and com.praveen.crypto.bdd.steps.
 */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "com.praveen.crypto.bdd.steps",
        plugin = {"pretty", "html:target/cucumber-report.html", "json:target/cucumber-report.json"}
)
public class RunCucumberTest extends AbstractTestNGCucumberTests {
}
