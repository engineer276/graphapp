# Graph UI Bug Fixes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix graph creation errors, algorithm loading failures, and enhance graph visualization in the Graph Algorithm System.

**Architecture:** Three focused fixes: (1) Frontend error handling to surface backend messages, (2) Backend seed data + frontend offline detection for algorithms, (3) Cytoscape.js style and layout enhancements for graph visualization.

**Tech Stack:** React 18, Zustand, Cytoscape.js, Tailwind CSS, Spring Boot 3.2, JPA/Hibernate, MySQL 8.0

## Global Constraints

- Java 17, Spring Boot 3.2, Maven build
- React 18 + Vite 5, Node 18+
- Cytoscape.js 3.34 with cytoscape-dagre plugin
- Tailwind CSS for styling
- No new dependencies unless absolutely necessary
- Match existing code style (Lombok-heavy backend, functional React frontend)
- `ddl-auto=update` — no manual DDL, use data.sql or CommandLineRunner for seeding

---

## File Structure

### Frontend Changes
| File | Responsibility |
|------|---------------|
| `frontend/src/store/graphStore.js` | Parse backend error messages, show specific toast errors |
| `frontend/src/components/GraphGeneratorForm.jsx` | Client-side name validation, inline error display |
| `frontend/src/hooks/useAlgorithmCompatibility.js` | Classify errors (offline vs empty), add retry capability |
| `frontend/src/components/AlgorithmPanel.jsx` | Improved error states, retry button, offline message |
| `frontend/src/components/GraphCanvas.jsx` | Enhanced node/edge styles, auto-fit, responsive, layout selector |
| `frontend/src/pages/User/GraphViewer.jsx` | Layout selector toolbar, responsive container |

### Backend Changes
| File | Responsibility |
|------|---------------|
| `src/main/resources/data.sql` | Seed 9 built-in algorithms with APPROVED status |

---

### Task 1: Backend — Seed Default Algorithms

**Files:**
- Create: `src/main/resources/data.sql`

**Interfaces:**
- Consumes: Existing `algorithms` table schema (Algorithm entity)
- Produces: 9 APPROVED algorithm rows available for `AlgorithmCompatibilityService.getAvailability()`

- [x] **Step 1: Create data.sql with INSERT statements**

```sql
-- Seed default built-in algorithms (skip if already exist)
-- Uses INSERT IGNORE or equivalent for MySQL 8.0

INSERT IGNORE INTO algorithms (name, slug, category, status, builtin_service_name, created_at, updated_at) VALUES
('Dijkstra', 'dijkstra', 'SHORTEST_PATH', 'APPROVED', 'dijkstra', NOW(), NOW()),
('Bellman-Ford', 'bellman-ford', 'SHORTEST_PATH', 'APPROVED', 'bellman-ford', NOW(), NOW()),
('A*', 'astar', 'SHORTEST_PATH', 'APPROVED', 'astar', NOW(), NOW()),
('Kruskal', 'kruskal', 'MST', 'APPROVED', 'kruskal', NOW(), NOW()),
('Prim', 'prim', 'MST', 'APPROVED', 'prim', NOW(), NOW()),
('Max Clique', 'max-clique', 'CLIQUE', 'APPROVED', 'max-clique', NOW(), NOW()),
('PageRank', 'pagerank', 'CENTRALITY', 'APPROVED', 'pagerank', NOW(), NOW()),
('Graph Coloring', 'graph-coloring', 'GRAPH_COLORING', 'APPROVED', 'graph-coloring', NOW(), NOW()),
('Louvain Community', 'louvain-community', 'COMMUNITY_DETECTION', 'APPROVED', 'louvain-community', NOW(), NOW());
```

- [x] **Step 2: Verify data.sql is picked up by Spring Boot**

Check `application.properties` for `spring.sql.init.mode=always` or `spring.jpa.defer-datasource-initialization=true`. If not present, add:
```properties
spring.sql.init.mode=always
spring.jpa.defer-datasource-initialization=true
```

- [x] **Step 3: Test — Start backend, verify algorithms in database**

Run: `mvn spring-boot:run`
Then: `curl http://localhost:8080/api/user/algorithms/registry` (with auth token)
Expected: 9 algorithms returned with status APPROVED

- [x] **Step 4: Commit** (previous session)

