# Scoped template stylesheets (`@Templated(scoped = true)`)

Date: 2026-12-18. Stage 2 of the template CSS plan. Stage 1 (cascade layer, PR #10) and stage 3
(inline style check, PR #11) are done; this builds on #10.

## Intent

A `@Templated` bean usually describes one widget. Its stylesheet must style that widget only:
today template CSS is global, so `.title { ... }` of one widget also restyles every other widget
(and the page) that uses `.title`. The user wants a widget's CSS rules to stop spoiling the
widgets next to it.

## Goals

- `@Templated(scoped = true)` confines the bean's stylesheet to the bean's own widget:
  - elements of its template;
  - elements the bean adds at run time from Java (`createElement`/`appendChild`) inside its root;
  - not sibling widgets, not the page, not the inside of nested widgets.
- The parent may style the **root** of a nested widget (as Vue scoped styles do), not its inside.
- `:scope` in a scoped stylesheet means the widget's root.
- Works the same on J2CL and GWT2 (the generator writes the CSS text; nothing platform specific).
- Keeps stage 1: the scoped rules stay inside the `crysknife.components` layer (or the layer named by
  `-Acrysknife.cssLayer`, or no layer with `none`).

## Non-goals

- Scoping by default. It is opt-in per bean (user decision). A processor option to turn it on for
  every bean (`-Acrysknife.cssScope=all`) is a possible follow-up, not part of this work.
- Scoping `@keyframes`, `@font-face`, `@property` names: they stay global (see Limits).
- Shadow DOM, `::part`, Web Components.
- A fallback for browsers without `@scope`.
- Rewriting or parsing CSS selectors.

## Anti-goals

- A widget that does not set `scoped` must render and style exactly as before (apart from the new
  `data-ck-root` attribute on its root, below).
- Page CSS (PatternFly, a theme) must still reach into scoped widgets and override them, as after
  stage 1. Shadow DOM was rejected for breaking this.

## Constraints

- Browser floor for apps that use `scoped = true`: CSS `@scope`, supported by Chrome/Edge 118+,
  Safari 17.4+ (macOS and iOS), Firefox 146+ (caniuse, checked 2026-12-18). Older browsers drop the
  whole `@scope` block, so the widget loses all its template styles. Beans without `scoped` keep the
  current floor (Chrome 99 / Firefox 101 / Safari 16.4, from adopted stylesheets and layers).
- No new dependency (no CSS parser).
- Platform code stays out of the generator (`PlatformBoundaryTest`): this feature has none.

## Approaches

1. **Compile-time selector rewriting (Vue style).** Stamp `data-ck-<hash>` on every template element
   and rewrite each selector (`.title` → `.title[data-ck-<hash>]`). Works in older browsers. Needs a
   CSS parser and careful handling of nesting, `:is()`, `@media`; elements created from Java get no
   attribute, so they are not styled. Rejected for that last point, which is common in widgets.
2. **CSS `@scope` (chosen by the user).** Mark only the widget root and wrap the stylesheet text in
   `@scope`. No parser; elements created at run time inside the widget are styled because the scope is
   a DOM subtree; nested widgets are cut off by a lower bound.
3. Shadow DOM: rejected, page CSS (PatternFly) does not enter a shadow root, contradicting stage 1.
4. Renaming classes (CSS Modules style): rejected, breaks Java code that uses class names and still
   needs a parser.

## Design

### Annotation

`io.crysknife.ui.templates.client.annotation.Templated` gains

```java
/** Confine the stylesheet to this bean's widget with CSS {@code @scope}; see the README. */
boolean scoped() default false;
```

### Marking widget roots

The generator adds two attributes to the template root it already copies onto the bean's element
(`TemplateGenerator.setAttributes`, rendered by `CompiledTemplate`/the factory as today):

- `data-ck-root` on the root of **every** `@Templated` bean, scoped or not. It is the lower bound of
  every scoped parent, so a parent's rules stop at any nested templated widget, even one that is not
  scoped itself.
- `data-ck-<id>` on the root of a **scoped** bean only, where `<id>` identifies the bean class:
  the first 8 hex digits of the SHA-256 of the bean's fully qualified binary name (e.g.
  `data-ck-3f9a01c2`). Stable across builds, so generated output is reproducible.

Both are empty-valued attributes. If the template already has an attribute of that name, the build
fails (it would be a user collision with the reserved `data-ck-` names).

Nested widgets: a nested bean's element replaces the placeholder element in the parent's template
(`TemplateUtil.replaceElement`), which copies the placeholder's attributes onto it. The nested root
therefore has its own `data-ck-root` (and its own `data-ck-<id>` if scoped). Nothing new is needed
for this.

Wrapper widgets (user decision; marking revised during implementation, see the note below): when the nested bean's element is empty, `replaceElement` /
`replaceElementUseBean` move the placeholder's children (the parent's own markup) into it
(`moveChildrenIfEmpty`). That markup must stay in the parent's scope. So in a **scoped** bean the
generator also stamps the bean's `data-ck-<id>` on every **direct element child of every
`data-field` element** of its template (at compile time, in the template HTML; the placeholder is
not known to be a bean or a plain element at compile time, so every data-field element counts). The
lower bound skips stamped elements (below), so moved markup and its descendants stay in the parent's
scope. Children of a data-field element that is not replaced, or whose bean element is not empty,
carry a harmless extra attribute. No runtime change.

