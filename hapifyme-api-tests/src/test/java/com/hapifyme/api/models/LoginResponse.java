package com.hapifyme.api.models;

public class LoginResponse {
  private Data data;

  public static class Data {
    private String token;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
  }

  public Data getData() { return data; }
  public void setData(Data data) { this.data = data; }

  public String resolvedBearerToken() {
    return data != null ? data.getToken() : null;
  }
}
