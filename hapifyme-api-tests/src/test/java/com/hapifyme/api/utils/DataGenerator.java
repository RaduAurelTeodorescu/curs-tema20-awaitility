package com.hapifyme.api.utils;

import com.github.javafaker.Faker;

import java.util.Locale;

public final class DataGenerator {
  private static final Faker FAKER = new Faker(new Locale("en"));

  private DataGenerator() {}

  public static String uniqueEmail() {
    return "user_" + System.currentTimeMillis() + "@example.com";
  }

  public static String firstName() {
    // keep it simple and predictable for assertions
    return "AutoFirst" + System.currentTimeMillis();
  }

  public static String lastName() {
    return "AutoLast" + System.currentTimeMillis();
  }

  public static String anyLastName() {
    return FAKER.name().lastName();
  }

  public static String anyFirstName() {
    return FAKER.name().firstName();
  }
}
