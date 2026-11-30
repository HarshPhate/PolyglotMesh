import React, { useState, useRef, useCallback } from "react";
import Editor from "@monaco-editor/react";
import { runCode, stopExecution } from "../services/api";
import { v4 as uuid } from "crypto";

const LANGUAGES = [
  { id: "python", label: "Python", monacoLang: "python", sample: 'print("Hello from GraalPy!")\nresult = sum(i * i for i in range(10))\nprint(f"Sum of squares: {result}")' },
  { id: "js", label: "JavaScript", monacoLang: "javascript", sample: 'const greet = (name) => `Hello, ${name}!`;\nconsole.log(greet("GraalJS"));\nconst squares = Array.from({length:10},(_,i)=>i*i);\nconsole.log("Squares:", squares.join(", "));' },
  { id: "java", label: "Java", monacoLang: "java", sample: 'public class Main {\n    public static void main(String[] args) {\n        System.out.println("Hello from isolated JVM!");\n        int sum = 0;\n        for (int i = 0; i < 10; i++) sum += i * i;\n        System.out.println("Sum of squares: " + sum);\n    }\n}' },
];

const RUNTIME_INFO = {
  python: { label: "GraalPy 24.1.2", isolation: "GraalVM Context (IOAccess.NONE)", limit: "500K statements" },
  js:     { label: "GraalJS 24.1.2", isolation: "GraalVM Context (IOAccess.NONE)", limit: "500K statements" },
  java:   { label: "JDK 21 (javac + child JVM)", isolation: "OS Process (-Xmx128m)", limit: "5s timeout" },
};

export default function EditorPage() {
  const [activeLang, setActiveLang] = useState("python");
  const [code, setCode] = useState({
    python: LANGUAGES[0].sample,
    js: LANGUAGES[1].sample,
    java: LANGUAGES[2].sample,
  });
  const [output, setOutput] = useState({ text: "", isError: false });
  const [status, setStatus] = useState("idle");
  const [execTime, setExecTime] = useState(null);
  const [requestId, setRequestId] = useState(null);
  const editorRef = useRef(null);

  const currentLang = LANGUAGES.find((l) => l.id === activeLang);

  const handleRun = useCallback(async () => {
    const rid = typeof crypto !== "undefined" && crypto.randomUUID
      ? crypto.randomUUID()
      : Math.random().toString(36).slice(2);
    setRequestId(rid);
    setStatus("running");
    setOutput({ text: "Running...", isError: false });
    setExecTime(null);
    try {
      const { data } = await runCode(activeLang, code[activeLang], rid);
      setExecTime(data.executionTimeMs);
      if (data.success) {
        setOutput({ text: data.output || "(no output)", isError: false });
        setStatus("success");
      } else {
        setOutput({ text: data.error || "Execution failed.", isError: true });
        setStatus("error");
      }
    } catch (err) {
      setOutput({ text: err.response?.data?.message || err.message, isError: true });
      setStatus("error");
    } finally {
      setRequestId(null);
    }
  }, [activeLang, code]);

  const handleStop = useCallback(async () => {
    if (!requestId) return;
    try {
      await stopExecution(requestId);
      setOutput({ text: "Execution cancelled.", isError: true });
      setStatus("idle");
    } catch (err) {
      setOutput({ text: "Stop failed: " + err.message, isError: true });
    }
  }, [requestId]);

  const handleClear = () => setOutput({ text: "", isError: false });

  const runtimeInfo = RUNTIME_INFO[activeLang];

  return (
    <div className="editor-layout" style={{ height: "100vh", gridTemplateRows: "auto 1fr 220px" }}>
      {/* Toolbar */}
      <div className="editor-toolbar">
        {LANGUAGES.map((lang) => (
          <button
            key={lang.id}
            className={`lang-tab${activeLang === lang.id ? " active" : ""}`}
            onClick={() => setActiveLang(lang.id)}
          >
            {lang.label}
          </button>
        ))}
        <div style={{ flex: 1 }} />
        <button className="btn btn-primary" onClick={handleRun} disabled={status === "running"}>
          ▶ Run
        </button>
        <button className="btn btn-danger" onClick={handleStop} disabled={status !== "running"}>
          ■ Stop
        </button>
        <button className="btn btn-secondary" onClick={handleClear}>
          ⌧ Clear
        </button>
      </div>

      {/* Monaco Editor */}
      <div className="editor-area">
        <Editor
          height="100%"
          theme="vs-dark"
          language={currentLang.monacoLang}
          value={code[activeLang]}
          onChange={(val) => setCode((prev) => ({ ...prev, [activeLang]: val || "" }))}
          onMount={(editor) => { editorRef.current = editor; }}
          options={{
            fontSize: 14,
            fontFamily: "'Cascadia Code', 'Fira Code', Consolas, monospace",
            fontLigatures: true,
            minimap: { enabled: false },
            scrollBeyondLastLine: false,
            lineNumbers: "on",
            renderLineHighlight: "all",
            wordWrap: "on",
            tabSize: 4,
          }}
        />
      </div>

      {/* Right info panel */}
      <div className="editor-info-panel">
        <h3>Runtime Info</h3>
        <div className="info-row"><span>Language</span><span>{activeLang}</span></div>
        <div className="info-row"><span>Runtime</span><span style={{ fontSize: "0.75rem", textAlign: "right", maxWidth: "140px" }}>{runtimeInfo.label}</span></div>
        <div className="info-row"><span>Isolation</span><span style={{ fontSize: "0.72rem", textAlign: "right", maxWidth: "140px" }}>{runtimeInfo.isolation}</span></div>
        <div className="info-row"><span>Limit</span><span>{runtimeInfo.limit}</span></div>
        {execTime !== null && (
          <div className="info-row"><span>Last Time</span><span style={{ color: "var(--success)" }}>{execTime} ms</span></div>
        )}
        <div className="info-row"><span>Status</span>
          <span className={`badge ${status === "success" ? "badge-success" : status === "error" ? "badge-error" : "badge-info"}`}>
            {status}
          </span>
        </div>
      </div>

      {/* Console Output */}
      <div className="console-panel">
        <div className="console-header">
          <span>Output Console</span>
          {execTime !== null && <span style={{ color: "var(--success)", marginLeft: "auto" }}>✓ {execTime} ms</span>}
        </div>
        <div className={`console-output${output.isError ? " error" : output.text && !output.isError ? " success" : ""}`}>
          {output.text || <span style={{ color: "var(--text-muted)" }}>Run code to see output here…</span>}
        </div>
      </div>
    </div>
  );
}
