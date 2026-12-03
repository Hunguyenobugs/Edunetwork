package com.network.project.service;

import com.network.project.entity.StoredFile;
import com.network.project.entity.User;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ApiException;
import com.network.project.repository.StoredFileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

@Service
@ConditionalOnExpression("!'${spring.profiles.active:}'.contains('prod') && ('${app.supabase.url:}'.length() == 0 || '${app.supabase.url:}'.contains('example.supabase.co'))")
public class LocalFileStorageService implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);
    private final Path rootLocation = Paths.get("local-storage");
    private final StoredFileRepository storedFileRepository;

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(
            "pdf", "docx", "doc", "png", "jpg", "jpeg", "gif", "webp", "zip", "rar",
            "txt", "java", "py", "cpp", "c", "csv", "json", "sql", "html", "css", "js", "md"
    );

    public LocalFileStorageService(StoredFileRepository storedFileRepository) {
        this.storedFileRepository = storedFileRepository;
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            log.error("Khong the khoi tao thu muc local-storage: {}", e.getMessage());
        }
    }

    @Override
    public StoredFile uploadFile(MultipartFile file, String destinationFolder, User uploader) {
        validateFile(file);

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.contains("..")) {
            throw new BadRequestException("Ten file khong hop le hoac chua ky tu nguy hiem");
        }

        String fileUuid = UUID.randomUUID().toString();
        String extension = getFileExtension(originalName);
        String savedFileName = fileUuid + (extension.isEmpty() ? "" : "." + extension);
        String storagePath = destinationFolder + "/" + savedFileName;

        try {
            Path targetPath = this.rootLocation.resolve(storagePath).normalize();
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            StoredFile storedFile = new StoredFile(
                    fileUuid,
                    originalName,
                    storagePath,
                    file.getContentType() != null ? file.getContentType() : "application/octet-stream",
                    file.getSize(),
                    uploader
            );

            return storedFileRepository.save(storedFile);
        } catch (IOException e) {
            log.error("Loi khi luu file local: {}", e.getMessage());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Khong the luu tru file");
        }
    }

    @Override
    public byte[] downloadFile(StoredFile storedFile) {
        try {
            Path filePath = this.rootLocation.resolve(storedFile.getStoragePath()).normalize();
            if (!Files.exists(filePath)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "File khong ton tai tren he thong luu tru");
            }
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            log.error("Loi khi doc file local: {}", e.getMessage());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Loi khi doc noi dung file");
        }
    }

    @Override
    public void deleteFile(StoredFile storedFile) {
        try {
            Path filePath = this.rootLocation.resolve(storedFile.getStoragePath()).normalize();
            Files.deleteIfExists(filePath);
            storedFileRepository.delete(storedFile);
        } catch (IOException e) {
            log.warn("Khong the xoa file local: {}", e.getMessage());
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

        // Kiem tra Magic Bytes co ban
        try {
            byte[] bytes = file.getBytes();
            if (extension.equals("pdf")) {
                if (bytes.length < 4 || bytes[0] != 0x25 || bytes[1] != 0x50 || bytes[2] != 0x44 || bytes[3] != 0x46) {
                    throw new BadRequestException("File PDF khong hop le (Magic Bytes sai)");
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
}
