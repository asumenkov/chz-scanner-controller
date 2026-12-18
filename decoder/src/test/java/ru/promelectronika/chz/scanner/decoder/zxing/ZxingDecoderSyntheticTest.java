package ru.promelectronika.chz.scanner.decoder.zxing;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.DecodeError;
import ru.promelectronika.chz.scanner.core.model.DecodedCode;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты ZxingDecoder на синтетических DataMatrix-изображениях,
 * сгенерированных самим ZXing (без внешних тестовых ресурсов).
 */
class ZxingDecoderSyntheticTest {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;

    /** Генерирует PNG-изображение DataMatrix с заданным содержимым. */
    private static BufferedImage renderDataMatrix(String content) throws Exception {
        BitMatrix matrix = new MultiFormatWriter()
                .encode(content, BarcodeFormat.DATA_MATRIX, 200, 200);

        int w = matrix.getWidth();
        int h = matrix.getHeight();
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                image.setRGB(x, y, matrix.get(x, y) ? BLACK : WHITE);
            }
        }
        return image;
    }

    @Test
    void decode_shouldReturnFailure_forNullBufferedImage() {
        ZxingDecoder decoder = new ZxingDecoder();

        Result<DecodedCode, DecodeError> result = decoder.decode((BufferedImage) null);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("null"));
    }

    @Test
    void decode_shouldReturnFailure_forNullFile() {
        ZxingDecoder decoder = new ZxingDecoder();

        Result<DecodedCode, DecodeError> result = decoder.decode((File) null);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("does not exist"));
    }

    @Test
    void decode_shouldReturnFailure_forBlankImage() {
        ZxingDecoder decoder = new ZxingDecoder();
        BufferedImage blank = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB); // всё чёрное

        Result<DecodedCode, DecodeError> result = decoder.decode(blank);

        assertFalse(result.isSuccess());
        assertTrue(result.getErrorOrThrow().message().contains("not found"));
    }

    @Test
    void decode_shouldDecodeGs1DataMatrix_fromBufferedImage() throws Exception {
        // Код воды: ␝01...21...\u001D93...
        String content = "\u001D0104602443829017\u001D2157f1GAyFZB5gV\u001D93SzCL";
        BufferedImage image = renderDataMatrix(content);

        ZxingDecoder decoder = new ZxingDecoder();
        Result<DecodedCode, DecodeError> result = decoder.decode(image);

        assertTrue(result.isSuccess(),
                "Декодирование должно удастся: " +
                        (result.isSuccess() ? "" : result.getErrorOrThrow().message()));

        DecodedCode code = result.getOrThrow();
        assertEquals(content, code.rawString());
        assertEquals(1.0, code.confidence());
        assertEquals("camera", code.source());
        assertNotNull(code.timestamp());
        assertTrue(code.timestamp().isBefore(java.time.Instant.now().plusSeconds(5)));
    }

    @Test
    void decode_shouldDecodeGs1DataMatrix_fromFile(@TempDir Path tempDir) throws Exception {
        String content = "\u001D0104602443829017\u001D21SERIAL001\u001D93ABCD";
        BufferedImage image = renderDataMatrix(content);
        File png = tempDir.resolve("dm.png").toFile();
        assertTrue(ImageIO.write(image, "png", png), "PNG должен записаться");

        ZxingDecoder decoder = new ZxingDecoder();
        Result<DecodedCode, DecodeError> result = decoder.decode(png);

        assertTrue(result.isSuccess(),
                "Декодирование из файла должно удастся: " +
                        (result.isSuccess() ? "" : result.getErrorOrThrow().message()));
        assertEquals(content, result.getOrThrow().rawString());
        assertEquals(png.getName(), result.getOrThrow().source());
    }

    @Test
    void decode_shouldReturnFailure_forUnreadableFile(@TempDir Path tempDir) throws IOException {
        // Файл существует и читается, но это не изображение -> ImageIO.read вернёт null
        File garbage = tempDir.resolve("not-an-image.png").toFile();
        java.nio.file.Files.writeString(garbage.toPath(), "just text, not a png");

        ZxingDecoder decoder = new ZxingDecoder();
        Result<DecodedCode, DecodeError> result = decoder.decode(garbage);

        assertFalse(result.isSuccess());
    }
}
