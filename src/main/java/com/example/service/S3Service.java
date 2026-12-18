package com.example.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

public interface S3Service {


	byte[] downloadFile(String key) throws IOException;

	String deleteFile(String keyName);

	List<String> listFiles();

	String uploadFile(Integer employeeId, String docType, String DocName, MultipartFile file) throws IOException;

	String uploadFileFirst(Integer employeeId, String docType, String DocName, MultipartFile file) throws IOException;

	String uploadLargeFile(String bucket, String key, Path filePath);

	List<String> uploadMultipleFiles(Integer employeeId, String docType, List<MultipartFile> files);

	String uploadLargeFile(String key, Path filePath);

	void deleteFiles(List<String> keys);

}
