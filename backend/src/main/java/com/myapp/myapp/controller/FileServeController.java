package com.myapp.myapp.controller;

import com.myapp.myapp.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class FileServeController {

    private final FileUploadService fileUploadService;

    @GetMapping("/{fileName}")
    public ResponseEntity<Resource> serveImage(@PathVariable String fileName) {
        FileUploadService.LoadedImage loaded = fileUploadService.loadImage(fileName);
        return ResponseEntity.ok()
                .contentType(loaded.mediaType())
                .header("X-Content-Type-Options", "nosniff")
                .body(loaded.resource());
    }
}
