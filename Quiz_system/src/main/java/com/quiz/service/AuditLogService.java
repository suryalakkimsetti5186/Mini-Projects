package com.quiz.service;

import com.quiz.dto.MonitorSnapshotResponse.AuditMetrics;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Demonstrates OS File I/O + Producer-Consumer multithreading using a bounded BlockingQueue
 * drained by a dedicated background consumer thread.
 */
@Service
public class AuditLogService {

    private static final int QUEUE_CAPACITY = 200;
    private static final int MAX_RECENT_LOGS = 40;

    private final BlockingQueue<String> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
    private final ConcurrentLinkedDeque<String> recentLogs = new ConcurrentLinkedDeque<>();
    private final AtomicLong processedCount = new AtomicLong(0);
    private final Path logPath;

    private volatile boolean running = true;
    private Thread consumerThread;

    public AuditLogService(@Value("${quiz.audit.log-file:logs/quiz-audit.log}") String logFile) {
        this.logPath = Path.of(logFile).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void startConsumer() {
        try {
            Path parent = logPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException ignored) {
        }

        consumerThread = new Thread(this::consumeLoop, "quiz-audit-consumer");
        consumerThread.setDaemon(true);
        consumerThread.start();
        publish("SYSTEM", "Audit producer-consumer pipeline initialized");
    }

    @PreDestroy
    public void stopConsumer() {
        running = false;
        if (consumerThread != null) {
            consumerThread.interrupt();
        }
    }

    public void publish(String category, String message) {
        String entry = String.format("[%s] [%s] %s", Instant.now(), category, message);
        if (!queue.offer(entry)) {
            // Drop oldest queued message under burst load to stay non-blocking
            queue.poll();
            queue.offer(entry);
        }
    }

    public AuditMetrics getMetrics() {
        return new AuditMetrics(queue.size(), processedCount.get(), logPath.toString());
    }

    public List<String> getRecentLogs() {
        return new ArrayList<>(recentLogs);
    }

    private void consumeLoop() {
        while (running || !queue.isEmpty()) {
            try {
                String entry = queue.take();
                writeEntry(entry);
            } catch (InterruptedException ex) {
                if (!running) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void writeEntry(String entry) {
        recentLogs.addFirst(entry);
        while (recentLogs.size() > MAX_RECENT_LOGS) {
            recentLogs.pollLast();
        }
        processedCount.incrementAndGet();

        try {
            Files.writeString(
                    logPath,
                    entry + System.lineSeparator(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException ignored) {
            // Keep in-memory buffer operational if filesystem rejects append
        }
    }
}
