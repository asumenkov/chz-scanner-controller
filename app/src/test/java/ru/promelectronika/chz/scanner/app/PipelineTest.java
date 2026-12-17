package ru.promelectronika.chz.scanner.app;

import static org.junit.jupiter.api.Assertions.*;

class PipelineTest {
    public static void main(String[] args) throws InterruptedException {
        String cameraUrl = "http://192.168.100.141:8080/video";
        Pipeline pipeline = new Pipeline(cameraUrl);
        pipeline.start();

        System.out.println("Конвейер работает. Нажмите Ctrl+C для остановки (или ждите 60 сек)...");
        Thread.sleep(60000);


        pipeline.stop();
        System.out.println("Тест завершен");
    }

}