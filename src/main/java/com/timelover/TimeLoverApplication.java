package com.timelover;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

@SpringBootApplication
@MapperScan("com.timelover.mapper")
public class TimeLoverApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(TimeLoverApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(TimeLoverApplication.class, args);
        System.out.println("悦神启动成功！！！");
    }
}