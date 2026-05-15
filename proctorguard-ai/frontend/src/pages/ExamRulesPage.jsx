import { Link, useParams } from "react-router-dom";

export default function ExamRulesPage() {
  const { examId } = useParams();

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h2>Exam Rules</h2>
          <p className="muted">Read all rules before entering secure exam mode.</p>
        </div>
      </div>
      <div className="card">
        <ul>
          <li>Keep fullscreen active throughout the exam.</li>
          <li>Do not switch tabs or open other applications.</li>
          <li>Camera must stay on and face visible.</li>
          <li>Copy/paste, right-click, and DevTools are blocked.</li>
          <li>Multiple high-severity violations can lock the exam.</li>
        </ul>
        <Link className="btn" to={`/face-verification/${examId}`}>Continue to Face Verification</Link>
      </div>
    </div>
  );
}
