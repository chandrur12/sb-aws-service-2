package com.example.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

public interface FileIngestionService {

	List<Long> ingestBatch(List<MultipartFile> files);

}
