# ROOT CAUSE — omp falls back to native tools instead of the connected MCP servers

**Date:** 2026-08-30
**Investigator:** BoredTermite (dispatched subagent, read-only audit)
**Scope:** `C:/Users/Hieu/.omp/` config tree · omp CLI (v18.0.11) · `D:/graphappbackup/graphapp/AGENTS.md` + `CLAUDE.md` · harness (Orca) exposure mechanism

---

## TL;DR

Nothing in the omp 18.0.11 configuration surface can disable the native `read`/`write`/`edit`/`glob`/`grep` tools or prioritize MCP tools over them:

- `~/.omp/agent/config.yml` has **no `mcp:` block and no tool-disable key** (verified full-file read).
- The entire `~/.omp/` tree contains **no `mcp` / `tools:` / `disabledTools` / `nativeTools` / `toolPriority` config** (verified by enumeration + grep of every config file).
- The omp CLI has **no `mcp` subcommand**; its only tool levers (`--no-tools`, `--tools=`) operate on **built-in tools only**, and the config schema exposes per-tool enable keys only for `glob`, `grep`, `bash` — **not** for `read`/`write`/`edit`.
- The three MCP servers (Serena, CodeGraph, GitNexus) are mounted by the **harness (Orca)** as `xd://mcp__*` device routes injected into the system prompt — presented **in parallel with** the native Tool Inventory, with **no priority ordering**. Nothing forces the model to pick the MCP routes.
- The repo's "MCP-first" rule is **advisory prose in AGENTS.md**, which itself documents that omp does not disable native tools ("không có key `tools` disable").

**Root cause:** MCP-first is a *prompt-level convention*, not an *enforced mechanism*. The harness mounts both tool sets with equal visibility and no routing policy, omp offers no config/CLI key to disable native file tools or prioritize MCP, so the agent self-selects — and when it judges native tools cheaper/simpler, it bypasses MCP. Nothing in the environment stops it.

---

## Evidence

### E1. `C:/Users/Hieu/.omp/agent/config.yml` — no `mcp:` block, no tool-disable key (CONFIRMED)

Full file read (49 lines). Complete key set: `providers.webSearchOrder` (23 providers), `modelRoles` (default/smol/slow/vision/plan/designer/commit/tiny/advisor/task), `symbolPreset: nerd`, `composer.shape: box`, `theme.dark: dark-solarized`, `setupVersion: 2`, `colorBlindMode: true`, `defaultThinkingLevel: auto`, `lsp.formatOnWrite: false`, `memory.backend: "off"`, `hideThinkingBlock: false`.

**No `mcp:` block, no `tools:` block, no disable/priority key anywhere in the file.**

### E2. `C:/Users/Hieu/.omp/` tree — no MCP/tool-priority config anywhere (CONFIRMED)

Enumeration: `Get-ChildItem C:\Users\Hieu\.omp -Recurse -File` filtered to `.yml/.yaml/.json/.toml/.md` → only:
- `gpu_cache.json`, `marketplaces.json`, `agent/config.yml`, `agent/cache/composer/*/welcome.json`
- `agent/sessions/.../*.md` (subagent report artifacts)
- `logs/.omp.*-audit.json` (audit logs)
- `plugins/` (ponytail + superpowers plugin caches)
- `run/daemons/*` (headless-browser profile, session scope/clients)

No `settings.json`, no `models.yml` (AGENTS.md mentions it as "nếu có" — it does not exist), no `.mcp.json`.

Grep across all omp config-ish files (`config.yml`, `gpu_cache.json`, `marketplaces.json`, `plugins/installed_plugins.json`, `plugins/omp-plugins.lock.json`, `plugins/package.json`, both `logs/.omp.*-audit.json`, `run/daemons/*/scope.json`) for `mcp|disabledTools|nativeTools|toolPriority|disable.*tool|tools\.enabled` → **"No matches found"**.

### E3. omp CLI — no `mcp` command; tool levers are built-in-only (CONFIRMED)

