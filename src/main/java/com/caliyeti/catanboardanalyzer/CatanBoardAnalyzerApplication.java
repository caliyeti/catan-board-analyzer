package com.caliyeti.catanboardanalyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Catan Board Analyzer Spring Boot application.
 */
@SpringBootApplication
public class CatanBoardAnalyzerApplication {

	/**
	 * Creates the application configuration instance.
	 */
	public CatanBoardAnalyzerApplication() {}

	/**
	 * Bootstraps and launches the Spring Boot web application.
	 *
	 * @param args command-line arguments passed to the JVM
	 */
	public static void main(String[] args) {
		SpringApplication.run(CatanBoardAnalyzerApplication.class, args);
	}

}
