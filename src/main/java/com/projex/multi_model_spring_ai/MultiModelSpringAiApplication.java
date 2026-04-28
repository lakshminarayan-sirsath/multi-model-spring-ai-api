package com.projex.multi_model_spring_ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
public class MultiModelSpringAiApplication {

	public static void main(String[] args) {
		SpringApplication.run(MultiModelSpringAiApplication.class, args);
		log.info("\n-------------------------\nStarted successfully..✅\n-------------------------");
	}

}
