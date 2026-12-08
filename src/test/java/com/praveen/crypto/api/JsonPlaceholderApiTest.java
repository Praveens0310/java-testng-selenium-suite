package com.praveen.crypto.api;

import com.praveen.crypto.config.ProxyConfig;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/**
 * Rest Assured API tests against JSONPlaceholder (https://jsonplaceholder.typicode.com),
 * a free public fake REST API with stable, deterministic responses.
 *
 * Coverage: status codes, response bodies, JSON schema shape (field presence
 * and types), query parameters, POST creation, and a negative case (404).
 *
 * Sandbox note: egress TLS is intercepted with a custom CA, so the tests use
 * relaxed HTTPS validation (sandbox only — the same reason the UI suite
 * passes --ignore-certificate-errors to Chrome). The tests assert on the
 * API responses, not on TLS. Egress goes through the proxy from https_proxy.
 */
public class JsonPlaceholderApiTest {

    private static final String BASE = "https://jsonplaceholder.typicode.com";

    @BeforeClass
    public void setUp() {
        RestAssured.baseURI = BASE;
        ProxyConfig.applyToRestAssured();
    }

    @Test(description = "GET /posts/1 returns 200 with the known first post")
    public void getSinglePostReturnsKnownPost() {
        given()
                .when().get("/posts/1")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", equalTo(1))
                .body("userId", equalTo(1))
                .body("title", not(emptyOrNullString()))
                .body("body", not(emptyOrNullString()));
    }

    @Test(description = "GET /posts returns exactly 100 posts, each with id/userId/title/body")
    public void getAllPostsReturnsHundredWithSchema() {
        given()
                .when().get("/posts")
                .then()
                .statusCode(200)
                .body("size()", is(100))
                .body("id", everyItem(notNullValue()))
                .body("userId", everyItem(notNullValue()))
                .body("title", everyItem(not(emptyOrNullString())));
    }

    @Test(description = "GET /posts?userId=1 filters to the 10 posts of user 1")
    public void getPostsFilteredByUserId() {
        given()
                .queryParam("userId", 1)
                .when().get("/posts")
                .then()
                .statusCode(200)
                .body("size()", is(10))
                .body("userId", everyItem(equalTo(1)));
    }

    @Test(description = "GET /users/1 returns the known user with address and company objects")
    public void getSingleUserReturnsNestedObjects() {
        given()
                .when().get("/users/1")
                .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("name", equalTo("Leanne Graham"))
                .body("username", equalTo("Bret"))
                .body("email", containsString("@"))
                .body("address.city", equalTo("Gwenborough"))
                .body("company.name", not(emptyOrNullString()));
    }

    @Test(description = "GET /todos?userId=1&completed=false returns only open todos for user 1")
    public void getOpenTodosForUser() {
        given()
                .queryParam("userId", 1)
                .queryParam("completed", false)
                .when().get("/todos")
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("userId", everyItem(equalTo(1)))
                .body("completed", everyItem(equalTo(false)))
                .body("title", everyItem(not(emptyOrNullString())));
    }

    @Test(description = "POST /posts creates a post and echoes it back with a new id")
    public void createPostReturnsEchoWithId() {
        // The sandbox egress proxy intermittently swallows POST responses
        // (verified: the same curl POST hangs ~30s sometimes, returns 201
        // other times, while GETs are consistently <1s). Retry the POST a
        // bounded number of times; a real API failure still fails the test.
        Response response = null;
        Throwable lastError = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                response = given()
                        .contentType(ContentType.JSON)
                        .header("Connection", "close")
                        .body("{\"title\": \"testng rest assured\", \"body\": \"smoke test\", \"userId\": 1}")
                        .when().post("/posts")
                        .then().extract().response();
                if (response.getStatusCode() == 201) {
                    break;
                }
                lastError = new AssertionError(
                        "Attempt " + attempt + ": expected 201, got " + response.getStatusCode());
            } catch (Exception e) {
                lastError = e;
                response = null;
            }
        }
        Assert.assertNotNull(response, "POST /posts never returned a response: " + lastError);
        Assert.assertEquals(response.getStatusCode(), 201,
                "POST /posts should return 201 after retries");
        Assert.assertEquals(response.jsonPath().getString("title"), "testng rest assured");
        Assert.assertEquals(response.jsonPath().getInt("userId"), 1);
        Assert.assertNotNull(response.jsonPath().get("id"));
    }

    @Test(description = "Negative case: GET /posts/999999 returns 404")
    public void getMissingPostReturns404() {
        given()
                .when().get("/posts/999999")
                .then()
                .statusCode(404);
    }
}
