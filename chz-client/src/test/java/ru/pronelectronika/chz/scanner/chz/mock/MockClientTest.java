package ru.pronelectronika.chz.scanner.chz.mock;

import org.junit.jupiter.api.Test;
import ru.promelectronika.chz.scanner.core.api.ChzStatus;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MockClientTest {

    private final MockClient client = new MockClient();

    @Test
    void check_shouldReturnFound_forValidKm() {
        ParsedKm km = new ParsedKm("04602443829017", "12345", null, null, "raw", true, Map.of());
        assertEquals(ChzStatus.FOUND, client.check(km));
    }

    @Test
    void check_shouldReturnNotFound_forBadSerial() {
        ParsedKm km = new ParsedKm("04602443829017", "BAD_SERIAL", null, null, "raw", true, Map.of());
        assertEquals(ChzStatus.NOT_FOUND, client.check(km));
    }

    @Test
    void check_shouldReturnError_forNullKm() {
        assertEquals(ChzStatus.ERROR, client.check(null));
    }

}