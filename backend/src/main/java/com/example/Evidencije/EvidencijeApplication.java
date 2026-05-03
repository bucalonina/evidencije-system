package com.example.Evidencije;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EvidencijeApplication {

	public static void main(String[] args) {
		SpringApplication.run(EvidencijeApplication.class, args);
	}
}