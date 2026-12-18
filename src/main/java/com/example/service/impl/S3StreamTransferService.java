package com.example.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.async.AsyncRequestBody;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.Upload;
import software.amazon.awssdk.transfer.s3.model.UploadRequest;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class S3StreamTransferService {

	private final S3TransferManager transferManager;
	// Dedicated thread pool for reading blocking InputStreams asynchronously
	private final ExecutorService streamExecutor = Executors.newCachedThreadPool();

	@Value("${aws.s3.bucket}")
	private String bucketName;

	public S3StreamTransferService(S3TransferManager transferManager) {
		this.transferManager = transferManager;
	}

	public List<String> uploadMultipleStreams(List<MultipartFile> files) {
		List<CompletableFuture<String>> uploadFutures = files.stream().map(this::uploadSingleStreamAsync).toList();

		// Wait for all parallel uploads to complete
		return uploadFutures.stream().map(CompletableFuture::join).toList();
	}

	private CompletableFuture<String> uploadSingleStreamAsync(MultipartFile file) {
		String key = UUID.randomUUID() + "_" + file.getOriginalFilename();

		try {
			InputStream inputStream = file.getInputStream();

			// 1. Wrap the blocking InputStream into an AsyncRequestBody
			AsyncRequestBody asyncRequestBody = AsyncRequestBody
					.fromInputStream(builder -> builder.inputStream(inputStream).contentLength(file.getSize())
						// Required  by S3 for  multipart  chunking
							.executor(streamExecutor));

			// 2. Build the UploadRequest (instead of UploadFileRequest)
			UploadRequest uploadRequest = UploadRequest.builder()
					.putObjectRequest(req -> req.bucket(bucketName).key(key).contentType(file.getContentType()))
					.requestBody(asyncRequestBody).build();

			// 3. Initiate the non-blocking upload
			Upload upload = transferManager.upload(uploadRequest);

			// 4. Close the stream once complete and return the S3 key
			return upload.completionFuture().whenComplete((result, error) -> closeQuietly(inputStream))
					.thenApply(result -> key);

		} catch (IOException e) {
			throw new RuntimeException("Failed to read stream for file: " + file.getOriginalFilename(), e);
		}
	}

	private void closeQuietly(InputStream inputStream) {
		try {
			if (inputStream != null) {
				inputStream.close();
			}
		} catch (IOException ignored) {
		}
	}
}
