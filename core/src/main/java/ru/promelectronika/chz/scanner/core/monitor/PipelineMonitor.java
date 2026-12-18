package ru.promelectronika.chz.scanner.core.monitor;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.Instant;

public class PipelineMonitor {

    // Счётчики
    private final IntegerProperty totalFrames = new SimpleIntegerProperty(0);
    private final IntegerProperty decodedFrames = new SimpleIntegerProperty(0);
    private final IntegerProperty gs1Filtered = new SimpleIntegerProperty(0);
    private final IntegerProperty duplicates = new SimpleIntegerProperty(0);
    private final IntegerProperty errors = new SimpleIntegerProperty(0);


    // Последний код
    private final StringProperty lastGtin = new SimpleStringProperty("—");
    private final StringProperty lastSerial = new SimpleStringProperty("—");
    private final StringProperty lastChzStatus = new SimpleStringProperty("—");
    private final StringProperty lastOnesStatus = new SimpleStringProperty("—");

    // Лог последних 50 кодов
    private final ObservableList<String> recentCodes = FXCollections.observableArrayList();
    private static final int MAX_RECENT = 50;

    // Статус конвейера
    private final StringProperty pipelineStatus = new SimpleStringProperty("Остановлен");

    public int getTotalFrames() {
        return totalFrames.get();
    }

    public IntegerProperty totalFramesProperty() {
        return totalFrames;
    }

    public int getDecodedFrames() {
        return decodedFrames.get();
    }

    public IntegerProperty decodedFramesProperty() {
        return decodedFrames;
    }

    public int getGs1Filtered() {
        return gs1Filtered.get();
    }

    public IntegerProperty gs1FilteredProperty() {
        return gs1Filtered;
    }

    public int getDuplicates() {
        return duplicates.get();
    }

    public IntegerProperty duplicatesProperty() {
        return duplicates;
    }

    public int getErrors() {
        return errors.get();
    }

    public IntegerProperty errorsProperty() {
        return errors;
    }

    public String getLastGtin() {
        return lastGtin.get();
    }

    public StringProperty lastGtinProperty() {
        return lastGtin;
    }

    public String getLastSerial() {
        return lastSerial.get();
    }

    public StringProperty lastSerialProperty() {
        return lastSerial;
    }

    public String getLastChzStatus() {
        return lastChzStatus.get();
    }

    public StringProperty lastChzStatusProperty() {
        return lastChzStatus;
    }

    public String getLastOnesStatus() {
        return lastOnesStatus.get();
    }

    public StringProperty lastOnesStatusProperty() {
        return lastOnesStatus;
    }

    public ObservableList<String> getRecentCodes() {
        return recentCodes;
    }

    public String getPipelineStatus() {
        return pipelineStatus.get();
    }

    public StringProperty pipelineStatusProperty() {
        return pipelineStatus;
    }


    // Обновление статистики
    public void updateStatistics(int total, int decoded, int filtered, int dup, int err) {
        totalFrames.set(total);
        decodedFrames.set(decoded);
        gs1Filtered.set(filtered);
        duplicates.set(dup);
        errors.set(err);
    }

    // Новый код распознан
    public void onCodeDecoded(String gtin, String serial, String chz, String ones) {
        lastGtin.set(gtin != null ? gtin : "—");
        lastSerial.set(serial != null ? serial : "—");
        lastChzStatus.set(chz != null ? chz : "—");
        lastOnesStatus.set(ones != null ? ones : "—");

        String logEntry = String.format("[%s] GTIN=%s, Serial=%s, ЧЗ=%s, 1С=%s",
                Instant.now().toString().substring(11, 19),
                gtin, serial, chz, ones);

        recentCodes.add(0, logEntry);
        if (recentCodes.size() > MAX_RECENT) {
            recentCodes.remove(MAX_RECENT);
        }
    }

    public void setPipelineStatus(String status) {
        pipelineStatus.set(status);
    }

}
