package com.fairapp;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FairAppApplication {

	public static void main(String[] args) {
		// Windows reports the legacy id "Asia/Calcutta", which newer PostgreSQL images reject.
		// Pin the canonical id so behaviour is identical on Windows and Linux.
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
		SpringApplication.run(FairAppApplication.class, args);
	}

}
