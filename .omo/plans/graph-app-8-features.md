# Graph App 8-Features Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Implement 8 features: data isolation, graph preview, algorithm review detail, change role form, shared profile page, run algorithm with playback, per-contributor algorithm database, and improved graph visualization UI.

**Architecture:** Spring Boot 3.2 backend (Java 17) + React 18 frontend (Vite + Tailwind). All features extend existing layered architecture (controller/service/repository/model). Graph visualization uses Cytoscape.js + D3.js. Sandbox execution via Docker containers.

**Tech Stack:** Java 17, Spring Boot 3.2, JPA/Hibernate, MySQL 8.0, React 18, Vite, Tailwind CSS, Cytoscape.js, D3.js, Zustand, Axios, Monaco Editor, Docker

## Global Constraints

- Java 17, Spring Boot 3.2, Maven build
- React 18, Vite, Tailwind CSS (not CSS modules)
- MySQL 8.0, JPA ddl-auto=update (no Flyway/Liquibase)
- Lombok for boilerplate (@Getter/@Setter/@Builder)
- JWT auth, roles: ADMIN/CONTRIBUTOR/USER
- API base path: `/api`
- Frontend proxies `/api` → `localhost:8080`
- Package root: `com.graphapp`
- Frontend path alias: `@` → `frontend/src`
- No new dependencies unless absolutely necessary
- TDD: write failing test first, implement, verify pass

---

## Phase 1: Foundation (do first, other features depend on these)

---

### Task 1: Data Isolation — Audit Endpoints & Decide Field Naming

**Files:**
- Modify: `src/main/java/com/graphapp/controller/ContributionController.java`
- Modify: `src/main/java/com/graphapp/controller/AdminDashboardController.java`
- Modify: `src/main/java/com/graphapp/service/contribution/AlgorithmContributionServiceImpl.java`
- Create: `docs/data-isolation-audit.md`

**Interfaces:**
- Produces: List of endpoints categorized as FILTERED (contributor-only) or AGGREGATE (admin-sees-all)

- [x] **Step 1: Audit ContributionController endpoints**

Read `src/main/java/com/graphapp/controller/ContributionController.java` and list every endpoint with its access level and data scope:

| Endpoint | Method | Access | Data Scope |
|----------|--------|--------|------------|
| `POST /api/contributor/algorithms` | POST | CONTRIBUTOR+ | FILTERED — creates algorithm with `submittedBy = currentUser.getId()` |
| `POST /api/contributor/algorithms/draft` | POST | CONTRIBUTOR+ | FILTERED — saves draft with `submittedBy = currentUser.getId()` |
| `GET /api/contributor/algorithms/{id}` | GET | CONTRIBUTOR+ | FILTERED — must check `submittedBy == currentUser.getId()` |
| `GET /api/contributor/algorithms` | GET | CONTRIBUTOR+ | FILTERED — query filters by `submittedBy = currentUser.getId()` |
| `PUT /api/contributor/algorithms/{id}` | PUT | CONTRIBUTOR+ | FILTERED — must check ownership before update |
| `DELETE /api/contributor/algorithms/{id}` | DELETE | CONTRIBUTOR+ | FILTERED — must check ownership before delete |
| `POST /api/contributor/algorithms/{id}/run-tests` | POST | CONTRIBUTOR+ | FILTERED — must check ownership before run |

- [x] **Step 2: Audit AdminDashboardController endpoints**

Read `src/main/java/com/graphapp/controller/AdminDashboardController.java`:

| Endpoint | Method | Access | Data Scope |
|----------|--------|--------|------------|
| `GET /api/admin/approvals` | GET | ADMIN | AGGREGATE — sees all algorithms |
| `GET /api/admin/approvals/{id}` | GET | ADMIN | AGGREGATE — sees any algorithm |
| `POST /api/admin/approvals/{id}/review` | POST | ADMIN | AGGREGATE — reviews any algorithm |

- [x] **Step 3: Verify ownership check in GET/PUT/DELETE**

Read `AlgorithmContributionServiceImpl.java`. Verify that `getAlgorithmById`, `updateAlgorithm`, `deleteAlgorithm` all check `algorithm.getSubmittedBy().equals(currentUser.getId())` before returning/modifying. If missing, add the check.

- [x] **Step 4: Decide field naming**

Write decision to `docs/data-isolation-audit.md`:
- Keep existing field name `submittedBy` (Long userId) — this is sufficient for workspace isolation
- No need for new `workspaceId` field — `submittedBy` IS the workspace identifier
- Rationale: each contributor's "workspace" = all algorithms where `submittedBy == their userId`

- [x] **Step 5: Commit**

```bash
git add docs/data-isolation-audit.md src/main/java/com/graphapp/controller/ src/main/java/com/graphapp/service/contribution/
git commit -m "docs: audit data isolation endpoints, confirm submittedBy as workspace identifier"
```

---

### Task 2: Sandbox Execution Engine — Shared Interface

