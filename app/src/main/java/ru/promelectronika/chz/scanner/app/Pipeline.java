package ru.promelectronika.chz.scanner.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promelectronika.chz.parser.gs1.Gs1ParserImpl;
import ru.promelectronika.chz.scanner.capture.IpCameraCapture;
import ru.promelectronika.chz.scanner.core.api.*;
import ru.promelectronika.chz.scanner.core.exception.DecodeError;
import ru.promelectronika.chz.scanner.core.exception.ParseError;
import ru.promelectronika.chz.scanner.core.exception.ValidationError;
import ru.promelectronika.chz.scanner.core.model.AuditRecord;
import ru.promelectronika.chz.scanner.core.model.CheckResult;
import ru.promelectronika.chz.scanner.core.model.DecodedCode;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;
import ru.promelectronika.chz.scanner.core.monitor.PipelineMonitor;
import ru.promelectronika.chz.scanner.decoder.zxing.ZxingDecoder;
import ru.promelectronika.chz.scanner.validator.km.KmValidatorImpl;
import ru.pronelectronika.chz.scanner.audit.file.AuditFormat;
import ru.pronelectronika.chz.scanner.audit.file.FileAuditLogger;
import ru.pronelectronika.chz.scanner.chz.mock.MockClient;
import ru.pronelectronika.chz.scanner.ones.mock.MockOnesClient;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.*;

public class Pipeline {
    private static final Logger logger = LoggerFactory.getLogger(Pipeline.class);
    private static final Duration DEDUP_TTL = Duration.ofSeconds(30);


    private final IpCameraCapture camera;
    private final Decoder decoder;
    private final Gs1Parser parser;
    private final KmValidator validator;
    private final ChzClient chzClient;
    private final OnesClient onesClient;
    private final AuditLogger auditLogger;
    private final PipelineMonitor monitor;
    ;
    // Очереди (каналы) между этапами
    private final BlockingQueue<BufferedImage> rawFramesQueue = new LinkedBlockingQueue<>(10);
    private final BlockingQueue<DecodedCode> decodedQueue = new LinkedBlockingQueue<>(50);
    private final BlockingQueue<ParsedKm> parsedQueue = new LinkedBlockingQueue<>(50);
    private final BlockingQueue<ParsedKm> validatedQueue = new LinkedBlockingQueue<>(50);


    private final ConcurrentHashMap<String, Instant> dedupCache = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newFixedThreadPool(5);
    private volatile boolean running = false;


    private int totalFrames = 0;
    private int decodedFrames = 0;
    private int gs1Filtered = 0;
    private int duplicates = 0;

    public Pipeline(String cameraUrl) {
        this.camera = new IpCameraCapture(cameraUrl, rawFramesQueue);
        this.decoder = new ZxingDecoder();
        this.parser = new Gs1ParserImpl();
        this.validator = new KmValidatorImpl();
        this.chzClient = new MockClient();
        this.onesClient = new MockOnesClient();
        this.auditLogger = new FileAuditLogger(Path.of("audit.log"), AuditFormat.JSON);

        monitor = new PipelineMonitor();
    }


    public void start() {
        this.running = true;
        logger.info("=== Запуск конвейера ===");
        javafx.application.Platform.runLater(
                () -> monitor.setPipelineStatus("Работает")
        );

        executor.submit(camera);

        executor.submit(this::decodeStage);

        executor.submit(this::parsedStage);

        executor.submit(this::validateStage);

        executor.submit(this::integrationStage);
    }

    @Deprecated
    private void integrationStageOld() {
        logger.info("[IntegrationStage] Запущен");
        while (running) {
            try {
                ParsedKm km = validatedQueue.poll(1, TimeUnit.SECONDS);
                if (km == null) continue;

                // Проверка в ЧЗ
                ChzStatus chzStatus = chzClient.check(km);

                // Отправка в 1С
                CheckResult checkResult = new CheckResult(km, chzStatus, null, null, Instant.now());
                OnesStatus onesStatus = onesClient.send(checkResult);

                // Аудит
                auditLogger.log(new AuditRecord(Instant.now(), "camera", "SUCCESS",
                        km.rawString(), km.gtin(), km.serial(), "OK",
                        "CHZ=" + chzStatus + ", 1C=" + onesStatus));

                logger.info("✅ Код обработан: GTIN={}, Serial={}", km.gtin(), km.serial());

            } catch (Exception e) {
                logger.error("[IntegrationStage] Ошибка", e);
            }
        }
    }

