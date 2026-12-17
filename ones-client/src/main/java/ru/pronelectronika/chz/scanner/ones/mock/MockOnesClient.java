package ru.pronelectronika.chz.scanner.ones.mock;

import ru.promelectronika.chz.scanner.core.api.OnesClient;
import ru.promelectronika.chz.scanner.core.api.OnesStatus;
import ru.promelectronika.chz.scanner.core.model.CheckResult;

public class MockOnesClient implements OnesClient {
    @Override
    public OnesStatus send(CheckResult result) {
        if (result == null || result.parsedKm() == null) {
            return OnesStatus.ERROR;
        }
        System.out.printf("[MOCK 1C] Отправка: GTIN=%s, Serial=%s, CHZ_Status=%s%n",
                result.parsedKm().gtin(),
                result.parsedKm().serial(),
                result.chzStatus());

        return OnesStatus.ACCEPTED;
    }
}
