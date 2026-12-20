# Demo dark theme — design (short)

Date: 2026-12-19. Stage 4 of the CSS plan (after #10 `@layer`, #11 inline style check,
#12 `scoped`, #13 demo style attributes → `app.css`).

## Intent

The PatternFly showcase demo gets a dark theme with a switch in the masthead. Along the way the demo
becomes the worked example of how to theme crysknife widgets: widget CSS reads CSS custom
properties, the theme only changes the properties. The README describes the pattern. No framework
API is added.

## Goals / non-goals

- Goals: dark theme for the whole demo (PatternFly parts and the demo's own CSS); a switch in the
  masthead; the default follows the system (`prefers-color-scheme`), a choice is remembered; the
  light theme looks exactly as before; README section on theming widgets with custom properties.
- Non-goals: a theming API in crysknife (`@Theme`, runtime theme service); more than two themes;
  `::part` / shadow DOM (only with Web Components support, separate work); restyling the light demo.
- Anti-goals: a flash of the light theme before the dark one on load; dark pages with light
  leftovers (hero, cards, playground, 404, platform note).

## Approaches

- **A. Hex → PatternFly tokens directly** (`var(--pf-t--global--…)`): least code, but the light
  demo changes (its slate palette does not map 1:1 onto PF tokens), and long token names make a poor
  README example.
- **B. Own `--ck-*` properties over PF tokens** — **chosen by the user.** A small vocabulary
  (~10–12) declared once; light values are today's colours, dark values set under
  `.pf-v6-theme-dark`, from PF tokens where they fit. The light theme stays pixel-identical and the
  palette lives in one place; it is the pattern the README shows.
- **C. Separate dark rules per block** (`.pf-v6-theme-dark .hero {…}`): rejected, doubles the CSS
  and shows nothing about theming widgets.

## Design

- **Theme switch.** PatternFly 6's dark theme is the class `pf-v6-theme-dark` on `<html>`; it
  re-colours all PF components through their `--pf-t--*` tokens. Our CSS keys its dark values off the
  same class, so one class switches everything.
- **Palette** (top of `common/.../public/css/app.css`): `:root { --ck-…: <today's value>; }` and
  `:root.pf-v6-theme-dark { --ck-…: <dark value>; }`. Every colour in `app.css` (66 today, 12
  distinct slate/blue values plus `#fff`) is replaced by a `var(--ck-…)`. Names are semantic (text,
  muted text, surface, raised surface, border, accent, …), not colour names. The hero stays dark in
  both themes ("stays dark, but warmer"), so its values do not change with the theme.
- **Masthead switch.** In `DemoShell`, next to the platform label: a plain icon button (sun / moon,
  with an `aria-label` saying what it switches to). Click toggles the class and stores
  `localStorage["ck-theme"] = "dark" | "light"`.
- **No flash.** A small inline script in both host pages (`j2cl-bootstrap` and `gwt2-bootstrap`
  `index.html`) runs before the app: stored choice, else `matchMedia('(prefers-color-scheme:
  dark)')`, then sets the class on `<html>`. The pages' CSP allows inline scripts today (no
  `script-src`), and the script does not touch Trusted Types sinks.
- **Code blocks** already use a dark Prism theme in both modes: unchanged.
- **README** (section 3.1, templates/CSS): theming widgets with custom properties — widget CSS uses
  `var(--name, fallback)`, the page sets the properties (`:root`, a container, or a theme class);
  properties inherit through `@layer` and through `@scope`, so they reach `scoped` widgets whose
  rules do not leak out. Short example.

## Verification

- Light theme unchanged: computed colours of the demo's elements before/after (as in #13), J2CL and
  GWT2.
- Dark theme: every page with the switch on; no element keeps a light background with light text
  (spot check by screenshots and a contrast scan of text vs its background).
- Reload keeps the choice; with no stored choice the system preference wins; no light flash.

## Left to the builder

- Exact variable names and the dark values (taken from PF tokens where one fits).
- The button's PF component and icons from patternfly-java 0.17.0.
- `desert.css` is unreferenced; leave it unless it turns out to be used.

## Base

Builds on `demo-inline-styles` (#13), which also edits `app.css`.
