package app.dongjeon.common.file;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageProcessorTest {

    private final ImageProcessor imageProcessor = new ImageProcessor();

    @Test
    void processImage_jpeg_ok() throws IOException {
        ProcessedImage result = imageProcessor.processImage(file("a.jpg", image(800, 600, BufferedImage.TYPE_INT_RGB), "jpg"));

        assertThat(result.width()).isEqualTo(800);
        assertThat(result.height()).isEqualTo(600);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(result.content()));
        assertThat(decoded).isNotNull();
        assertThat(decoded.getWidth()).isEqualTo(800);
    }

    @Test
    void processImage_largeImage_resizedToLongSide2000() throws IOException {
        ProcessedImage result = imageProcessor.processImage(file("a.png", image(3000, 1500, BufferedImage.TYPE_INT_RGB), "png"));

        assertThat(result.width()).isEqualTo(2000);
        assertThat(result.height()).isEqualTo(1000);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(result.content()));
        assertThat(decoded.getWidth()).isEqualTo(2000);
        assertThat(decoded.getHeight()).isEqualTo(1000);
    }

    @Test
    void processImage_maxSourceSize_resizedToLongSide2000() throws IOException {
        ProcessedImage result = imageProcessor.processImage(file("a.png", image(8000, 8000, BufferedImage.TYPE_INT_RGB), "png"));

        assertThat(result.width()).isEqualTo(2000);
        assertThat(result.height()).isEqualTo(2000);
    }

    @Test
    void processImage_transparentPng_whiteBackground() throws IOException {
        BufferedImage transparent = image(20, 20, BufferedImage.TYPE_INT_ARGB);

        ProcessedImage result = imageProcessor.processImage(file("a.png", transparent, "png"));

        int rgb = ImageIO.read(new ByteArrayInputStream(result.content())).getRGB(0, 0);
        assertThat((rgb >> 16) & 0xFF).isBetween(253, 255);
        assertThat((rgb >> 8) & 0xFF).isBetween(253, 255);
        assertThat(rgb & 0xFF).isBetween(253, 255);
    }

    @Test
    void processImage_notImage_rejected() {
        MockMultipartFile text = new MockMultipartFile("file", "a.jpg", "image/jpeg", "hello".getBytes());

        assertImageInvalid(text);
    }

    @Test
    void processImage_gif_rejected() throws IOException {
        assertImageInvalid(file("a.gif", image(10, 10, BufferedImage.TYPE_INT_RGB), "gif"));
    }

    @Test
    void processImage_tooManyPixels_rejected() throws IOException {
        assertImageInvalid(file("a.png", image(8001, 10, BufferedImage.TYPE_INT_RGB), "png"));
    }

    @Test
    void processImage_tooLarge_rejected() {
        MockMultipartFile big = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[ImageProcessor.MAX_FILE_BYTES + 1]);

        assertImageInvalid(big);
    }

    @Test
    void processImage_stripsExif() throws IOException {
        byte[] jpeg = write(image(50, 50, BufferedImage.TYPE_INT_RGB), "jpg");
        byte[] exif = "Exif\0\0secret-gps-data".getBytes();
        ByteArrayOutputStream withExif = new ByteArrayOutputStream();
        withExif.write(jpeg, 0, 2);
        withExif.write(0xFF);
        withExif.write(0xE1);
        withExif.write((exif.length + 2) >> 8);
        withExif.write((exif.length + 2) & 0xFF);
        withExif.write(exif);
        withExif.write(jpeg, 2, jpeg.length - 2);

        ProcessedImage result = imageProcessor.processImage(
                new MockMultipartFile("file", "a.jpg", "image/jpeg", withExif.toByteArray()));

        byte[] out = result.content();
        for (int i = 0; i < out.length - 1; i++) {
            assertThat(out[i] == (byte) 0xFF && out[i + 1] == (byte) 0xE1).isFalse();
        }
    }

    @Test
    void processImage_longFileName_truncatedTo100() throws IOException {
        String name = "a".repeat(150) + ".jpg";

        ProcessedImage result = imageProcessor.processImage(file(name, image(10, 10, BufferedImage.TYPE_INT_RGB), "jpg"));

        assertThat(result.originalFileName()).hasSize(100);
    }

    @Test
    void processImage_fileNameBoundaryEmoji_notSplit() throws IOException {
        String name = "a".repeat(99) + "😀" + "b".repeat(20) + ".jpg";

        ProcessedImage result = imageProcessor.processImage(file(name, image(10, 10, BufferedImage.TYPE_INT_RGB), "jpg"));

        assertThat(result.originalFileName()).isEqualTo("a".repeat(99) + "😀");
        assertThat(result.originalFileName().codePointCount(0, result.originalFileName().length())).isEqualTo(100);
    }

    private void assertImageInvalid(MockMultipartFile file) {
        assertThatThrownBy(() -> imageProcessor.processImage(file))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.IMAGE_INVALID));
    }

    private static BufferedImage image(int width, int height, int type) {
        return new BufferedImage(width, height, type);
    }

    private static byte[] write(BufferedImage image, String format) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }

    private static MockMultipartFile file(String name, BufferedImage image, String format) throws IOException {
        return new MockMultipartFile("file", name, "application/octet-stream", write(image, format));
    }
}
