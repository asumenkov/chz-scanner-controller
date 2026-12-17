package ru.pronelectronika.chz.scanner.ones.mock;

import org.junit.jupiter.api.Test;
import ru.promelectronika.chz.scanner.core.api.ChzStatus;
import ru.promelectronika.chz.scanner.core.api.OnesStatus;
import ru.promelectronika.chz.scanner.core.model.CheckResult;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MockOnesClientTest {
    private final MockOnesClient client = new MockOnesClient();

    @Test
    void send_shouldReturnAccepted_forValidResult() {
        ParsedKm km = new ParsedKm("04602443829017", "12345", null, null, "raw", true, Map.of());
        CheckResult result = new CheckResult(km, ChzStatus.FOUND, null, null, Instant.now());

        assertEquals(OnesStatus.ACCEPTED, client.send(result));
    }

    @Test
    void send_shouldReturnError_forNullResult() {
        assertEquals(OnesStatus.ERROR, client.send(null));
    }

}