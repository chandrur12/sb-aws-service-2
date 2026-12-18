package com.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.awspring.cloud.sqs.config.SqsMessageListenerContainerFactory;
import io.awspring.cloud.sqs.listener.errorhandler.ErrorHandler; // Make sure to import this specific interface
import io.awspring.cloud.sqs.support.converter.SqsMessagingMessageConverter;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;

@Configuration
public class SqsDlqConfig {

	@Bean
	public SqsMessageListenerContainerFactory<Object> defaultSqsListenerContainerFactory(
			SqsAsyncClient sqsAsyncClient) {
		SqsMessageListenerContainerFactory<Object> factory = new SqsMessageListenerContainerFactory<>();
		factory.setSqsAsyncClient(sqsAsyncClient);

		// Prevent double deserialization from the JavaType header
		SqsMessagingMessageConverter converter = new SqsMessagingMessageConverter();
		converter.setPayloadTypeMapper(message -> null);
		factory.configure(options -> options.messageConverter(converter));

		// Define explicitly as the synchronous ErrorHandler interface to remove lambda
		// ambiguity
		factory.setErrorHandler(new ErrorHandler<Object>() {
			@Override
			public void handle(org.springframework.messaging.Message<Object> message, Throwable exception) {
				System.err.println("Message processing failed! Retrying until AWS DLQ MaxReceiveCount is reached.");
				System.err.println("Error: " + exception.getMessage());
				exception.printStackTrace();
			}
		});

		return factory;
	}
}