**Files:**
- Modify: `src/main/java/com/graphapp/service/execution/CodeExecutionService.java`
- Create: `src/main/java/com/graphapp/service/execution/SandboxExecutionEngine.java`
- Create: `src/main/java/com/graphapp/service/execution/SandboxResult.java`
- Create: `src/test/java/com/graphapp/service/execution/SandboxExecutionEngineTest.java`

**Interfaces:**
- Produces: `SandboxExecutionEngine.executeInSandbox(String sourceCode, String language, String input) → SandboxResult`
- `SandboxResult`: `{String output, long executionTimeMs, boolean success, String error}`

- [x] **Step 1: Write the failing test**

Create `src/test/java/com/graphapp/service/execution/SandboxExecutionEngineTest.java`:

```java
package com.graphapp.service.execution;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SandboxExecutionEngineTest {

    @Test
    void executeInSandbox_returnsSuccessForValidCode() {
        SandboxExecutionEngine engine = new SandboxExecutionEngine();
        String javaCode = "public class Main { public static void main(String[] args) { System.out.println(\"hello\"); } }";
        SandboxResult result = engine.executeInSandbox(javaCode, "JAVA", "");
        assertTrue(result.isSuccess());
        assertEquals("hello", result.getOutput().trim());
    }

    @Test
    void executeInSandbox_returnsErrorForInvalidCode() {
        SandboxExecutionEngine engine = new SandboxExecutionEngine();
        String badCode = "public class Main { public static void main(String[] args) { int x = } }";
        SandboxResult result = engine.executeInSandbox(badCode, "JAVA", "");
        assertFalse(result.isSuccess());
        assertNotNull(result.getError());
    }

    @Test
    void executeInSandbox_returnsTimeoutForInfiniteLoop() {
        SandboxExecutionEngine engine = new SandboxExecutionEngine();
        String infiniteCode = "public class Main { public static void main(String[] args) { while(true) {} } }";
        SandboxResult result = engine.executeInSandbox(infiniteCode, "JAVA", "");
        assertFalse(result.isSuccess());
        assertTrue(result.getError().contains("timeout") || result.getExecutionTimeMs() >= 29000);
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=SandboxExecutionEngineTest`
Expected: FAIL — `SandboxExecutionEngine` class does not exist

- [x] **Step 3: Create SandboxResult DTO**

Create `src/main/java/com/graphapp/service/execution/SandboxResult.java`:

```java
package com.graphapp.service.execution;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SandboxResult {
    private String output;
    private long executionTimeMs;
    private boolean success;
    private String error;
}
```

- [x] **Step 4: Create SandboxExecutionEngine**

Create `src/main/java/com/graphapp/service/execution/SandboxExecutionEngine.java`:

```java
package com.graphapp.service.execution;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;

@Service
public class SandboxExecutionEngine {

    private static final Logger log = LoggerFactory.getLogger(SandboxExecutionEngine.class);

    @Value("${app.sandbox.timeout-seconds:30}")
    private int timeoutSeconds;

    @Value("${app.sandbox.memory-limit:256m}")
    private String memoryLimit;

    public SandboxResult executeInSandbox(String sourceCode, String language, String input) {
        long startTime = System.currentTimeMillis();
        try {
            // Write source code to temp file
            String tempDir = System.getProperty("java.io.tmpdir");
            String fileExt = getFileExtension(language);
            Path sourceFile = Paths.get(tempDir, "sandbox_" + System.nanoTime() + "." + fileExt);
            Files.writeString(sourceFile, sourceCode);

            // Build docker command
            String imageTag = "graph-sandbox-" + language.toLowerCase() + ":latest";

            // Execute
            ProcessBuilder pb = new ProcessBuilder("docker", "run", "--rm",
                "--memory=" + memoryLimit,
                "--cpus=1",
                "--network=none",
                "--pids-limit=128",
                "-v", sourceFile + ":/app/Main." + fileExt,
                imageTag);

            pb.redirectErrorStream(true);
            Process process = pb.start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            long executionTime = System.currentTimeMillis() - startTime;

            if (!finished) {
                process.destroyForcibly();
                return SandboxResult.builder()
                    .output(output.toString().trim())
                    .executionTimeMs(executionTime)
                    .success(false)
                    .error("Execution timeout after " + timeoutSeconds + " seconds")
                    .build();
            }

            int exitCode = process.exitValue();
            return SandboxResult.builder()
                .output(output.toString().trim())
                .executionTimeMs(executionTime)
                .success(exitCode == 0)
                .error(exitCode != 0 ? output.toString().trim() : null)
                .build();

        } catch (Exception e) {
            long executionTime = System.currentTimeMillis() - startTime;
            log.error("Sandbox execution failed", e);
            return SandboxResult.builder()
                .output("")
                .executionTimeMs(executionTime)
                .success(false)
                .error("Execution failed: " + e.getMessage())
                .build();
        }
    }

    private String getFileExtension(String language) {
        return switch (language.toUpperCase()) {
            case "JAVA" -> "java";
            case "CPP" -> "cpp";
            case "PYTHON" -> "py";
            default -> "java";
        };
    }
}
```

- [x] **Step 5: Run test to verify it passes**

Run: `mvn test -Dtest=SandboxExecutionEngineTest`
Expected: PASS

