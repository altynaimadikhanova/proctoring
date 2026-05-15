import { createProctoringController, getKeyboardViolation } from "./proctoringController";

// ─── helpers ──────────────────────────────────────────────────────────────────

function makeController(overrides = {}) {
  const emitViolation = vi.fn().mockResolvedValue({});
  const onLock = vi.fn();
  const onHighCountChange = vi.fn();
  const controller = createProctoringController({
    emitViolation,
    onLock,
    onHighCountChange,
    ...overrides
  });
  return { controller, emitViolation, onLock, onHighCountChange };
}

async function flushPromises() {
  await Promise.resolve();
  await Promise.resolve();
}

// ─── getKeyboardViolation ─────────────────────────────────────────────────────

describe("getKeyboardViolation", () => {
  describe("DevTools shortcuts", () => {
    it("определяет F12", () => {
      const v = getKeyboardViolation(new KeyboardEvent("keydown", { key: "F12" }));
      expect(v?.type).toBe("DEVTOOLS_ATTEMPT");
      expect(v?.severity).toBe("HIGH");
    });

    it("определяет Ctrl+Shift+I", () => {
      const v = getKeyboardViolation(
        new KeyboardEvent("keydown", { key: "i", ctrlKey: true, shiftKey: true })
      );
      expect(v?.type).toBe("DEVTOOLS_ATTEMPT");
    });

    it("определяет Ctrl+Shift+J", () => {
      const v = getKeyboardViolation(
        new KeyboardEvent("keydown", { key: "j", ctrlKey: true, shiftKey: true })
      );
      expect(v?.type).toBe("DEVTOOLS_ATTEMPT");
    });
  });

  describe("Copy/paste shortcuts", () => {
    it.each(["c", "v", "x"])("определяет Ctrl+%s", (key) => {
      const v = getKeyboardViolation(
        new KeyboardEvent("keydown", { key, ctrlKey: true })
      );
      expect(v?.type).toBe("COPY_PASTE");
      expect(v?.severity).toBe("LOW");
    });
  });

  describe("Разрешённые клавиши", () => {
    it.each(["a", "z", "Enter", "Tab", " "])("не блокирует клавишу %s", (key) => {
      const v = getKeyboardViolation(new KeyboardEvent("keydown", { key }));
      expect(v).toBeNull();
    });

    it("не блокирует Ctrl+A", () => {
      const v = getKeyboardViolation(
        new KeyboardEvent("keydown", { key: "a", ctrlKey: true })
      );
      expect(v).toBeNull();
    });

    it("не блокирует Ctrl+Z (undo)", () => {
      const v = getKeyboardViolation(
        new KeyboardEvent("keydown", { key: "z", ctrlKey: true })
      );
      expect(v).toBeNull();
    });
  });
});

// ─── Tab switch ───────────────────────────────────────────────────────────────

describe("Tab switch detection", () => {
  it("создаёт нарушение TAB_SWITCH когда вкладка скрыта", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    Object.defineProperty(document, "hidden", { configurable: true, value: true });
    document.dispatchEvent(new Event("visibilitychange"));
    await flushPromises();

    expect(emitViolation).toHaveBeenCalledWith({
      type: "TAB_SWITCH",
      description: "User switched tab",
      severity: "MEDIUM"
    });
    cleanup();
  });

  it("не создаёт нарушение когда вкладка видима", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    Object.defineProperty(document, "hidden", { configurable: true, value: false });
    document.dispatchEvent(new Event("visibilitychange"));
    await flushPromises();

    expect(emitViolation).not.toHaveBeenCalled();
    cleanup();
  });

  it("считает несколько переключений вкладок", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    Object.defineProperty(document, "hidden", { configurable: true, value: true });
    document.dispatchEvent(new Event("visibilitychange"));
    document.dispatchEvent(new Event("visibilitychange"));
    document.dispatchEvent(new Event("visibilitychange"));
    await flushPromises();

    expect(emitViolation).toHaveBeenCalledTimes(3);
    cleanup();
  });
});

