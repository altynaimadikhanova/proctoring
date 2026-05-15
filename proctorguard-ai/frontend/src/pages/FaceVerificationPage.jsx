import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Camera, CheckCircle2, Circle, RefreshCw, Play } from "lucide-react";

export default function FaceVerificationPage() {
  const videoRef = useRef(null);
  const snapshotRef = useRef(null);
  const { examId } = useParams();
  const navigate = useNavigate();
  const [verified, setVerified] = useState(false);
  const [cameraReady, setCameraReady] = useState(false);
  const [snapshot, setSnapshot] = useState("");

  useEffect(() => {
    let stream;
    const startCam = async () => {
      try {
        stream = await navigator.mediaDevices.getUserMedia({ video: true });
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
        }
        setCameraReady(true);
      } catch {
        setVerified(false);
        setCameraReady(false);
      }
    };
    startCam();
    return () => {
      if (stream) stream.getTracks().forEach((track) => track.stop());
    };
  }, []);

  const takeSnapshot = () => {
    if (!videoRef.current || !snapshotRef.current) return;
    const canvas = snapshotRef.current;
    canvas.width = 640;
    canvas.height = 360;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(videoRef.current, 0, 0, canvas.width, canvas.height);
    setSnapshot(canvas.toDataURL("image/jpeg", 0.85));
    setVerified(false);
  };

  const runMockCheck = () => {
    if (!snapshot) return;
    setTimeout(() => setVerified(true), 700);
  };

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>Pre-Exam Verification</h2>
          <p className="muted">Complete checks before entering secure exam mode.</p>
        </div>
      </div>
      <div className="card precheck-card">
        <div className="precheck-list">
          <div className="precheck-row">
            <span>Camera access</span>
            <strong className={cameraReady ? "ok" : "warn"}>{cameraReady ? "Ready" : "Not ready"}</strong>
          </div>
          <div className="precheck-row">
            <span>Snapshot captured</span>
            <strong className={snapshot ? "ok" : "warn"}>{snapshot ? "Ready" : "Required"}</strong>
          </div>
          <div className="precheck-row">
            <span>Identity check</span>
            <strong className={verified ? "ok" : "warn"}>{verified ? "Passed" : "Pending"}</strong>
          </div>
        </div>

        <div className="precheck-grid">
          <div className="precheck-cam-box">
            <div className="precheck-title"><Camera size={15} /> Live camera</div>
            <video ref={videoRef} autoPlay muted className="camera-large" />
            <button className="btn small exam-start" onClick={takeSnapshot}>
              <Circle size={14} /> Capture Photo
            </button>
          </div>
          <div className="precheck-cam-box">
            <div className="precheck-title"><CheckCircle2 size={15} /> Verification photo</div>
            <div className="snapshot-box">
              {snapshot ? <img src={snapshot} alt="snapshot" /> : <p className="muted">No snapshot yet.</p>}
            </div>
            <div className="row gap">
              <button className="btn ghost small" onClick={takeSnapshot}><RefreshCw size={14} /> Retake</button>
              <button className="btn small" onClick={runMockCheck} disabled={!snapshot}>Check Face</button>
            </div>
          </div>
        </div>

        <canvas ref={snapshotRef} style={{ display: "none" }} />

        <div className="row gap top">
          <button className="btn" disabled={!verified} onClick={() => navigate(`/exam/${examId}`)}>
            <Play size={15} /> Start Exam
          </button>
        </div>
      </div>
    </div>
  );
}