- [x] **Step 6: Refactor existing CodeExecutionService to use SandboxExecutionEngine**

Modify `src/main/java/com/graphapp/service/execution/CodeExecutionService.java`:
- Inject `SandboxExecutionEngine` as dependency
- Replace inline Docker execution logic with call to `sandboxExecutionEngine.executeInSandbox()`
- Keep existing public API intact (`execute(String sourceCode, String language, String input)`)

- [x] **Step 7: Run all existing tests to verify no regression**

Run: `mvn test`
Expected: All tests PASS

- [x] **Step 8: Commit**

```bash
git add src/main/java/com/graphapp/service/execution/ src/test/java/com/graphapp/service/execution/
git commit -m "feat: add shared SandboxExecutionEngine for code execution"
```

---

## Phase 2: Independent Features (can be done in parallel)

---

### Task 3: Graph Preview — Real-time + Template (Câu 2)

**Files:**
- Modify: `frontend/src/pages/GraphBuilder.jsx`
- Modify: `frontend/src/components/GraphGeneratorForm.jsx`
- Modify: `frontend/src/components/GraphCanvas.jsx`
- Modify: `frontend/src/store/graphStore.js`
- Modify: `src/main/java/com/graphapp/controller/GraphController.java`
- Modify: `src/main/java/com/graphapp/service/GraphService.java`
- Modify: `frontend/src/services/api.js`

**Interfaces:**
- Consumes: `graphStore.generatePreview(params)` → graph data (not saved to DB)
- Produces: Real-time preview on canvas, template selection UI

- [x] **Step 1: Add preview endpoint to backend**

Modify `src/main/java/com/graphapp/controller/GraphController.java`:

```java
@PostMapping("/preview")
public ResponseEntity<Graph> previewGraph(@RequestBody GraphGenerateRequest request) {
    // Generate graph without saving to DB
    Graph preview = graphService.generatePreview(request);
    return ResponseEntity.ok(preview);
}
```

- [x] **Step 2: Add generatePreview method to GraphService**

Modify `src/main/java/com/graphapp/service/GraphService.java`:

```java
public Graph generatePreview(GraphGenerateRequest request) {
    // Same logic as generateGraph but don't persist
    Graph graph = new Graph();
    graph.setName("preview");
    graph.setType(request.getType());
    graph.setModelType(request.getModelType());
    graph.setWeighted(request.isWeighted());
    // ... generate vertices and edges
    return graph;
}
```

- [x] **Step 3: Add preview API to frontend**

Modify `frontend/src/services/api.js`:

```javascript
export const graphAPI = {
  // ... existing methods
  preview: (data) => api.post('/user/graphs/preview', data),
};
```

- [x] **Step 4: Add template selector to GraphGeneratorForm**

Modify `frontend/src/components/GraphGeneratorForm.jsx`:
- Add template cards at top: Random, Complete, Grid, Tree, Barabasi-Albert, Watts-Strogatz, Bipartite
- Each card shows small preview icon + label
- Selecting a template pre-fills form values
- Keep existing sliders below template selector

- [x] **Step 5: Implement debounced real-time preview**

Modify `frontend/src/pages/GraphBuilder.jsx`:

```javascript
// Add debounced preview
const debouncedPreview = useCallback(
  debounce(async (params) => {
    try {
      const preview = await graphAPI.preview(params);
      setPreviewGraph(preview);
    } catch (err) {
      console.error('Preview failed:', err);
    }
  }, 300),
  []
);

// Watch form changes and trigger preview
useEffect(() => {
  if (formData.vertexCount > 0) {
    debouncedPreview(formData);
  }
}, [formData]);
```

- [x] **Step 6: Render preview in GraphCanvas**

Modify `frontend/src/components/GraphCanvas.jsx`:
- Accept `previewData` prop
- When `previewData` is present, render it instead of saved graph
- Add visual indicator "Preview" badge overlay

- [x] **Step 7: Test real-time preview flow**

- [x] **Step 8: Commit**

```bash
git add src/main/java/com/graphapp/controller/GraphController.java src/main/java/com/graphapp/service/GraphService.java frontend/src/
git commit -m "feat: add graph preview with real-time rendering and template selection"
```

---

### Task 4: Profile Page (Câu 5)

**Files:**
- Create: `frontend/src/pages/ProfilePage.jsx`
- Modify: `frontend/src/App.jsx` (add route)
- Modify: `frontend/src/components/Header.jsx` (add profile link)
- Modify: `src/main/java/com/graphapp/controller/AuthController.java` (add update profile endpoint)
- Create: `src/main/java/com/graphapp/dto/UpdateProfileRequest.java`
- Modify: `src/main/java/com/graphapp/service/UserService.java` (add updateProfile method)
- Modify: `frontend/src/services/api.js` (add profile API)

**Interfaces:**
- Consumes: `authStore.user` for current user data
- Produces: `/user/profile` route, profile update endpoint

- [x] **Step 1: Add update profile endpoint**

Modify `src/main/java/com/graphapp/controller/AuthController.java`:

