package com.network.project.service;

import com.network.project.entity.StoredFile;
import com.network.project.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface FileStorageService {
    StoredFile uploadFile(MultipartFile file, String destinationFolder, User uploader);
    byte[] downloadFile(StoredFile storedFile);
    void deleteFile(StoredFile storedFile);
}
