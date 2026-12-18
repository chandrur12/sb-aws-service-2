package com.example.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.example.model.EmployeeDocument;
import com.example.service.EmployeeDocumentService;
import com.example.service.S3Service;

import io.awspring.cloud.sqs.operations.SqsTemplate;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.async.AsyncRequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectTaggingRequest;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.model.Tag;
import software.amazon.awssdk.services.s3.model.Tagging;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.FileUpload;
import software.amazon.awssdk.transfer.s3.model.Upload;
import software.amazon.awssdk.transfer.s3.model.UploadFileRequest;
import software.amazon.awssdk.transfer.s3.model.UploadRequest;

@Service
@Slf4j
public class S3ServiceImpl implements S3Service {

	private final S3Client s3Client;
	private final S3TransferManager transferManager;
	private final EmployeeDocumentService employeeDocumentService;
	private final ExecutorService streamExecutor = Executors.newCachedThreadPool();

	@Autowired(required = false)
	private SqsTemplate sqsTemplate;

	@Value("${aws.s3.bucket}")
	private String bucketName;

	@Value("${processing.queue.orders}")
	private String queueName;

	public record FileProcessingEvent(Integer empId, String docUuid, String bucket) {
	}

	public S3ServiceImpl(S3Client s3Client, S3TransferManager transferManager,
			EmployeeDocumentService employeeDocumentService) {
		log.info("Creating S3ServiceImpl");
		this.s3Client = s3Client;
		this.transferManager = transferManager;
		this.employeeDocumentService = employeeDocumentService;
	}

