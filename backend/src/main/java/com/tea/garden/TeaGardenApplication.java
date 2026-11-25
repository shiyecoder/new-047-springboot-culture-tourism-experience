package com.tea.garden;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 茶山纪 · 茶文化旅游体验与茶园认养系统 */
@SpringBootApplication
@MapperScan("com.tea.garden.mapper")
public class TeaGardenApplication {
    public static void main(String[] args) {
        SpringApplication.run(TeaGardenApplication.class, args);
    }
}
