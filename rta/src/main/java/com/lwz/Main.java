package com.lwz;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.freemarker.FreeMarkerAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling
@SpringBootApplication(exclude = {FreeMarkerAutoConfiguration.class})
@MapperScan("com.lwz.ads.mapper")
public class Main {

    public static long START_TIME = 0;

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
        START_TIME = System.currentTimeMillis();
    }

}
