package com.nextbank.nexbankbackend;

import org.springframework.boot.SpringApplication;

public class TestNexBankBackendApplication {

    public static void main(String[] args) {
        SpringApplication.from(NexBankBackendApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
