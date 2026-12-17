package ru.pronelectronika.chz.scanner.audit.file;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.promelectronika.chz.scanner.core.api.AuditLogger;
import ru.promelectronika.chz.scanner.core.model.AuditRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;

public class FileAuditLogger implements AuditLogger {

    private final Path filePath;
    private final AuditFormat format;
    private final ObjectMapper objectMapper;

    public FileAuditLogger(Path filePath, AuditFormat format) {
        this.filePath = filePath;
        this.format = format;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public void log(AuditRecord record) {

        if (record == null) {
            return;
        }
        try {
            String line;
            if (format == AuditFormat.JSON){
                line = formatAsJson(record);
            } else {
                line = formatAsCsv(record);
            }

            // Дописываем в конец файла. Создаем файл, если его нет.
            Files.writeString(
                    filePath,
                    line + System.lineSeparator(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );

        } catch (Exception e ){
            System.err.println("[Audit] Ошибка записи в файл " + filePath + ": " + e.getMessage());
        }



    }

    private String formatAsJson(AuditRecord record) throws IOException {
        // Используем LinkedHashMap, чтобы сохранить порядок полей
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("timestamp", record.timestamp().toString());
        map.put("source", record.source());
        map.put("stage", record.stage());
        map.put("rawString", record.rawString());
        map.put("gtin", record.gtin());
        map.put("serial", record.serial());
        map.put("status", record.status());
        map.put("details", record.details());

        return objectMapper.writeValueAsString(map);
    }

    private String formatAsCsv(AuditRecord record) {
        // Простой CSV. Экранируем поля, если они содержат запятые или кавычки.
        return String.join(",",
                record.timestamp().toString(),
                escapeCsv(record.source()),
                escapeCsv(record.stage()),
                escapeCsv(record.rawString()),
                escapeCsv(record.gtin()),
                escapeCsv(record.serial()),
                escapeCsv(record.status()),
                escapeCsv(record.details())
        );
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

}
