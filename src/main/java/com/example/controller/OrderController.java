package com.example.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.dto.NotificationMessage;
import com.example.dto.OrderMessage;
import com.example.service.MultiQueueProducerService;


@RestController
@RequestMapping("/api/orders")
public class OrderController {

	private final MultiQueueProducerService multiQueueProducerService;

	public OrderController(MultiQueueProducerService multiQueueProducerService) {
		this.multiQueueProducerService = multiQueueProducerService;
	}

	@PostMapping("/create-order")
	public String createOrder(@RequestParam String id, @RequestParam String customer, @RequestParam double amount) {
		OrderMessage order = new OrderMessage(id, customer, amount);
		multiQueueProducerService.sendOrder(order);
		return "Order submitted to queue successfully!";
	}

	@PostMapping("/notify")
	public String sendNotification(@RequestParam String notificationId, @RequestParam String recipientEmail,
			@RequestParam String messageType, @RequestParam String content) {
		NotificationMessage notificationMessage = new NotificationMessage(notificationId, recipientEmail, messageType,
				content);
		multiQueueProducerService.sendNotification(notificationMessage);
		return "Order submitted to queue successfully!";
	}

}
