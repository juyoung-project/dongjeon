// 서버 제한(긴 변 2000px)에 맞춰 올리기 전에 줄이고 JPEG 로 바꾼다.
const MAX_SIDE = 2000;
const JPEG_QUALITY = 0.85;

// 브라우저가 그리지 못하는 파일이면 Error 를 던진다.
export async function resizeImageToJpeg(file: File): Promise<File> {
  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file, { imageOrientation: "from-image" });
  } catch {
    throw new Error("unsupported image");
  }
  try {
    const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
    const canvas = document.createElement("canvas");
    canvas.width = Math.max(1, Math.round(bitmap.width * scale));
    canvas.height = Math.max(1, Math.round(bitmap.height * scale));
    const context = canvas.getContext("2d");
    if (!context) throw new Error("canvas unavailable");
    // JPEG 는 투명을 지원하지 않아 PNG 의 투명 영역이 검게 변하지 않도록 흰 배경을 깐다.
    context.fillStyle = "#fff";
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
    const blob = await new Promise<Blob | null>((resolve) =>
      canvas.toBlob(resolve, "image/jpeg", JPEG_QUALITY),
    );
    if (!blob) throw new Error("encoding failed");
    const name = file.name.replace(/\.[^./\\]+$/, "") || "image";
    return new File([blob], `${name}.jpg`, { type: "image/jpeg" });
  } finally {
    bitmap.close();
  }
}
