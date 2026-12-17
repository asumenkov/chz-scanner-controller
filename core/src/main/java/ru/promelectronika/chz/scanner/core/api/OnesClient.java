package ru.promelectronika.chz.scanner.core.api;

import ru.promelectronika.chz.scanner.core.model.CheckResult;

public interface OnesClient {
    OnesStatus send(CheckResult result);
}
