# Prompt Summary

High-level log of prompts and agent interactions, for self-reflection. Each
entry: what was prompted, how the prompt/design was developed, what was
produced.

---

## 2026-08-18 — BudgetMax design brainstorm

**Initial prompt:** User wanted to ideate on a Java desktop personal budget
tracker: a dashboard with current month's categorized in/outflows, a
transaction list, a receipt-upload section, a smaller recent-months panel, and
a natural-language text entry box — both the receipt and the text input parsed
by Gemini into structured transactions for the user to review/edit before
saving.

**How it was developed:** Ran through the `superpowers:brainstorming` skill.
Explored the existing repo first — `AGENTS.md` already specified the
conventions to build against (JavaFX, Gradle, Java 17, layered
`ui`/`model`/`storage`/`parser`-`command`/`controller` architecture,
checkstyle, JUnit, auto-save persistence, git conventions); `src/` was still
empty, so this was a clean-slate design.

Clarified one decision at a time, then proposed the architecture/design in
sections for approval:
- Scope: tracker + per-category monthly budget limits (not tracking-only).
- Categories: hybrid preset + custom (not a fixed enum).
- Gemini API key: in-app Settings screen (env var as a dev/CI override) —
  reasoned through why env-var-only is bad UX for a distributed desktop app
  where each user needs their own key.
- Receipt input: file picker + drag-and-drop; image discarded after parsing
  (keep only structured data).
- Transaction fields: date, description, amount, category, direction, payment
  method (auto-extracted from receipt when possible), notes (user-entered
  only).
- NL text and receipt parsing both support batch results (multiple
  transactions from one input), not just single.
- Transaction list: edit + delete on saved transactions, filter by
  category/date range, sortable.
- Architecture question from user: is `parser`/`command` even needed if
  Gemini handles the parsing? Concluded no — that package is templated for a
  CLI-command app; BudgetMax has no text-command surface. Dropped it in favor
  of validation living in `model` (all three entry paths — manual, AI-text,
  AI-receipt — converge on one validated `Transaction` construction path).
- AI code isolated in its own `ai` package (not folded into `parser`), behind
  an `AiTransactionParser` interface with a single `GeminiTransactionParser`
  implementation — clarified that "user supplies their own key" and
  "provider-agnostic code" are separate concerns; the interface seam is what
  actually buys testability/future flexibility, not the key's storage
  location.
- Storage: single JSON file (`./data/budgetdata.json`), API key kept in a
  separate `./data/config.properties` (secret vs. app data). Data location
  question raised explicitly: working-directory-relative `./data/` (matches
  AGENTS.md §5 and the SE-EDU course convention) chosen over an OS
  user-data directory, since this is a course project following that
  template.
- UI layout iterated twice: first pass was a two-column dashboard/list +
  upload/trend/text-input layout; user then reordered the right column
  (recent months → receipt upload → text input, so the two "add a record"
  entry points sit together) and clarified the right column's panels are
  sized independently of the left column's split (~45/40/15% height split).
- Testing iterated: started with unit + gated real-API integration tests +
  manual UI test plan; user asked for unit/integration/system tiers to all be
  explicit and for CI (`ci.yml`) to run unit tests on push. Clarified that
  system/GUI testing stays manual (no TestFX) per user's explicit choice, to
  avoid CI complexity (headless display setup) for a tier that's low-value to
  automate here.
- User asked how to test with a real API key locally while keeping it secret
  — resolved as: `GEMINI_API_KEY` env var (or Settings UI) for running the
  app, separate `GEMINI_API_KEY_TEST` env var for the gated integration
  tests, and an action item to add `data/` to `.gitignore` (currently
  missing) so neither path can leak a key into a commit.

**Produced:** Full design spec written to
`logs/specs/2026-08-18-budgetmax-design.md`, covering architecture, data
model, AI integration, storage schema, UI layout/flows, and testing strategy.
Spec self-reviewed for placeholders/contradictions/scope before being handed
back for user review. Next step: user reviews the spec, then the
`writing-plans` skill turns it into an implementation plan.

---

## 2026-08-30 — Phasing revision: manual-first MVP, AI deferred

**Initial prompt:** User asked to think through the plan step by step,
critique it for complexity as a first project, and for each design decision
generate at least 2 alternative approaches (varying in complexity/
functionality) before picking one. User's own opening idea: defer Gemini
integration and build manual input first, on the grounds that aiming for AI
integration as a first milestone is a stretch for keeping the project small
and shipping something working quickly.

