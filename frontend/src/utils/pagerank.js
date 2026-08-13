import * as d3 from 'd3';

/* Single source of truth for the PageRank color/size ramp.
   Shared by GraphCanvas (node fill/size) and ResultsViewer (row swatches + legend). */

export const PAGERANK_LOW = '#fdba74';   // orange-300 — low score
export const PAGERANK_HIGH = '#c2410c';  // orange-700 — high score
export const PAGERANK_MID = '#e07d40';   // midpoint of the ramp — used when all scores are equal
export const PAGERANK_NODE_MIN = 36;
export const PAGERANK_NODE_MAX = 54;

// d3's default interpolator emits "rgb(r, g, b)" — normalize to lowercase hex so the
// canvas node fill and the ResultsViewer swatch share byte-identical color strings.
const toHex = (color) => d3.rgb(color).formatHex();

export function pagerankColor(score, min, max) {
  if (min === max) return PAGERANK_MID;
  return toHex(d3.scaleLinear()
    .domain([min, max])
    .range([PAGERANK_LOW, PAGERANK_HIGH])
    .clamp(true)(score));
}

export function pagerankNodeSize(score, min, max) {
  if (min === max) return (PAGERANK_NODE_MIN + PAGERANK_NODE_MAX) / 2;
  return d3.scaleLinear()
    .domain([min, max])
    .range([PAGERANK_NODE_MIN, PAGERANK_NODE_MAX])
    .clamp(true)(score);
}

/* Generic per-node metric extractor — returns { vertexLabel: number } or null. */
export const extractNodeMetric = (algorithmName, result) => {
  if (!result) return null;

  if (algorithmName === 'pagerank' && Array.isArray(result)) {
    const map = {};
    result.forEach(r => { map[r.vertex] = r.score; });
    return map;
  }

  if (algorithmName === 'graph-coloring' && Array.isArray(result)) {
    const map = {};
    result.forEach(r => { map[r.vertex] = r.color; });
    return map;
  }

  if (algorithmName === 'louvain-community' && Array.isArray(result)) {
    const map = {};
    result.forEach(r => { map[r.vertex] = r.community; });
    return map;
  }

  if (algorithmName === 'cp-solver' && result.assignment) {
    const map = {};
    Object.entries(result.assignment).forEach(([k, v]) => { map[k] = v; });
    return map;
  }

  if (algorithmName === 'max-clique' && Array.isArray(result)) {
    const map = {};
    result.forEach(v => { map[v] = 1; });
    return map;
  }

  return null;
};