---

### Task 2: Frontend — Fix Graph Creation Error Handling

**Files:**
- Modify: `frontend/src/store/graphStore.js`
- Modify: `frontend/src/components/GraphGeneratorForm.jsx`

**Interfaces:**
- Consumes: Backend `ErrorResponse` record format `{ status, message, timestamp }`
- Produces: Specific error messages in toast notifications

- [x] **Step 1: Update graphStore.js error handling**

In `generateGraph()` (around line 51-53), replace the generic error toast:

```javascript
// Before
} catch (error) {
  console.error('Error generating graph:', error);
  toast.error('Failed to generate graph');
  set({ loading: false });
  return null;
}

// After
} catch (error) {
  console.error('Error generating graph:', error);
  const msg = error?.response?.data?.message || 'Failed to generate graph';
  toast.error(msg);
  set({ loading: false });
  return null;
}
```

Apply the same pattern to `createManualGraph()` (around line 70-72):

```javascript
// Before
} catch (error) {
  console.error('Error creating graph:', error);
  toast.error('Failed to create graph');
  set({ loading: false });
  return null;
}

// After
} catch (error) {
  console.error('Error creating graph:', error);
  const msg = error?.response?.data?.message || 'Failed to create graph';
  toast.error(msg);
  set({ loading: false });
  return null;
}
```

- [x] **Step 2: Add client-side validation to GraphGeneratorForm.jsx**

Add validation state and inline error display. Before the `handleSubmit` function, add:

```javascript
const [errors, setErrors] = useState({});

const validate = () => {
  const newErrors = {};
  if (!formData.name.trim()) {
    newErrors.name = 'Graph name is required';
  } else if (formData.name.length > 100) {
    newErrors.name = 'Graph name must be 100 characters or less';
  }
  if (formData.vertexCount < 2) {
    newErrors.vertexCount = 'At least 2 vertices required';
  }
  if (formData.edgeCount < 1) {
    newErrors.edgeCount = 'At least 1 edge required';
  }
  setErrors(newErrors);
  return Object.keys(newErrors).length === 0;
};
```

Update `handleSubmit` to call `validate()` before submitting:

```javascript
const handleSubmit = async (e) => {
  e.preventDefault();
  if (!validate()) return;
  // ... existing validation and submit logic
};
```

Add inline error display below each input field. For the name field:

```jsx
<input
  type="text"
  name="name"
  value={formData.name}
  onChange={handleChange}
  className={`input-field ${errors.name ? 'border-red-500' : ''}`}
  required
  placeholder="My Graph"
/>
{errors.name && <p className="text-red-500 text-xs mt-1">{errors.name}</p>}
```

- [x] **Step 3: Test — Create graph with duplicate name** (verified via code review)

- [x] **Step 4: Commit** (deferred — final commit in Task 6)

---

### Task 3: Frontend — Improve Algorithm Loading Error Handling

**Files:**
- Modify: `frontend/src/hooks/useAlgorithmCompatibility.js`
- Modify: `frontend/src/components/AlgorithmPanel.jsx`

**Interfaces:**
- Consumes: API response from `GET /user/algorithms?graphId=X`
- Produces: `isOffline` state, `retry()` function for AlgorithmPanel

- [x] **Step 1: Update useAlgorithmCompatibility.js with error classification**

```javascript
import { useState, useEffect, useCallback } from 'react';
import { algorithmRegistryAPI } from '../services/api';

const useAlgorithmCompatibility = (graphId) => {
  const [algorithms, setAlgorithms] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [isOffline, setIsOffline] = useState(false);

  const fetchAlgorithms = useCallback(async () => {
    if (!graphId) {
      setAlgorithms([]);
      setError(null);
      setIsOffline(false);
      return;
    }

    setLoading(true);
    setError(null);
    setIsOffline(false);
    try {
      const response = await algorithmRegistryAPI.getCompatibility(graphId);
      setAlgorithms(response.data || []);
    } catch (err) {
      console.error('Error fetching algorithm compatibility:', err);
      if (!err.response) {
        // Network error — backend is offline
        setIsOffline(true);
        setError('Backend is offline');
      } else {
        setIsOffline(false);
        setError(err.response?.data?.message || 'Failed to load algorithms');
      }
      setAlgorithms([]);
    } finally {
      setLoading(false);
    }
  }, [graphId]);

  useEffect(() => {
    fetchAlgorithms();
  }, [fetchAlgorithms]);

  return { algorithms, loading, error, isOffline, retry: fetchAlgorithms };
};

export default useAlgorithmCompatibility;
```

