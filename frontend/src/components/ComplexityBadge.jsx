import React from 'react';

const complexityColor = (notation) => {
  if (!notation) return 'bg-gray-100 text-gray-600';
  const s = notation.toLowerCase();
  if (/^o\s*\(1\)/.test(s) || /^o\s*\(\s*log/.test(s)) return 'bg-green-100 text-green-700';
  if (/^o\s*\(\s*n\s*\)/.test(s)) return 'bg-blue-100 text-blue-700';
  if (/^o\s*\(\s*n\s*log/.test(s)) return 'bg-sky-100 text-sky-700';
  if (/^o\s*\(\s*n\s*\^/.test(s) || /^o\s*\(\s*n2/.test(s)) return 'bg-amber-100 text-amber-700';
  if (/^o\s*\(\s*n\s*3/.test(s) || /^o\s*\(\s*n\^3/.test(s)) return 'bg-orange-100 text-orange-700';
  if (/^o\s*\(\s*2\^/.test(s) || /^o\s*\(n\s*!/.test(s)) return 'bg-red-100 text-red-700';
  return 'bg-gray-100 text-gray-600';
};

const ComplexityBadge = ({ label, value }) => {
  if (!value) return null;
  const colorClass = complexityColor(value);
  return (
    <span
      className={`inline-flex items-center gap-1 px-1.5 py-0.5 rounded text-[10px] font-mono font-medium leading-tight ${colorClass}`}
      title={label ? `${label}: ${value}` : value}
    >
      {label && <span className="opacity-60">{label}</span>}
      {value}
    </span>
  );
};

export default ComplexityBadge;
