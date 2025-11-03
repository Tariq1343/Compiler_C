import React, { useState } from "react";
import "./App.css";

function App() {
  const [code, setCode] = useState("// Write your C code here...\n");
  const [input, setInput] = useState("");
  const [output, setOutput] = useState("");
  const [rough, setRough] = useState("");
  const [calcInput, setCalcInput] = useState("");

  const handleRun = async () => {
    try {
      const response = await fetch("http://localhost:8080/api/compile", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code, stdin: input }),
      });
      const data = await response.json();
      setOutput(data.output || data.errors || "No output");
    } catch (err) {
      setOutput("⚠️ Backend not running");
    }
  };

  const handleCalc = (val) => {
    if (val === "C") setCalcInput("");
    else if (val === "=") {
      try {
        // simple math evaluation
        setCalcInput(eval(calcInput).toString());
      } catch {
        setCalcInput("Error");
      }
    } else setCalcInput(calcInput + val);
  };

  const handleDownload = () => {
    const blob = new Blob([code], { type: "text/plain" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = "program.c";
    link.click();
  };

  return (
    <div className="compiler-container">
      {/* Code Editor */}
      <div className="editor-section">
        <h3>Code Editor</h3>
        <textarea
          className="code-area"
          value={code}
          onChange={(e) => setCode(e.target.value)}
          placeholder="Write C code here..."
        />
        <div className="input-output">
          <textarea
            className="input-area"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Enter input..."
          />
          <button className="run-btn" onClick={handleRun}>▶ Run</button>
          <pre className="output-box">
  {output ? output : "Program output will appear here..."}
</pre>

        </div>
      </div>

      {/* Right Side Panels */}
      <div className="right-panel">
        {/* Rough Work */}
        <div className="rough-section">
          <h4>📝 Rough Work</h4>
          <textarea
            className="rough-area"
            value={rough}
            onChange={(e) => setRough(e.target.value)}
            placeholder="Write rough notes here..."
          />
        </div>

        {/* Save/Open */}
        <div className="file-section">
          <h4>💾 Save / Open</h4>
          <button className="file-btn" onClick={handleDownload}>Download Code</button>
          <p>You can open this file again in your editor.</p>
        </div>

        {/* Calculator */}
        <div className="calc-section">
          <h4>🧮 Calculator</h4>
          <input
            type="text"
            className="calc-display"
            value={calcInput}
            readOnly
          />
          <div className="calc-buttons">
            {["7","8","9","/","4","5","6","*","1","2","3","-","0",".","=","+","C"].map((b) => (
              <button key={b} onClick={() => handleCalc(b)}>{b}</button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export default App;
