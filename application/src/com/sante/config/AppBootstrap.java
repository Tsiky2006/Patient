package com.sante.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

public class AppBootstrap implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();

        context.setInitParameter(
                "jdbcDriver",
                "com.mysql.cj.jdbc.Driver"
        );

        context.setInitParameter(
                "jdbcUrl",
                AppConfig.get("db.url")
        );

        context.setInitParameter(
                "jdbcUser",
                AppConfig.get("db.user")
        );

        context.setInitParameter(
                "jdbcPassword",
                AppConfig.get("db.password")
        );
    }
}