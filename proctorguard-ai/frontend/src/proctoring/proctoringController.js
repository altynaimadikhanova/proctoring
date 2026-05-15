export function getKeyboardViolation(event) {
  const key = (event.key || "").toLowerCase();
  const isDevtools = (event.ctrlKey && event.shiftKey && (key === "i" || key === "j")) || event.key === "F12";
  const isCopyPaste = event.ctrlKey && (key === "c" || key === "v" || key === "x");

  if (isDevtools) {
    return {
      type: "DEVTOOLS_ATTEMPT",
      description: "DevTools shortcut blocked",
      severity: "HIGH"
    };
  }

  if (isCopyPaste) {
    return {
      type: "COPY_PASTE",
      description: "Copy/paste shortcut blocked",
      severity: "LOW"
    };
  }

  return null;
}

export function createProctoringController({
  emitViolation,
  onLock,
  onHighCountChange,
  highThreshold = 3,
  win = window,
  doc = document
}) {
  let highCount = 0;

  const trackHighSeverity = (severity) => {
    if (severity !== "HIGH") {
      return;
    }
    highCount += 1;
    onHighCountChange?.(highCount);
    if (highCount >= highThreshold) {
      onLock?.();
    }
  };

  const report = async (type, description, severity) => {
    const response = await emitViolation({ type, description, severity });
    trackHighSeverity(severity);
    if (response?.sessionStatus === "LOCKED") {
      onLock?.();
    }
    return response;
  };

  const onVisibilityChange = async () => {
    if (doc.hidden) {
      await report("TAB_SWITCH", "User switched tab", "MEDIUM");
    }
  };

  const onFullscreenChange = async () => {
    if (!doc.fullscreenElement) {
      await report("FULLSCREEN_EXIT", "User exited fullscreen", "HIGH");
    }
  };

  const onKeyDown = async (event) => {
    const violation = getKeyboardViolation(event);
    if (!violation) {
      return;
    }
    event.preventDefault();
    await report(violation.type, violation.description, violation.severity);
  };

  const onContextMenu = async (event) => {
    event.preventDefault();
    await report("RIGHT_CLICK", "Right click blocked", "LOW");
  };

  const handleAiResult = async (analysis) => {
    if (!analysis?.violations?.length) {
      return;
    }
    const first = analysis.violations[0];
    await report(
      first.type || "PHONE_DETECTED",
      first.description || "AI detected object",
      "HIGH"
    );
  };

  const mount = () => {
    doc.addEventListener("visibilitychange", onVisibilityChange);
    doc.addEventListener("fullscreenchange", onFullscreenChange);
    win.addEventListener("keydown", onKeyDown);
    win.addEventListener("contextmenu", onContextMenu);

    return () => {
      doc.removeEventListener("visibilitychange", onVisibilityChange);
      doc.removeEventListener("fullscreenchange", onFullscreenChange);
      win.removeEventListener("keydown", onKeyDown);
      win.removeEventListener("contextmenu", onContextMenu);
    };
  };

  return {
    mount,
    report,
    handleAiResult,
    getHighCount: () => highCount
  };
}
