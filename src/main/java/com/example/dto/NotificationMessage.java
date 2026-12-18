package com.example.dto;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationMessage  implements Serializable{
	

    /**
	 * 
	 */
	private static final long serialVersionUID = 912971637643576050L;
	private String notificationId;
    private String recipientEmail;
    private String messageType; // e.g., "EMAIL", "SMS", "PUSH"
    private String content;

}
