package ru.promelectronika.chz.scanner.capture;

import java.util.concurrent.LinkedBlockingQueue;

public class CameraTest {
    public static void main(String[] args) throws InterruptedException {
        String url = "http://192.168.100.141:8080/video";
        IpCameraCapture capture = new IpCameraCapture(url, new LinkedBlockingQueue<>());
        Thread thread = new Thread(capture);
        thread.start();

        Thread.sleep(10000);
        capture.stop();
        System.out.println("Tetst ended");


    }
}