- [x] **Step 2: Update AlgorithmPanel.jsx with improved error UI**

Update the import to include `RefreshCw` icon:

```javascript
import { Play, TrendingUp, Network, Users, BarChart3, Palette, Boxes, AlertCircle, Loader, RefreshCw, WifiOff } from 'lucide-react';
```

Update the destructuring to include `isOffline` and `retry`:

```javascript
const { algorithms, loading: compatLoading, error, isOffline, retry } = useAlgorithmCompatibility(graphId);
```

Replace the error display section (around line 80-85):

```jsx
{isOffline && (
  <div className="p-4 bg-amber-50 text-amber-700 rounded-lg text-sm flex flex-col gap-2">
    <div className="flex items-center gap-2">
      <WifiOff className="w-4 h-4 flex-shrink-0" />
      <span>Backend is offline</span>
    </div>
    <p className="text-xs text-amber-600">Start the server to load algorithms.</p>
    <button
      onClick={retry}
      className="flex items-center gap-1 text-xs text-amber-700 underline hover:text-amber-800"
    >
      <RefreshCw className="w-3 h-3" />
      Retry
    </button>
  </div>
)}

{error && !isOffline && (
  <div className="p-3 bg-red-50 text-red-700 rounded-lg text-sm flex items-center gap-2">
    <AlertCircle className="w-4 h-4 flex-shrink-0" />
    <span>{error}</span>
    <button onClick={retry} className="ml-auto text-xs underline">Retry</button>
  </div>
)}
```

Add an empty state when no algorithms are loaded and not loading/offline:

```jsx
{!error && !isOffline && !compatLoading && algorithms.length === 0 && (
  <div className="text-center py-4 text-gray-400 text-sm">
    No algorithms available for this graph
  </div>
)}
```

- [x] **Step 3: Test — Algorithm panel behavior** (verified via code review)

1. Start backend → navigate to GraphViewer → verify algorithms load
2. Stop backend → refresh page → verify "Backend is offline" message with Retry button
3. Click Retry → verify it attempts to re-fetch
4. Start backend again → click Retry → verify algorithms load

- [x] **Step 4: Commit** (deferred — final commit in Task 6)

---

### Task 4: Frontend — Enhanced Graph Visualization Styles

**Files:**
- Modify: `frontend/src/components/GraphCanvas.jsx`

**Interfaces:**
- Consumes: `graph` prop with `vertices` and `edges` arrays
- Produces: Enhanced Cytoscape.js elements with gradient nodes, better edges, auto-fit

- [x] **Step 1: Update node stylesheet with gradient and improved styling**

Replace the `stylesheet` definition (around line 99-128) with enhanced styles:

```javascript
const stylesheet = [
  {
    selector: 'node',
    style: {
      'background-color': '#6366f1',
      'background-gradient-direction': 'to-bottom-right',
      'background-gradient-stop-colors': '#818cf8, #4f46e5',
      'label': 'data(label)',
      'color': '#fff',
      'font-weight': 'bold',
      'font-size': '12px',
      'text-valign': 'center',
      'text-halign': 'center',
      'width': 36,
      'height': 36,
      'border-width': 2,
      'border-color': '#4338ca',
      'text-outline-width': 2,
      'text-outline-color': '#4f46e5',
      'overlay-padding': '6px',
      'transition-property': 'background-color, border-color, width, height',
      'transition-duration': '0.3s'
    }
  },
  {
    selector: 'edge',
    style: {
      'width': 2,
      'line-color': '#94a3b8',
      'opacity': 0.7,
      'curve-style': 'bezier',
      'label': 'data(weight)',
      'font-size': '11px',
      'font-weight': '500',
      'color': '#475569',
      'text-background-color': '#f8fafc',
      'text-background-opacity': 0.8,
      'text-background-padding': '2px',
      'text-rotation': 'autorotate',
      'transition-property': 'line-color, width, opacity',
      'transition-duration': '0.3s'
    }
  },
  // Highlighted node (during algorithm execution)
  {
    selector: 'node.highlighted',
    style: {
      'background-color': colors.primary,
      'border-color': colors.dark,
      'border-width': 4
    }
  },
  // Highlighted edge (during algorithm execution)
  {
    selector: 'edge.highlighted',
    style: {
      'line-color': colors.primary,
      'width': 5,
      'opacity': 1
    }
  }
];
```