// ─── Fullscreen ───────────────────────────────────────────────────────────────

describe("Fullscreen exit detection", () => {
  it("создаёт нарушение FULLSCREEN_EXIT когда выходят из полноэкранного режима", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    Object.defineProperty(document, "fullscreenElement", { configurable: true, value: null });
    document.dispatchEvent(new Event("fullscreenchange"));
    await flushPromises();

    expect(emitViolation).toHaveBeenCalledWith(
      expect.objectContaining({ type: "FULLSCREEN_EXIT" })
    );
    cleanup();
  });

  it("не создаёт нарушение когда переходят в полноэкранный режим", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    Object.defineProperty(document, "fullscreenElement", {
      configurable: true,
      value: document.documentElement
    });
    document.dispatchEvent(new Event("fullscreenchange"));
    await flushPromises();

    expect(emitViolation).not.toHaveBeenCalled();
    cleanup();
  });
});

// ─── Блокировка клавиш ────────────────────────────────────────────────────────

describe("Keyboard blocking", () => {
  it("блокирует F12 и создаёт нарушение DEVTOOLS_ATTEMPT", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    const event = new KeyboardEvent("keydown", { key: "F12", cancelable: true });
    window.dispatchEvent(event);
    await flushPromises();

    expect(event.defaultPrevented).toBe(true);
    expect(emitViolation).toHaveBeenCalledWith(
      expect.objectContaining({ type: "DEVTOOLS_ATTEMPT", severity: "HIGH" })
    );
    cleanup();
  });

  it("блокирует Ctrl+C и создаёт нарушение COPY_PASTE", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    const event = new KeyboardEvent("keydown", { key: "c", ctrlKey: true, cancelable: true });
    window.dispatchEvent(event);
    await flushPromises();

    expect(event.defaultPrevented).toBe(true);
    expect(emitViolation).toHaveBeenCalledWith(
      expect.objectContaining({ type: "COPY_PASTE" })
    );
    cleanup();
  });

  it("не блокирует обычные нажатия клавиш", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    const event = new KeyboardEvent("keydown", { key: "a", cancelable: true });
    window.dispatchEvent(event);
    await flushPromises();

    expect(event.defaultPrevented).toBe(false);
    expect(emitViolation).not.toHaveBeenCalled();
    cleanup();
  });
});

// ─── Правая кнопка мыши ───────────────────────────────────────────────────────

describe("Right click blocking", () => {
  it("блокирует контекстное меню и создаёт нарушение RIGHT_CLICK", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    const event = new MouseEvent("contextmenu", { bubbles: true, cancelable: true });
    window.dispatchEvent(event);
    await flushPromises();

    expect(event.defaultPrevented).toBe(true);
    expect(emitViolation).toHaveBeenCalledWith({
      type: "RIGHT_CLICK",
      description: "Right click blocked",
      severity: "LOW"
    });
    cleanup();
  });
});

// ─── AI violations ────────────────────────────────────────────────────────────

