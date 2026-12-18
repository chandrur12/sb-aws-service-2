package com.example.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.service.SnsNotificationService;

import io.awspring.cloud.sns.core.SnsTemplate;

@Service
public class SnsNotificationServiceImpl implements SnsNotificationService {

	private final SnsTemplate snsTemplate;
	private final String topicArn;

	public SnsNotificationServiceImpl(SnsTemplate snsTemplate,
            @Value("${app.sns.topic-arn}") String topicArn) {
		this.snsTemplate = snsTemplate;
		this.topicArn = topicArn.trim();
	}

	@Override
	public void sendNotification(String message, String subject) {
		System.out.println("Publishing to SNS TopicArn: [" + topicArn + "]");
		snsTemplate.sendNotification(topicArn, message, subject);
	}

	@Override
	public void sendJsonNotification(Object payload, String subject) {
		snsTemplate.convertAndSend(topicArn, payload, java.util.Map.of("subject", subject));
	}
}
