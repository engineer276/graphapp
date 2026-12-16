---
name: codex-handoff
description: Hand the current conversation off to a fresh agent using the current Codex model configuration.
argument-hint: "What will the next session be used for?"
disable-model-invocation: true
---

# Codex Handoff

Follow [the project skill runtime](../../../docs/agents/skill-runtime.md).

Write a concise handoff summary covering the task, user constraints, completed work, remaining work, validation, and the current working directory. Reference specs, plans, ADRs, issues, commits and diffs by path or URL instead of duplicating them. Include suggested skills by name and project path. Redact credentials and personal information.

If the user supplied arguments, focus the summary on that next task.

Use the current host's native fresh-agent mechanism when available, with a descriptive task name and the summary as its prompt. Inherit the selected model; do not specify a Claude model or invoke the Claude CLI. Report the returned agent identifier and how the current host exposes its progress. Do not claim the agent started unless the tool confirms it.

If this requires a separate model process, follow the repo's omp routing requirement. Check the locally installed omp help for supported background execution and use configured model roles; never invent background flags or silently bypass omp. If execution is unavailable, save the summary to a unique file in the OS temporary directory, report its absolute path, and explain that the next session must read it. Do not launch a second process after a successful native handoff.
