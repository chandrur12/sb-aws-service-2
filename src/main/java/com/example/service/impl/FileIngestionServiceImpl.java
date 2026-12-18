package com.example.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.example.dto.FileProcessingEvent;
import com.example.model.FileJobEntity;
import com.example.repository.FileJobRepository;
import com.example.service.FileIngestionService;
import com.example.service.S3Service;

import io.awspring.cloud.sqs.operations.SqsTemplate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FileIngestionServiceImpl implements FileIngestionService {

	private final S3StreamTransferService s3TransferService;
	private final S3Service S3Service;
	private final FileJobRepository jobRepository;
	private final SqsTemplate sqsTemplate;

	@Value("${processing.queue.orders}")
	private String queueName;

	@Value("${aws.s3.bucket}")
	private String bucketName;

	@Override
	@Transactional
	public List<Long> ingestBatch(List<MultipartFile> files) {
		// 1. Upload files in parallel via S3TransferManager
		List<String> uploadedKeys = s3TransferService.uploadMultipleStreams(files);

		// 2. Save PENDING job records in DB
		List<FileJobEntity> savedJobs = jobRepository
				.saveAll(uploadedKeys.stream().map(key -> new FileJobEntity(key, 101, "PENDING")).toList());

		// 3. Register Transaction Hooks: Rollback S3 on failure, Publish to SQS on  commit
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_ROLLED_BACK) {
					S3Service.deleteFiles(uploadedKeys);
				}
			}
			@Override
			public void afterCommit() {
				savedJobs.forEach(job -> sqsTemplate.send(to -> to.queue(queueName) .payload(new FileProcessingEvent(job.getEmpId(), job.getDocUuid(), bucketName))));
			}

		});

		return savedJobs.stream().map(FileJobEntity::getId).toList();
	}
}
