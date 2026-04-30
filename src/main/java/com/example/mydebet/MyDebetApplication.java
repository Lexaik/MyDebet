package com.example.mydebet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MyDebetApplication {

    public static void main(String[] args) {
        SpringApplication.run(MyDebetApplication.class, args);
        System.out.println("Мой Дебет запущен!");
        System.out.println("Откройте браузер: http://localhost:8080");
    }

}
