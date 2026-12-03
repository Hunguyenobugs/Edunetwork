package com.network.project.service;

import com.network.project.entity.StoredFile;
import com.network.project.entity.User;
import com.network.project.exception.ApiException;
import com.network.project.exception.BadRequestException;
import com.network.project.repository.StoredFileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service("fileStorageService")
@ConditionalOnExpression("'${spring.profiles.active:}'.contains('prod') || ('${app.supabase.url:}'.length() > 0 && !'${app.supabase.url:}'.contains('example.supabase.co'))")
public class SupabaseStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(SupabaseStorageService.class);

    private final String supabaseUrl;
    private final String serviceRoleKey;
    private final String bucket;
    private final StoredFileRepository storedFileRepository;
    private final HttpClient httpClient;

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(
            "pdf", "docx", "doc", "png", "jpg", "jpeg", "gif", "webp", "zip", "rar",
            "txt", "java", "py", "cpp", "c", "csv", "json", "sql", "html", "css", "js", "md"
    );

    public SupabaseStorageService(
            @Value("${app.supabase.url:}") String supabaseUrl,
            @Value("${app.supabase.service-role-key:}") String serviceRoleKey,
            @Value("${app.supabase.bucket:app-files}") String bucket,
            StoredFileRepository storedFileRepository
    ) {
        String cleanUrl = supabaseUrl != null ? supabaseUrl.trim() : "";
        cleanUrl = cleanUrl.replaceAll("/rest/v1/?$", "");
        cleanUrl = cleanUrl.replaceAll("/+$", "");
        this.supabaseUrl = cleanUrl;
        this.serviceRoleKey = serviceRoleKey != null ? serviceRoleKey.trim() : "";
        this.bucket = (bucket != null && !bucket.isBlank()) ? bucket.trim() : "app-files";
        this.storedFileRepository = storedFileRepository;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public StoredFile uploadFile(MultipartFile file, String destinationFolder, User uploader) {
        validateFile(file);

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.contains("..")) {
            throw new BadRequestException("Ten file khong hop le");
        }

        String fileUuid = UUID.randomUUID().toString();
        String extension = getFileExtension(originalName);
        String savedFileName = fileUuid + (extension.isEmpty() ? "" : "." + extension);
        String cleanFolder = destinationFolder != null ? destinationFolder.replaceAll("^/+|/+$", "") : "general";
        String storagePath = cleanFolder + "/" + savedFileName;

        try {
            byte[] fileBytes = file.getBytes();
            String contentType = file.getContentType();
            if (contentType == null || contentType.isBlank() || contentType.equalsIgnoreCase("application/octet-stream")) {
                contentType = detectContentType(originalName);
            }

            String uploadEndpoint = String.format("%s/storage/v1/object/%s/%s", supabaseUrl, bucket, storagePath);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(uploadEndpoint))
                    .header("apikey", serviceRoleKey)
                    .header("Authorization", "Bearer " + serviceRoleKey)
                    .header("Content-Type", contentType)
                    .header("x-upsert", "true")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(fileBytes))
                    .timeout(Duration.ofSeconds(30))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200 && response.statusCode() != 201) {
                log.error("Loi upload file len Supabase Storage: HTTP {}, Body: {}", response.statusCode(), response.body());
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi khi upload file len he thong luu tru Supabase: HTTP " + response.statusCode());
            }

            StoredFile storedFile = new StoredFile(
                    fileUuid,
                    originalName,
                    storagePath,
                    contentType,
                    file.getSize(),
                    uploader
            );

            return storedFileRepository.save(storedFile);
        } catch (ApiException e) {
            throw e;
        } catch (IOException | InterruptedException e) {
            log.error("Loi giao tiep voi Supabase Storage: {}", e.getMessage());
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi he thong luu tru dam may");
        }
    }

    @Override
    public byte[] downloadFile(StoredFile storedFile) {
        String cleanPath = storedFile.getStoragePath().replaceAll("^/+", "");

        // Danh sach cac endpoint download cua Supabase Storage
        List<String> endpointsToTry = Arrays.asList(
                String.format("%s/storage/v1/object/authenticated/%s/%s", supabaseUrl, bucket, cleanPath),
                String.format("%s/storage/v1/object/%s/%s", supabaseUrl, bucket, cleanPath),
                String.format("%s/storage/v1/object/public/%s/%s", supabaseUrl, bucket, cleanPath)
        );

        for (String endpoint : endpointsToTry) {
            byte[] data = fetchFromSupabase(endpoint);
            if (data != null && data.length > 0) {
                return data;
            }
        }

        log.error("Khong tim thay file tren he thong luu tru Supabase cho path: {}", cleanPath);
        throw new ApiException(HttpStatus.NOT_FOUND, "Khong tim thay file tren he thong luu tru Supabase");
    }

    private byte[] fetchFromSupabase(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("apikey", serviceRoleKey)
                    .header("Authorization", "Bearer " + serviceRoleKey)
                    .GET()
                    .timeout(Duration.ofSeconds(30))
                    .build();

            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 200 && response.body() != null) {
                return response.body();
            } else {
                log.debug("Thu endpoint {} tra ve HTTP {}", url, response.statusCode());
            }
        } catch (Exception e) {
            log.debug("Loi khi fetch tu endpoint {}: {}", url, e.getMessage());
        }
        return null;
    }

    @Override
    public void deleteFile(StoredFile storedFile) {
        String cleanPath = storedFile.getStoragePath().replaceAll("^/+", "");
        String deleteEndpoint = String.format("%s/storage/v1/object/%s/%s",
                supabaseUrl, bucket, cleanPath);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(deleteEndpoint))
                    .header("apikey", serviceRoleKey)
                    .header("Authorization", "Bearer " + serviceRoleKey)
                    .DELETE()
                    .timeout(Duration.ofSeconds(15))
                    .build();

            httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            storedFileRepository.delete(storedFile);
        } catch (Exception e) {
            log.warn("Khong the xoa file tren Supabase: {}", e.getMessage());
        }
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("File khong duoc de trong");
        }
        String originalName = file.getOriginalFilename();
        String extension = getFileExtension(originalName).toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Dinh dang file khong duoc phep. Chi chap nhan: " + String.join(", ", ALLOWED_EXTENSIONS));
        }

        try {
            byte[] bytes = file.getBytes();
            if (extension.equals("pdf")) {
                if (bytes.length < 4 || bytes[0] != 0x25 || bytes[1] != 0x50 || bytes[2] != 0x44 || bytes[3] != 0x46) {
                    throw new BadRequestException("File PDF khong hop le");
                }
            } else if (extension.equals("png")) {
                if (bytes.length < 4 || (bytes[0] & 0xFF) != 0x89 || bytes[1] != 0x50 || bytes[2] != 0x4E || bytes[3] != 0x47) {
                    throw new BadRequestException("File PNG khong hop le");
                }
            }
        } catch (IOException e) {
            throw new BadRequestException("Khong the kiem tra tinh toan ven cua file");
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf(".") == -1) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }

    private String detectContentType(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "application/octet-stream";
        }
        String ext = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        switch (ext) {
            case "pdf": return "application/pdf";
            case "png": return "image/png";
            case "jpg":
            case "jpeg": return "image/jpeg";
            case "gif": return "image/gif";
            case "webp": return "image/webp";
            case "svg": return "image/svg+xml";
            case "txt":
            case "log":
            case "md":
            case "csv": return "text/plain";
            case "json": return "application/json";
            case "xml": return "application/xml";
            case "html": return "text/html";
            case "css": return "text/css";
            case "js": return "application/javascript";
            case "java":
            case "py":
            case "cpp":
            case "c":
            case "sql": return "text/plain";
            case "zip": return "application/zip";
            case "rar": return "application/x-rar-compressed";
            case "docx": return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "doc": return "application/msword";
            default: return "application/octet-stream";
        }
    }
}