**Implementation note (2026-12-19).** The marking ended up as `data-ck-<id>-in` on **every
element of the template except the root**, not `data-ck-<id>` on direct children of data-field
elements: (1) a placeholder that is a child of a `data-field` root would carry `data-ck-<id>` onto
the nested root through `replaceElement`, making it a second scope root; (2) data fields are also
found by `id`, so marking only `data-field` children missed id-resolved wrapper placeholders. The
lower bound is `:scope [data-ck-root] > :not([data-ck-<id>-in])`.

### Wrapping the stylesheet

`StylesheetProcessor.processStylesheet` wraps the CSS text, inside the stage 1 layer:

```css
@layer crysknife.components {
  @scope ([data-ck-<id>]) to (:scope [data-ck-root] > :not([data-ck-<id>])) {
    /* the stylesheet as written */
  }
}
```

- Upper bound `[data-ck-<id>]`: the widget root, inclusive. Every instance of the bean on the page is
  its own scope.
- Lower bound `:scope [data-ck-root] > :not([data-ck-<id>])`: the children of any nested widget
  root below this one, except the parent's own markup moved there (stamped, see wrapper widgets).
  The nested root itself stays in scope (parent may style it); its own inside does not.
- With `-Acrysknife.cssLayer=none` the `@scope` block is the outermost rule.

Checked in Chrome 156 (2026-12-18): with this wrapper, a `.title` rule styles the widget's own
`.title` and one appended from JS, not a sibling widget's nor a nested widget's `.title`; a `div`
rule reaches the nested widget's root; `:scope` matches the widget root; `@scope` nests in
`@layer` (`CSSLayerBlockRule` → `CSSScopeRule`). For a wrapper: a stamped `<p class="title">` moved
into a nested widget's root, and a `<span>` inside it, get the parent's `.title` rule; the nested
widget's own `.title` does not. The nested widget's rules (if it is scoped) also apply to the moved
markup, since it is inside its root; Vue would apply only the parent's. Documented as a difference.

### Specificity

Inside `@scope` a bare selector gets no extra specificity (`:where(:scope)` is implied); `:scope`
counts as a class. Within the layer, unlayered page CSS still overrides everything, so stage 1 holds.

### Build-time checks

- `scoped = true` without a stylesheet: warning on the bean ("scoped has no effect: <Bean> has no
  stylesheet").
- `:root`, `html` or `body` used as a selector in a scoped stylesheet (outside comments): warning on
  the bean, naming the stylesheet. Inside `@scope` these never match (the scope is inside the
  widget), so the rule is silently lost otherwise. A simple scan is enough: a selector token
  `:root`, `html` or `body` at the start of a selector (after `{`, `}`, `,` or the start of the file,
  ignoring whitespace). It need not be exact; false negatives are acceptable, false positives on
  property values are not (only look at selector positions).
- `@import` is already an error (stage 1 era).

### Limits (documented in the README)

- Global names: `@keyframes`, `@font-face`, `@property` inside a scoped stylesheet stay global (Chrome
  keeps them inside `@scope` and they work, but their names are not scoped). Use unique names.
- Elements the parent's Java code appends inside a nested widget's root are not stamped, so they leave
  the parent's scope (markup from the parent's template that is moved there stays in it).
- Markup moved into a scoped wrapper is styled by both the parent and the wrapper (Vue: parent only).
- Elements moved out of the widget root (e.g. a popup appended to `document.body`) leave the scope
  and lose its styles.
- Nested content that is not a `@Templated` bean (an Elemento or PatternFly Java component inserted
  into the widget) has no `data-ck-root`, so the parent's scoped rules do reach into it.
- Browser floor as in Constraints.

## Tests

- Generator (`TemplateGeneratorTest`):
  - scoped bean: generated CSS is `@layer ... { @scope ([data-ck-<id>]) to (:scope [data-ck-root] > *) { ...` and the root carries `data-ck-<id>` and `data-ck-root`;
  - non-scoped bean: no `@scope`, root carries `data-ck-root` only;
  - `<id>` is the same for two compilations and differs between two beans;
  - `-Acrysknife.cssLayer=none` with scoped: `@scope` outermost;
  - `scoped` without stylesheet: warning; `:root`/`html`/`body` selector: warning; `body` inside a
    property value (e.g. `content: "body"`): no warning;
  - template root already has `data-ck-root`: error;
  - scoped bean: direct element children of a `data-field` element carry `data-ck-<id>`, deeper
    descendants and children of non-data-field elements do not; non-scoped bean: none stamped.
- J2CL browser tests (`tests/j2cl-tests-commons` or `tests/j2cl-tests-templates`): two scoped widgets
  with the same class name and different colours; a scoped parent with a nested widget; a scoped parent with a wrapper widget (empty root) whose
placeholder has markup; assert the
  computed styles listed under "Checked in Chrome" above, plus an element appended from Java.
- GWT2 (`tests/gwt2-tests`): scenarios with a scoped parent and a nested widget, and with a wrapper
  widget, same assertions.
- Mutation check: drop the `@scope` wrapper (clean build) and see the browser tests fail.

## Docs

- README, section 3.1 (template stylesheets): `scoped = true`, what it confines, the nested-root
  rule, `:scope`, browser floor, limits.
- `CLAUDE.md` (project): one line on `scoped` under `extensions/ui/generator` if it lists template
  features.

## Left to the builder

- Where the attribute stamping lives (`TemplateGenerator.setAttributes` or a new small class) and how
  the id helper is named.
- Exact warning texts, within the meaning above.
- Which J2CL test module hosts the browser tests.
- Whether the `data-ck-root`/`data-ck-<id>` constants live in `ui/core` (shared with any future
  runtime use) or in the generator.
