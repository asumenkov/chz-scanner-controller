package ru.promelectronika.chz.scanner.capture;

import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.promelectronika.chz.scanner.core.api.Decoder;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.DecodeError;
import ru.promelectronika.chz.scanner.core.model.DecodedCode;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class DecodeWorker implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(DecodeWorker.class);

    private final BlockingQueue<BufferedImage> frameQueue;
    private final Decoder decoder;
    private volatile boolean running = true;

    private final ConcurrentHashMap<String, Instant> decodedCache = new ConcurrentHashMap<>();
    private static final Duration DEDUP_TTL = Duration.ofSeconds(30);


    public DecodeWorker(BlockingQueue<BufferedImage> frameQueue, Decoder decoder) {
        this.frameQueue = frameQueue;
        this.decoder = decoder;
    }


    @Override
    public void run() {
        int processedCount = 0;
        int decodedCount = 0;
        int failedCount = 0;
        int duplicateCount = 0;

        logger.info("DecodeWorker запущен. Ожидаю кадры...");

        while (running) {
            try {
                BufferedImage image = frameQueue.poll(1, TimeUnit.SECONDS);

                if (image == null) {
                    continue;
                }

                processedCount++;

                // Декодируем напрямую из BufferedImage
                Result<DecodedCode, ?> result = decoder.decode(image);

                if (result.isSuccess()) {
                    DecodedCode code = result.getOrThrow();
                    // Проверяем дедупликацию
                    if (isDuplicate(code.rawString())){
                        duplicateCount++;
                        logger.debug("Дубликат кода: {}", code.rawString());
                    } else {
                        decodedCount++;
                        logger.info("Код распознан! Raw: {}", code.rawString());

                    }
                } else {
                    failedCount++;
                    // Логируем только каждый 100-й failure, чтобы не спамить
                    if (failedCount % 100 == 0) {
                        logger.debug("Не распознано кадров: {} из {}", failedCount, processedCount);
                    }
                }

                // Статистика раз в 100 кадров
                if (processedCount % 100 == 0) {
                    logger.info("Обработано: {}, распознано: {}, не распознано: {}",
                            processedCount, decodedCount, failedCount);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                logger.error("Ошибка обработки кадра", e);
            }
        }
        logger.info("DecodeWorker остановлен. Обработано кадров: {}", processedCount);
        logger.info("Обработано кадров: {}, распознано кодов: {}", processedCount, decodedCount);
    }

    /**
     * Проверяет, был ли код уже распознан в последние DEDUP_TTL секунд.
     * @param rawString сырая строка кода
     * @return true если дубликат
     */
    private boolean isDuplicate(String rawString) {
        Instant now = Instant.now();
        Instant lastSeen = decodedCache.put(rawString, now);

        if (lastSeen == null) {
            // Первый раз видим этот код
            return false;
        }

        // Проверяем, не истёк ли TTL
        if (Duration.between(lastSeen, now).compareTo(DEDUP_TTL) > 0) {
            // TTL истёк, считаем новым кодом
            return false;
        }

        // Код уже был в последние 30 секунд
        return true;
    }


    public void stop() {
        running = false;
    }
}
