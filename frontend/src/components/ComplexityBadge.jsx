import React from 'react';

const complexityColor = (notation) => {
  if (!notation) return 'badge-neutral';
  const s = notation.toLowerCase();
  if (/^o\s*\(1\)/.test(s) || /^o\s*\(\s*log/.test(s)) return 'badge-success';
  if (/^o\s*\(\s*n\s*\)/.test(s)) return 'badge-user';
  if (/^o\s*\(\s*n\s*log/.test(s)) return 'badge-contributor';
  if (/^o\s*\(\s*n\s*\^/.test(s) || /^o\s*\(\s*n2/.test(s)) return 'badge-warning';
  if (/^o\s*\(\s*n\s*3/.test(s) || /^o\s*\(\s*n\^3/.test(s)) return 'badge-warning';
  if (/^o\s*\(\s*2\^/.test(s) || /^o\s*\(n\s*!/.test(s)) return 'badge-danger';
  return 'badge-neutral';
};

const ComplexityBadge = ({ label, value }) => {
  if (!value) return null;
  const colorClass = complexityColor(value);
  return (
    <span
      className={`badge ${colorClass}`}
      title={label ? `${label}: ${value}` : value}
    >
      {label && <span className="opacity-60">{label}</span>}
      {value}
    </span>
  );
};

export default ComplexityBadge;
