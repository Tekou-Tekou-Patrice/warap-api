package com.app.KwataJob;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class KwataJobApplication {

	public static void main(String[] args) {
		SpringApplication.run(KwataJobApplication.class, args);
	}

}