describe("AI violation handling", () => {
  it("обрабатывает результат AI с одним нарушением", async () => {
    const { controller, emitViolation } = makeController();

    await controller.handleAiResult({
      violations: [{ type: "PHONE_DETECTED", description: "Phone near student" }]
    });

    expect(emitViolation).toHaveBeenCalledWith({
      type: "PHONE_DETECTED",
      description: "Phone near student",
      severity: "HIGH"
    });
  });

  it("использует PHONE_DETECTED как тип по умолчанию если type отсутствует", async () => {
    const { controller, emitViolation } = makeController();

    await controller.handleAiResult({
      violations: [{ description: "AI detected object" }]
    });

    expect(emitViolation).toHaveBeenCalledWith(
      expect.objectContaining({ type: "PHONE_DETECTED" })
    );
  });

  it("ничего не делает если violations пустой массив", async () => {
    const { controller, emitViolation } = makeController();

    await controller.handleAiResult({ violations: [] });

    expect(emitViolation).not.toHaveBeenCalled();
  });

  it("ничего не делает если analysis равен null", async () => {
    const { controller, emitViolation } = makeController();

    await controller.handleAiResult(null);

    expect(emitViolation).not.toHaveBeenCalled();
  });

  it("обрабатывает несколько типов AI нарушений", async () => {
    const types = [
      { type: "MULTIPLE_PERSONS", description: "Multiple people detected" },
      { type: "LOOKING_AWAY", description: "Student looking away" },
      { type: "BOOK_DETECTED", description: "Book detected" }
    ];

    for (const violation of types) {
      const { controller, emitViolation } = makeController();
      await controller.handleAiResult({ violations: [violation] });
      expect(emitViolation).toHaveBeenCalledWith(
        expect.objectContaining({ type: violation.type })
      );
    }
  });
});

// ─── Locking logic ────────────────────────────────────────────────────────────

describe("Exam lock logic", () => {
  it("блокирует экзамен после достижения порога HIGH нарушений", async () => {
    const { controller, emitViolation, onLock, onHighCountChange } = makeController({
      highThreshold: 3
    });
    const cleanup = controller.mount();

    // 3 раза F12 — все HIGH
    for (let i = 0; i < 3; i++) {
      window.dispatchEvent(new KeyboardEvent("keydown", { key: "F12", cancelable: true }));
      await flushPromises();
    }

    expect(controller.getHighCount()).toBe(3);
    expect(onHighCountChange).toHaveBeenLastCalledWith(3);
    expect(onLock).toHaveBeenCalled();
    cleanup();
  });

  it("не блокирует при LOW нарушениях", async () => {
    const { controller, onLock } = makeController({ highThreshold: 3 });
    const cleanup = controller.mount();

    // 5 правых кликов — все LOW
    for (let i = 0; i < 5; i++) {
      window.dispatchEvent(new MouseEvent("contextmenu", { cancelable: true }));
      await flushPromises();
    }

    expect(controller.getHighCount()).toBe(0);
    expect(onLock).not.toHaveBeenCalled();
    cleanup();
  });

  it("блокирует когда бэкенд возвращает sessionStatus LOCKED", async () => {
    const { controller, onLock } = makeController({
      emitViolation: vi.fn().mockResolvedValue({ sessionStatus: "LOCKED" })
    });
    const cleanup = controller.mount();

    window.dispatchEvent(new KeyboardEvent("keydown", { key: "F12", cancelable: true }));
    await flushPromises();

    expect(onLock).toHaveBeenCalled();
    cleanup();
  });

  it("кастомный threshold работает корректно", async () => {
    const { controller, onLock } = makeController({ highThreshold: 2 });
    const cleanup = controller.mount();

    window.dispatchEvent(new KeyboardEvent("keydown", { key: "F12", cancelable: true }));
    await flushPromises();
    expect(onLock).not.toHaveBeenCalled();

    window.dispatchEvent(new KeyboardEvent("keydown", { key: "F12", cancelable: true }));
    await flushPromises();
    expect(onLock).toHaveBeenCalled();

    cleanup();
  });
});

// ─── Cleanup ──────────────────────────────────────────────────────────────────

describe("Controller cleanup", () => {
  it("удаляет все слушатели событий после cleanup()", async () => {
    const { controller, emitViolation } = makeController();
    const cleanup = controller.mount();

    cleanup();

    Object.defineProperty(document, "hidden", { configurable: true, value: true });
    document.dispatchEvent(new Event("visibilitychange"));
    window.dispatchEvent(new KeyboardEvent("keydown", { key: "F12" }));
    window.dispatchEvent(new MouseEvent("contextmenu"));
    await flushPromises();

    expect(emitViolation).not.toHaveBeenCalled();
  });
});
