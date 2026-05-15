export async function initCamera(videoElement) {
  const stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: false });
  if (videoElement) {
    videoElement.srcObject = stream;
  }
  return stream;
}

export function stopCamera(stream) {
  if (!stream) return;
  stream.getTracks().forEach((track) => track.stop());
}

export function isCameraActive(stream) {
  if (!stream) return false;
  return stream.getTracks().some((track) => track.readyState === "live");
}

export function captureFrame(videoElement, canvasElement, width = 320, height = 240) {
  if (!videoElement || !canvasElement) return null;
  canvasElement.width = width;
  canvasElement.height = height;
  const ctx = canvasElement.getContext("2d");
  ctx.drawImage(videoElement, 0, 0, width, height);
  return canvasElement.toDataURL("image/jpeg", 0.6);
}

export function getCameraErrorType(error) {
  if (!error) return "UNKNOWN";
  const name = error.name || "";
  if (name === "NotAllowedError" || name === "PermissionDeniedError") return "PERMISSION_DENIED";
  if (name === "NotFoundError" || name === "DevicesNotFoundError") return "NO_CAMERA";
  if (name === "NotReadableError" || name === "TrackStartError") return "CAMERA_IN_USE";
  return "UNKNOWN";
}
