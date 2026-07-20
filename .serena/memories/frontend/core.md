# Frontend (frontend/) — Core

Vite + React 18, own `package.json`. Dev server :3000 proxies `/api` → `localhost:8080`.

## Structure (`frontend/src/`)
`components/`, `pages/`, `services/`, `store/`, `ui/`, plus role subdirs `Admin/`, `Contributor/`, `User/` (each with their own components/pages/services/store). State via **zustand**. Graph viz via **cytoscape** + **react-cytoscapejs**, **d3**. Editor via `@monaco-editor/react` / `react-simple-code-editor` + `prismjs`.

## Tooling
- Styling: **Tailwind CSS** (`tailwind.config.js` + `postcss.config.js`) — not obvious from package.json.
- Import alias `@` → `frontend/src` (configured in `vite.config.js`).
- ESLint flat config (`eslint.config.mjs`): `@eslint/js` recommended + `eslint-plugin-react` recommended. No separate typecheck step.

## Commands
`npm install` → `npm run dev` / `build` / `preview` / `lint`. See `mem:suggested_commands` and `mem:task_completion`.
