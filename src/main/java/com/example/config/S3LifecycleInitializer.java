package com.example.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class S3LifecycleInitializer {

	private final S3Client s3Client;

	@Value("${aws.s3.bucket}")
	private String bucketName;

	@PostConstruct
	public void applyLifecycleRules() {
		try {
			// 1. Clean up failed/abandoned S3TransferManager multipart chunks after 1 day
			LifecycleRule abortMultipartRule = LifecycleRule.builder().id("abort-incomplete-multipart-uploads")
					.filter(LifecycleRuleFilter.builder().prefix("").build()).status(ExpirationStatus.ENABLED)
					.abortIncompleteMultipartUpload(
							AbortIncompleteMultipartUpload.builder().daysAfterInitiation(1).build())
					.build();

			// 2. Auto-delete orphaned files still tagged status=PENDING after 1 day
			LifecycleRule expireOrphanedPendingRule = LifecycleRule.builder().id("expire-unconfirmed-pending-files")
					.filter(LifecycleRuleFilter.builder().tag(Tag.builder().key("status").value("PENDING").build())
							.build())
					.status(ExpirationStatus.ENABLED).expiration(LifecycleExpiration.builder().days(1).build()).build();

			// 3. Move confirmed employee documents to cheaper tiers (30d -> Standard-IA,
			// 90d -> Glacier IR)
			LifecycleRule tierConfirmedDocsRule = LifecycleRule.builder().id("archive-confirmed-employee-docs")
					.filter(LifecycleRuleFilter
							.builder().tag(Tag.builder().key("status").value("CONFIRMED").build()).build())
					.status(ExpirationStatus.ENABLED)
					.transitions(Transition.builder().days(30).storageClass(TransitionStorageClass.STANDARD_IA).build(),
							Transition.builder().days(90).storageClass(TransitionStorageClass.GLACIER_IR).build())
					.build();

			PutBucketLifecycleConfigurationRequest request = PutBucketLifecycleConfigurationRequest.builder()
					.bucket(bucketName)
					.lifecycleConfiguration(BucketLifecycleConfiguration.builder()
							.rules(List.of(abortMultipartRule, expireOrphanedPendingRule, tierConfirmedDocsRule))
							.build())
					.build();

			s3Client.putBucketLifecycleConfiguration(request);
			log.info("Successfully configured S3 lifecycle policies on bucket: {}", bucketName);

		} catch (Exception e) {
			// Log warning rather than crashing startup if IAM user lacks
			// s3:PutLifecycleConfiguration
			log.warn("Could not apply S3 lifecycle policies on startup: {}", e.getMessage());
		}
	}
}
