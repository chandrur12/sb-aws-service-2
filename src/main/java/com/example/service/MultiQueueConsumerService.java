package com.example.service;

import com.example.dto.NotificationMessage;
import com.example.dto.OrderMessage;

public interface MultiQueueConsumerService {

	public void listen(OrderMessage message);

	void listenNotifications(NotificationMessage notificationMessage);


}
