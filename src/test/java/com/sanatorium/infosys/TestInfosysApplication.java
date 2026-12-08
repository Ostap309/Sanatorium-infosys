package com.sanatorium.infosys;

import org.springframework.boot.SpringApplication;

public class TestInfosysApplication {

    public static void main(String[] args) {
        SpringApplication.from(InfosysApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
