package ru.promelectronika.chz.scanner.app.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ru.promelectronika.chz.scanner.app.Pipeline;
import ru.promelectronika.chz.scanner.core.monitor.PipelineMonitor;



public class GuiApp extends Application {
    private Pipeline pipeline;
    private PipelineMonitor monitor;

    @Override
    public void start(Stage primaryStage) throws Exception {

        initPipline("http://192.168.100.141:8080/video");
        primaryStage.setTitle("Сканер Честный Знак");
        primaryStage.setWidth(900);
        primaryStage.setHeight(700);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        root.setTop(createControlPanel());

        HBox center = new HBox(10);
        center.getChildren().addAll(createStatsPanel(), createLogPanel());
        root.setCenter(center);

        root.setBottom(createLastCodePanel());

        Scene scene = new Scene(root);
        primaryStage.setScene(scene);
        primaryStage.show();

        // Автостарт
        startPipeline("http://192.168.100.141:8080/video");
    }

    private VBox createControlPanel() {
        VBox panel = new VBox(5);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-background-color: #f0f0f0;");

        HBox buttons = new HBox(10);
        Button stopBtn = new Button("⏹ Стоп");
        Button exitBtn = new Button("✕ Выход");

        stopBtn.setOnAction(e -> stopPipeline());
        exitBtn.setOnAction(e -> {
            stopPipeline();
            Platform.exit();
        });

        buttons.getChildren().addAll(stopBtn, exitBtn);
        panel.getChildren().add(buttons);
        return panel;
    }

    private VBox createStatsPanel() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(10));
        panel.setPrefWidth(300);
        panel.setStyle("-fx-border-color: #ccc;");

        Label title = new Label("Статистика");
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        GridPane stats = new GridPane();
        stats.setHgap(10);
        stats.setVgap(5);

        stats.add(new Label("Всего кадров:"), 0, 0);
        Label totalLbl = new Label();
        totalLbl.textProperty().bind(monitor.totalFramesProperty().asString());
        stats.add(totalLbl, 1, 0);

        stats.add(new Label("Распознано:"), 0, 1);
        Label decodedLbl = new Label();
        decodedLbl.textProperty().bind(monitor.decodedFramesProperty().asString());
        stats.add(decodedLbl, 1, 1);

        stats.add(new Label("Отфильтровано:"), 0, 2);
        Label filteredLbl = new Label();
        filteredLbl.textProperty().bind(monitor.gs1FilteredProperty().asString());
        stats.add(filteredLbl, 1, 2);

        stats.add(new Label("Дубликатов:"), 0, 3);
        Label dupLbl = new Label();
        dupLbl.textProperty().bind(monitor.duplicatesProperty().asString());
        stats.add(dupLbl, 1, 3);

        stats.add(new Label("Статус:"), 0, 4);
        Label statusLbl = new Label();
        statusLbl.textProperty().bind(monitor.pipelineStatusProperty());
        statusLbl.setStyle("-fx-font-weight: bold;");
        stats.add(statusLbl, 1, 4);

        panel.getChildren().addAll(title, stats);
        return panel;
    }

    private VBox createLogPanel() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-border-color: #ccc;");

        Label title = new Label("Последние коды");
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        ListView<String> logList = new ListView<>();
        logList.setItems(monitor.getRecentCodes());
        logList.setPrefHeight(400);

        panel.getChildren().addAll(title, logList);
        return panel;
    }

    private VBox createLastCodePanel() {
        VBox panel = new VBox(5);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-background-color: #e8f5e9; -fx-border-color: #4caf50;");

        Label title = new Label("Последний код");
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        GridPane lastCode = new GridPane();
        lastCode.setHgap(10);
        lastCode.setVgap(5);

        lastCode.add(new Label("GTIN:"), 0, 0);
        Label gtinLbl = new Label();
        gtinLbl.textProperty().bind(monitor.lastGtinProperty());
        lastCode.add(gtinLbl, 1, 0);

        lastCode.add(new Label("Serial:"), 0, 1);
        Label serialLbl = new Label();
        serialLbl.textProperty().bind(monitor.lastSerialProperty());
        lastCode.add(serialLbl, 1, 1);

        lastCode.add(new Label("ЧЗ:"), 0, 2);
        Label chzLbl = new Label();
        chzLbl.textProperty().bind(monitor.lastChzStatusProperty());
        lastCode.add(chzLbl, 1, 2);

        lastCode.add(new Label("1С:"), 0, 3);
        Label onesLbl = new Label();
        onesLbl.textProperty().bind(monitor.lastOnesStatusProperty());
        lastCode.add(onesLbl, 1, 3);

        panel.getChildren().addAll(title, lastCode);
        return panel;
    }


    private void startPipeline(String cameraUrl) {
//        pipeline = new Pipeline(cameraUrl);
//        monitor = pipeline.getMonitor();
        pipeline.start();
    }
    private void initPipline(String cameraUrl){
        pipeline = new Pipeline(cameraUrl);
        monitor = pipeline.getMonitor();

    }

    private void stopPipeline() {
        if (pipeline != null) {
            pipeline.stop();
            pipeline = null;
        }
    }

    public static void main(String[] args) {
        GuiApp.launch(args);
    }

}
