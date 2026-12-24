package com.financemanager.server;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.financemanager.server.mapper")
public class FinanceManagerServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinanceManagerServerApplication.class, args);
    }
}
