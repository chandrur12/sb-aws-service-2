package com.example.service;

public interface SnsNotificationService {

	/**
	 * Publishes a plain-text notification to the configured SNS topic.
	 */
	void sendNotification(String message, String subject);

	/**
	 * Publishes a POJO as a JSON payload to the configured SNS topic.
	 */
	void sendJsonNotification(Object payload, String subject);

}
