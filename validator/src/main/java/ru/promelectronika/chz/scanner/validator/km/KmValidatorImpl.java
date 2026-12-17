package ru.promelectronika.chz.scanner.validator.km;

import ru.promelectronika.chz.scanner.core.api.KmValidator;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.ValidationError;
import ru.promelectronika.chz.scanner.core.model.ParsedKm;

import java.util.ArrayList;
import java.util.List;

public class KmValidatorImpl implements KmValidator {

    private static final int GTIN_LENGTH = 14;
    private static final int SERIAL_MIN_LENGTH = 1;
    private static final int SERIAL_MAX_LENGTH = 13;

    @Override
    public Result<Boolean, ValidationError> validate(ParsedKm km) {

        if (km == null) {
            return new Result.Failure<>(new ValidationError(List.of("ParsedKm is null")));
        }

        List<String> errors = new ArrayList<>();

        // 1. Проверка GTIN

        if (km.gtin() == null || km.gtin().isEmpty()) {
            errors.add("GTIN is missing");
        } else {
            if (km.gtin().length() != GTIN_LENGTH) {
                errors.add("GTIN length must be " + GTIN_LENGTH + ", got " + km.gtin().length());
            } else if (!isAllDigits(km.gtin())) {
                errors.add("GTIN must contain only digits: " + km.gtin());
            } else if (!isValidGtinChecksum(km.gtin())) {
                errors.add("GTIN checksum is invalid: " + km.gtin());
            }
        }


        // 2. Проверка serial
        if (km.serial() == null || km.serial().isEmpty()) {
            errors.add("Serial is missing");
        } else {
            if (km.serial().length() < SERIAL_MIN_LENGTH || km.serial().length() > SERIAL_MAX_LENGTH) {
                errors.add("Serial length must be between " + SERIAL_MIN_LENGTH + " and " +
                        SERIAL_MAX_LENGTH + ", got " + km.serial().length());
            }
        }

        if (errors.isEmpty()){
            return new Result.Success<>(true);
        } else {
            return new Result.Failure<>(new ValidationError(errors));
        }
    }


    /**
     * Проверка контрольной суммы GTIN по алгоритму GS1 mod-10.
     *
     * Веса: [3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3]
     * Сумма = сумма произведений цифр на веса (первые 13 цифр)
     * Контрольная цифра = (10 - (сумма % 10)) % 10
     */
    private boolean isValidGtinChecksum(String gtin) {
        int[] weights = {3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3};
        int sum = 0;

        for (int i = 0; i < 13; i++) {
            int digit = Character.digit(gtin.charAt(i), 10);
            sum += digit * weights[i];
        }

        int checkDigit = (10 - (sum % 10)) % 10;
        int lastDigit = Character.digit(gtin.charAt(13), 10);

        return checkDigit == lastDigit;
    }

    private boolean isAllDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

}
