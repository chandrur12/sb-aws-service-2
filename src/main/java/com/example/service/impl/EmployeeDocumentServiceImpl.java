package com.example.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.model.EmployeeDocument;
import com.example.repository.EmployeeDocumentRepository;
import com.example.service.EmployeeDocumentService;

@Service
public class EmployeeDocumentServiceImpl implements EmployeeDocumentService {

	@Autowired
	private EmployeeDocumentRepository employeeDocumentRepository;

	@Override
	public EmployeeDocument save(EmployeeDocument employeeDocument) {

		return employeeDocumentRepository.save(employeeDocument);
	}

	@Override
	public List<EmployeeDocument> findAll() {
		return null;
	}

}
