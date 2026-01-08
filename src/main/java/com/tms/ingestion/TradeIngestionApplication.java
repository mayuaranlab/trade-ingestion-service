package com.tms.ingestion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.tms.ingestion", "com.tms.common"})
public class TradeIngestionApplication {

    public static void main(String[] args) {
        SpringApplication.run(TradeIngestionApplication.class, args);
    }
}
