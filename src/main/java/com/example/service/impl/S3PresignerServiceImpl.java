package com.example.service.impl;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.service.S3PresignerService;

import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

@Service
public class S3PresignerServiceImpl implements S3PresignerService {

	private S3Presigner s3Presigner = null;

	@Value("${aws.s3.bucket}")
	private String bucketName;

	S3PresignerServiceImpl(S3Presigner s3Presigner) {
		this.s3Presigner = s3Presigner;
	}

	// Generate a temporary GET link to view/download a file
	@Override
	public String generateDownloadUrl(String objectKey, int expirationInMinutes) {
		GetObjectRequest getObjectRequest = GetObjectRequest.builder().bucket(bucketName).key(objectKey).build();

		GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
				.signatureDuration(Duration.ofMinutes(expirationInMinutes)).getObjectRequest(getObjectRequest).build();

		return s3Presigner.presignGetObject(presignRequest).url().toString();
	}

	// Generate a temporary PUT link allowing clients to upload a file directly to  S3
	@Override
	public String generateUploadUrl(String objectKey, String contentType, int expirationInMinutes) {
		PutObjectRequest putObjectRequest = PutObjectRequest.builder().bucket(bucketName).key(objectKey)
				.contentType(contentType) // Forces client to use this precise content-type headers
				.build();

		PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
				.signatureDuration(Duration.ofMinutes(expirationInMinutes)).putObjectRequest(putObjectRequest).build();

		return s3Presigner.presignPutObject(presignRequest).url().toString();
	}
}
