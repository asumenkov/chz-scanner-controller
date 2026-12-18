package ru.promelectronika.chz.scanner.core.monitor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PipelineMonitorTest {

    private PipelineMonitor monitor;

    @BeforeEach
    void setUp() {
        monitor = new PipelineMonitor();
    }

    @Test
    void initialState_defaults() {
        assertEquals(0, monitor.getTotalFrames());
        assertEquals(0, monitor.getDecodedFrames());
        assertEquals(0, monitor.getGs1Filtered());
        assertEquals(0, monitor.getDuplicates());
        assertEquals(0, monitor.getErrors());
        assertEquals("—", monitor.getLastGtin());
        assertEquals("—", monitor.getLastSerial());
        assertEquals("—", monitor.getLastChzStatus());
        assertEquals("—", monitor.getLastOnesStatus());
        assertEquals("Остановлен", monitor.getPipelineStatus());
        assertTrue(monitor.getRecentCodes().isEmpty());
    }

    @Test
    void updateStatistics_setsAllCounters() {
        monitor.updateStatistics(100, 42, 7, 3, 5);

        assertEquals(100, monitor.getTotalFrames());
        assertEquals(42, monitor.getDecodedFrames());
        assertEquals(7, monitor.getGs1Filtered());
        assertEquals(3, monitor.getDuplicates());
        assertEquals(5, monitor.getErrors());
    }

    @Test
    void onCodeDecoded_updatesLastCodeAndLog() {
        monitor.onCodeDecoded("04602443829017", "SER1", "FOUND", "ACCEPTED");

        assertEquals("04602443829017", monitor.getLastGtin());
        assertEquals("SER1", monitor.getLastSerial());
        assertEquals("FOUND", monitor.getLastChzStatus());
        assertEquals("ACCEPTED", monitor.getLastOnesStatus());

        assertEquals(1, monitor.getRecentCodes().size());
        String entry = monitor.getRecentCodes().get(0);
        assertTrue(entry.contains("GTIN=04602443829017"), entry);
        assertTrue(entry.contains("Serial=SER1"), entry);
        assertTrue(entry.contains("ЧЗ=FOUND"), entry);
        assertTrue(entry.contains("1С=ACCEPTED"), entry);
    }

    @Test
    void onCodeDecoded_nullFields_replacedWithDash() {
        monitor.onCodeDecoded(null, null, null, null);

        assertEquals("—", monitor.getLastGtin());
        assertEquals("—", monitor.getLastSerial());
        assertEquals("—", monitor.getLastChzStatus());
        assertEquals("—", monitor.getLastOnesStatus());
    }

    @Test
    void onCodeDecoded_newestEntryFirst() {
        monitor.onCodeDecoded("GTIN_FIRST", "S1", "FOUND", "ACCEPTED");
        monitor.onCodeDecoded("GTIN_SECOND", "S2", "NOT_FOUND", "REJECTED");

        assertEquals(2, monitor.getRecentCodes().size());
        assertTrue(monitor.getRecentCodes().get(0).contains("GTIN=GTIN_SECOND"));
        assertTrue(monitor.getRecentCodes().get(1).contains("GTIN=GTIN_FIRST"));
    }

    @Test
    void recentCodes_cappedAtFifty() {
        for (int i = 0; i < 60; i++) {
            monitor.onCodeDecoded("GTIN" + i, "S" + i, "FOUND", "ACCEPTED");
        }

        assertEquals(50, monitor.getRecentCodes().size());
        // Самые свежие записи должны остаться, самые старые — вытеснены
        assertTrue(monitor.getRecentCodes().get(0).contains("GTIN=GTIN59"));
        assertTrue(monitor.getRecentCodes().get(49).contains("GTIN=GTIN10"));
    }

    @Test
    void setPipelineStatus_updatesProperty() {
        monitor.setPipelineStatus("Работает");

        assertEquals("Работает", monitor.getPipelineStatus());
        assertEquals("Работает", monitor.pipelineStatusProperty().get());
    }

    @Test
    void properties_areTheSameInstanceExposedViaGetters() {
        monitor.totalFramesProperty().set(11);
        assertEquals(11, monitor.getTotalFrames());

        monitor.lastGtinProperty().set("X");
        assertEquals("X", monitor.getLastGtin());
    }
}