```java
@PutMapping("/profile")
public ResponseEntity<User> updateProfile(@RequestBody UpdateProfileRequest request, @AuthenticationPrincipal UserDetails userDetails) {
    User user = userService.updateProfile(userDetails.getId(), request);
    return ResponseEntity.ok(user);
}
```

- [x] **Step 2: Create UpdateProfileRequest DTO**

Create `src/main/java/com/graphapp/dto/UpdateProfileRequest.java`:

```java
package com.graphapp.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {
    private String displayName;
}
```

- [x] **Step 3: Add updateProfile to UserService**

Modify `src/main/java/com/graphapp/service/UserService.java`:

```java
public User updateProfile(Long userId, UpdateProfileRequest request) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new RuntimeException("User not found"));
    user.setDisplayName(request.getDisplayName());
    return userRepository.save(user);
}
```

- [x] **Step 4: Add profile API to frontend**

Modify `frontend/src/services/api.js`:

```javascript
export const profileAPI = {
  update: (data) => api.put('/auth/profile', data),
};
```

- [x] **Step 5: Create ProfilePage.jsx**

Create `frontend/src/pages/ProfilePage.jsx`:

```jsx
import { useState } from 'react';
import { useAuthStore } from '../store/authStore';
import { profileAPI } from '../services/api';
import { useNavigate } from 'react-router-dom';

export default function ProfilePage() {
  const { user, updateUser } = useAuthStore();
  const navigate = useNavigate();
  const [displayName, setDisplayName] = useState(user?.displayName || '');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');

  const handleSave = async () => {
    setSaving(true);
    try {
      const updated = await profileAPI.update({ displayName });
      updateUser(updated);
      setMessage('Profile updated successfully');
    } catch (err) {
      setMessage('Failed to update profile');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="max-w-2xl mx-auto p-6">
      <h1 className="text-2xl font-bold mb-6">Profile</h1>
      
      <div className="space-y-4">
        <div>
          <label className="block text-sm font-medium text-gray-700">Display Name</label>
          <input
            type="text"
            value={displayName}
            onChange={(e) => setDisplayName(e.target.value)}
            className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm p-2"
          />
        </div>
        
        <div>
          <label className="block text-sm font-medium text-gray-700">Email</label>
          <p className="mt-1 text-gray-500">{user?.email}</p>
        </div>
        
        <div>
          <label className="block text-sm font-medium text-gray-700">Role</label>
          <span className="mt-1 inline-block px-2 py-1 bg-blue-100 text-blue-800 rounded">
            {user?.role}
          </span>
        </div>
        
        <div>
          <label className="block text-sm font-medium text-gray-700">Status</label>
          <span className="mt-1 inline-block px-2 py-1 bg-green-100 text-green-800 rounded">
            {user?.status}
          </span>
        </div>
        
        {user?.role === 'USER' && (
          <button
            onClick={() => navigate('/user/change-role')}
            className="bg-green-500 text-white px-4 py-2 rounded hover:bg-green-600"
          >
            Become Contributor
          </button>
        )}
        
        {user?.role === 'CONTRIBUTOR' && (
          <button
            onClick={() => navigate('/contributor/algorithms')}
            className="bg-blue-500 text-white px-4 py-2 rounded hover:bg-blue-600"
          >
            My Submitted Algorithms
          </button>
        )}
        
        <button
          onClick={handleSave}
          disabled={saving}
          className="bg-blue-500 text-white px-4 py-2 rounded hover:bg-blue-600 disabled:opacity-50"
        >
          {saving ? 'Saving...' : 'Save Changes'}
        </button>
        
        {message && (
          <p className={`text-sm ${message.includes('success') ? 'text-green-600' : 'text-red-600'}`}>
            {message}
          </p>
        )}
      </div>
    </div>
  );
}
```

- [x] **Step 6: Add route to App.jsx**

Modify `frontend/src/App.jsx`:

```jsx
import ProfilePage from './pages/ProfilePage';

// In routes section:
<Route path="/user/profile" element={<ProtectedRoute requiredRole="USER"><ProfilePage /></ProtectedRoute>} />
```

- [x] **Step 7: Add profile link to Header**

Modify `frontend/src/components/Header.jsx`:
- Add "Profile" link in user dropdown menu

- [x] **Step 8: Commit**

```bash
git add frontend/src/pages/ProfilePage.jsx frontend/src/App.jsx frontend/src/components/Header.jsx src/main/java/com/graphapp/controller/AuthController.java src/main/java/com/graphapp/dto/UpdateProfileRequest.java src/main/java/com/graphapp/service/UserService.java
git commit -m "feat: add profile page with display name editing"
```

---

### Task 5: UI Visualization Polish (Câu 7)

**Files:**
- Modify: `frontend/src/components/GraphCanvas.jsx`
- Modify: `frontend/src/components/PlaybackControlPanel.jsx`
- Modify: `frontend/src/pages/GraphViewer.jsx`

**Interfaces:**
- Consumes: Cytoscape.js instance, algorithm execution results
- Produces: Tooltips, animated path traversal, auto-layout, zoom-to-fit

- [x] **Step 1: Add tooltip for nodes**

Modify `frontend/src/components/GraphCanvas.jsx`:

