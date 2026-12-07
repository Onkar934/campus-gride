package com.campusgrid.web;

import com.campusgrid.service.Seeder;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Runs once when the application starts: creates the tables and, on an empty database, the sample data. */
@WebListener
public class AppListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            new Seeder().run();
        } catch (Exception e) {
            throw new IllegalStateException("CampusGrid could not prepare its database: " + e.getMessage(), e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // nothing to release: every database call opens and closes its own connection
    }
}