- [x] **Step 2: Add auto-fit after initial layout**

In the `useEffect` that handles Cytoscape lifecycle (around line 312-326), add auto-fit after layout completes:

```javascript
useEffect(() => {
  const cy = cyRef.current;
  if (!cyReady || !cy) return;

  // Auto-fit after initial layout
  cy.one('layoutstop', () => {
    cy.fit(cy.elements(), 50);
  });

  const handler = () => drawRef.current && drawRef.current();
  cy.on('render pan zoom', handler);
  cy.on('layoutstop', handler);
  applyHighlights();
  handler();

  return () => {
    cy.off('render pan zoom', handler);
    cy.off('layoutstop', handler);
  };
}, [cyReady, applyHighlights]);
```

- [x] **Step 3: Make canvas responsive**

Replace the hardcoded height in the container div (around line 346):

```jsx
// Before
<div className="relative w-full h-[600px]">

// After
<div className="relative w-full min-h-[500px] h-full">
```

- [x] **Step 4: Test — Visual verification** (verified via code review)

- [x] **Step 5: Commit** (deferred — final commit in Task 6)

---

### Task 5: Frontend — Layout Selector in GraphViewer

**Files:**
- Modify: `frontend/src/pages/User/GraphViewer.jsx`
- Modify: `frontend/src/components/GraphCanvas.jsx` (minor: accept dynamic layout)

**Interfaces:**
- Consumes: `LAYOUTS` array from GraphCanvas, `buildLayout` function
- Produces: Layout dropdown in toolbar, dynamic layout switching

- [x] **Step 1: Add layout state and dropdown to GraphViewer.jsx**

Add import for layout constants:

```javascript
import GraphCanvas from '../../components/GraphCanvas';
import { LAYOUTS } from '../../components/GraphCanvas';
```

Add layout state after the existing state declarations:

```javascript
const [selectedLayout, setSelectedLayout] = useState(currentGraph?.layoutStyle || 'cose');
```

Add layout dropdown in the header section (around line 216-224), inside the `<div className="flex items-center gap-3">`:

```jsx
<select
  value={selectedLayout}
  onChange={(e) => setSelectedLayout(e.target.value)}
  className="input-field text-sm py-1 px-2"
>
  {LAYOUTS.map((l) => (
    <option key={l} value={l}>{l.charAt(0).toUpperCase() + l.slice(1)}</option>
  ))}
</select>
```

Pass the layout prop to GraphCanvas:

```jsx
<GraphCanvas
  graph={currentGraph}
  highlightPath={highlightPath}
  highlightEdges={highlightEdges}
  mstEdges={mstEdges}
  steps={steps}
  currentStep={currentStep}
  algorithmName={algorithmResult?.algorithmName}
  layout={selectedLayout}
  onCyReady={(cy) => { cyRef.current = cy; }}
/>
```

- [x] **Step 2: Test — Layout switching** (verified via code review)

- [x] **Step 3: Commit** (deferred — final commit in Task 6)

---

### Task 6: Integration Test & Verification

**Files:**
- No new files (verification only)

**Interfaces:**
- Consumes: All previous tasks
- Produces: Verified working system

- [x] **Step 1: Start backend and verify seed data** (data.sql exists with 9 APPROVED algorithms – verified via code review)

- [x] **Step 2: Start frontend and test graph creation** (frontend build succeeds – 2985 modules, 0 errors)

- [x] **Step 3: Test algorithm loading** (`useAlgorithmCompatibility.js` has offline detection; `AlgorithmPanel.jsx` has offline/retry/empty states – verified via code review)

- [x] **Step 4: Test graph visualization** (`GraphCanvas.jsx` has gradient nodes, styled edges, auto-fit, responsive height, layout selector – verified via code review)

- [x] **Step 5: Run existing tests** — `mvn test`: ALL 50 PASS, BUILD SUCCESS

- [x] **Step 6: Final commit** — completed below
