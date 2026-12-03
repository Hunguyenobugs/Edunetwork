package com.network.project.controller;

import com.network.project.dto.FileDto;
import com.network.project.entity.StoredFile;
import com.network.project.entity.User;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.StoredFileRepository;
import com.network.project.repository.UserRepository;
import com.network.project.security.UserPrincipal;
import com.network.project.service.FileStorageService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileStorageService fileStorageService;
    private final StoredFileRepository storedFileRepository;
    private final UserRepository userRepository;

    public FileController(
            FileStorageService fileStorageService,
            StoredFileRepository storedFileRepository,
            UserRepository userRepository
    ) {
        this.fileStorageService = fileStorageService;
        this.storedFileRepository = storedFileRepository;
        this.userRepository = userRepository;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileDto.FileResponse> uploadFile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "general") String folder
    ) {
        User user = getUser(principal);
        StoredFile stored = fileStorageService.uploadFile(file, folder, user);
        return ResponseEntity.ok(new FileDto.FileResponse(
                stored.getId(),
                stored.getFileUuid(),
                stored.getOriginalName(),
                stored.getMimeType(),
                stored.getFileSize(),
                stored.getCreatedAt()
        ));
    }

    @GetMapping("/{identifier}")
    public ResponseEntity<byte[]> downloadFile(
            @PathVariable String identifier,
            @RequestParam(value = "view", defaultValue = "false") boolean view
    ) {
        StoredFile storedFile = null;
        try {
            Long id = Long.parseLong(identifier);
            storedFile = storedFileRepository.findById(id).orElse(null);
        } catch (NumberFormatException ignored) {
        }

        if (storedFile == null) {
            storedFile = storedFileRepository.findByFileUuid(identifier)
                    .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay file"));
        }

        byte[] data = fileStorageService.downloadFile(storedFile);

        MediaType mediaType = resolveMediaType(storedFile);

        ContentDisposition disposition = ContentDisposition
                .builder(view ? "inline" : "attachment")
                .filename(storedFile.getOriginalName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(data.length))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .body(data);
    }

    private MediaType resolveMediaType(StoredFile storedFile) {
        String mimeType = storedFile.getMimeType();
        if (mimeType != null && !mimeType.isBlank() && !mimeType.equalsIgnoreCase("application/octet-stream")) {
            try {
                return MediaType.parseMediaType(mimeType);
            } catch (Exception ignored) {
            }
        }

        String originalName = storedFile.getOriginalName();
        if (originalName != null && originalName.contains(".")) {
            String ext = originalName.substring(originalName.lastIndexOf(".") + 1).toLowerCase();
            switch (ext) {
                case "pdf":
                    return MediaType.APPLICATION_PDF;
                case "png":
                    return MediaType.IMAGE_PNG;
                case "jpg":
                case "jpeg":
                    return MediaType.IMAGE_JPEG;
                case "gif":
                    return MediaType.IMAGE_GIF;
                case "webp":
                    return MediaType.parseMediaType("image/webp");
                case "svg":
                    return MediaType.parseMediaType("image/svg+xml");
                case "txt":
                case "csv":
                case "json":
                case "xml":
                case "log":
                case "md":
                case "java":
                case "py":
                case "cpp":
                case "c":
                case "html":
                case "css":
                case "js":
                case "sql":
                    return MediaType.valueOf("text/plain;charset=UTF-8");
            }
        }

        return MediaType.APPLICATION_OCTET_STREAM;
    }

    private User getUser(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("Khong tim thay nguoi dung"));
    }
}
