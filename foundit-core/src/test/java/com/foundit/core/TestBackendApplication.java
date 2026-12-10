package com.foundit.core;

import org.springframework.boot.SpringApplication;

public class TestBackendApplication {

    public static void main(String[] args) {
        SpringApplication.from(FoundItCoreApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
