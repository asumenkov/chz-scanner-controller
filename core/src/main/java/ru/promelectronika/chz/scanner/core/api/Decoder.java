package ru.promelectronika.chz.scanner.core.api;

import ru.promelectronika.chz.scanner.core.exception.DecodeError;
import ru.promelectronika.chz.scanner.core.model.DecodedCode;

import java.awt.image.BufferedImage;
import java.io.File;

public interface Decoder {
    Result <DecodedCode, DecodeError> decode(File image);

    default Result<DecodedCode, DecodeError> decode(BufferedImage image) {
        return new Result.Failure<>(new DecodeError("decode(BufferedImage) not implemented", null));
    }
}
