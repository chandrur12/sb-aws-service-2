package com.example.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.service.S3PresignerService;

@RestController
@RequestMapping("/api/s3/presigner")
public class S3PresignerController {

	private final S3PresignerService s3PresignerService;

	S3PresignerController(S3PresignerService s3PresignerService) {
		this.s3PresignerService = s3PresignerService;
	}

	
	@GetMapping("/download-url")
	public ResponseEntity<Map<String, String>> getDownloadUrl(@RequestParam String fileName) {
		String url = s3PresignerService.generateDownloadUrl(fileName, 15);
		return ResponseEntity.ok(Map.of("url", url));
	}

	@GetMapping("/upload-url")
	public ResponseEntity<Map<String, String>> getUploadUrl(@RequestParam String fileName,
			@RequestParam String contentType) {
		String url = s3PresignerService.generateUploadUrl(fileName, contentType, 15);
		return ResponseEntity.ok(Map.of("url", url));
	}
}