- Binary: `C:\Users\Hieu\.bun\bin\omp.exe`, `omp --version` → `omp/18.0.11`. (Note: AGENTS.md cites 18.0.10; installed binary is one minor version newer.)
- `omp --help` COMMANDS list has **no `mcp` subcommand**. `omp mcp --help` falls through to the root `omp launch` help (exit 0) — there is no mcp command.
- Tool flags: `--no-tools` "Disable all built-in tools"; `--tools=<value>` "Comma-separated list of tools to enable (default: all)". The documented "Available Tools (default-enabled unless noted)" list contains **only built-in tools**: read, bash, edit, write, grep, glob, lsp, python, notebook, inspect_image, browser, computer, task, todo, web_search, ask. **MCP tools are not in that list.** No flag disables native tools selectively, and no flag sets MCP priority.
- `omp config list` (full settings schema dump) — the **only** mcp-related keys: `mcp.enableProjectConfig = true`, `mcp.renderMarkdownResults = true`, `mcp.notifications = false`, `mcp.notificationDebounceMs = 500`. **No `mcp.servers`, no `disabledTools`, no `nativeTools`, no `toolPriority`.**
- Tool-enable keys that DO exist: `glob.enabled`, `grep.enabled`, `bash.enabled`. **There is no `read.enabled`, `edit.enabled`, or `write.enabled`** — the three most-used native file tools cannot be switched off via config.
- `tools.approvalMode = yolo` — approval gating only, not tool selection. `tools.xdev = true` (xd device system enabled), `tools.xdevInlineDevices = []`.
- `omp config path` → `C:\Users\Hieu\.omp\agent` (config root confirmed).
- `omp models --help` → model listing only; no tool/MCP flags.

### E4. Repo docs — MCP-first is mandatory-by-convention only (CONFIRMED)

`D:/graphappbackup/graphapp/AGENTS.md`:
- Header: `## MCP-FIRST — áp dụng cho MỌI task (không chỉ task sửa code)` with steps 1–5: call `mcp__serena_initial_instructions`; use `mcp__codegraph_explore` ("thay vì `read`/`grep` nguyên file"); call `mcp__gitnexus_impact({target, direction:"upstream"})` and stop on HIGH/CRITICAL; use native `read`/`grep` only for files outside the two tools' scope (`.md`, config, log, binary, or <5 files with known paths); call `mcp__gitnexus_detect_changes()` before commit.
- `## Bắt buộc gọi đủ cả 3 MCP server cho mọi task` — "Ba MCP server đã kết nối trong phiên này: **Serena**, **CodeGraph**, **GitNexus**" (connected *in this session*); rule 4: "sửa file bằng tool Serena (`find_symbol`, `replace_symbol_body`, `insert_after_symbol`...), không dùng `read/write/edit` gốc của OpenCode".
- **The admission (key quote):** "**Lưu ý thực tế:** omp 18.0.10 không tắt native tool `read`/`write`/`edit`/`glob`/`grep` qua config (không có key `tools` disable) — chúng vẫn bật. Quy tắc MCP-first ở đầu file là quy trình BẮT BUỘC: agent không được lờ đi để xài native tool." → omp does NOT disable native read/write/edit/glob/grep via config (no `tools` disable key); they stay enabled; the MCP-first rule is a mandatory *workflow* (prompt-level), not enforcement.
- Also documents that Serena's `execute_shell_command` was removed via `excluded_tools` in `.serena/project.yml` and that all shell commands must use native `bash` — i.e., even the repo's own convention keeps native `bash` mandatory.

`D:/graphappbackup/graphapp/CLAUDE.md`: behavioral guidelines only; §0 requires reading `AGENTS.md`; contains the auto-generated GitNexus block (MUST run `impact`/`detect_changes`) — convention, no config. No claim that any tool is disabled.

`D:/graphappbackup/graphapp/.serena/project.yml`: `excluded_tools: ["execute_shell_command"]`, `read_only: false` — Serena-side config only removes its own shell tool; everything else remains available. Nothing forces Serena usage.

### E5. Exposure mechanism — harness mounts MCP as `xd://` device routes (CONFIRMED)

