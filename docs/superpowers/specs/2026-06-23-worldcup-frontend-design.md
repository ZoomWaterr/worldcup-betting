# World Cup Frontend Design

## Goal

Build a static frontend for `F:\Aweifuwu\worldcup-betting` by preserving the downloaded World Cup 2026 landing page visuals and adding backend-driven login, betting, and ranking pages.

## Placement

All frontend files live under `frontend/`. Existing Spring Cloud modules stay unchanged so backend work can continue independently.

## Visual Direction

The homepage keeps the reference site's black stage, trophy frame sequence, Readex Pro body type, Montserrat display type, white primary text, and restrained gold accent. Functional pages use the same materials: off-black background, real trophy frame imagery from `frames60-webp`, thin borders, glassy dark panels, compact tables, and no emoji.

## Pages

- `index.html`: copied from the reference site, modified only for navigation, Chinese betting copy, data cards, final CTA, and a small home stats module.
- `login.html`: login/register tabs, form validation, automatic login after successful registration, JWT storage.
- `bet.html`: match list, Elo probability bars, amount input, bet submission with `betOn` values, personal history.
- `rank.html`: Redis leaderboard view with periodic refresh and FLIP movement animation.

## API Contract

Gateway base defaults to `http://localhost:9000` and can be overridden by `window.WC_API_BASE` or `localStorage.wc_api_base`.

Endpoints:

- `POST /user/register` with `{ username, password }`
- `POST /user/login` with `{ username, password }`, stores `data.token` and `data.userInfo`
- `GET /match/list`
- `POST /bet/place` with `{ matchId, betOn, amount }`, where `1` means team A and `2` means team B
- `GET /bet/records/{userId}`
- `GET /user/rank`
- `GET /user/history` as the logged-in history shortcut

## States

Each functional page includes loading, empty, error, unauthorized, and success feedback. The site remains usable if the backend is offline: pages show inline errors instead of crashing.

## Verification

Use `node --test` for static contract checks and a local static server plus browser inspection for rendered page checks.
