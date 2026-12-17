package ru.promelectronika.chz.scanner.capture;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.util.concurrent.BlockingQueue;

public class IpCameraCapture implements Runnable {

    private static final Logger logger = LoggerFactory.getLogger(IpCameraCapture.class);

    private final String streamUrl;
    private final BlockingQueue<BufferedImage> frameQueue;
    private volatile boolean running = false;

    public IpCameraCapture(String streamUrl, BlockingQueue<BufferedImage> frameQueue) {
        this.streamUrl = streamUrl;
        this.frameQueue = frameQueue;
    }

    public BlockingQueue<BufferedImage> getFrameQueue() {
        return frameQueue;
    }

    @Override
    public void run() {
        // Подавляем нативные логи FFmpeg
        avutil.av_log_set_level(avutil.AV_LOG_QUIET);

        FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(streamUrl);
        Java2DFrameConverter converter = new Java2DFrameConverter();

        grabber.setImageWidth(1280);
        grabber.setImageHeight(720);
        grabber.setFrameRate(15);

        try {
            logger.info("Подключение к камере: {}", streamUrl);
            grabber.start();
            logger.info("Камера подключена. Захват кадров...");

            running = true;
            while (running) {
                Frame frame = grabber.grabImage();
                if (frame == null || frame.image == null) {
                    continue;
                }

                // КОНВЕРТАЦИЯ В ЭТОМ ЖЕ ПОТОКЕ (CameraThread)
                // Пока нативный буфер валиден — конвертируем в чистый Java-объект
                BufferedImage image = converter.convert(frame);

                if (image != null) {
                    // Кладём в очередь БЕЗОПАСНЫЙ Java-объект
                    if (!frameQueue.offer(image)) {
                        logger.debug("Очередь кадров заполнена, кадр пропущен");
                    }
                }
            }
        } catch (Exception e) {
            if (running) {
                logger.error("Ошибка захвата видео", e);
            }
        } finally {
            try {
                grabber.stop();
                grabber.release();
            } catch (Exception e) {
                logger.error("Ошибка при освобождении ресурсов grabber", e);
            }
        }
    }

    public void stop() {
        running = false;
    }
}