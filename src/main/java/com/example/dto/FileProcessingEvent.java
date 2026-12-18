package com.example.dto;

public record FileProcessingEvent(Integer empId, String docUuid, String bucket) {
}
