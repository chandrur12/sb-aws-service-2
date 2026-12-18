package com.example.service;

public interface S3PresignerService {

	String generateDownloadUrl(String objectKey, int expirationInMinutes);

	String generateUploadUrl(String objectKey, String contentType, int expirationInMinutes);

}
