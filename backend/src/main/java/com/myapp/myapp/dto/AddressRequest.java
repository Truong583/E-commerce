package com.myapp.myapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank(message = "Họ tên người nhận không được để trống")
        @Size(max = 150, message = "Họ tên tối đa 150 ký tự")
        String fullName,

        @NotBlank(message = "Địa chỉ đường/số nhà không được để trống")
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String street,

        @NotBlank(message = "Thành phố không được để trống")
        @Size(max = 100, message = "Thành phố tối đa 100 ký tự")
        String city,

        @NotBlank(message = "Mã bưu điện không được để trống")
        @Size(max = 30, message = "Mã bưu điện tối đa 30 ký tự")
        String postalCode,

        @NotBlank(message = "Quốc gia không được để trống")
        @Size(max = 100, message = "Quốc gia tối đa 100 ký tự")
        String country,

        @JsonProperty("isDefault")
        boolean isDefault
) {
}

