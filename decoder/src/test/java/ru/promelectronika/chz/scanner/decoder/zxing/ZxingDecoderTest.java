package ru.promelectronika.chz.scanner.decoder.zxing;

import org.junit.jupiter.api.Test;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.DecodeError;
import ru.promelectronika.chz.scanner.core.model.DecodedCode;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class ZxingDecoderTest {

    @Test
    void decode_shouldReturnFailure_forNonExistentFile(){
        ZxingDecoder decoder = new ZxingDecoder();
        File fakeFile = new File("non_existent_image.png");
        Result<DecodedCode, DecodeError> result = decoder.decode(fakeFile);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("does not exist"));
    }


    @Test
    void decode_shouldReturnSuccess_forValidDataMatrix(){
        ZxingDecoder decoder = new ZxingDecoder();

        File testImage = new File("src/test/resources/omez2.png");

        if (!testImage.exists()){
            System.out.println("Тест пропущен: файл " + testImage.getAbsolutePath()  +  " не найден. Положите тестовое изображение.");
            return;
        }
        Result<DecodedCode, DecodeError> result = decoder.decode(testImage);

        if (!result.isSuccess()) {
            System.out.println("Декодирование не удалось: " + result.getErrorOrThrow().message());
            System.out.println("Причина: " + result.getErrorOrThrow().cause());
            fail("Не удалось декодировать DataMatrix. Возможно, изображение недостаточно контрастное.");
            return;
        }

        DecodedCode code = result.getOrThrow();
        assertNotNull(code.rawString());
        System.out.println("Успешно декодировано: " + code.rawString());

        assertTrue(code.rawString().contains("\u001D") || code.rawString().startsWith("01"),
                "Строка должна содержать разделители GS или начинаться с AI 01");
    }

}