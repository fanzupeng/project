package com.health.consultation;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智能健康咨询平台 - 前置问诊后端启动类
 */
@SpringBootApplication
@MapperScan("com.health.consultation.mapper")
@EnableScheduling
public class HealthConsultationApplication {

    public static void main(String[] args) {
        SpringApplication.run(HealthConsultationApplication.class, args);
    }
}
