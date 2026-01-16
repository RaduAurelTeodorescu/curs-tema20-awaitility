package com.hapifyme.api.tests;

import com.hapifyme.api.models.*;
import com.hapifyme.api.utils.ApiPoller;
import com.hapifyme.api.utils.ConfigManager;
import com.hapifyme.api.utils.DataGenerator;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;

public class UserLifecycleTest {

  private String email;
  private String password;
  private String firstName;
  private String lastName;

  private String apiKey;
  private String userId;
  private String confirmationToken;
  private String username;
  private String bearerToken;

  @BeforeClass
  public void setup() {
    // baseUrl already includes /api (https://test.hapifyme.com/api)
    RestAssured.baseURI = ConfigManager.getBaseUrl();
    RestAssured.basePath = "";

    email = DataGenerator.uniqueEmail();
    password = "string"; // as in Postman
    firstName = DataGenerator.firstName();
    lastName = DataGenerator.lastName();
  }

  @Test(priority = 1)
  public void create_register() {
    RegisterRequest req = new RegisterRequest(firstName, lastName, email, password);

    RegisterResponse resp =
        given()
            .contentType(ContentType.JSON)
            .accept(ContentType.JSON)
            .body(req)
        .when()
            .post("/user/register.php")
        .then()
            .statusCode(201)
            .extract()
            .as(RegisterResponse.class);

    Assert.assertEquals(resp.getStatus(), "success", "Register status mismatch");

    apiKey = resp.getApiKey();
    userId = resp.getUserId();
    confirmationToken = resp.getConfirmationToken();
    username = resp.getUsername();

    Assert.assertNotNull(apiKey, "api_key missing");
    Assert.assertNotNull(userId, "user_id missing");
    Assert.assertNotNull(confirmationToken, "confirmation_token missing");
    Assert.assertNotNull(username, "username missing");
  }

  @Test(priority = 2, dependsOnMethods = "create_register")
  public void asyncCheck_retrieveToken() {
    String polled = ApiPoller.awaitConfirmationToken(apiKey, userId, confirmationToken);
    Assert.assertEquals(polled, confirmationToken, "retrieve_token token differs from register token");
  }

  @Test(priority = 3, dependsOnMethods = "asyncCheck_retrieveToken")
  public void confirm_account() {
    given()
        .accept(ContentType.JSON)
        .queryParam("token", confirmationToken)
    .when()
        .get("/user/confirm_email.php")
    .then()
        .statusCode(200);
  }

  @Test(priority = 4, dependsOnMethods = "confirm_account")
  public void authenticate_login() {
    LoginRequest req = new LoginRequest(username, password);

    LoginResponse resp =
        given()
            .contentType(ContentType.JSON)
            .accept(ContentType.JSON)
            .body(req)
        .when()
            .post("/user/login.php")
        .then()
            .statusCode(200)
            .extract()
            .as(LoginResponse.class);

    bearerToken = resp.resolvedBearerToken();
    Assert.assertNotNull(bearerToken, "Missing data.token in login response");
  }

  @Test(priority = 5, dependsOnMethods = "authenticate_login")
  public void read_getProfile_validateData() {
    ProfileResponse profile =
        given()
            .accept(ContentType.JSON)
            .queryParam("api_key", apiKey)
        .when()
            .get("/user/get_profile.php")
        .then()
            .statusCode(200)
            .extract()
            .as(ProfileResponse.class);

    Assert.assertEquals(profile.getStatus(), "success", "Profile status mismatch");
    Assert.assertNotNull(profile.getUser(), "Profile user missing");

    Assert.assertEquals(profile.getUser().getEmail(), email, "Email mismatch");
    Assert.assertEquals(profile.getUser().getFirstName(), firstName, "First name mismatch");
    Assert.assertEquals(profile.getUser().getLastName(), lastName, "Last name mismatch");
    Assert.assertEquals(profile.getUser().getUsername(), username, "Username mismatch");
  }

  @Test(priority = 6, dependsOnMethods = "read_getProfile_validateData")
  public void update_profile() {
    String newFirst = "Mia" + System.currentTimeMillis();
    String newLast = "Jon";
    String newEmail = "mia" + System.currentTimeMillis() + "@string.com";

    UpdateProfileRequest updateReq = new UpdateProfileRequest(userId, newFirst, newLast, newEmail, "string");

    given()
        .contentType(ContentType.JSON)
        .accept(ContentType.JSON)
        .header("Authorization", "Bearer " + bearerToken)
        .body(updateReq)
    .when()
        .put("/user/update_profile.php")
    .then()
        .statusCode(200);

    // Validate persisted changes
    ProfileResponse updated =
        given()
            .accept(ContentType.JSON)
            .queryParam("api_key", apiKey)
        .when()
            .get("/user/get_profile.php")
        .then()
            .statusCode(200)
            .extract()
            .as(ProfileResponse.class);

    Assert.assertEquals(updated.getUser().getFirstName(), newFirst, "First name not updated");
    Assert.assertEquals(updated.getUser().getLastName(), newLast, "Last name not updated");
    Assert.assertEquals(updated.getUser().getEmail(), newEmail, "Email not updated");

    // keep locals in sync (optional)
    firstName = newFirst;
    lastName = newLast;
    email = newEmail;
  }

  @Test(priority = 7, dependsOnMethods = "update_profile")
  public void delete_profile() {
    given()
        .accept(ContentType.JSON)
        .header("Authorization", "Bearer " + bearerToken)
    .when()
        .delete("/user/delete_profile.php")
    .then()
        .statusCode(200);
  }

  @Test(priority = 8, dependsOnMethods = "delete_profile")
  public void negative_getProfileAfterDelete_shouldBe401or404() {
    int status =
        given()
            .accept(ContentType.JSON)
            .queryParam("api_key", apiKey)
        .when()
            .get("/user/get_profile.php")
        .then()
            .extract()
            .statusCode();

    Assert.assertTrue(status == 401 || status == 404,
        "Expected 401 or 404 after delete, got: " + status);
  }
}
