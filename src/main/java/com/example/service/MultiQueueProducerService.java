/**
 * 
 */
package com.example.service;

import com.example.dto.NotificationMessage;
import com.example.dto.OrderMessage;

/**
 * 
 */
public interface MultiQueueProducerService {

    public void sendOrder(OrderMessage orderMessage);

	void sendNotification(NotificationMessage notificationMessage);

}
