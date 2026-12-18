package com.example.service.impl;

import java.util.Map;

import org.springframework.messaging.handler.annotation.Headers;
import org.springframework.stereotype.Service;

import io.awspring.cloud.sqs.annotation.SqsListener;
@Service
public class DeadLetterQueueListener {


	  @SqsListener("${app.queue.orders-dlq}")
	    public void listenToDlq(String rawJsonPayload, @Headers Map<String, Object> headers) {
	        try {
	            System.err.println("🚨 EMERGENCY DLQ FALLBACK INTERCEPTOR 🚨");
	            System.err.println("Raw String Payload: " + rawJsonPayload);
	            
	            // Extract the receive count safely from the map
	            Object receiveCount = headers.get("ApproximateReceiveCount");
	            System.err.println("Approximate Receive Count: " + receiveCount);
	            
	        } catch (Throwable t) {
	            // Catching Throwable handles Errors like NoClassDefFound as well as Exceptions
	            System.err.println("Failed inside fallback block: " + t.getMessage());
	        }
	    }
	
}
