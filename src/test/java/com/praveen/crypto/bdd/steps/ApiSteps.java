package com.praveen.crypto.bdd.steps;

import com.praveen.crypto.config.ProxyConfig;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.testng.Assert;

import static io.restassured.RestAssured.given;

/**
 * Cucumber glue for the API smoke feature. Same Rest Assured style as the
 * TestNG API suite, driven from Gherkin instead.
 */
public class ApiSteps {

    private Response response;

    @Before
    public void setUp() {
        RestAssured.baseURI = "https://jsonplaceholder.typicode.com";
        ProxyConfig.applyToRestAssured();
    }

    @When("I GET {string}")
    public void getPath(String path) {
        response = given().when().get(path);
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int expected) {
        Assert.assertEquals(response.getStatusCode(), expected,
                "Response body: " + response.asString());
    }

    @And("the response has {string} equal to {int}")
    public void responseHasFieldEqualTo(String field, int expected) {
        Assert.assertEquals(response.jsonPath().getInt(field), expected);
    }

    @And("the response contains {int} items")
    public void responseContainsItems(int expected) {
        Assert.assertEquals(response.jsonPath().getList("$").size(), expected);
    }
}
