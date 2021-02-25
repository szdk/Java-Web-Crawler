package com.szdk;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

public class CsvWriter implements AutoCloseable {

    private static final String[] STOP_WRITING = new String[0];
    private static final int FLUSH_EVERY = 20;

    private final BlockingQueue<String[]> queue = new LinkedBlockingQueue<>();
    private final Thread writerThread;
    private final AtomicLong rowsWritten = new AtomicLong(0);

    public CsvWriter(String filePath) throws IOException {
        BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(filePath), StandardCharsets.UTF_8));
        writer.write("Matched Content,URL");
        writer.newLine();
        writer.flush();

        this.writerThread = new Thread(() -> drainLoop(writer), "csv-writer-thread");
        this.writerThread.setDaemon(false);
        this.writerThread.start();
    }

    private void drainLoop(BufferedWriter writer) {
        try {
            int notFlushed = 0;
            while (true) {
                String[] row = queue.take();
                if (row == STOP_WRITING) {
                    break;
                }
                writer.write(escapeCsv(row[0]));
                writer.write(",");
                writer.write(escapeCsv(row[1]));
                writer.newLine();
                rowsWritten.incrementAndGet();

                notFlushed++;
                if (notFlushed >= FLUSH_EVERY) {
                    notFlushed = 0;
                    writer.flush();
                }
            }
            writer.flush();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            System.err.println("[CsvWriter] Failed writing to CSV: " + e.getMessage());
        } finally {
            try {
                writer.close();
            } catch (IOException ignored) {}
        }
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String flattened = value.replace("\r\n", " ").replace("\n", " ").replace("\r", " ");
        boolean needsQuoting = flattened.contains(",") || flattened.contains("\"");
        String escaped = flattened.replace("\"", "\"\"");
        return needsQuoting ? "\"" + escaped + "\"" : escaped;
    }

    public boolean writeRow(String matchedContent, String url) {
        return queue.offer(new String[]{matchedContent, url});
    }

    @Override
    public void close() {
        try {
            queue.put(STOP_WRITING);
            writerThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
