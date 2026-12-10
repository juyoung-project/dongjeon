package app.dongjeon.common.file;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Set;

// 업로드 파일은 신뢰하지 않는다. 형식·크기를 확인한 뒤 새 JPEG 로 다시 그려 EXIF 등 부가 정보를 버린다.
@Slf4j
@Component
public class ImageProcessor {

    static final int MAX_FILE_BYTES = 10 * 1024 * 1024;
    static final int MAX_SOURCE_PIXELS = 8000;
    static final int MAX_LONG_SIDE = 2000;
    static final int MAX_FILE_NAME_LENGTH = 100;
    private static final float JPEG_QUALITY = 0.85f;
    private static final Set<String> ALLOWED_FORMATS = Set.of("jpeg", "png");

    public ProcessedImage processImage(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_BYTES) {
            throw invalid();
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(file.getBytes()))) {
            BufferedImage source = readSource(input);
            BufferedImage resized = drawOnWhite(source);
            return new ProcessedImage(encodeJpeg(resized), resized.getWidth(), resized.getHeight(),
                    truncateFileName(file.getOriginalFilename()));
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException apiException) {
                throw apiException;
            }
            log.debug("Failed to process uploaded image", e);
            throw invalid();
        }
    }

    private BufferedImage readSource(ImageInputStream input) throws IOException {
        if (input == null) {
            throw invalid();
        }
        Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
        if (!readers.hasNext()) {
            throw invalid();
        }
        ImageReader reader = readers.next();
        try {
            if (!ALLOWED_FORMATS.contains(reader.getFormatName().toLowerCase())) {
                throw invalid();
            }
            reader.setInput(input, true, true);
            // 전체를 디코딩하기 전에 헤더의 크기로 거른다.
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width > MAX_SOURCE_PIXELS || height > MAX_SOURCE_PIXELS) {
                throw invalid();
            }
            // 큰 원본을 전부 디코딩하면 힙을 크게 쓰므로, 읽는 단계에서 정수 배율로 줄여 메모리를 제한한다.
            int subsampling = Math.max(1, Math.max(width, height) / MAX_LONG_SIDE);
            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceSubsampling(subsampling, subsampling, 0, 0);
            return reader.read(0, param);
        } finally {
            reader.dispose();
        }
    }

    // 투명 PNG 가 JPEG 에서 검게 나오지 않도록 흰 바탕에 그린다.
    private BufferedImage drawOnWhite(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int longSide = Math.max(width, height);
        if (longSide > MAX_LONG_SIDE) {
            double scale = (double) MAX_LONG_SIDE / longSide;
            width = Math.max(1, (int) Math.round(width * scale));
            height = Math.max(1, (int) Math.round(height * scale));
        }
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private byte[] encodeJpeg(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(JPEG_QUALITY);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (MemoryCacheImageOutputStream output = new MemoryCacheImageOutputStream(bytes)) {
                writer.setOutput(output);
                writer.write(null, new IIOImage(image, null, null), param);
            }
            return bytes.toByteArray();
        } finally {
            writer.dispose();
        }
    }

    private String truncateFileName(String name) {
        if (name == null) {
            return "";
        }
        if (name.codePointCount(0, name.length()) <= MAX_FILE_NAME_LENGTH) {
            return name;
        }
        return name.substring(0, name.offsetByCodePoints(0, MAX_FILE_NAME_LENGTH));
    }

    private ApiException invalid() {
        return new ApiException(ErrorType.IMAGE_INVALID);
    }
}
