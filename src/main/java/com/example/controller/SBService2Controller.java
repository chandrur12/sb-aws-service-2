package com.example.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sbservice2")
public class SBService2Controller {

	

	@PostMapping("/save")
	public ResponseEntity<String> save(@RequestBody Map<String ,Object> request) {
	
		System.out.println("Request received in SBService2Controller: " + request);
		
		return ResponseEntity.ok(request.toString());
	}
	
	
}
