package com.example.service;

import java.util.List;

import com.example.model.Employee;
import com.example.model.EmployeeDocument;

public interface EmployeeDocumentService {

	EmployeeDocument save(EmployeeDocument employeeDocument);

	List<EmployeeDocument> findAll();

}