```javascript
// After Cytoscape init, add tooltip on mouseover
cy.on('mouseover', 'node', (evt) => {
  const node = evt.target;
  const tooltip = document.createElement('div');
  tooltip.className = 'graph-tooltip';
  tooltip.innerHTML = `
    <strong>${node.data('label')}</strong><br/>
    Degree: ${node.degree()}
  `;
  document.body.appendChild(tooltip);
  
  // Position tooltip near mouse
  tooltip.style.left = evt.originalEvent.pageX + 10 + 'px';
  tooltip.style.top = evt.originalEvent.pageY + 10 + 'px';
  
  node.data('tooltip', tooltip);
});

cy.on('mouseout', 'node', (evt) => {
  const node = evt.target;
  const tooltip = node.data('tooltip');
  if (tooltip) {
    tooltip.remove();
    node.removeData('tooltip');
  }
});
```

- [x] **Step 2: Add tooltip for edges**

```javascript
cy.on('mouseover', 'edge', (evt) => {
  const edge = evt.target;
  const tooltip = document.createElement('div');
  tooltip.className = 'graph-tooltip';
  tooltip.innerHTML = `
    <strong>Edge</strong><br/>
    Weight: ${edge.data('weight')}
  `;
  document.body.appendChild(tooltip);
  
  tooltip.style.left = evt.originalEvent.pageX + 10 + 'px';
  tooltip.style.top = evt.originalEvent.pageY + 10 + 'px';
  
  edge.data('tooltip', tooltip);
});

cy.on('mouseout', 'edge', (evt) => {
  const edge = evt.target;
  const tooltip = edge.data('tooltip');
  if (tooltip) {
    tooltip.remove();
    edge.removeData('tooltip');
  }
});
```

- [x] **Step 3: Add zoom-to-fit after algorithm execution**

Modify `frontend/src/components/GraphCanvas.jsx`:

```javascript
// Add method to fit graph
const fitGraph = useCallback(() => {
  if (cyRef.current) {
    cyRef.current.fit(undefined, 50); // 50px padding
  }
}, []);

// Export fitGraph
return { fitGraph, /* ... other exports */ };
```

Modify `frontend/src/pages/GraphViewer.jsx`:

```javascript
// After algorithm execution completes
useEffect(() => {
  if (algorithmResult) {
    fitGraph(); // Auto zoom to fit results
  }
}, [algorithmResult]);
```

- [x] **Step 4: Add auto-select layout based on graph type**

Modify `frontend/src/components/GraphCanvas.jsx`:

```javascript
const getDefaultLayout = (graphType) => {
  switch (graphType) {
    case 'TREE': return 'breadthfirst';
    case 'GRID': return 'grid';
    case 'COMPLETE': return 'circle';
    case 'RANDOM': return 'cose';
    default: return 'cose';
  }
};

// Use in layout initialization
const layout = graphType ? getDefaultLayout(graphType) : 'cose';
```

- [x] **Step 5: Add animated path traversal**

Modify `frontend/src/components/GraphCanvas.jsx`:

```javascript
const animatePath = useCallback((path, speed = 1) => {
  if (!cyRef.current || !path || path.length === 0) return;
  
  const cy = cyRef.current;
  let step = 0;
  
  const animate = () => {
    if (step >= path.length) return;
    
    const nodeId = path[step];
    const node = cy.getElementById(nodeId);
    
    // Highlight current node
    node.animate({
      style: { 'background-color': '#ff6b6b' }
    }, { duration: 200 / speed });
    
    // Move to next step
    setTimeout(() => {
      step++;
      animate();
    }, 500 / speed);
  };
  
  animate();
}, []);
```

- [x] **Step 6: Integrate with PlaybackControlPanel**

Modify `frontend/src/components/PlaybackControlPanel.jsx`:
- Call `animatePath` when play button is pressed
- Sync animation speed with speed control

- [x] **Step 7: Test all UI improvements**

- [x] **Step 8: Commit**

```bash
git add frontend/src/components/GraphCanvas.jsx frontend/src/components/PlaybackControlPanel.jsx frontend/src/pages/GraphViewer.jsx
git commit -m "feat: add tooltips, zoom-to-fit, auto-layout, and animated path traversal"
```

---

### Task 6: Change Role Form + Upload CV (Câu 4)

**Files:**
- Create: `frontend/src/pages/ChangeRolePage.jsx`
- Create: `src/main/java/com/graphapp/controller/UploadController.java`
- Modify: `src/main/java/com/graphapp/model/RoleUpgradeRequest.java` (add cvFilePath, reviewNote)
- Modify: `frontend/src/App.jsx` (add route)
- Modify: `frontend/src/services/api.js` (add upload API)
- Modify: `frontend/src/pages/ProfilePage.jsx` (add link)

**Interfaces:**
- Consumes: `authStore.user` for current user
- Produces: `/user/change-role` route, CV upload endpoint, role upgrade request with CV

- [x] **Step 1: Add fields to RoleUpgradeRequest entity**

Modify `src/main/java/com/graphapp/model/RoleUpgradeRequest.java`:

```java
@Column(name = "cv_file_path")
private String cvFilePath;

@Column(name = "review_note", columnDefinition = "TEXT")
private String reviewNote;
```

