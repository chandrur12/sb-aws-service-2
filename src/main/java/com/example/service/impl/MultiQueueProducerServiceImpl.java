package com.example.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.dto.NotificationMessage;
import com.example.dto.OrderMessage;
import com.example.service.MultiQueueProducerService;

import io.awspring.cloud.sqs.operations.SqsTemplate;

@Service
public class MultiQueueProducerServiceImpl implements MultiQueueProducerService {

	private final SqsTemplate sqsTemplate;

	@Value("${app.queue.orders}")
	private String ordersQueue;

	@Value("${app.queue.notifications}")
	private String notificationsQueue;

	public MultiQueueProducerServiceImpl(SqsTemplate sqsTemplate) {
		this.sqsTemplate = sqsTemplate;
	}

	@Override
	public void sendOrder(OrderMessage orderMessage) {
		System.out.println("Sending order getOrderId to SQS: " + orderMessage.getOrderId());
		System.out.println("Sending order getCustomerId to SQS: " + orderMessage.getCustomerId());
		System.out.println("Sending order ammount to SQS: " + orderMessage.getAmount());

		sqsTemplate.send(ordersQueue, orderMessage);
	}

	@Override
	public void sendNotification(NotificationMessage notificationMessage) {
		sqsTemplate.send(notificationsQueue, notificationMessage);
	}
}
