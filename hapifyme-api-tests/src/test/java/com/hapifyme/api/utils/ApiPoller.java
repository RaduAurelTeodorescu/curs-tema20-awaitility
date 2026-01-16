package com.hapifyme.api.utils;

import io.restassured.http.ContentType;
import org.awaitility.Awaitility;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static io.restassured.RestAssured.given;

public final class ApiPoller {
  private ApiPoller() {}

  /**
   * Polls /user/retrieve_token.php until confirmation_token is present and matches expectedToken.
   * Authentication: api_key as query param + user_id as query param.
   */
  public static String awaitConfirmationToken(String apiKey, String userId, String expectedToken) {
    AtomicReference<String> tokenRef = new AtomicReference<>(null);

    Awaitility.await("confirmation_token to be available on retrieve_token.php")
        .pollInterval(Duration.ofSeconds(2))
        .atMost(Duration.ofSeconds(30))
        .ignoreExceptions()
        .until(() -> {
          String token =
              given()
                  .accept(ContentType.JSON)
                  .queryParam("api_key", apiKey)
                  .queryParam("user_id", userId)
              .when()
                  .get("/user/retrieve_token.php")
              .then()
                  .statusCode(200)
                  .extract()
                  .jsonPath()
                  .getString("confirmation_token");

          if (token == null || token.isBlank()) return false;
          if (expectedToken != null && !expectedToken.isBlank() && !expectedToken.equals(token)) return false;

          tokenRef.set(token);
          return true;
        });

    return tokenRef.get();
  }
}
