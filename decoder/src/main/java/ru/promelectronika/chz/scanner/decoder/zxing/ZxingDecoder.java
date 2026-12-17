package ru.promelectronika.chz.scanner.decoder.zxing;

import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import ru.promelectronika.chz.scanner.core.api.Decoder;
import ru.promelectronika.chz.scanner.core.api.Result;
import ru.promelectronika.chz.scanner.core.exception.DecodeError;
import ru.promelectronika.chz.scanner.core.model.DecodedCode;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

public class ZxingDecoder implements Decoder {
    private final Map<DecodeHintType, Object> hints;


    public ZxingDecoder() {

        this.hints = new EnumMap<>(DecodeHintType.class);
        this.hints.put(DecodeHintType.POSSIBLE_FORMATS, EnumSet.of(BarcodeFormat.DATA_MATRIX));

        this.hints.put(DecodeHintType.ASSUME_GS1, true);

//        this.hints.put(DecodeHintType.TRY_HARDER,true);

    }

    @Override
    public Result<DecodedCode, DecodeError> decode(File image) {

        if (image == null || !image.exists() || !image.canRead()) {
            return new Result.Failure<>(new DecodeError("Image file does not exist or is not readable: " + image, null));
        }

        try {
            BufferedImage bufferedImage = ImageIO.read(image);
            if (bufferedImage == null) {
                return new Result.Failure<>(new DecodeError("Failed to read image", null));
            }

            // Пробуем декодировать оригинал
            Result<DecodedCode, DecodeError> result = tryDecode(bufferedImage, image.getName());
            if (result.isSuccess()) {
                return result;
            }

            // Если не получилось, пробуем инвертированное изображение
            System.out.println("Первичное декодирование не удалось, пробуем инверсию...");
            BufferedImage inverted = invertImage(bufferedImage);
            return tryDecode(inverted, image.getName() + " (inverted)");

        } catch (IOException e) {
            return new Result.Failure<>(new DecodeError("IO error reading image", e));
        }
    }

    @Override
    public Result<DecodedCode, DecodeError> decode(BufferedImage image) {
        if (image == null) {
            return new Result.Failure<>(new DecodeError("Image is null", null));
        }

        try {
            LuminanceSource source = new BufferedImageLuminanceSource(image);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
            MultiFormatReader reader =  new MultiFormatReader();
            reader.setHints(hints);
            com.google.zxing.Result zxingResult = reader.decode(bitmap);

            DecodedCode decodedCode = new DecodedCode(
                    zxingResult.getText(),
                    1.0,
                    Instant.now(),
                    "camera"
            );
            return new Result.Success<>(decodedCode);

        } catch (NotFoundException e) {
            return new Result.Failure<>(new DecodeError("DataMatrix not found", e));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    private BufferedImage invertImage(BufferedImage original) {
        BufferedImage inverted = new BufferedImage(
                original.getWidth(),
                original.getHeight(),
                original.getType()
        );

        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                int rgb = original.getRGB(x, y);
                int a = (rgb >> 24) & 0xFF;
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Инвертируем RGB, альфу оставляем
                r = 255 - r;
                g = 255 - g;
                b = 255 - b;

                int invertedRgb = (a << 24) | (r << 16) | (g << 8) | b;
                inverted.setRGB(x, y, invertedRgb);
            }
        }

        return inverted;
    }

    private Result<DecodedCode, DecodeError> tryDecode(BufferedImage image, String source) {
        try {
            LuminanceSource luminanceSource = new BufferedImageLuminanceSource(image);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(luminanceSource));

            MultiFormatReader reader = new MultiFormatReader();
            reader.setHints(hints);

            com.google.zxing.Result zxingResult = reader.decode(bitmap);

            byte[] rawBytes = zxingResult.getRawBytes();
            System.out.println("Raw bytes (hex): " + bytesToHex(rawBytes));
            System.out.println("Text length: " + zxingResult.getText().length());
            System.out.println("Text chars: ");
            for (char c : zxingResult.getText().toCharArray()) {
                System.out.printf("  '%c' = 0x%02X%n", c, (int) c);
            }


            DecodedCode decodedCode = new DecodedCode(
                    zxingResult.getText(),
                    1.0,
                    Instant.now(),
                    source
            );

            return new Result.Success<>(decodedCode);
        } catch (NotFoundException e) {
            return new Result.Failure<>(new DecodeError("DataMatrix not found in " + source, e));
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02X ", b));
        return sb.toString();
    }
}