    private void integrationStage() {
        logger.info("[IntegrationStage] Запущен");
        while (running) {
            try {
                ParsedKm km = validatedQueue.poll(1, TimeUnit.SECONDS);
                if (km == null) continue;

                ChzStatus chzStatus = chzClient.check(km);

                CheckResult checkResult = new CheckResult(km, chzStatus, null, null, Instant.now());
                OnesStatus onesStatus = onesClient.send(checkResult);

                auditLogger.log(new AuditRecord(Instant.now(), "camera", "SUCCESS",
                        km.rawString(), km.gtin(), km.serial(), "OK",
                        "CHZ=" + chzStatus + ", 1C=" + onesStatus));

                logger.info("✅ Код обработан: GTIN={}, Serial={}", km.gtin(), km.serial());
                javafx.application.Platform.runLater(
                        () -> monitor.onCodeDecoded(km.gtin(), km.serial(), chzStatus.name(), onesStatus.name())
                );
            } catch (Exception e) {
                logger.error("[IntegrationStage] Ошибка", e);
            }

        }
    }

    @Deprecated
    private void validateStageOld() {
        logger.info("[ValidateStage] Запущен");
        while (running) {
            try {
                ParsedKm km = parsedQueue.poll(1, TimeUnit.SECONDS);
                if (km == null) {
                    continue;
                }
                Result<Boolean, ValidationError> result = validator.validate(km);
                if (result.isSuccess()) {
                    validatedQueue.offer(km);
                } else {
                    auditLogger.log(new AuditRecord(Instant.now(), "unknown", "VALIDATE_ERROR",
                            km.rawString(), km.gtin(), km.serial(), "FAILURE", result.getErrorOrThrow().reasons().toString()));
                }
            } catch (Exception e) {
                logger.error("[ValidateStage] Ошибка", e);
            }
        }
    }

    private void validateStage() {
        logger.info("[ValidateStage] Запущен");
        while (running) {
            try {
                ParsedKm km = parsedQueue.poll(1, TimeUnit.SECONDS);
                if (km == null) {
                    continue;
                }
                Result<Boolean, ValidationError> result = validator.validate(km);
                if (result.isSuccess()) {
                    validatedQueue.offer(km);
                } else {
                    auditLogger.log(new AuditRecord(Instant.now(), "unknown", "VALIDATE_ERROR",
                            km.rawString(), km.gtin(), km.serial(), "FAILURE",
                            result.getErrorOrThrow().reasons().toString()));
                }
            } catch (Exception e) {
                logger.error("[ValidateStage] Ошибка", e);
            }
        }
    }


    @Deprecated
    private void parsedStageOld() {
        logger.info("[ParseStage] Запущен");

        while (running) {
            try {
                DecodedCode code = this.decodedQueue.poll(1, TimeUnit.SECONDS);
                if (code == null) {
                    continue;
                }

                Result<ParsedKm, ParseError> result = parser.parse(code.rawString());
                if (result.isSuccess()) {
                    parsedQueue.offer(result.getOrThrow());
                } else {
                    auditLogger.log(new AuditRecord(Instant.now(), code.source(), "PARSE_ERROR",
                            code.rawString(), null, null, "FAILURE", result.getErrorOrThrow().message()));
                }

            } catch (Exception e) {

                logger.error("[ParseStage] Ошибка");
            }
        }
    }

