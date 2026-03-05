package com.tracemeds.purchaseorder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PurchaseorderApplication {

	public static void main(String[] args) {
		SpringApplication.run(PurchaseorderApplication.class, args);
	}

}
