package com.iiitb.erp.salary;

import com.iiitb.erp.salary.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class EmployeeSalaryApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmployeeSalaryApplication.class, args);
    }
}
