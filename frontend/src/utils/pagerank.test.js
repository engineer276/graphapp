import { describe, it, expect } from 'vitest';
import {
  pagerankColor,
  pagerankNodeSize,
  extractNodeMetric,
  PAGERANK_MID,
  PAGERANK_NODE_MIN,
  PAGERANK_NODE_MAX,
} from './pagerank';

describe('pagerankColor', () => {
  it('returns the mid color when min equals max', () => {
    expect(pagerankColor(5, 5, 5)).toBe(PAGERANK_MID);
  });

  it('returns a lowercase hex string for a normal score', () => {
    expect(pagerankColor(0, 0, 10)).toMatch(/^#[0-9a-f]{6}$/);
  });

  it('clamps out-of-range scores to the endpoints', () => {
    const low = pagerankColor(-5, 0, 10);
    const high = pagerankColor(50, 0, 10);
    expect(low).toBe(pagerankColor(0, 0, 10));
    expect(high).toBe(pagerankColor(10, 0, 10));
  });
});

describe('pagerankNodeSize', () => {
  it('returns the midpoint size when min equals max', () => {
    expect(pagerankNodeSize(5, 5, 5)).toBe((PAGERANK_NODE_MIN + PAGERANK_NODE_MAX) / 2);
  });

  it('scales within the configured bounds', () => {
    const size = pagerankNodeSize(5, 0, 10);
    expect(size).toBeGreaterThanOrEqual(PAGERANK_NODE_MIN);
    expect(size).toBeLessThanOrEqual(PAGERANK_NODE_MAX);
  });
});

describe('extractNodeMetric', () => {
  it('returns null for an empty result', () => {
    expect(extractNodeMetric('pagerank', null)).toBeNull();
  });

  it('extracts pagerank scores keyed by vertex', () => {
    const map = extractNodeMetric('pagerank', [
      { vertex: 'A', score: 0.3 },
      { vertex: 'B', score: 0.7 },
    ]);
    expect(map).toEqual({ A: 0.3, B: 0.7 });
  });

  it('extracts graph-coloring colors keyed by vertex', () => {
    const map = extractNodeMetric('graph-coloring', [{ vertex: 'A', color: 1 }]);
    expect(map).toEqual({ A: 1 });
  });

  it('returns null for an unknown algorithm', () => {
    expect(extractNodeMetric('unknown', [])).toBeNull();
  });
});
