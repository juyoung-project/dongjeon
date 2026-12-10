package app.dongjeon.common.file;

public record ProcessedImage(byte[] content, int width, int height, String originalFileName) {
}
