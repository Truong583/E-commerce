package com.myapp.myapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Họ không được để trống")
        @Size(max = 100, message = "Họ tối đa 100 ký tự")
        String firstName,

        @NotBlank(message = "Tên không được để trống")
        @Size(max = 100, message = "Tên tối đa 100 ký tự")
        String lastName,

        @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
        String phone
) {
}

