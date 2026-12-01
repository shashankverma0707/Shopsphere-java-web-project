package com.ecommerce.service;

import com.ecommerce.dao.OrderDAO;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Non-blocking post-commit order workflow processor.
 * It validates the committed order state, advances PLACED -> PROCESSING and writes an audit event.
 * A rejected task leaves the order in PLACED state so an administrator can retry the transition.
 */
public class OrderProcessingService implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(OrderProcessingService.class.getName());
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
            2, 2, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(100),
            r -> {
                Thread t = new Thread(r, "shopsphere-order-worker");
                t.setDaemon(true);
                return t;
            },
            new ThreadPoolExecutor.AbortPolicy()
    );

    public void processAsync(int orderId) {
        try {
            executor.execute(() -> {
                try {
                    new OrderDAO().markProcessing(orderId);
                    LOG.info(() -> "Order " + orderId + " moved to PROCESSING.");
                } catch (Exception e) {
                    LOG.log(Level.SEVERE, "Background processing failed for order " + orderId, e);
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            LOG.log(Level.WARNING, "Order worker queue is full. Order remains PLACED: " + orderId, e);
        }
    }

    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) executor.shutdownNow();
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