- [x] **Step 2: Create upload endpoint**

Create `src/main/java/com/graphapp/controller/UploadController.java`:

```java
package com.graphapp.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/user")
public class UploadController {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final String UPLOAD_DIR = "uploads/cv/";

    @PostMapping("/upload-cv")
    public ResponseEntity<String> uploadCV(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails userDetails) throws IOException {
        
        // Validate file size
        if (file.isEmpty() || file.getSize() > MAX_FILE_SIZE) {
            return ResponseEntity.badRequest().body("File must be non-empty and less than 5MB");
        }
        
        // Validate MIME type
        String contentType = file.getContentType();
        if (!"application/pdf".equals(contentType)) {
            return ResponseEntity.badRequest().body("Only PDF files are allowed");
        }
        
        // Generate UUID filename to prevent path traversal
        String filename = UUID.randomUUID() + ".pdf";
        Path uploadPath = Path.of(UPLOAD_DIR);
        Files.createDirectories(uploadPath);
        Path filePath = uploadPath.resolve(filename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        
        return ResponseEntity.ok(filename);
    }
}
```

- [x] **Step 3: Create ChangeRolePage.jsx**

Create `frontend/src/pages/ChangeRolePage.jsx`:

```jsx
import { useState } from 'react';
import { useAuthStore } from '../store/authStore';
import { userAPI } from '../services/api';

export default function ChangeRolePage() {
  const { user } = useAuthStore();
  const [reason, setReason] = useState('');
  const [cvFile, setCvFile] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    
    try {
      // Upload CV first
      let cvFilename = null;
      if (cvFile) {
        const formData = new FormData();
        formData.append('file', cvFile);
        const uploadRes = await fetch('/api/user/upload-cv', {
          method: 'POST',
          body: formData,
          headers: { Authorization: `Bearer ${localStorage.getItem('token')}` }
        });
        if (!uploadRes.ok) throw new Error('CV upload failed');
        cvFilename = await uploadRes.text();
      }
      
      // Submit role upgrade request
      await userAPI.requestUpgrade({
        requestedRole: 'CONTRIBUTOR',
        reason,
        cvFilePath: cvFilename
      });
      
      setMessage('Request submitted successfully! Waiting for admin review.');
    } catch (err) {
      setMessage('Failed to submit request. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-2xl mx-auto p-6">
      <h1 className="text-2xl font-bold mb-6">Become a Contributor</h1>
      
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block text-sm font-medium text-gray-700">Your Name</label>
          <p className="mt-1 text-gray-600">{user?.displayName}</p>
        </div>
        
        <div>
          <label className="block text-sm font-medium text-gray-700">Email</label>
          <p className="mt-1 text-gray-600">{user?.email}</p>
        </div>
        
        <div>
          <label className="block text-sm font-medium text-gray-700">
            Why do you want to become a Contributor?
          </label>
          <textarea
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            placeholder="Describe your experience with graph theory/algorithms and why you want to contribute..."
            rows={4}
            required
            className="mt-1 block w-full border border-gray-300 rounded-md shadow-sm p-2"
          />
        </div>
        
        <div>
          <label className="block text-sm font-medium text-gray-700">
            CV (PDF, max 5MB)
          </label>
          <input
            type="file"
            accept=".pdf"
            onChange={(e) => setCvFile(e.target.files[0])}
            className="mt-1 block w-full text-gray-500"
          />
          {cvFile && (
            <p className="text-sm text-gray-500 mt-1">{cvFile.name}</p>
          )}
        </div>
        
        <button
          type="submit"
          disabled={submitting}
          className="bg-blue-500 text-white px-4 py-2 rounded hover:bg-blue-600 disabled:opacity-50"
        >
          {submitting ? 'Submitting...' : 'Send Request to Admin'}
        </button>
        
        {message && (
          <p className={`text-sm ${message.includes('success') ? 'text-green-600' : 'text-red-600'}`}>
            {message}
          </p>
        )}
      </form>
    </div>
  );
}
```

- [x] **Step 4: Add route to App.jsx**

Modify `frontend/src/App.jsx`:

```jsx
import ChangeRolePage from './pages/ChangeRolePage';

// In routes section:
<Route path="/user/change-role" element={<ProtectedRoute requiredRole="USER"><ChangeRolePage /></ProtectedRoute>} />
```

- [x] **Step 5: Add link in ProfilePage**

Modify `frontend/src/pages/ProfilePage.jsx`:
- Add "Become Contributor" button that navigates to `/user/change-role`
- Only show when `user?.role === 'USER'`

- [x] **Step 6: Commit**

```bash
git add frontend/src/pages/ChangeRolePage.jsx frontend/src/pages/ProfilePage.jsx frontend/src/App.jsx src/main/java/com/graphapp/controller/UploadController.java src/main/java/com/graphapp/model/RoleUpgradeRequest.java
git commit -m "feat: add change role form with CV upload"
```

---

## Phase 3: Depends on Phase 1

---

### Task 7: Algorithm Review Detail (Câu 3)

