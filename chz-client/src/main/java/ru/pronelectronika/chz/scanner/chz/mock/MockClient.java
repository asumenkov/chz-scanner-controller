package ru.pronelectronika.chz.scanner.chz.mock;

import ru.promelectronika.chz.scanner.core.api.ChzClient;
import ru.promelectronika.chz.scanner.core.api.ChzStatus;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

public class MockClient implements ChzClient {
    @Override
    public ChzStatus check(ParsedKm km) {
        if (km == null || km.gtin() == null) {
            return ChzStatus.ERROR;
        }

        // Имитация логики: если в серийном номере подстрока "BAD",
        // считаем, что код не найден в системе ЧЗ.
        // Это позволит нам тестировать ветку NOT_FOUND без реального API.
        if (km.serial() != null && km.serial().contains("BAD")) {
            return ChzStatus.NOT_FOUND;
        }

        return ChzStatus.FOUND;
    }
}
