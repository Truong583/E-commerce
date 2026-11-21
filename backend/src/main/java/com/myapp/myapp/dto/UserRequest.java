package com.myapp.myapp.dto;

import lombok.Data;

@Data
public class UserRequest {
    private Long id;

    private String xa;
    private String city;
    private String country;
}
