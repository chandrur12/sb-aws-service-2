package com.example.service.impl;

import org.springframework.stereotype.Service;

import com.example.dto.NotificationMessage;
import com.example.dto.OrderMessage;
import com.example.service.MultiQueueConsumerService;

import io.awspring.cloud.sqs.annotation.SqsListener;

@Service
public class MultiQueueConsumerServiceImpl implements MultiQueueConsumerService {

	@Override
	@SqsListener("${app.queue.orders}")
	public void listen(OrderMessage message) {
		try {
			if (message.getAmount() <= 0) {
				throw new IllegalArgumentException("Invalid order amount! Moving towards DLQ.");
			}

			System.out.println("Received order from SQS!");
			System.out.println("Order ID: " + message.getOrderId());
			System.out.println("Customer: " + message.getCustomerId());
			System.out.println("Amount: $" + message.getAmount());
			System.out.println("Order processed successfully.");
		} catch (Exception e) {
			e.printStackTrace();
			throw e;
		}
	}

	@Override
	@SqsListener("${app.queue.notifications}")
	public void listenNotifications(NotificationMessage notificationMessage) {
		try {
			if (notificationMessage.getRecipientEmail() == null) {
				throw new IllegalArgumentException("Recipient email is missing! Moving towards DLQ.");
			}

			System.out.println("Received notification from SQS!");
			System.out.println("Email: " + notificationMessage.getRecipientEmail());
			System.out.println("Content: " + notificationMessage.getContent());
		} catch (Exception e) {
			e.printStackTrace();
			throw e;
		}
	}

}

