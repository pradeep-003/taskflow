# TaskFlow frontend

React 19 and TypeScript frontend for the TaskFlow Spring Boot API. It uses Vite, Tailwind CSS 4, a Radix-based shadcn-style dialog, React Router, Axios, TanStack Query, React Hook Form, Zod, Lucide and Sonner.

## Local development

Start the backend as described in `../backend/README.md`, then in a second PowerShell terminal:

```powershell
cd frontend
npm install --include=dev
npm run dev
```

Open http://localhost:5173. The development API defaults to `http://localhost:8080/api/v1`. Set `VITE_API_BASE_URL` in a local `.env` file to override it; see `.env.example`. The server must allow the frontend origin in CORS.

```powershell
npm run typecheck
npm run lint
npm run build
```

## Authentication and demo

Access tokens are stored in sessionStorage for the current browser tab. Browser-accessible tokens are vulnerable to XSS; HttpOnly cookies would require a different backend authentication design. Passwords are never stored. Try Demo creates a new account and five tasks using the real API. Demo accounts persist in the database: a public deployment should add registration rate limiting and a demo-data cleanup policy. Partial sample creation is reported and the account remains usable.

## Deployment

`vercel.json` supplies SPA routing fallback. Set `VITE_API_BASE_URL` to the deployed backend API prefix at build time, and set the backend's `CORS_ALLOWED_ORIGINS` to the exact frontend origin. The frontend makes no production fallback to localhost. No deployment has been performed.
