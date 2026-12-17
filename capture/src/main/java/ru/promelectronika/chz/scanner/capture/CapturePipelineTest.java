package ru.promelectronika.chz.scanner.capture;

import ru.promelectronika.chz.scanner.decoder.zxing.ZxingDecoder;

import java.util.concurrent.LinkedBlockingQueue;

public class CapturePipelineTest {
    public static void main(String[] args) throws InterruptedException {

//// В самом начале main(), до создания grabber
//        System.setProperty("org.bytedeco.javacpp.logger", "slf4j");
//        System.setProperty("org.bytedeco.javacpp.logger.debug", "false");

// Или через FFmpeg API:
        org.bytedeco.ffmpeg.global.avutil.av_log_set_level(org.bytedeco.ffmpeg.global.avutil.AV_LOG_QUIET);

        String url = "http://192.168.100.141:8080/video";
        IpCameraCapture camera = new IpCameraCapture(url, new LinkedBlockingQueue<>());
        DecodeWorker decoder = new DecodeWorker(camera.getFrameQueue(), new ZxingDecoder());

        Thread cameraThread = new Thread(camera,"CameraThread");
        Thread decoderThread = new Thread(decoder, "DecoderThread");


        cameraThread.start();
        decoderThread.start();


        Thread.sleep(30000);

        camera.stop();
        decoder.stop();


        cameraThread.join(5000);
        decoderThread.join(5000);

        System.out.println("Test is ended");

    }
}
