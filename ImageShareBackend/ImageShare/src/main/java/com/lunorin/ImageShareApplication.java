package com.lunorin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.lunorin.mapper")
public class ImageShareApplication {

    public static void main(String[] args) {

        SpringApplication.run(ImageShareApplication.class, args);
    }

}
