package com.beautethatlasts.salon;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public class SalonConsoleApp {
    public static void main(String[] args) {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(SalonApplication.class)
                .web(WebApplicationType.NONE)
                .run(args)) {
            Main.runConsole(context);
        }
    }
}
