package ru.promelectronika.chz.scanner.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promelectronika.chz.parser.gs1.Gs1ParserImpl;
import ru.promelectronika.chz.scanner.core.api.*;
import ru.promelectronika.chz.scanner.core.exception.DecodeError;
import ru.promelectronika.chz.scanner.core.model.AuditRecord;
import ru.promelectronika.chz.scanner.core.model.CheckResult;
import ru.promelectronika.chz.scanner.core.model.DecodedCode;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;
import ru.promelectronika.chz.scanner.decoder.zxing.ZxingDecoder;
import ru.promelectronika.chz.scanner.validator.km.KmValidatorImpl;
import ru.pronelectronika.chz.scanner.audit.file.AuditFormat;
import ru.pronelectronika.chz.scanner.audit.file.FileAuditLogger;
import ru.pronelectronika.chz.scanner.chz.mock.MockClient;
import ru.pronelectronika.chz.scanner.ones.mock.MockOnesClient;

import java.io.File;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Использование: java -jar app.jar <путь к папке с изображениями> [csv|json]");
            System.exit(1);
        }

        String folderPath = args[0];
        AuditFormat auditFormat = args.length > 1 ? AuditFormat.valueOf(args[1].toUpperCase()) : AuditFormat.JSON;

        File folder = new File(folderPath);
        if (!folder.exists() || !folder.isDirectory()) {
            logger.error("Папка не найдена: {}", folderPath);
            System.exit(1);
        }

// Инициализация компонентов
        Decoder decoder = new ZxingDecoder();
        Gs1Parser parser = new Gs1ParserImpl();
        KmValidator validator = new KmValidatorImpl();
        ChzClient chzClient = new MockClient();
        OnesClient onesClient = new MockOnesClient();
        AuditLogger auditLogger = new FileAuditLogger(Path.of("audit.log"), auditFormat);

        logger.info("Начало обработки. Папка: {}, Формат аудита: {}", folderPath, auditFormat);

        File[] files = folder.listFiles((dir, name) ->
                name.toLowerCase().endsWith(".jpg") ||
                        name.toLowerCase().endsWith(".png") ||
                        name.toLowerCase().endsWith(".jpeg")
        );

        if (files == null || files.length == 0) {
            logger.warn("Изображения не найдены в папке: {}", folderPath);
            return;
        }

        int total = files.length;
        int success = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();
        for (File file : files) {
            logger.info("Обработка файла: {}", file.getName());
            try {

                Result<DecodedCode, DecodeError> decodeResult = decoder.decode(file);
                if (!decodeResult.isSuccess()) {
                    auditLogger.log(new AuditRecord(
                            Instant.now(), file.getName(), "DECODE", null, null, null,
                            "FAILURE", decodeResult.getErrorOrThrow().toString()
                    ));
                    failed++;
                    errors.add(file.getName() + ": " + decodeResult.getErrorOrThrow());
                    continue;
                }

                DecodedCode decoded = decodeResult.getOrThrow();
                auditLogger.log(new AuditRecord(
                        Instant.now(), file.getName(), "DECODED", decoded.rawString(),
                        null, null, "SUCCESS", null
                ));
                logger.debug("Декодировано: {}", decoded.rawString());

                // 2. Парсинг
                Result<ParsedKm, ?> parseResult = parser.parse(decoded.rawString());
                if (!parseResult.isSuccess()) {
                    auditLogger.log(new AuditRecord(
                            Instant.now(), file.getName(), "PARSE", decoded.rawString(),
                            null, null, "FAILURE", parseResult.getErrorOrThrow().toString()
                    ));
                    failed++;
                    errors.add(file.getName() + ": " + parseResult.getErrorOrThrow());
                    continue;
                }

                ParsedKm parsed = parseResult.getOrThrow();
                auditLogger.log(new AuditRecord(
                        Instant.now(), file.getName(), "PARSED", parsed.rawString(),
                        parsed.gtin(), parsed.serial(), "SUCCESS", null
                ));
                logger.debug("Распарсено: GTIN={}, Serial={}", parsed.gtin(), parsed.serial());

                // 3. Валидация
                Result<Boolean, ?> validationResult = validator.validate(parsed);
                if (!validationResult.isSuccess()) {
                    auditLogger.log(new AuditRecord(
                            Instant.now(), file.getName(), "VALIDATE", parsed.rawString(),
                            parsed.gtin(), parsed.serial(), "FAILURE",
                            validationResult.getErrorOrThrow().toString()
                    ));
                    failed++;
                    errors.add(file.getName() + ": " + validationResult.getErrorOrThrow());
                    continue;
                }

                auditLogger.log(new AuditRecord(
                        Instant.now(), file.getName(), "VALIDATED", parsed.rawString(),
                        parsed.gtin(), parsed.serial(), "SUCCESS", null
                ));
                logger.debug("Валидация пройдена");

                // 4. Проверка в ЧЗ
                ChzStatus chzStatus = chzClient.check(parsed);
                auditLogger.log(new AuditRecord(
                        Instant.now(), file.getName(), "CHZ_CHECK", parsed.rawString(),
                        parsed.gtin(), parsed.serial(), "SUCCESS",
                        "CHZ Status: " + chzStatus
                ));
                logger.debug("Статус ЧЗ: {}", chzStatus);

                // 5. Отправка в 1С
                CheckResult checkResult = new CheckResult(
                        parsed, chzStatus, null, null, Instant.now()
                );
                OnesStatus onesStatus = onesClient.send(checkResult);
                auditLogger.log(new AuditRecord(
                        Instant.now(), file.getName(), "SENT_TO_1C", parsed.rawString(),
                        parsed.gtin(), parsed.serial(), "SUCCESS",
                        "1C Status: " + onesStatus
                ));
                logger.debug("Отправлено в 1С: {}", onesStatus);

                success++;


            } catch (Exception e) {
                logger.error("Необработанная ошибка для файла {}: {}", file.getName(), e.getMessage(), e);
                auditLogger.log(new AuditRecord(
                        Instant.now(), file.getName(), "ERROR", null, null, null,
                        "FAILURE", e.getMessage()
                ));
                failed++;
                errors.add(file.getName() + ": " + e.getMessage());
            }
        }

        // Итоговая сводка
        logger.info("=== Обработка завершена ===");
        logger.info("Всего файлов: {}", total);
        logger.info("Успешно: {}", success);
        logger.info("С ошибками: {}", failed);

        if (!errors.isEmpty()) {
            logger.warn("Список ошибок:");
            errors.forEach(err -> logger.warn("  - {}", err));
        }

    }
}