	// 1. UPLOAD FILE
	@Override
	public String uploadFileFirst(Integer employeeId, String docType, String DocName, MultipartFile file)
			throws IOException {

		UUID docUuid = UUID.randomUUID();
		String docUuidStr = docUuid.toString();

		PutObjectRequest putObjectRequest = PutObjectRequest.builder().bucket(bucketName).key(docUuidStr)
				.contentType(file.getContentType()).build();

		s3Client.putObject(putObjectRequest,
				software.amazon.awssdk.core.sync.RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

		EmployeeDocument employeeDocument = new EmployeeDocument();

		employeeDocument.setEmpId(employeeId);
		employeeDocument.setDocUuid(docUuidStr);
		employeeDocument.setDocName(DocName);
		employeeDocument.setDocType(docType);

		employeeDocumentService.save(employeeDocument);

		log.info("File uploaded successfully:  DocUuid" + docUuid + " name  " + DocName);

		return "File uploaded successfully:  DocUuid" + docUuid + " name  " + DocName;
	}

	// 1. UPLOAD FILE
	@Override
	public String uploadLargeFile(String bucket, String key, Path filePath) {
		UploadFileRequest uploadRequest = UploadFileRequest.builder()
				.putObjectRequest(req -> req.bucket(bucket).key(key)).source(filePath).build();

		FileUpload upload = transferManager.uploadFile(uploadRequest);

		// Wait for completion (or handle asynchronously)
		upload.completionFuture().join();
		return key;
	}

	@PreDestroy
	public void cleanup() {
		streamExecutor.shutdown();
	}

	@Override
	@Transactional
	public String uploadFile(Integer employeeId, String docType, String docName, MultipartFile file)
			throws IOException {

		String docUuidStr = UUID.randomUUID().toString();
		registerTransactionHooks(List.of(docUuidStr), employeeId);

		uploadStreamToS3(docUuidStr, file);

		EmployeeDocument doc = new EmployeeDocument();
		doc.setEmpId(employeeId);
		doc.setDocUuid(docUuidStr);
		doc.setDocName(docName);
		doc.setDocType(docType);

		employeeDocumentService.save(doc);

		log.info("File uploaded successfully: DocUuid={} name={}", docUuidStr, docName);
		return "File uploaded successfully: DocUuid=" + docUuidStr + " name=" + docName;
	}

	// 1. UPLOAD FILE
	@Override
	@Transactional
	public List<String> uploadMultipleFiles(Integer employeeId, String docType, List<MultipartFile> files) {
		List<String> uploadedKeys = Collections.synchronizedList(new ArrayList<>());
		registerTransactionHooks(uploadedKeys, employeeId);

		List<CompletableFuture<EmployeeDocument>> futures = files.stream()
				.map(file -> CompletableFuture.supplyAsync(() -> {
					String docUuidStr = UUID.randomUUID().toString();
					try {
						uploadStreamToS3(docUuidStr, file);
						uploadedKeys.add(docUuidStr);

						EmployeeDocument doc = new EmployeeDocument();
						doc.setEmpId(employeeId);
						doc.setDocUuid(docUuidStr);
						doc.setDocName(file.getOriginalFilename());
						doc.setDocType(docType);
						return doc;
					} catch (IOException e) {
						throw new RuntimeException("Failed uploading file: " + file.getOriginalFilename(), e);
					}
				}, streamExecutor)).toList();

		List<EmployeeDocument> documents = futures.stream().map(CompletableFuture::join).toList();

		documents.forEach(employeeDocumentService::save);

		log.info("Uploaded {} files successfully for empId={}", uploadedKeys.size(), employeeId);
		return new ArrayList<>(uploadedKeys);
	}

	// 1. UPLOAD FILE
	@Override
	public String uploadLargeFile(String key, Path filePath) {
		UploadFileRequest uploadRequest = UploadFileRequest.builder()
				.putObjectRequest(req -> req.bucket(bucketName).key(key)).source(filePath).build();

		FileUpload upload = transferManager.uploadFile(uploadRequest);
		upload.completionFuture().join();
		return key;
	}

	@Override
	public byte[] downloadFile(String keyName) {
		GetObjectRequest getObjectRequest = GetObjectRequest.builder().bucket(bucketName).key(keyName).build();

		ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(getObjectRequest);
		return objectBytes.asByteArray();
	}

	@Override
	public String deleteFile(String keyName) {
		DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder().bucket(bucketName).key(keyName).build();

		s3Client.deleteObject(deleteObjectRequest);
		return "File deleted successfully: " + keyName;
	}

	// 1. UPLOAD FILE
	@Override
	public void deleteFiles(List<String> keys) {
		if (keys == null || keys.isEmpty()) {
			return;
		}
		try {
			List<ObjectIdentifier> objectsToDelete = keys.stream()
					.map(key -> ObjectIdentifier.builder().key(key).build()).toList();

			DeleteObjectsRequest deleteRequest = DeleteObjectsRequest.builder().bucket(bucketName)
					.delete(Delete.builder().objects(objectsToDelete).quiet(true).build()).build();

			s3Client.deleteObjects(deleteRequest);
			log.info("Deleted {} S3 objects", keys.size());
		} catch (Exception e) {
			log.error("Failed to delete S3 objects: {}", keys, e);
		}
	}

	@Override
	public List<String> listFiles() {
		ListObjectsV2Request listObjectsV2Request = ListObjectsV2Request.builder().bucket(bucketName).build();

		ListObjectsV2Response listObjectsV2Response = s3Client.listObjectsV2(listObjectsV2Request);
		return listObjectsV2Response.contents().stream().map(S3Object::key).collect(Collectors.toList());
	}

	private void closeQuietly(InputStream is) {
		if (is != null) {
			try {
				is.close();
			} catch (IOException ignored) {
			}
		}
	}

	// 1. Tag every uploaded object as status=PENDING initially
	private void uploadStreamToS3(String key, MultipartFile file) throws IOException {
		InputStream inputStream = file.getInputStream();
		try {
			AsyncRequestBody asyncBody = AsyncRequestBody.fromInputStream(
					builder -> builder.inputStream(inputStream).contentLength(file.getSize()).executor(streamExecutor));

			UploadRequest uploadRequest = UploadRequest.builder().putObjectRequest(
					req -> req.bucket(bucketName).key(key).contentType(file.getContentType()).tagging("status=PENDING")) // <--
																															// Initial
																															// failsafe
																															// tag
					.requestBody(asyncBody).build();

			Upload upload = transferManager.upload(uploadRequest);
			upload.completionFuture().join();
		} finally {
			closeQuietly(inputStream);
		}
	}

	// 2. Flip tag to status=CONFIRMED once DB commits, or delete immediately on
	// rollback
	private void registerTransactionHooks(List<String> uploadedKeys, Integer employeeId) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_ROLLED_BACK && !uploadedKeys.isEmpty()) {
					log.warn("Transaction rolled back — deleting {} orphaned S3 files", uploadedKeys.size());
					deleteFiles(uploadedKeys);
				}
			}

			@Override
			public void afterCommit() {
				// Promote tags from PENDING -> CONFIRMED so S3 Lifecycle won't delete them
				uploadedKeys.forEach(key -> markObjectAsConfirmed(key));

				if (sqsTemplate != null && queueName != null && !queueName.isBlank()) {
					uploadedKeys.forEach(key -> sqsTemplate.send(
							to -> to.queue(queueName).payload(new FileProcessingEvent(employeeId, key, bucketName))));
				}
			}
		});
	}

	// 3. Helper method to update the S3 object tag to CONFIRMED
	private void markObjectAsConfirmed(String key) {
		try {
			PutObjectTaggingRequest taggingRequest = PutObjectTaggingRequest.builder().bucket(bucketName).key(key)
					.tagging(Tagging.builder().tagSet(Tag.builder().key("status").value("CONFIRMED").build()).build())
					.build();
			s3Client.putObjectTagging(taggingRequest);
		} catch (Exception e) {
			log.error("Failed to update S3 tag to CONFIRMED for key={}", key, e);
		}
	}

}