**Files:**
- Modify: `frontend/src/pages/AlgorithmReviewDetail.jsx`
- Modify: `src/main/java/com/graphapp/controller/AdminDashboardController.java`
- Modify: `src/main/java/com/graphapp/service/AdminDashboardServiceImpl.java`
- Create: `src/main/java/com/graphapp/dto/TestCaseResult.java`

**Interfaces:**
- Consumes: `SandboxExecutionEngine.executeInSandbox()` for test execution
- Produces: Full algorithm detail view with test results

- [x] **Step 1: Add test execution endpoint**

Modify `src/main/java/com/graphapp/controller/AdminDashboardController.java`:

```java
@PostMapping("/approvals/{id}/run-tests")
public ResponseEntity<List<TestCaseResult>> runTests(@PathVariable Long id) {
    List<TestCaseResult> results = adminDashboardService.runAlgorithmTests(id);
    return ResponseEntity.ok(results);
}
```

- [x] **Step 2: Implement runAlgorithmTests**

Modify `src/main/java/com/graphapp/service/AdminDashboardServiceImpl.java`:

```java
public List<TestCaseResult> runAlgorithmTests(Long algorithmId) {
    AlgorithmDefinition algo = algorithmRepository.findById(algorithmId)
        .orElseThrow(() -> new RuntimeException("Algorithm not found"));
    
    List<TestCaseResult> results = new ArrayList<>();
    for (TestCase testCase : algo.getTestCases()) {
        SandboxResult result = sandboxExecutionEngine.executeInSandbox(
            algo.getSourceCode(), 
            algo.getLanguage().name(), 
            testCase.getInput()
        );
        results.add(new TestCaseResult(
            testCase.getInput(),
            testCase.getExpectedOutput(),
            result.getOutput(),
            result.isSuccess(),
            result.getExecutionTimeMs()
        ));
    }
    return results;
}
```

- [x] **Step 3: Create TestCaseResult DTO**

Create `src/main/java/com/graphapp/dto/TestCaseResult.java`:

```java
package com.graphapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TestCaseResult {
    private String input;
    private String expectedOutput;
    private String actualOutput;
    private boolean passed;
    private long executionTimeMs;
}
```

- [x] **Step 4: Enhance AlgorithmReviewDetail.jsx**

Modify `frontend/src/pages/AlgorithmReviewDetail.jsx`:
- Display all contributor-filled fields: name, description, category, source code, test cases, processing logic
- Add "Run Tests" button that calls `/api/admin/approvals/{id}/run-tests`
- Show test results table: input, expected, actual, passed, execution time

- [x] **Step 5: Test admin review flow**

- [x] **Step 6: Commit**

```bash
git add frontend/src/pages/AlgorithmReviewDetail.jsx src/main/java/com/graphapp/controller/AdminDashboardController.java src/main/java/com/graphapp/service/AdminDashboardServiceImpl.java src/main/java/com/graphapp/dto/TestCaseResult.java
git commit -m "feat: enhance algorithm review with full details and test execution"
```

---

### Task 8: Run Algorithm + Playback (Câu 6)

**Files:**
- Modify: `frontend/src/components/AlgorithmPanel.jsx`
- Modify: `frontend/src/store/graphStore.js`
- Modify: `frontend/src/pages/GraphViewer.jsx`
- Modify: `src/main/java/com/graphapp/controller/AlgorithmController.java`
- Create: `src/main/java/com/graphapp/config/AlgorithmDataSeeder.java`
- Create: `frontend/src/components/ComplexityBadge.jsx`
- Modify: `frontend/src/services/api.js`

**Interfaces:**
- Consumes: `SandboxExecutionEngine.executeInSandbox()` for contributed algorithms
- Produces: Dynamic algorithm list from DB, playback for built-in, final result for contributed

- [x] **Step 1: Seed built-in algorithms into database**

Create `src/main/java/com/graphapp/config/AlgorithmDataSeeder.java`:

