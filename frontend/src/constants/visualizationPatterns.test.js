import { describe, it, expect } from 'vitest';
import { VISUALIZATION_TYPES, VISUALIZATION_KIND_MAP } from './visualizationPatterns';

describe('VISUALIZATION_KIND_MAP', () => {
  it('maps each visualization type to its display kind', () => {
    expect(VISUALIZATION_KIND_MAP[VISUALIZATION_TYPES.TRAVERSAL_TRAIL]).toBe('steps');
    expect(VISUALIZATION_KIND_MAP[VISUALIZATION_TYPES.FINAL_PATH]).toBe('path');
    expect(VISUALIZATION_KIND_MAP[VISUALIZATION_TYPES.FINAL_SUBGRAPH]).toBe('subgraph');
    expect(VISUALIZATION_KIND_MAP[VISUALIZATION_TYPES.VALUE_HEATMAP]).toBe('heatmap');
    expect(VISUALIZATION_KIND_MAP[VISUALIZATION_TYPES.COLORING_ASSIGNMENT]).toBe('coloring');
    expect(VISUALIZATION_KIND_MAP[VISUALIZATION_TYPES.COMMUNITY_CLUSTER]).toBe('cluster');
  });

  it('falls back to "none" for an unmapped type', () => {
    expect(VISUALIZATION_KIND_MAP.none).toBe('none');
  });
});
