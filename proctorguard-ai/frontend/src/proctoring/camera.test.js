import { initCamera, stopCamera, isCameraActive, captureFrame, getCameraErrorType } from "./camera";

// ─── helpers ──────────────────────────────────────────────────────────────────

function makeMockStream(readyState = "live") {
  const track = { stop: vi.fn(), readyState };
  return {
    getTracks: () => [track],
    _track: track
  };
}

function setGetUserMedia(impl) {
  Object.defineProperty(navigator, "mediaDevices", {
    configurable: true,
    value: { getUserMedia: impl }
  });
}

// ─── initCamera ───────────────────────────────────────────────────────────────

describe("initCamera", () => {
  it("запрашивает только видео (без аудио) и привязывает поток к элементу", async () => {
    const stream = makeMockStream();
    const getUserMedia = vi.fn().mockResolvedValue(stream);
    setGetUserMedia(getUserMedia);

    const videoEl = { srcObject: null };
    const result = await initCamera(videoEl);

    expect(getUserMedia).toHaveBeenCalledWith({ video: true, audio: false });
    expect(videoEl.srcObject).toBe(stream);
    expect(result).toBe(stream);
  });

  it("возвращает поток даже если videoElement равен null", async () => {
    const stream = makeMockStream();
    setGetUserMedia(vi.fn().mockResolvedValue(stream));

    const result = await initCamera(null);
    expect(result).toBe(stream);
  });

  it("выбрасывает ошибку при отказе в разрешении (NotAllowedError)", async () => {
    const error = new DOMException("Permission denied", "NotAllowedError");
    setGetUserMedia(vi.fn().mockRejectedValue(error));

    await expect(initCamera(null)).rejects.toThrow("Permission denied");
  });

  it("выбрасывает ошибку если камера не найдена (NotFoundError)", async () => {
    const error = new DOMException("No camera found", "NotFoundError");
    setGetUserMedia(vi.fn().mockRejectedValue(error));

    await expect(initCamera(null)).rejects.toThrow("No camera found");
  });

  it("выбрасывает ошибку если камера занята другим приложением (NotReadableError)", async () => {
    const error = new DOMException("Camera in use", "NotReadableError");
    setGetUserMedia(vi.fn().mockRejectedValue(error));

    await expect(initCamera(null)).rejects.toThrow("Camera in use");
  });
});

// ─── stopCamera ───────────────────────────────────────────────────────────────

describe("stopCamera", () => {
  it("останавливает все треки потока", () => {
    const stop1 = vi.fn();
    const stop2 = vi.fn();
    const stream = { getTracks: () => [{ stop: stop1 }, { stop: stop2 }] };

    stopCamera(stream);

    expect(stop1).toHaveBeenCalledTimes(1);
    expect(stop2).toHaveBeenCalledTimes(1);
  });

  it("не падает если stream равен null", () => {
    expect(() => stopCamera(null)).not.toThrow();
  });

  it("не падает если stream равен undefined", () => {
    expect(() => stopCamera(undefined)).not.toThrow();
  });

  it("не падает если у потока нет треков", () => {
    const stream = { getTracks: () => [] };
    expect(() => stopCamera(stream)).not.toThrow();
  });
});

// ─── isCameraActive ───────────────────────────────────────────────────────────

describe("isCameraActive", () => {
  it("возвращает true когда трек в состоянии live", () => {
    const stream = makeMockStream("live");
    expect(isCameraActive(stream)).toBe(true);
  });

  it("возвращает false когда трек завершён (ended)", () => {
    const stream = makeMockStream("ended");
    expect(isCameraActive(stream)).toBe(false);
  });

  it("возвращает false для null", () => {
    expect(isCameraActive(null)).toBe(false);
  });

  it("возвращает false для undefined", () => {
    expect(isCameraActive(undefined)).toBe(false);
  });

  it("возвращает true если хотя бы один трек активен", () => {
    const stream = {
      getTracks: () => [
        { readyState: "ended" },
        { readyState: "live" }
      ]
    };
    expect(isCameraActive(stream)).toBe(true);
  });

  it("возвращает false если все треки завершены", () => {
    const stream = {
      getTracks: () => [
        { readyState: "ended" },
        { readyState: "ended" }
      ]
    };
    expect(isCameraActive(stream)).toBe(false);
  });
});

// ─── captureFrame ─────────────────────────────────────────────────────────────

describe("captureFrame", () => {
  it("захватывает кадр и возвращает base64 строку", () => {
    const drawImage = vi.fn();
    const toDataURL = vi.fn().mockReturnValue("data:image/jpeg;base64,TESTFRAME");
    const canvas = {
      width: 0,
      height: 0,
      getContext: vi.fn().mockReturnValue({ drawImage }),
      toDataURL
    };
    const video = {};

    const result = captureFrame(video, canvas);

    expect(canvas.width).toBe(320);
    expect(canvas.height).toBe(240);
    expect(drawImage).toHaveBeenCalledWith(video, 0, 0, 320, 240);
    expect(toDataURL).toHaveBeenCalledWith("image/jpeg", 0.6);
    expect(result).toBe("data:image/jpeg;base64,TESTFRAME");
  });

  it("использует кастомные размеры", () => {
    const drawImage = vi.fn();
    const canvas = {
      width: 0, height: 0,
      getContext: vi.fn().mockReturnValue({ drawImage }),
      toDataURL: vi.fn().mockReturnValue("data:image/jpeg;base64,X")
    };

    captureFrame({}, canvas, 640, 480);

    expect(canvas.width).toBe(640);
    expect(canvas.height).toBe(480);
    expect(drawImage).toHaveBeenCalledWith({}, 0, 0, 640, 480);
  });

  it("возвращает null если videoElement равен null", () => {
    expect(captureFrame(null, {})).toBeNull();
  });

  it("возвращает null если canvasElement равен null", () => {
    expect(captureFrame({}, null)).toBeNull();
  });

  it("возвращает null если оба аргумента null", () => {
    expect(captureFrame(null, null)).toBeNull();
  });
});

// ─── getCameraErrorType ───────────────────────────────────────────────────────

describe("getCameraErrorType", () => {
  it("определяет отказ в разрешении", () => {
    expect(getCameraErrorType(new DOMException("x", "NotAllowedError"))).toBe("PERMISSION_DENIED");
    expect(getCameraErrorType(new DOMException("x", "PermissionDeniedError"))).toBe("PERMISSION_DENIED");
  });

  it("определяет отсутствие камеры", () => {
    expect(getCameraErrorType(new DOMException("x", "NotFoundError"))).toBe("NO_CAMERA");
    expect(getCameraErrorType(new DOMException("x", "DevicesNotFoundError"))).toBe("NO_CAMERA");
  });

  it("определяет занятость камеры", () => {
    expect(getCameraErrorType(new DOMException("x", "NotReadableError"))).toBe("CAMERA_IN_USE");
    expect(getCameraErrorType(new DOMException("x", "TrackStartError"))).toBe("CAMERA_IN_USE");
  });

  it("возвращает UNKNOWN для неизвестной ошибки", () => {
    expect(getCameraErrorType(new Error("something else"))).toBe("UNKNOWN");
  });

  it("возвращает UNKNOWN для null", () => {
    expect(getCameraErrorType(null)).toBe("UNKNOWN");
  });
});
