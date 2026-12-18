package com.example.service.impl;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.example.dto.FileProcessingEvent;
import com.example.model.EmployeeDocument;
import com.example.model.FileJobEntity;
import com.example.repository.FileJobRepository;

import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

@Component
@Slf4j
@RequiredArgsConstructor
public class FileProcessingWorker {

	private final S3Client s3Client;
	private final FileJobRepository jobRepository;

	@SqsListener(value = "${processing.queue.orders}", maxConcurrentMessages = "5", maxMessagesPerPoll = "5")
	public void processFile(FileProcessingEvent event) {
		log.info("Worker picked up empId={} for docUuid={}", event.empId(), event.docUuid());

		// 1. Look up by docUuid and verify idempotency
		FileJobEntity job = jobRepository.findByDocUuid(event.docUuid())
				.orElseThrow(() -> new IllegalStateException("Job not found for docUuid: " + event.docUuid()));

		if ("COMPLETED".equals(job.getStatus())) {
			log.warn("Job for docUuid={} already completed, skipping duplicate message", event.docUuid());
			return;
		}
		try {
			job.setStatus("PROCESSING");
			jobRepository.save(job);

			// 2. Stream file directly from S3 using event.bucket() and event.docUuid()
			GetObjectRequest getRequest = GetObjectRequest.builder().bucket(event.bucket()).key(event.docUuid())
					.build();

			try (ResponseInputStream<GetObjectResponse> s3Stream = s3Client.getObject(getRequest)) {
				processStream(s3Stream,event.empId(),event.docUuid());
			}

			// 3. Mark completed
			job.setStatus("COMPLETED");
			jobRepository.save(job);

		} catch (Exception e) {
			log.error("Failed processing docUuid={}", event.docUuid(), e);
			job.setStatus("FAILED");
			job.setErrorMessage(e.getMessage());
			jobRepository.save(job);
			throw new RuntimeException("Processing failed for docUuid " + event.docUuid(), e);
		}
	}

	private void processStream(ResponseInputStream<GetObjectResponse> stream, Integer empId, String docUuid)
			throws IOException {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
			String header = reader.readLine(); // Skip CSV header row
			String line;
			List<String> batch = new ArrayList<>(500);

			while ((line = reader.readLine()) != null) {
				if (!line.isBlank()) {
					batch.add(line);
				}
				if (batch.size() == 500) {
					saveBatchToDatabase(batch, empId, docUuid);
					batch.clear();
				}
			}
			if (!batch.isEmpty()) {
				saveBatchToDatabase(batch, empId, docUuid);
			}
		}
	}

	private void saveBatchToDatabase(List<String> lines, Integer empId, String docUuid) {
		List entities = lines.stream().map(line -> {
			// Example CSV columns: docType,docName
			String[] cols = line.split(",");
			EmployeeDocument doc = new EmployeeDocument();
			doc.setEmpId(empId);
			doc.setDocUuid(docUuid);
			doc.setDocType(cols.length > 0 ? cols[0].trim() : "UNKNOWN");
			doc.setDocName(cols.length > 1 ? cols[1].trim() : "UNNAMED");
			return doc;
		}).toList();

		jobRepository.saveAll(entities);
		log.info("Saved batch of {} CSV rows to database", entities.size());
	}

}
