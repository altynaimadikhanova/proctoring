import { useEffect, useMemo, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import api from "../api/client";
import { createProctoringController } from "../proctoring/proctoringController";

const AI_BASE = import.meta.env.VITE_AI_BASE_URL || "http://localhost:8000";

export default function ExamPage() {
  const { examId } = useParams();
  const navigate = useNavigate();
  const videoRef = useRef(null);
  const canvasRef = useRef(null);
  const sessionIdRef = useRef(null);
  const proctoringRef = useRef(null);

  const [exam, setExam] = useState(null);
  const [questions, setQuestions] = useState([]);
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState(() => {
    const saved = localStorage.getItem(`pg_answers_${examId}`);
    return saved ? JSON.parse(saved) : {};
  });
  const [sessionId, setSessionId] = useState(null);
  const [timeLeft, setTimeLeft] = useState(0);
  const [aiHealthy, setAiHealthy] = useState(true);
  const [highCount, setHighCount] = useState(0);
  const [locked, setLocked] = useState(false);

  const currentQuestion = questions[index];

  useEffect(() => {
    localStorage.setItem(`pg_answers_${examId}`, JSON.stringify(answers));
  }, [answers, examId]);

  useEffect(() => {
    let stream;
    const init = async () => {
      try {
        const examRes = await api.get(`/api/exams/${examId}`);
        setExam(examRes.data.exam);
        setQuestions(examRes.data.questions || []);
        setTimeLeft((examRes.data.exam?.durationMinutes || 30) * 60);

        const sessionRes = await api.post("/api/sessions/start", { examId: Number(examId) });
        const sid = sessionRes.data.id;
        setSessionId(sid);
        sessionIdRef.current = sid;

        try {
          stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: false });
          if (videoRef.current) videoRef.current.srcObject = stream;
        } catch {
          await sendViolation("FACE_NOT_VISIBLE", "Camera not accessible", "HIGH", sid);
        }

        if (document.documentElement.requestFullscreen) {
          document.documentElement.requestFullscreen().catch(() => {});
        }
      } catch {
        navigate("/");
      }
    };
    init();
    return () => {
      if (stream) stream.getTracks().forEach((t) => t.stop());
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [examId]);

  useEffect(() => {
    if (!timeLeft || locked) return;
    const timer = setInterval(() => setTimeLeft((t) => t - 1), 1000);
    return () => clearInterval(timer);
  }, [timeLeft, locked]);

  useEffect(() => {
    if (timeLeft === 0 && sessionId) {
      finishExam();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [timeLeft, sessionId]);

  useEffect(() => {
    if (!sessionId) return;

    proctoringRef.current = createProctoringController({
      emitViolation: ({ type, description, severity }) => sendViolation(type, description, severity),
      onLock: () => setLocked(true),
      onHighCountChange: (count) => setHighCount(count)
    });

    const cleanup = proctoringRef.current.mount();
    return cleanup;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sessionId]);

  useEffect(() => {
    const syncQueue = async () => {
      const raw = localStorage.getItem("pg_sync_queue");
      if (!raw) return;
      const queue = JSON.parse(raw);
      const remaining = [];
      for (const item of queue) {
        try {
          await api.post(`/api/sessions/${item.sessionId}/submit-answer`, item.payload);
        } catch {
          remaining.push(item);
        }
      }
      localStorage.setItem("pg_sync_queue", JSON.stringify(remaining));
    };
    window.addEventListener("online", syncQueue);
    return () => window.removeEventListener("online", syncQueue);
  }, []);

  useEffect(() => {
    if (!sessionId || !videoRef.current) return;
    const interval = setInterval(analyzeFrame, 12000);
    return () => clearInterval(interval);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sessionId]);

  const analyzeFrame = async () => {
    if (!videoRef.current || !canvasRef.current || !sessionIdRef.current) return;
    const video = videoRef.current;
    const canvas = canvasRef.current;
    canvas.width = 320;
    canvas.height = 240;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(video, 0, 0, 320, 240);
    const frameBase64 = canvas.toDataURL("image/jpeg", 0.6);
    try {
      const response = await fetch(`${AI_BASE}/analyze-frame`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ frameBase64 })
      });
      if (!response.ok) {
        setAiHealthy(false);
        return;
      }
      const data = await response.json();
      if (data.violations?.length) {
        setAiHealthy(false);
        await proctoringRef.current?.handleAiResult(data);
      } else {
        setAiHealthy(true);
      }
    } catch {
      setAiHealthy(false);
    }
  };

  const sendViolation = async (type, description, severity, explicitSessionId = null) => {
    const targetSessionId = explicitSessionId ?? sessionIdRef.current ?? sessionId;
    if (!targetSessionId) return;
    try {
      const { data } = await api.post("/api/violations", {
        sessionId: targetSessionId,
        violationType: type,
        description,
        severity
      });
      if (data.sessionStatus === "LOCKED") {
        setLocked(true);
      }
      return data;
    } catch {
      // Keep exam running while connection retries.
      return null;
    }
  };

  const submitAnswer = async (questionId, selectedAnswer) => {
    const next = { ...answers, [questionId]: selectedAnswer };
    setAnswers(next);
    const payload = { questionId, selectedAnswer };
    if (!sessionId) return;
    if (!navigator.onLine) {
      const queue = JSON.parse(localStorage.getItem("pg_sync_queue") || "[]");
      queue.push({ sessionId, payload });
      localStorage.setItem("pg_sync_queue", JSON.stringify(queue));
      return;
    }
    try {
      await api.post(`/api/sessions/${sessionId}/submit-answer`, payload);
    } catch {
      const queue = JSON.parse(localStorage.getItem("pg_sync_queue") || "[]");
      queue.push({ sessionId, payload });
      localStorage.setItem("pg_sync_queue", JSON.stringify(queue));
    }
  };

  const finishExam = async () => {
    const sid = sessionIdRef.current ?? sessionId;
    if (!sid) return;
    await api.post(`/api/sessions/${sid}/finish`);
    navigate("/reports");
  };

  const timerText = useMemo(() => {
    const m = Math.max(0, Math.floor(timeLeft / 60));
    const s = Math.max(0, timeLeft % 60);
    return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
  }, [timeLeft]);

  if (!exam || !currentQuestion) {
    return <div className="page"><p>Loading exam...</p></div>;
  }

  return (
    <div className="page">
      <div className="exam-head">
        <div>
          <h2>{exam.title}</h2>
          <p className="muted">Secure exam mode is active. Keep camera and fullscreen enabled.</p>
        </div>
        <div className="timer">Time Left: {timerText}</div>
      </div>

      <div className="grid exam-layout">
        <div className="card">
          <h3>Question {index + 1} / {questions.length}</h3>
          <p>{currentQuestion.questionText}</p>
          <div className="options">
            {["A", "B", "C", "D"].map((opt) => {
              const key = `option${opt}`;
              const value = currentQuestion[key];
              const selected = answers[currentQuestion.id] === opt;
              return (
                <button
                  key={opt}
                  className={`option ${selected ? "selected" : ""}`}
                  onClick={() => submitAnswer(currentQuestion.id, opt)}
                >
                  {opt}. {value}
                </button>
              );
            })}
          </div>
          <div className="row gap top">
            <button className="btn ghost" disabled={index === 0} onClick={() => setIndex((i) => i - 1)}>Previous</button>
            <button className="btn ghost" disabled={index === questions.length - 1} onClick={() => setIndex((i) => i + 1)}>Next</button>
            <button className="btn danger" onClick={finishExam}>Finish Exam</button>
          </div>
        </div>

        <div className="card">
          <h3>Proctoring Status</h3>
          <video ref={videoRef} autoPlay muted className="camera-small" />
          <canvas ref={canvasRef} style={{ display: "none" }} />
          <p>AI Status: <span className={aiHealthy ? "ok" : "warn"}>{aiHealthy ? "Monitoring" : "Alert"}</span></p>
          <p>High severity count: {highCount} / 3</p>
        </div>
      </div>

      {locked && (
        <div className="modal">
          <div className="modal-card">
            <h3>Exam locked due to multiple violations.</h3>
            <button className="btn danger" onClick={finishExam}>Close and Finish</button>
          </div>
        </div>
      )}
    </div>
  );
}
