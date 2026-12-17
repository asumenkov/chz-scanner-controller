package ru.promelectronika.chz.scanner.core.api;

import ru.promelectronika.chz.scanner.core.model.AuditRecord;

public interface AuditLogger {
    void log (AuditRecord record);
}
