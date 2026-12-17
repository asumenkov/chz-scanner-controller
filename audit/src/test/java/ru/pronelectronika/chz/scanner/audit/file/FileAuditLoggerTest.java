package ru.pronelectronika.chz.scanner.audit.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.promelectronika.chz.scanner.core.api.AuditLogger;
import ru.promelectronika.chz.scanner.core.model.AuditRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileAuditLoggerTest {

    @TempDir
    Path tempDir;

    @Test
    void log_shouldWriteCsvRecord() throws IOException {
        Path file = tempDir.resolve("audit.csv");
        AuditLogger logger = new FileAuditLogger(file, AuditFormat.CSV);

        AuditRecord record = new AuditRecord(
                Instant.parse("2026-12-11T10:00:00Z"),
                "test.jpg",
                "DECODED",
                "010460...",
                "04602443829017",
                "123",
                "SUCCESS",
                null
        );

        logger.log(record);

        List<String> lines = Files.readAllLines(file);
        assertEquals(1, lines.size());
        // Проверяем, что GTIN и статус на месте
        assertTrue(lines.get(0).contains("04602443829017"));
        assertTrue(lines.get(0).contains("SUCCESS"));
    }

    @Test
    void log_shouldWriteJsonRecord() throws IOException {
        Path file = tempDir.resolve("audit.jsonl");
        AuditLogger logger = new FileAuditLogger(file, AuditFormat.JSON);

        AuditRecord record = new AuditRecord(
                Instant.parse("2026-12-11T10:00:00Z"),
                "test.jpg",
                "CHECKED",
                "raw",
                "04602443829017",
                "123",
                "SUCCESS",
                "Found in CHZ"
        );

        logger.log(record);

        List<String> lines = Files.readAllLines(file);
        assertEquals(1, lines.size());
        // Проверяем, что это валидный JSON-объект
        assertTrue(lines.get(0).startsWith("{"));
        assertTrue(lines.get(0).endsWith("}"));
        assertTrue(lines.get(0).contains("\"gtin\":\"04602443829017\""));
    }

    @Test
    void log_shouldAppendMultipleRecords() throws IOException {
        Path file = tempDir.resolve("audit.csv");
        AuditLogger logger = new FileAuditLogger(file, AuditFormat.CSV);

        logger.log(new AuditRecord(Instant.now(), "s1", "STAGE1", "r1", "g1", "s1", "OK", null));
        logger.log(new AuditRecord(Instant.now(), "s2", "STAGE2", "r2", "g2", "s2", "FAIL", "err"));

        List<String> lines = Files.readAllLines(file);
        assertEquals(2, lines.size());
    }

}
