package ru.promelectronika.chz.scanner.core.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResultTest {

    @Test
    void success_isSuccess_andReturnsValue() {
        Result<String, String> result = new Result.Success<>("ok");

        assertTrue(result.isSuccess());
        assertEquals("ok", result.getOrThrow());
    }

    @Test
    void failure_isNotSuccess_andReturnsError() {
        Result<String, String> result = new Result.Failure<>("boom");

        assertFalse(result.isSuccess());
        assertEquals("boom", result.getErrorOrThrow());
    }

    @Test
    void getOrThrow_onFailure_throwsIllegalState() {
        Result<String, String> result = new Result.Failure<>("boom");

        IllegalStateException ex = assertThrows(IllegalStateException.class, result::getOrThrow);
        assertTrue(ex.getMessage().contains("Failure"));
    }

    @Test
    void getErrorOrThrow_onSuccess_throwsIllegalState() {
        Result<String, String> result = new Result.Success<>("ok");

        IllegalStateException ex = assertThrows(IllegalStateException.class, result::getErrorOrThrow);
        assertTrue(ex.getMessage().contains("Success"));
    }

    @Test
    void success_canHoldNullValue() {
        Result<String, String> result = new Result.Success<>(null);

        assertTrue(result.isSuccess());
        assertNull(result.getOrThrow());
    }

    @Test
    void records_exposeComponents() {
        Result.Success<Integer, String> success = new Result.Success<>(42);
        Result.Failure<Integer, String> failure = new Result.Failure<>("err");

        assertEquals(42, success.value());
        assertEquals("err", failure.error());
    }
}
