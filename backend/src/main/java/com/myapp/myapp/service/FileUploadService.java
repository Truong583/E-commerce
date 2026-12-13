package com.myapp.myapp.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import com.myapp.myapp.config.StorageProperties;
import com.myapp.myapp.dto.FileUploadResponse;
import com.myapp.myapp.exception.BadRequestException;
import com.myapp.myapp.exception.ResourceNotFoundException;
import com.myapp.myapp.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FileUploadService {

    private static final Pattern SAFE_IMAGE_NAME_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.(png|jpg|webp)$");

    private static final byte[] PNG_MAGIC = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private final StorageProperties storageProperties;
    private final AuditLogService auditLogService;

    public FileUploadResponse storeImage(AuthenticatedUser actor, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Tệp tải lên không được để trống");
        }
        if (file.getSize() > storageProperties.getMaxImageBytes()) {
            throw new BadRequestException(
                    "Kích thước ảnh vượt quá giới hạn tối đa " + storageProperties.getMaxImageBytes() + " bytes");
        }

        DetectedImageType detectedType = detectImageTypeByMagicBytes(file);
        String storedFileName = UUID.randomUUID() + detectedType.extension();

        Path rootDir = resolveUploadRoot();
        Path targetPath = rootDir.resolve(storedFileName).normalize();
        if (!targetPath.startsWith(rootDir)) {
            throw new BadRequestException("Đường dẫn lưu trữ tệp không hợp lệ");
        }

        try {
            Files.createDirectories(rootDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể lưu tệp tải lên", ex);
        }

        auditLogService.record(
                actor != null ? actor.getId() : null,
                "FILE_UPLOADED",
                "FILE",
                storedFileName,
                Map.of("contentType", detectedType.contentType(), "size", file.getSize()));

        return new FileUploadResponse(
                storedFileName,
                detectedType.contentType(),
                file.getSize(),
                "/api/uploads/" + storedFileName);
    }

    public LoadedImage loadImage(String fileName) {
        if (fileName == null || !SAFE_IMAGE_NAME_PATTERN.matcher(fileName).matches()) {
            throw new ResourceNotFoundException("Tệp không tồn tại");
        }

        Path rootDir = resolveUploadRoot();
        Path targetPath = rootDir.resolve(fileName).normalize();
        if (!targetPath.startsWith(rootDir) || !Files.isRegularFile(targetPath)) {
            throw new ResourceNotFoundException("Tệp không tồn tại");
        }

        try {
            Resource resource = new UrlResource(targetPath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Tệp không tồn tại");
            }
            return new LoadedImage(resource, resolveMediaType(fileName));
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Tệp không tồn tại");
        }
    }

    private DetectedImageType detectImageTypeByMagicBytes(MultipartFile file) {
        byte[] header = new byte[12];
        int bytesRead;
        try (InputStream inputStream = file.getInputStream()) {
            bytesRead = inputStream.readNBytes(header, 0, header.length);
        } catch (IOException ex) {
            throw new BadRequestException("Không thể đọc nội dung tệp tải lên");
        }

        if (isPng(header, bytesRead)) {
            return new DetectedImageType(".png", MediaType.IMAGE_PNG_VALUE);
        }
        if (isJpeg(header, bytesRead)) {
            return new DetectedImageType(".jpg", MediaType.IMAGE_JPEG_VALUE);
        }
        if (isWebp(header, bytesRead)) {
            return new DetectedImageType(".webp", "image/webp");
        }
        throw new BadRequestException("Định dạng tệp không hợp lệ. Chỉ chấp nhận ảnh PNG, JPEG hoặc WebP thật");
    }

    private boolean isPng(byte[] header, int bytesRead) {
        if (bytesRead < PNG_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < PNG_MAGIC.length; i++) {
            if (header[i] != PNG_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean isJpeg(byte[] header, int bytesRead) {
        return bytesRead >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF;
    }

    private boolean isWebp(byte[] header, int bytesRead) {
        return bytesRead >= 12
                && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
    }

    private Path resolveUploadRoot() {
        return Paths.get(storageProperties.getUploadDir()).toAbsolutePath().normalize();
    }

    private MediaType resolveMediaType(String fileName) {
        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (fileName.endsWith(".jpg")) {
            return MediaType.IMAGE_JPEG;
        }
        return MediaType.parseMediaType("image/webp");
    }

    private record DetectedImageType(String extension, String contentType) {
    }

    public record LoadedImage(Resource resource, MediaType mediaType) {
    }
}