- `read xd://` → "xd:// 47 mounted tool devices", all `mcp__*`: `mcp__codegraph_explore` (CodeGraph, 1), `mcp__gitnexus_*` (GitNexus, 16), `mcp__serena_*` (Serena, 30).
- The session system prompt injects: `## MCP Tool Routes — Execute each mounted tool: write JSON arguments to its path` (enumerating every `xd://mcp__*` route) and `## MCP Server Instructions — The following instructions are provided by connected MCP servers.`
- The Tool Inventory separately lists native tools: Read, Grep, Glob, Bash, Write, Web Search, Hub, Yield.
- **Both tool sets are presented in parallel, with no priority ordering; the model self-selects which to call.** The `xd://` device system is omp's `tools.xdev` mechanism; the MCP devices themselves are mounted by the harness, not by omp config.
- MCP server registration lives **outside** omp config: the project has **no `.mcp.json`** (glob: "Skipped missing paths: ... .mcp.json"); `~/.omp/` contains no MCP server config (E2); Orca harness files (`orca-devices.json`, `profiles/local-default/orca-data.json`, `Local State`, `Preferences`) contain **no MCP server registrations** (the single "MCP" substring found in `orca-data.json` is part of the string "omp MCP bypass root cause" inside a captured prompt). Exact registration store: **[UNCONFIRMED] — harness-managed, outside omp config.**

---

## Root cause

**The agent falls back to native tools because no mechanism — in omp 18.0.11's config schema, its CLI, the `~/.omp/` tree, or the project — disables the native file tools or prioritizes MCP tools.**

1. omp exposes native tools (Tool Inventory) and MCP tools (`xd://mcp__*` routes in the system prompt) as **two equally-available, unordered tool sets**.
2. omp's config schema has no way to turn off `read`/`write`/`edit` (only `glob.enabled`/`grep.enabled`/`bash.enabled` exist) and no `toolPriority`/`disabledTools`/`nativeTools` key; the CLI's `--tools=`/`--no-tools` are all-or-nothing over built-ins only.
3. The repo's MCP-first rule is advisory AGENTS.md prose whose own "Lưu ý thực tế" documents that omp has no `tools`-disable key — so the rule is enforceable only by model compliance.
4. A model that judges native tool shapes cheaper/simpler (or that treats repo prose as non-binding) bypasses MCP whenever it deems it unnecessary; the harness provides no backstop (no routing policy, no interception, no priority).

---

## What would be needed to force MCP-first

1. **Config key — [UNCONFIRMED: does not exist in omp 18.0.11]** omp would need per-tool disable/priority keys covering `read`/`write`/`edit` (currently only `glob.enabled`, `grep.enabled`, `bash.enabled` exist in the schema), or a `toolPriority` / `preferredTools` / MCP-priority mode. Verified absent from `omp config list`. This requires an omp feature/upstream change.
2. **CLI flags — partially confirmed, insufficient** `--no-tools` / `--tools=<list>` disable built-in tools wholesale. Whether MCP `xd://` devices survive `--no-tools` is [UNCONFIRMED]. If they do, a session launched with `--tools=` restricted to MCP-relevant names could remove native read/grep/glob/write/edit — but it also removes other built-ins (bash, web_search, task) and is per-session; whether `--tools` is expressible in a persistent `config.yml` overlay via `--config=` is [UNCONFIRMED].
3. **Prompt change — the only lever that exists today** Strengthen AGENTS.md (already attempted) or, more binding, have the harness inject a system-level directive ("all reads/edits on indexed code MUST use `xd://mcp__*` routes; native read/write/edit/glob/grep are forbidden"). This is advisory — a model can still ignore it, but a system-level (non-repo-file) directive is materially stronger than repo prose.
4. **Harness behavior — the only hard enforcement** The harness (Orca) mounts both native tools and MCP devices; only the harness can truly force MCP-first by (a) not exposing native read/write/edit/glob/grep (or gating them behind approval), and/or (b) intercepting native file-tool dispatch on indexed files and routing to the MCP equivalent. [UNCONFIRMED whether Orca exposes such a policy.]

---

*Investigation only — no fixes applied. All claims verified against primary sources (file reads, CLI output, config schema dump, xd device listing). Items not verifiable from the inspected configuration are explicitly marked [UNCONFIRMED].*