```java
package com.graphapp.config;

import com.graphapp.model.*;
import com.graphapp.repository.AlgorithmDefinitionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AlgorithmDataSeeder implements CommandLineRunner {

    private final AlgorithmDefinitionRepository repository;

    public AlgorithmDataSeeder(AlgorithmDefinitionRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() == 0) {
            seedAlgorithms();
        }
    }

    private void seedAlgorithms() {
        List<AlgorithmDefinition> algorithms = List.of(
            createAlgorithm("Dijkstra", "Shortest Path", "JAVA", "O((V+E)logV)", "O(V+E)",
                "Finds shortest path from source to all vertices using priority queue"),
            createAlgorithm("Bellman-Ford", "Shortest Path", "JAVA", "O(VE)", "O(V)",
                "Finds shortest path, handles negative weights"),
            createAlgorithm("A*", "Shortest Path", "JAVA", "O(E)", "O(V)",
                "Uses heuristic for faster shortest path finding"),
            createAlgorithm("Kruskal", "MST", "JAVA", "O(E log E)", "O(V+E)",
                "Finds minimum spanning tree using union-find"),
            createAlgorithm("Prim", "MST", "JAVA", "O(E log V)", "O(V+E)",
                "Finds minimum spanning tree using priority queue"),
            createAlgorithm("BFS", "Traversal", "JAVA", "O(V+E)", "O(V)",
                "Breadth-first search traversal"),
            createAlgorithm("DFS", "Traversal", "JAVA", "O(V+E)", "O(V)",
                "Depth-first search traversal"),
            createAlgorithm("PageRank", "Centrality", "JAVA", "O(kE)", "O(V)",
                "Iterative algorithm to rank node importance"),
            createAlgorithm("Max Clique", "Clique", "JAVA", "O(3^(V/3))", "O(V^2)",
                "Finds largest complete subgraph"),
            createAlgorithm("Graph Coloring", "Coloring", "JAVA", "O(V^2)", "O(V)",
                "Greedy graph coloring algorithm"),
            createAlgorithm("Louvain Community", "Community", "JAVA", "O(V log V)", "O(V+E)",
                "Community detection using modularity optimization")
        );
        repository.saveAll(algorithms);
    }

    private AlgorithmDefinition createAlgorithm(String name, String category, String language,
            String timeComplexity, String spaceComplexity, String description) {
        return AlgorithmDefinition.builder()
            .name(name)
            .category(category)
            .language(Language.valueOf(language))
            .timeComplexity(timeComplexity)
            .spaceComplexity(spaceComplexity)
            .description(description)
            .source(AlgorithmSource.BUILTIN)
            .status(ApprovalStatus.APPROVED)
            .build();
    }
}
```

- [x] **Step 2: Modify AlgorithmController to load from DB**

Modify `src/main/java/com/graphapp/controller/AlgorithmController.java`:

```java
@GetMapping("/available")
public ResponseEntity<List<AlgorithmDefinition>> getAvailableAlgorithms() {
    List<AlgorithmDefinition> algorithms = algorithmRepository.findByStatus(ApprovalStatus.APPROVED);
    return ResponseEntity.ok(algorithms);
}
```

- [x] **Step 3: Add API call to frontend**

Modify `frontend/src/services/api.js`:

```javascript
export const algorithmAPI = {
  // ... existing methods
  getAvailable: () => api.get('/user/algorithms/available'),
};
```

- [x] **Step 4: Modify AlgorithmPanel to load from DB**

Modify `frontend/src/components/AlgorithmPanel.jsx`:
- Replace hardcoded algorithm list with dynamic fetch from `/api/user/algorithms/available`
- Group by category (Shortest Path, MST, Traversal, etc.)
- Show time/space complexity with color-coded badges

- [x] **Step 5: Add complexity badge component**

Create `frontend/src/components/ComplexityBadge.jsx`:

```jsx
export default function ComplexityBadge({ complexity, type = 'time' }) {
  const getColor = (c) => {
    if (c.includes('O(1)') || c.includes('O(log')) return 'bg-green-100 text-green-800';
    if (c.includes('O(n)') && !c.includes('O(n^') && !c.includes('O(n²)')) return 'bg-green-100 text-green-800';
    if (c.includes('O(n log') || c.includes('O(E log')) return 'bg-yellow-100 text-yellow-800';
    if (c.includes('O(n²)') || c.includes('O(VE)')) return 'bg-orange-100 text-orange-800';
    return 'bg-red-100 text-red-800';
  };

  return (
    <span className={`inline-block px-2 py-1 text-xs rounded ${getColor(complexity)}`}>
      {type === 'time' ? 'Time' : 'Space'}: {complexity}
    </span>
  );
}
```

- [x] **Step 6: Handle contributed algorithm execution**

Modify `frontend/src/store/graphStore.js`:
- For built-in algorithms: use existing execution flow with step data
- For contributed algorithms: call `POST /api/user/algorithms/execute` with source code and graph data

- [x] **Step 7: Implement playback only for built-in**

Modify `frontend/src/pages/GraphViewer.jsx`:
- Check algorithm source: if BUILTIN → enable playback controls
- If CONTRIBUTED → disable playback, show only final result

- [x] **Step 8: Test run algorithm flow**

- [x] **Step 9: Commit**

```bash
git add src/main/java/com/graphapp/config/AlgorithmDataSeeder.java src/main/java/com/graphapp/controller/AlgorithmController.java frontend/src/components/AlgorithmPanel.jsx frontend/src/components/ComplexityBadge.jsx frontend/src/store/graphStore.js frontend/src/pages/GraphViewer.jsx frontend/src/services/api.js
git commit -m "feat: dynamic algorithm list from DB with complexity badges and playback"
```

---

## Summary

| Phase | Task | Feature | Depends On |
|-------|------|---------|------------|
| 1 | Task 1 | Data Isolation Audit | None |
| 1 | Task 2 | Sandbox Execution Engine | None |
| 2 | Task 3 | Graph Preview | None |
| 2 | Task 4 | Profile Page | None |
| 2 | Task 5 | UI Visualization Polish | None |
| 2 | Task 6 | Change Role + CV Upload | None |
| 3 | Task 7 | Algorithm Review Detail | Task 2 |
| 3 | Task 8 | Run Algorithm + Playback | Task 2 |

**Total: 8 tasks across 3 phases**
