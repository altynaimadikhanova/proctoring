import { createProctoringController, getKeyboardViolation } from "./proctoringController";

describe("proctoringController", () => {
  it("detects tab switch violation", async () => {
    const emitViolation = vi.fn().mockResolvedValue({});
    const controller = createProctoringController({ emitViolation });
    const cleanup = controller.mount();

    Object.defineProperty(document, "hidden", { configurable: true, value: true });
    document.dispatchEvent(new Event("visibilitychange"));
    await Promise.resolve();

    expect(emitViolation).toHaveBeenCalledWith({
      type: "TAB_SWITCH",
      description: "User switched tab",
      severity: "MEDIUM"
    });
    cleanup();
  });

  it("detects fullscreen exit and locks after 3 high violations", async () => {
    const emitViolation = vi.fn().mockResolvedValue({});
    const onLock = vi.fn();
    const onHighCountChange = vi.fn();
    const controller = createProctoringController({ emitViolation, onLock, onHighCountChange });
    const cleanup = controller.mount();

    Object.defineProperty(document, "fullscreenElement", { configurable: true, value: null });
    document.dispatchEvent(new Event("fullscreenchange"));
    document.dispatchEvent(new Event("fullscreenchange"));
    document.dispatchEvent(new Event("fullscreenchange"));
    await Promise.resolve();

    expect(emitViolation).toHaveBeenCalledWith({
      type: "FULLSCREEN_EXIT",
      description: "User exited fullscreen",
      severity: "HIGH"
    });
    expect(controller.getHighCount()).toBe(3);
    expect(onHighCountChange).toHaveBeenLastCalledWith(3);
    expect(onLock).toHaveBeenCalled();
    cleanup();
  });

  it("blocks right click and keyboard shortcuts according to spec", async () => {
    const emitViolation = vi.fn().mockResolvedValue({});
    const controller = createProctoringController({ emitViolation });
    const cleanup = controller.mount();

    const ctxEvent = new MouseEvent("contextmenu", { bubbles: true, cancelable: true });
    window.dispatchEvent(ctxEvent);

    const copyEvent = new KeyboardEvent("keydown", { key: "c", ctrlKey: true, cancelable: true });
    window.dispatchEvent(copyEvent);
    const devtoolsEvent = new KeyboardEvent("keydown", { key: "F12", cancelable: true });
    window.dispatchEvent(devtoolsEvent);
    await Promise.resolve();

    expect(ctxEvent.defaultPrevented).toBe(true);
    expect(copyEvent.defaultPrevented).toBe(true);
    expect(devtoolsEvent.defaultPrevented).toBe(true);
    expect(emitViolation).toHaveBeenCalledWith({
      type: "RIGHT_CLICK",
      description: "Right click blocked",
      severity: "LOW"
    });
    expect(emitViolation).toHaveBeenCalledWith({
      type: "COPY_PASTE",
      description: "Copy/paste shortcut blocked",
      severity: "LOW"
    });
    expect(emitViolation).toHaveBeenCalledWith({
      type: "DEVTOOLS_ATTEMPT",
      description: "DevTools shortcut blocked",
      severity: "HIGH"
    });
    cleanup();
  });

  it("maps all required keyboard combos", () => {
    expect(getKeyboardViolation(new KeyboardEvent("keydown", { key: "F12" }))?.type).toBe("DEVTOOLS_ATTEMPT");
    expect(getKeyboardViolation(new KeyboardEvent("keydown", { key: "i", ctrlKey: true, shiftKey: true }))?.type).toBe("DEVTOOLS_ATTEMPT");
    expect(getKeyboardViolation(new KeyboardEvent("keydown", { key: "j", ctrlKey: true, shiftKey: true }))?.type).toBe("DEVTOOLS_ATTEMPT");
    expect(getKeyboardViolation(new KeyboardEvent("keydown", { key: "c", ctrlKey: true }))?.type).toBe("COPY_PASTE");
    expect(getKeyboardViolation(new KeyboardEvent("keydown", { key: "v", ctrlKey: true }))?.type).toBe("COPY_PASTE");
    expect(getKeyboardViolation(new KeyboardEvent("keydown", { key: "x", ctrlKey: true }))?.type).toBe("COPY_PASTE");
    expect(getKeyboardViolation(new KeyboardEvent("keydown", { key: "a", ctrlKey: true }))).toBeNull();
  });

  it("converts AI result into HIGH violation", async () => {
    const emitViolation = vi.fn().mockResolvedValue({});
    const controller = createProctoringController({ emitViolation });

    await controller.handleAiResult({
      violations: [{ type: "PHONE_DETECTED", description: "Phone near student" }]
    });

    expect(emitViolation).toHaveBeenCalledWith({
      type: "PHONE_DETECTED",
      description: "Phone near student",
      severity: "HIGH"
    });
  });
});
