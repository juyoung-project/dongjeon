import { useEffect, useRef, useState, type ChangeEvent, type DragEvent } from "react";
import { ArrowLeft, ArrowRight, ImagePlus, X } from "lucide-react";
import { resizeImageToJpeg } from "@/lib/image";
import { MAX_LEAFLET_IMAGES, imageSrc, type PickedImage } from "@/features/owner/leafletInput";

const MAX_FILE_BYTES = 10 * 1024 * 1024;
const UNSUPPORTED_MESSAGE = "JPG나 PNG 사진을 올려 주세요.";

interface LeafletImagePickerProps {
  images: PickedImage[];
  onChange: (images: PickedImage[]) => void;
  disabled?: boolean;
  // 사진을 줄이는 동안 true. 폼이 이 동안 제출을 막는다.
  onProcessingChange?: (processing: boolean) => void;
}

export function LeafletImagePicker({
  images,
  onChange,
  disabled,
  onProcessingChange,
}: LeafletImagePickerProps) {
  const [error, setError] = useState<string | null>(null);
  const [processing, setProcessingState] = useState(false);
  const setProcessing = (value: boolean) => {
    setProcessingState(value);
    onProcessingChange?.(value);
  };
  // 줄이는 동안 순서 바꾸기·삭제가 일어나도 최신 목록 뒤에 붙이기 위해 쓴다.
  const latest = useRef(images);
  useEffect(() => {
    latest.current = images;
  });

  // 화면을 나갈 때 남은 미리보기 주소를 푼다.
  useEffect(
    () => () => {
      latest.current.forEach((image) => {
        if (image.kind === "new") URL.revokeObjectURL(image.previewUrl);
      });
    },
    [],
  );

  const addFiles = async (files: File[]) => {
    if (files.length === 0) return;
    setError(null);
    const room = MAX_LEAFLET_IMAGES - latest.current.length;
    if (room <= 0) {
      setError(`사진은 최대 ${MAX_LEAFLET_IMAGES}장까지 올릴 수 있어요.`);
      return;
    }
    setProcessing(true);
    const added: PickedImage[] = [];
    let message: string | null =
      files.length > room ? `사진은 최대 ${MAX_LEAFLET_IMAGES}장까지 올릴 수 있어요.` : null;
    for (const file of files.slice(0, room)) {
      try {
        const resized = await resizeImageToJpeg(file);
        // 서버 제한은 올라가는 파일 기준이라 줄인 뒤에 확인한다.
        if (resized.size > MAX_FILE_BYTES) {
          message = "사진 한 장은 10MB 이하여야 해요.";
          continue;
        }
        added.push({ kind: "new", file: resized, previewUrl: URL.createObjectURL(resized) });
      } catch {
        message = UNSUPPORTED_MESSAGE;
      }
    }
    setProcessing(false);
    setError(message);
    if (added.length > 0) onChange([...latest.current, ...added]);
  };

  const onPick = (e: ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files ?? []);
    e.target.value = "";
    void addFiles(files);
  };

  const onDrop = (e: DragEvent<HTMLLabelElement>) => {
    e.preventDefault();
    if (!disabled && !processing) void addFiles(Array.from(e.dataTransfer.files));
  };

  const remove = (index: number) => {
    const target = images[index];
    if (target.kind === "new") URL.revokeObjectURL(target.previewUrl);
    onChange(images.filter((_, i) => i !== index));
  };

  const move = (index: number, offset: -1 | 1) => {
    const next = [...images];
    [next[index], next[index + offset]] = [next[index + offset], next[index]];
    onChange(next);
  };

  const full = images.length >= MAX_LEAFLET_IMAGES;

  return (
    <div className="flex flex-col gap-3">
      <ul className="grid grid-cols-2 gap-2.5">
        {images.map((image, index) => (
          <li
            key={image.kind === "existing" ? `e${image.id}` : image.previewUrl}
            className="relative"
          >
            <img
              src={imageSrc(image)}
              alt={`전단 사진 ${index + 1}`}
              className="aspect-[4/5] w-full rounded-xl border bg-[#FFF3C4] object-contain"
            />
            {index === 0 && (
              <span className="absolute top-1.5 left-1.5 rounded-full bg-brand px-2 py-0.5 text-xs font-bold">
                대표
              </span>
            )}
            <button
              type="button"
              onClick={() => remove(index)}
              disabled={disabled}
              aria-label={`사진 ${index + 1} 삭제`}
              className="absolute top-1.5 right-1.5 flex size-7 cursor-pointer items-center justify-center rounded-full bg-foreground/70 text-background"
            >
              <X className="size-4" aria-hidden />
            </button>
            <div className="absolute inset-x-1.5 bottom-1.5 flex justify-between">
              <button
                type="button"
                onClick={() => move(index, -1)}
                disabled={disabled || index === 0}
                aria-label={`사진 ${index + 1} 앞으로`}
                className="flex size-8 cursor-pointer items-center justify-center rounded-full bg-background/90 shadow disabled:opacity-30"
              >
                <ArrowLeft className="size-4" aria-hidden />
              </button>
              <button
                type="button"
                onClick={() => move(index, 1)}
                disabled={disabled || index === images.length - 1}
                aria-label={`사진 ${index + 1} 뒤로`}
                className="flex size-8 cursor-pointer items-center justify-center rounded-full bg-background/90 shadow disabled:opacity-30"
              >
                <ArrowRight className="size-4" aria-hidden />
              </button>
            </div>
          </li>
        ))}
      </ul>
      <label
        onDragOver={(e) => e.preventDefault()}
        onDrop={onDrop}
        className="relative flex min-h-16 cursor-pointer items-center justify-center gap-2 rounded-[14px] border-[1.5px] border-dashed border-input text-sm text-secondary-foreground aria-disabled:cursor-not-allowed aria-disabled:opacity-50"
        aria-disabled={disabled || processing || full}
      >
        <ImagePlus className="size-5" aria-hidden />
        {processing
          ? "사진을 줄이는 중..."
          : `전단 사진 올리기 (${images.length}/${MAX_LEAFLET_IMAGES})`}
        <input
          type="file"
          accept="image/*"
          multiple
          disabled={disabled || processing || full}
          onChange={onPick}
          className="sr-only"
        />
      </label>
      <span className="text-[13px] text-muted-foreground">
        첫 번째 사진이 대표 사진이에요. 사진은 장당 10MB 이하로 올려 주세요.
      </span>
      {error && <p className="text-[13px] text-destructive">{error}</p>}
    </div>
  );
}
