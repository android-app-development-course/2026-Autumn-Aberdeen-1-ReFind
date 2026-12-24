# ReFind — Final Submission Package

Course archive bundle (due 2026-12-31). Everything here is also reachable
from its home in the repository; this folder exists so the grader can find
the final deliverables in one place.

| File | What it is |
| --- | --- |
| `ReFind-App-Business-Plan.pdf` | App business plan (English). Source: `app-business-plan.tex` (canonical source lives in `docs/第一阶段/`). |
| `ReFind-Software-Design-Document.pdf` | Software design document (English) — requirements, overall design, UI design, key technologies, testing & UX analysis, conclusion. Source: `software-design-document.tex` (build: `tectonic software-design-document.tex`). |
| `ReFind-app-release.apk` | Installable release build (`versionName 0.1.0-alpha.1`, R8-minified, built 2026-12-20). Install: `adb install -r ReFind-app-release.apk`. |
| `software-design-document.tex` | LaTeX source of the design document. |

Rest of the archive lives in `docs/`:

- `docs/第一阶段/` — business plan (English, LaTeX + PDF) and the phase-1 pitch deck
- `docs/第二阶段/` — UI & motion design deck, design video (`demo.mp4`), speech outline, screenshots
- `docs/第三阶段/` — final presentation deck, demo video (`demo_p3.mp4`), Firebase Test Lab report + evidence, user-trial feedback (structured summaries)
- `app/` — full source code (Kotlin / Jetpack Compose)
