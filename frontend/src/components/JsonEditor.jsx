import { useRef, useCallback } from 'react';
import Editor from '@monaco-editor/react';

const JsonEditor = ({ value, onChange, height, readOnly }) => {
  const editorRef = useRef(null);

  const handleMount = useCallback((editor) => {
    editorRef.current = editor;
  }, []);

  const formatJson = useCallback(() => {
    if (editorRef.current) {
      editorRef.current.getAction('editor.action.formatDocument')?.run();
    }
  }, []);

  return (
    <div className="space-y-1">
      <Editor
        height={height || "120px"}
        language="json"
        value={value}
        onChange={onChange}
        theme="vs-dark"
        onMount={handleMount}
        options={{
          readOnly: readOnly || false,
          minimap: { enabled: false },
          fontSize: 13,
          fontFamily: 'JetBrains Mono, monospace',
          lineNumbers: 'off',
          scrollBeyondLastLine: false,
          wordWrap: 'on',
          formatOnPaste: true,
          automaticLayout: true,
        }}
      />
      {!readOnly && (
        <button
          type="button"
          onClick={formatJson}
        className="text-xs text-ink-soft hover:text-ink"
        >
          Format JSON
        </button>
      )}
    </div>
  );
};

export default JsonEditor;
