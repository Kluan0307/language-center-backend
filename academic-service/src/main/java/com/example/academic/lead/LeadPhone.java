package com.example.academic.lead;

import com.example.academic.common.ApiException;

public final class LeadPhone {
  private LeadPhone() {}

  public static String normalize(String input) {
    String phone = input == null ? "" : input.replaceAll("(?U)[\\s.()-]", "");
    if (phone.startsWith("+84")) phone = "0" + phone.substring(3);
    else if (phone.startsWith("84")) phone = "0" + phone.substring(2);
    if (!phone.matches("0[35789][0-9]{8}")) {
      throw ApiException.bad("Nhập số điện thoại di động Việt Nam hợp lệ.");
    }
    return phone;
  }
}