**How it was developed:** Presented three phasing approaches for comparison,
per the "generate 2+ alternatives" instruction:
1. Manual-first MVP, AI as Phase 2 (the user's idea) — cuts the highest-risk
   work (async HTTP off the JavaFX UI thread, external-API error handling,
   prompt engineering, gated-secret test/CI setup) out of the first
   milestone; full tracker + budget limits still ships as a complete, useful
   app in Phase 1.
2. Full original scope as one continuous build, no phase gate — keeps the
   spec as-is but doesn't actually reduce first-project risk, since
   everything still has to work before there's a demoable app.
3. An even slimmer cut deferring budget limits too — rejected as
   not worth it: budget limits are cheap once `Category` exists (one small
   model class + an inline UI field), so splitting them out adds process
   overhead without addressing the real complexity/risk driver (which is the
   AI integration, not budgets).

Recommended and the user selected Approach 1. Noted that this required only
an implementation-order/scope change, not an architecture change — the `ai`
package was already isolated as its own package in the original spec
specifically so it could be deferred without redesigning `model`/`storage`/
`ui`, and the shared "transaction editor" component (used for manual add,
manual edit, and — later — AI draft review) already meant Phase 2 only needs
to add a new entry path into an existing component, not build a new one.

Updated `logs/specs/2026-08-18-budgetmax-design.md` throughout to tag every
Phase-2-only element explicitly (the `ai` package, `ParsedTransactionDraft`,
`GeminiTransactionParser`, `ApiKeyProvider`, `config.properties`, the
Settings screen, the Upload Receipt / Add-by-text UI panels, the gated
real-API tests) and added a Phase 1 UI layout diagram (right column holds
only Recent Months) alongside the original Phase 2 diagram. CI
(`.github/workflows/ci.yml`) stays a Phase 1 deliverable, since unit/
integration tests and checkstyle exist from Phase 1 onward.

Also flagged and left as-is (with the user's awareness): the spec's stated
date, 2026-08-18, was mis-derived from a file timestamp in the repo rather
than the actual date when it was written; not renamed since the file path was
already committed and referenced elsewhere. Added a "Revised: 2026-08-30"
line to the spec instead of correcting the original date.

**Produced:** `logs/specs/2026-08-18-budgetmax-design.md` restructured into an explicit Phase 1 / Phase 2 split (architecture, data model, AI integration, storage, UI layout, testing, and out-of-scope sections all updated). Next step: hand Phase 1 to the `writing-plans` skill for a detailed implementation plan.

---

## 2026-08-31 — Gradle baseline setup

**Initial prompt:** User provided the Phase 1 project overview for BudgetMax
and asked to configure Gradle support first: create `settings.gradle`, create
`build.gradle`, append `data/` to `.gitignore`, and verify the Gradle wrapper
with `./gradlew --version`.

**How it was developed:** Checked the repo state, confirmed the project was
still mostly scaffolding, and found `config/checkstyle/checkstyle.xml` already
present. Added the requested Gradle configuration for Java 17, JavaFX 21.0.2,
Checkstyle, Shadow JAR packaging, org.json, and JUnit 5. Appended the
application data ignore rule without removing existing `.gitignore` entries.
Verification found Java 17 was available, but the Gradle wrapper scripts and
wrapper JAR were absent from the checkout.

**Produced:** `settings.gradle`, `build.gradle`, and the `data/` ignore entry
in `.gitignore`. Wrapper verification was blocked because `gradlew`,
`gradlew.bat`, and `gradle/wrapper/*` did not yet exist.

---

## 2026-09-01 — Phase 1 model slice: Direction enum

**Initial prompt:** User asked to begin the budget tracking model classes one
by one, stopping after each step for user verification, and preferred
test-driven development where possible. The first requested model item was an
enum for inflow and outflow.

**How it was developed:** Followed the approved spec naming, using
`com.budgetmax.model.Direction` with values `INFLOW` and `OUTFLOW`. Wrote
`DirectionTest` first to check declaration order, stable `valueOf` names, and
rejection of lowercase input. Ran the targeted test and observed the expected
compile failure because `Direction` did not exist, then added the minimal enum
and reran the targeted and full test tasks.

**Produced:** `src/main/java/com/budgetmax/model/Direction.java` and
`src/test/java/com/budgetmax/model/DirectionTest.java`. Verified with
`.\gradlew test --tests com.budgetmax.model.DirectionTest` and
`.\gradlew test`.

---

## 2026-09-01 — Phase 1 model slice: Category

**Initial prompt:** User approved proceeding to Category after reviewing the
Direction slice.

**How it was developed:** Kept the work to Step 2 only. Wrote
`CategoryTest` first using boundary values and equivalence partitions: valid
custom/preset names, surrounding whitespace, mixed casing, single-letter
names, empty string, whitespace-only string, null name, starter preset names,
and immutability of the preset list. Ran the targeted test and observed the
expected compile failure because `Category` did not exist. Implemented
`Category` as an immutable Java record with constructor normalization and a
starter preset list matching the approved spec.

**Produced:** `src/main/java/com/budgetmax/model/Category.java` and
`src/test/java/com/budgetmax/model/CategoryTest.java`. Verified with
`.\gradlew test --tests com.budgetmax.model.CategoryTest` and
`.\gradlew test`.

---

## 2026-09-01 — Phase 1 model slice: BudgetLimit

**Initial prompt:** User asked to proceed with `BudgetLimit` after the
Category slice.

**How it was developed:** Kept the work to the next single model step and
used test-driven development. Wrote `BudgetLimitTest` first with boundary and
equivalence cases: zero monthly limit accepted, positive monthly limit
accepted, negative monthly limit rejected, null category rejected, and null
monthly limit rejected. Ran the targeted test and observed the expected
compile failure because `BudgetLimit` did not exist. Implemented
`BudgetLimit` as an immutable Java record holding a `Category` and
`BigDecimal monthlyLimit`, with constructor validation for non-null fields and
`monthlyLimit >= 0`.

**Produced:** `src/main/java/com/budgetmax/model/BudgetLimit.java` and
`src/test/java/com/budgetmax/model/BudgetLimitTest.java`. Verified with
`.\gradlew test --tests com.budgetmax.model.BudgetLimitTest` and
`.\gradlew test`.

---

## 2026-09-01 — Category split into transaction categories and payment methods

**Initial prompt:** User asked to split the existing `Category` model into two
subclasses, `TransactionCategory` and `PaymentMethod`, with the same
normalization/validation behavior but separate preset lists.

**How it was developed:** Used test-driven development for the refactor.
Replaced the old `CategoryTest` with `TransactionCategoryTest` and
`PaymentMethodTest`, preserving the same boundary and equivalence cases for
normalization, blank/null rejection, preset flags, and unmodifiable preset
lists. Updated `BudgetLimitTest` to use `TransactionCategory`, since budget
limits should map to transaction categories rather than payment methods. Ran
the affected tests before production changes and observed the expected compile
failure because the new concrete classes did not exist. Refactored `Category`
from a record into an abstract base class containing the shared behavior, then
added concrete `TransactionCategory` and `PaymentMethod` classes with separate
default preset lists. Updated `BudgetLimit` to require a
`TransactionCategory`.

**Produced:** Updated `Category` and `BudgetLimit`; added
`TransactionCategory`, `PaymentMethod`, `TransactionCategoryTest`, and
`PaymentMethodTest`; removed the old `CategoryTest`. Verified with the
affected model tests and the full `.\gradlew test` suite.

---

## 2026-09-01 — Phase 1 model slice: Transaction

**Initial prompt:** User asked to model an entire transaction with date,
amount, direction, transaction category, payment method, description, and then
clarified that an id should be included and the model should be built.

**How it was developed:** First ideated test cases by field: valid, invalid,
and boundary cases for id, date, amount, direction, transaction category,
payment method, and description. After user confirmed adding an id, used
test-driven development. Wrote `TransactionTest` first to cover a full valid
transaction, custom category/payment normalization through their model
constructors, trimmed descriptions, single-character descriptions, smallest
cent amount, zero/negative amount rejection, and null rejection for every
required field. Ran the targeted test and observed the expected compile
failure because `Transaction` did not exist, then implemented an immutable
`Transaction` record with `UUID id`, `LocalDate date`, positive
`BigDecimal amount`, `Direction`, `TransactionCategory`, `PaymentMethod`, and
trimmed non-empty description.

During build verification, Gradle surfaced two project-setup issues from the
earlier build baseline: `jar` and `shadowJar` both owned `BudgetMax.jar`. Fixed the
Shadow/application task conflict by disabling the plain `jar` task and making
distribution tasks depend on `shadowJar`.

**Produced:** Added `src/main/java/com/budgetmax/model/Transaction.java` and
`src/test/java/com/budgetmax/model/TransactionTest.java`; updated
`build.gradle`, added `config/checkstyle/suppressions.xml`, and adjusted
model/test style for Checkstyle. Verified with
`.\gradlew test --tests com.budgetmax.model.TransactionTest`,
`.\gradlew test`, and `.\gradlew build`.

---

## 2026-09-01 — Phase 1 model slice: BudgetAnalytics

**Initial prompt:** User asked to model basic `BudgetAnalytics` as pure
functions over transactions and budget limits: total expenses, expenses by
transaction category, expenses by payment method, and remaining budgets.
User confirmed filtered analytics should return a one-item list for API
compatibility with the unfiltered list-returning variants.

**How it was developed:** Proposed a small stateless model-layer API and then
used test-driven development. Wrote `BudgetAnalyticsTest` first to cover empty
inputs, inflow exclusion, mixed-direction totals, grouped category/payment
summaries, filtered one-item summaries, no-match zero summaries, all remaining
budgets, specific remaining budget, zero-spend budget, overspent negative
remaining, and null input rejection. Ran the targeted test and observed the
expected compile failure because `BudgetAnalytics`, `CategoryExpense`, and
`RemainingBudget` did not exist. Implemented the analytics as pure static
methods with insertion-order grouping and immutable result records.

**Produced:** Added `BudgetAnalytics`, `CategoryExpense`, `RemainingBudget`,
and `BudgetAnalyticsTest`. Verified with
`.\gradlew test --tests com.budgetmax.model.BudgetAnalyticsTest` and
`.\gradlew build`.

---

## 2026-09-01 - Simplified transaction JSON storage

**Initial prompt:** User simplified the persistence requirement: for now,
BudgetMax should only save when the app closes, and the storage layer only
needs two main functions - one to format added transactions into structured
JSON and save locally, and one to read JSON data back into app-ready
transactions.

**How it was developed:** Used test-driven development for the storage slice.
Added tests for creating the local `data` folder and structured JSON file,
round-tripping transaction values including generated ids, empty saves,
multi-transaction ordering, custom categories/payment methods, and returning
an empty list when the file is missing or malformed. Added a
`Transaction.restore` factory so saved ids can be rehydrated without allowing
normal callers to provide ids.

**Produced:** Added `TransactionStorage` with `saveTransactions` and
`loadTransactions`, using org.json and a default `data/budgetdata.json` path.
Save writes go through a sibling temp file before replacing the snapshot, and
load treats corrupted/unexpected persisted data as recoverable by returning an
empty list. Verified the targeted storage/model tests and the full Gradle
build.

---

## 2026-09-01 - Budget limit JSON storage

**Initial prompt:** User asked for set budget limits to be stored separately
in `data/limits.JSON`, with no file saved when there are no limits. On app
load, an existing `limits.JSON` should be loaded; otherwise the app should
start with no limits.

**How it was developed:** Proposed and received approval for a small
`BudgetLimitStorage` class mirroring transaction storage. Used test-driven
development to cover structured JSON output, round-tripping budget limits,
missing-file loads, empty-save no-file behavior, deleting an old limits file
when the list becomes empty, preserving order, preserving custom categories,
and malformed/invalid JSON recovery.

**Produced:** Added `BudgetLimitStorage` with `saveBudgetLimits` and
`loadBudgetLimits`, defaulting to `data/limits.JSON`. Verified the focused
budget-limit storage tests and the full Gradle build.

---

## 2026-09-01 - BudgetController integration point

**Initial prompt:** User asked for a controller to facilitate the JavaFX UI by
holding `ObservableList`s for transactions, budget limits, transaction
categories, and payment methods. The controller should own mutations such as
adding/updating/deleting transactions and setting/removing budget limits, and
should handle load-on-start and save-on-close behavior.

**How it was developed:** Proposed a small `BudgetController` design and
received approval to implement it. Used test-driven development to cover
initial preset category/payment lists, read-only observable accessors, CRUD
methods for transactions, budget-limit replacement/removal, tracking custom
categories/payment methods introduced by transactions or limits, loading from
the storage layer, and saving the current state on close.

**Produced:** Added `BudgetController` in the controller layer, backed by
private mutable JavaFX `ObservableList`s and public unmodifiable observable
views for UI binding. The controller accepts `TransactionStorage` and
`BudgetLimitStorage` for testable persistence, with `defaultController()` for
the standard `data` files. Follow-up review fixes made transaction updates
preserve the original id, matched categories/payment methods by normalized
display name for UI uniqueness, and staged load data before mutating
observable state.

---

## 2026-09-01 - Period-aware analytics and controller queries

**Initial prompt:** User asked to update analytics so expense totals and
category queries can optionally take a start/end date period, enabling totals
for all records, a specific category, a specific month/period, or a specific
period plus category. User also asked to update the integration seams for the
UI.

**How it was developed:** Proposed a small `PeriodFilter` model with
inclusive start/end dates and kept existing analytics methods compatible by
adding overloads rather than replacing them. Used test-driven development to
cover valid/same-day/invalid period boundaries, inclusive period filtering,
overall totals, category-only totals, period-only grouping, strict
category-plus-period queries, payment-method period queries, remaining budget
calculations within a period, and controller query methods over observable
state.

**Produced:** Added `PeriodFilter`, period-aware overloads in
`BudgetAnalytics`, and query methods on `BudgetController` for transactions,
total expenses, category/payment summaries, and remaining budgets. Analytics
now treats same-name categories/payment methods as the same logical grouping
for filtering and grouped totals.

**Follow-up:** User asked to simplify away the overload-heavy shape and use
optional filter fields instead. Refactored analytics to one public method per
query type with nullable filters: `null` period means all dates, and `null`
category/payment means all matching records or groups. Updated
`BudgetController` to mirror that compact query seam while preserving raw
observable-list accessors for JavaFX binding.
