package com.ecommerce.service;

import org.junit.jupiter.api.Test;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class StockManagerConcurrencyTest {
    @Test void synchronizedReservationsNeverOversell() throws Exception {
        StockManager stock = new StockManager(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        try {
            Future<?> a = pool.submit(() -> reserve(stock, start, successes));
            Future<?> b = pool.submit(() -> reserve(stock, start, successes));
            start.countDown();
            a.get(3, TimeUnit.SECONDS); b.get(3, TimeUnit.SECONDS);
            assertEquals(1, successes.get());
            assertEquals(0, stock.getStock());
        } finally { pool.shutdownNow(); }
    }
    private void reserve(StockManager stock, CountDownLatch start, AtomicInteger successes) {
        try { start.await(); if (stock.reserve(1)) successes.incrementAndGet(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
