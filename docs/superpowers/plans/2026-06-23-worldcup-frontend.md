# World Cup Frontend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a static frontend in `frontend/` that preserves the reference World Cup landing page and adds login, betting, and ranking pages backed by the Spring Cloud Gateway.

**Architecture:** Copy the reference static assets into `frontend/`, keep the homepage animation intact, and layer small ES modules for API access and page behavior. Functional pages share one stylesheet and one API client so backend route changes stay localized.

**Tech Stack:** Static HTML, CSS, vanilla JavaScript ES modules, Node built-in test runner.

---

## File Structure

- Create `frontend/package.json`: test script for static contracts.
- Create `frontend/tests/static-contract.test.mjs`: checks required files, API fields, and homepage integration markers.
- Copy `frontend/frames60/`, `frontend/frames60-webp/`, and `frontend/sw.js`: original animation assets and cache behavior.
- Modify `frontend/index.html`: copied reference homepage with minimal betting copy and home stats injection.
- Create `frontend/styles/app.css`: shared functional-page styling.
- Create `frontend/api/index.js`: Gateway fetch wrapper, JWT storage helpers, endpoint methods.
- Create `frontend/js/ui.js`: toast, formatting, percent normalization, auth guard helpers.
- Create `frontend/js/home-stats.js`: homepage stat loading without touching animation code.
- Create `frontend/js/login.js`: login/register flow.
- Create `frontend/js/bet.js`: match rendering, bet submission, history rendering.
- Create `frontend/js/rank.js`: leaderboard rendering and FLIP refresh.
- Create `frontend/login.html`, `frontend/bet.html`, `frontend/rank.html`: functional pages.

## Tasks

### Task 1: Static Contract Test

**Files:**
- Create: `frontend/tests/static-contract.test.mjs`
- Create: `frontend/package.json`

- [ ] Write a Node test that asserts all frontend files exist, `api/index.js` posts `betOn`, login reads `data.userInfo`, and the homepage loads `home-stats.js`.
- [ ] Run `node --test frontend/tests/static-contract.test.mjs`.
- [ ] Confirm it fails because the implementation files are missing.

### Task 2: Reference Asset Copy

**Files:**
- Create: `frontend/index.html`
- Create: `frontend/frames60/`
- Create: `frontend/frames60-webp/`
- Create: `frontend/sw.js`

- [ ] Copy reference assets from `F:\worldcup-2026-site-main`.
- [ ] Transform only copy, navigation links, cards, Gooey team names, final CTA, and module injection in `frontend/index.html`.
- [ ] Do not edit the reference source folder.

### Task 3: Shared Frontend Modules

**Files:**
- Create: `frontend/styles/app.css`
- Create: `frontend/api/index.js`
- Create: `frontend/js/ui.js`
- Create: `frontend/js/home-stats.js`

- [ ] Implement API wrapper with `request`, `login`, `register`, `listMatches`, `placeBet`, `getRank`, `getUserHistory`, and `getBetRecords`.
- [ ] Implement resilient UI helpers for toasts, date formatting, and percent normalization.
- [ ] Implement homepage stats so backend failures are silent on the animated landing page.

### Task 4: Functional Pages

**Files:**
- Create: `frontend/login.html`
- Create: `frontend/bet.html`
- Create: `frontend/rank.html`
- Create: `frontend/js/login.js`
- Create: `frontend/js/bet.js`
- Create: `frontend/js/rank.js`

- [ ] Build login/register page with form validation and automatic login after registration.
- [ ] Build betting page with loading, empty, error, unauthorized, match cards, `betOn` submission, and history.
- [ ] Build ranking page with loading, empty, error, periodic refresh, and FLIP movement animation.

### Task 5: Verification

**Files:**
- Test: `frontend/tests/static-contract.test.mjs`

- [ ] Run `node --test frontend/tests/static-contract.test.mjs` and expect all tests to pass.
- [ ] Start a local static server in `frontend/`.
- [ ] Open `index.html`, `login.html`, `bet.html`, and `rank.html` in a browser.
- [ ] Capture screenshots or inspect DOM state for visible layout, no missing assets, and no obvious script crashes.

## Self-Review

The plan covers the confirmed brief: isolated frontend directory, reference homepage preservation, real backend fields, functional pages, and static verification. No placeholders remain.
