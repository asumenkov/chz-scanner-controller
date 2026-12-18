package ru.pronelectronika.chz.scanner.audit.file;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.promelectronika.chz.scanner.core.model.AuditRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Дополнительные кейсы FileAuditLogger: null-запись, CSV-экранирование,
 * валидность JSON, создание каталога.
 */
class FileAuditLoggerExtraTest {

    @TempDir
    Path tempDir;

    private final ObjectMapper mapper = new ObjectMapper();

    private static AuditRecord record(String raw, String details) {
        return new AuditRecord(
                Instant.parse("2026-12-18T12:00:00Z"),
                "camera",
                "DECODED",
                raw,
                "04602443829017",
                "SER,1",
                "SUCCESS",
                details
        );
    }

    @Test
    void log_shouldIgnoreNullRecord() throws IOException {
        Path file = tempDir.resolve("audit.log");
        FileAuditLogger logger = new FileAuditLogger(file, AuditFormat.JSON);

        logger.log(null);

        assertFalse(Files.exists(file), "Файл не должен быть создан для null-записи");
    }

    @Test
    void log_csvShouldEscapeCommasAndQuotes() throws IOException {
        Path file = tempDir.resolve("audit.csv");
        FileAuditLogger logger = new FileAuditLogger(file, AuditFormat.CSV);

        logger.log(record("raw,with\"quotes", "details,text"));

        List<String> lines = Files.readAllLines(file);
        assertEquals(1, lines.size());
        // Поля с запятыми/кавычками должны быть обернуты в кавычки, внутренние кавычки удвоены
        assertTrue(lines.get(0).contains("\"raw,with\"\"quotes\""), lines.get(0));
        assertTrue(lines.get(0).contains("\"details,text\""), lines.get(0));
        assertTrue(lines.get(0).contains("\"SER,1\""), lines.get(0));
    }

    @Test
    void log_csvShouldRenderNullFieldsAsEmpty() throws IOException {
        Path file = tempDir.resolve("audit-nulls.csv");
        FileAuditLogger logger = new FileAuditLogger(file, AuditFormat.CSV);

        AuditRecord rec = new AuditRecord(Instant.now(), null, "ERROR",
                null, null, null, "FAILURE", null);
        logger.log(rec);

        String line = Files.readString(file).trim();
        // 8 полей => 7 разделителей, пустые поля подряд
        assertEquals(7, line.chars().filter(c -> c == ',').count(), line);
        assertTrue(line.endsWith(","), line);
    }

    @Test
    void log_jsonShouldBeParseableWithAllFields() throws IOException {
        Path file = tempDir.resolve("audit.jsonl");
        FileAuditLogger logger = new FileAuditLogger(file, AuditFormat.JSON);

        logger.log(record("\u001D0104602443829017\u001D21SERIAL1", "CHZ=FOUND, 1C=ACCEPTED"));

        List<String> lines = Files.readAllLines(file);
        assertEquals(1, lines.size());

        JsonNode node = mapper.readTree(lines.get(0));
        assertEquals("2026-12-18T12:00:00Z", node.get("timestamp").asText());
        assertEquals("camera", node.get("source").asText());
        assertEquals("DECODED", node.get("stage").asText());
        assertEquals("04602443829017", node.get("gtin").asText());
        assertEquals("SER,1", node.get("serial").asText());
        assertEquals("SUCCESS", node.get("status").asText());
        assertEquals("CHZ=FOUND, 1C=ACCEPTED", node.get("details").asText());
    }

    @Test
    void log_shouldCreateFileInExistingDirAndAppendEachCall() throws IOException {
        Path file = tempDir.resolve("subdir_missing_check.log");
        FileAuditLogger logger = new FileAuditLogger(file, AuditFormat.CSV);

        logger.log(record("r1", "d1"));
        logger.log(record("r2", "d2"));
        logger.log(record("r3", "d3"));

        assertTrue(Files.exists(file));
        assertEquals(3, Files.readAllLines(file).size());
    }
}
