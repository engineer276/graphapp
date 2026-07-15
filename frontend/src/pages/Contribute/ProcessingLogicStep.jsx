import React, { useState } from 'react';
import Editor from 'react-simple-code-editor';
import Prism from 'prismjs';
import { Play } from 'lucide-react';

const ProcessingLogicStep = ({ data, onChange }) => {
  const [testInput, setTestInput] = useState('{\n  "nodes": 5,\n  "edges": 6\n}');
  const [output, setOutput] = useState('');

  const runTest = () => {
    setOutput(
      `[mock output] Đã "thực thi" ${data.code.length} ký tự mã nguồn với test input.\n` +
      `Không chạy thực tế (demo frontend).`
    );
  };

  return (
    <div className="space-y-6">
      <div className="card space-y-4">
        <h3 className="text-xl font-bold">Processing Logic</h3>
        <p className="text-sm text-gray-500">
          Viết mã JavaScript thực thi thuật toán. Hàm nhận <code>(graph, params)</code> và trả về kết quả.
        </p>
        <div className="border rounded-lg overflow-hidden">
          <Editor
            value={data.code}
            onValueChange={(code) => onChange({ code })}
            highlight={(code) => Prism.highlight(code, Prism.languages.javascript, 'javascript')}
            padding={12}
            textareaClassName="font-mono text-sm"
            style={{
              fontFamily: '"JetBrains Mono", monospace',
              fontSize: 14,
              backgroundColor: '#f8fafc',
              minHeight: 240
            }}
          />
        </div>
      </div>

      <div className="grid md:grid-cols-2 gap-6">
        <div className="card space-y-2">
          <h4 className="font-semibold">Test Input</h4>
          <textarea
            className="input-field font-mono text-sm"
            rows={6}
            value={testInput}
            onChange={(e) => setTestInput(e.target.value)}
          />
        </div>
        <div className="card space-y-2">
          <div className="flex justify-between items-center">
            <h4 className="font-semibold">Execution Output</h4>
            <button onClick={runTest} className="btn-secondary flex items-center gap-2 text-sm">
              <Play className="w-4 h-4" /> Run
            </button>
          </div>
          <pre className="bg-gray-50 rounded-lg p-3 text-sm font-mono whitespace-pre-wrap min-h-[120px]">
            {output || 'Nhấn Run để mô phỏng chạy thử.'}
          </pre>
        </div>
      </div>
    </div>
  );
};

export default ProcessingLogicStep;