    private void parsedStage() {
        logger.info("[ParseStage] Запущен");

        while (running) {
            try {
                DecodedCode code = decodedQueue.poll(1, TimeUnit.SECONDS);
                if (code == null) {
                    continue;
                }

                Result<ParsedKm, ParseError> result = parser.parse(code.rawString());
                if (result.isSuccess()) {
                    parsedQueue.offer(result.getOrThrow());
                } else {
                    auditLogger.log(new AuditRecord(Instant.now(), code.source(), "PARSE_ERROR",
                            code.rawString(), null, null, "FAILURE", result.getErrorOrThrow().message()));
                }

            } catch (Exception e) {
                logger.error("[ParseStage] Ошибка", e);
            }
        }
    }

    @Deprecated
    private void decodeStageOld() {
        logger.info("[DecodeStage] Запущен");
        while (running) {
            try {
                BufferedImage image = rawFramesQueue.poll(1, TimeUnit.SECONDS);
                if (image == null) {
                    continue;
                }
                Result<DecodedCode, DecodeError> result = decoder.decode(image);
                if (result.isSuccess()) {
                    DecodedCode code = result.getOrThrow();
                    if (!isDuplicate(code.rawString())) {
                        decodedQueue.offer(code);
                    }
                }

            } catch (Exception e) {
                logger.error("[DecodeStage] ошибка ", e);
            }
        }
    }

    private void decodeStage() {
        logger.info("[DecodeStage] Запущен");
        while (running) {
            try {
                BufferedImage image = rawFramesQueue.poll(1, TimeUnit.SECONDS);
                if (image == null) {
                    continue;
                }

                totalFrames++;

                Result<DecodedCode, DecodeError> result = decoder.decode(image);
                if (result.isSuccess()) {
                    DecodedCode code = result.getOrThrow();

                    // ФИЛЬТР GS1 — пропускаем не-GS1 коды
                    if (!isGs1DataMatrix(code.rawString())) {
                        gs1Filtered++;
                        logger.debug("Отфильтрован не-GS1 код: {}", code.rawString());
                        continue;
                    }

                    // Дедупликация
                    if (isDuplicate(code.rawString())) {
                        duplicates++;
                        logger.debug("Дубликат кода: {}", code.rawString());
                        continue;
                    }

                    decodedFrames++;
                    decodedQueue.offer(code);
                }

                // Статистика каждые 100 кадров
                if (totalFrames % 100 == 0) {
                    logger.info("Статистика: всего={}, распознано={}, отфильтровано не-GS1={}, дубликатов={}",
                            totalFrames, decodedFrames, gs1Filtered, duplicates);
                }
                javafx.application.Platform.runLater(
                        () -> monitor.updateStatistics(totalFrames, decodedFrames, gs1Filtered, duplicates, 0)
                );
            } catch (Exception e) {
                logger.error("[DecodeStage] ошибка", e);
            }

        }
    }

    public void stop() {

        logger.info("=== Конвейер останавливается. Статистика: всего={}, распознано={}, отфильтровано={}, дубликатов={} ===",
                totalFrames, decodedFrames, gs1Filtered, duplicates);
        this.running = false;
        camera.stop();
        executor.shutdown();
        javafx.application.Platform.runLater(
                () -> monitor.setPipelineStatus("Остановлен")
        );
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
        }

        logger.info("=== Конвейер остановлен. Статистика: всего={}, распознано={}, отфильтровано={}, дубликатов={} ===",
                totalFrames, decodedFrames, gs1Filtered, duplicates);
    }


    private boolean isDuplicate(String rawString) {
        Instant now = Instant.now();
        Instant lastSeen = dedupCache.put(rawString, now);
        if (lastSeen == null) return false;
        return Duration.between(lastSeen, now).compareTo(DEDUP_TTL) <= 0;
    }

    private boolean isGs1DataMatrix(String rawString) {
        if (rawString == null || rawString.isEmpty()) {
            return false;
        }

        boolean startsWithFnc1 = rawString.charAt(0) == '\u001D';
        boolean containsGtin = rawString.contains("01");
        boolean minLength = rawString.length() >= 20;

        return (startsWithFnc1 || containsGtin) && minLength;
    }

    public PipelineMonitor getMonitor() {
        return monitor;
    }
}
