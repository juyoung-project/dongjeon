package app.dongjeon.domain.leaflet.service;

public record StoredImage(String filePath, String originalFileName, int fileSize, int width, int height) {
}
