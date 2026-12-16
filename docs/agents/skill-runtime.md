# Matt Pocock skills in Codex

These project skills are prompts, not model configurations. In Codex, use the model selected for the current session. Do not launch Claude or require an Anthropic account. Do not hardcode a provider or model in skill frontmatter or scripts.

- Invoke a skill as `$ask-matt`, `$grilling`, `$code-review`, etc. Slash commands in upstream examples mean the corresponding Codex skill.
- When a skill says to call the Skill tool, use the host's skill loader. If no such tool exists, read the named project's `.agents/skills/<name>/SKILL.md` and follow it. A tool literally named Skill is not required.
- For delegated work, use the current host's native agent mechanism and inherit its configured model. Do not pass Claude model names or override the user's model choice. If no delegation mechanism exists, save a handoff and report that no background agent was started.
- This repo's `AGENTS.md` requires model execution through omp. When launching a separate model process, use omp and its configured `modelRoles`; select the desired Codex-backed model in omp configuration, not in a skill. If the configured role is unavailable or out of quota, report the error; do not silently fall back to Claude or another provider.
- Read project guidance from `AGENTS.md`. Also consult `CLAUDE.md` when the project explicitly references it; its filename does not select a model.
- The `git-guardrails-claude-code` skill installs Claude-specific hooks. Those settings do not enforce Codex permissions. Keep the project's existing shell restrictions and use the active host's documented permission mechanism for enforcement.

Examples: `$ask-matt` chooses a workflow; `$codex-handoff` transfers the current task; `$code-review` reviews a change. Skills are available from this project's `.agents/skills` directory. No global configuration is changed by these adaptations.
