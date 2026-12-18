package com.example.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.service.FileIngestionService;
import com.example.service.S3Service;

@RestController
@RequestMapping("/api/v1/files")
public class S3Controller {

	private final S3Service s3Service;
	@Autowired
	private FileIngestionService fileIngestionService;

	public S3Controller(S3Service s3Service) {
		this.s3Service = s3Service;
	}

	// 1. UPLOAD SINGLE FILE
	@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<String> uploadFile(@RequestParam("employeeId") Integer employeeId,
			@RequestParam("docType") String docType, @RequestParam("docName") String docName,
			@RequestParam("file") MultipartFile file) throws IOException {

		if (file == null || file.isEmpty()) {
			return ResponseEntity.badRequest().body("File must not be empty");
		}
		String response = s3Service.uploadFile(employeeId, docType, docName, file);
		return ResponseEntity.ok(response);
	}

	// 2. UPLOAD MULTIPLE FILES IN PARALLEL
	@PostMapping(value = "/upload-multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<List<String>> uploadMultipleFiles(@RequestParam("employeeId") Integer employeeId,
			@RequestParam("docType") String docType, @RequestParam("files") List<MultipartFile> files) {

		if (files == null || files.isEmpty() || files.stream().allMatch(MultipartFile::isEmpty)) {
			return ResponseEntity.badRequest().build();
		}
		List<String> uploadedUuids = s3Service.uploadMultipleFiles(employeeId, docType, files);
		return ResponseEntity.ok(uploadedUuids);
	}

	// 2. UPLOAD MULTIPLE FILES IN PARALLEL
	@PostMapping(value = "/upload-multiple-and-process", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<List<String>> uploadMultipleFilesProcess(@RequestParam("employeeId") Integer employeeId,
			@RequestParam("docType") String docType, @RequestParam("files") List<MultipartFile> files) {

		if (files == null || files.isEmpty() || files.stream().allMatch(MultipartFile::isEmpty)) {
			return ResponseEntity.badRequest().build();
		}
		List<Long> uploadedUuids = fileIngestionService.ingestBatch( files);
		
		return ResponseEntity.ok(uploadedUuids.toString().lines().toList());
	}

	// 3. DOWNLOAD FILE
	@GetMapping("/download/{keyName}")
	public ResponseEntity<byte[]> downloadFile(@PathVariable String keyName) {
		byte[] data = null;
		try {
			data = s3Service.downloadFile(keyName);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + keyName + "\"")
				.contentType(MediaType.APPLICATION_OCTET_STREAM).body(data);
	}

	// 4. DELETE FILE
	@DeleteMapping("/delete/{keyName}")
	public ResponseEntity<String> deleteFile(@PathVariable String keyName) {
		String response = s3Service.deleteFile(keyName);
		return ResponseEntity.ok(response);
	}

	// 5. LIST ALL FILES
	@GetMapping("/list")
	public ResponseEntity<List<String>> listFiles() {
		return ResponseEntity.ok(s3Service.listFiles());
	}

}
