package com.myapp.myapp.dto;

public record FileUploadResponse(
        String fileName,
        String contentType,
        long size,
        String url) {
}

