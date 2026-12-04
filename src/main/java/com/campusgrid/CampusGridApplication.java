package com.campusgrid;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/** Runs on embedded Tomcat ({@code main}) or deploys as a WAR on an external Tomcat 10.1+. */
@SpringBootApplication
@ServletComponentScan
public class CampusGridApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(CampusGridApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(CampusGridApplication.class, args);
    }
}
