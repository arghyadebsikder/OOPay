package com.oopay.web;

public record ApiResponse<T>(boolean success, T data, String message, String errorCode) {
  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(true, data, null, null);
  }

  public static <T> ApiResponse<T> error(String message, String code) {
    return new ApiResponse<>(false, null, message, code);
  }
}
