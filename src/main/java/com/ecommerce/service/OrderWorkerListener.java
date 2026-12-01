package com.ecommerce.service;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class OrderWorkerListener implements ServletContextListener {
    private OrderProcessingService processor;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        processor = new OrderProcessingService();
        event.getServletContext().setAttribute(OrderProcessingService.class.getName(), processor);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (processor != null) processor.close();
    }

    public static OrderProcessingService from(jakarta.servlet.ServletContext context) {
        return (OrderProcessingService) context.getAttribute(OrderProcessingService.class.getName());
    }
}
