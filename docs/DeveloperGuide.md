# BudgetMax Developer Guide

## Overview

BudgetMax is a personal budget tracker built as a layered JavaFX application.
In this iteration, the application is manual-entry only: transactions, categories, payment methods, budget limits, basic analytics, and local JSON persistence. 

There are no AI elements, receipt upload, or external service dependencies in this phase, although it is planned for a later iterartion.

The current implementation is centered on immutable model objects, storage classes that own file I/O, and a JavaFX-facing controller that exposes observable state for the UI while keeping mutations behind named methods.

## Technology Stack

- Java, configured through the Gradle toolchain in `build.gradle`
- JavaFX for UI controls, FXML views, and observable collections
- Gradle wrapper for all build/test/run tasks
- `org.json` for hand-written JSON mapping
- JUnit 5 for automated tests
- Checkstyle using the SE-EDU style configuration

Always run Gradle through the wrapper:

```shell
.\gradlew test
.\gradlew build
```

## Architecture

BudgetMax uses a layered design. Dependencies should point inward toward
domain logic and outward only through explicit integration seams.

```xml
<architecture name="BudgetMax">
    <layer name="ui" package="com.budgetmax.ui">
        <responsibility>Render JavaFX views and translate user actions into controller calls.</responsibility>
        <dependsOn>controller</dependsOn>
    </layer>
    <layer name="controller" package="com.budgetmax.controller">
        <responsibility>Own observable runtime state, expose UI-safe accessors, perform mutations, load and save.</responsibility>
        <dependsOn>model</dependsOn>
        <dependsOn>storage</dependsOn>
    </layer>
    <layer name="model" package="com.budgetmax.model">
        <responsibility>Represent immutable domain data and pure analytics functions.</responsibility>
        <dependsOn>none</dependsOn>
    </layer>
    <layer name="storage" package="com.budgetmax.storage">
        <responsibility>Read and write app data as JSON files under data/.</responsibility>
        <dependsOn>model</dependsOn>
        <dependsOn>org.json</dependsOn>
    </layer>
</architecture>
```

Important rules:

- The model layer performs no file I/O and does not depend on JavaFX.
- The storage layer is the only layer that touches data files.
- The UI should bind to observable lists exposed by `BudgetController`.
- The UI should call controller methods for mutations instead of modifying
  lists directly.
- Analytics stay pure and operate on transactions and budget limits passed in.

## Model Layer

The model package contains immutable domain objects and pure analytics helpers.

### Direction

`Direction` is an enum with:

- `INFLOW`
- `OUTFLOW`

Analytics currently treat only `OUTFLOW` transactions as expenses.

### Categories

`Category` is the shared abstract base for category-like values. It normalizes
names by trimming whitespace, rejecting blank names, and applying first-letter
capitalization with the remaining letters lowercased.

Concrete category types:

- `TransactionCategory`
- `PaymentMethod`

They share behavior but maintain separate preset lists. This avoids mixing
transaction categories such as `Food` with payment methods such as `Cash`.

### BudgetLimit

`BudgetLimit` maps a `TransactionCategory` to a non-negative monthly limit.

```xml
<budgetLimit>
    <category type="TransactionCategory">Food</category>
    <monthlyLimit currency="unspecified">300.00</monthlyLimit>
</budgetLimit>
```

### Transaction

`Transaction` is immutable and contains:

- `UUID id`
- `LocalDate date`
- positive `BigDecimal amount`
- `Direction direction`
- `TransactionCategory transactionCategory`
- `PaymentMethod paymentMethod`
- trimmed non-empty `description`

Normal construction generates a new id automatically. `Transaction.restore(...)`
exists for storage rehydration so a loaded transaction keeps the id it had when
saved.

### CategoryExpense

`CategoryExpense<T extends Category>` pairs a category-like value (a
`TransactionCategory` or `PaymentMethod`) with a summed `BigDecimal` amount.
It is the return type for category- and payment-method-grouped analytics
queries.

### RemainingBudget

`RemainingBudget` reports one budget limit's status for a period: the
`TransactionCategory`, its `monthlyLimit`, the `spent` amount, and the
computed `remaining` (limit minus spent - negative when over budget).

### PeriodFilter

`PeriodFilter` represents an inclusive date range:

```xml
<periodFilter>
    <startDate inclusive="true">2026-09-01</startDate>
    <endDate inclusive="true">2026-09-30</endDate>
</periodFilter>
```

It rejects null dates and rejects a start date after the end date. Analytics
methods use `null` period filters to mean the full transaction history.

### BudgetAnalytics

`BudgetAnalytics` is stateless and pure. It has one public query method per
query type, with nullable filter parameters:

- `totalExpenses(transactions, category, periodFilter)`
- `totalIncome(transactions, category, periodFilter)`
- `transactionsInPeriod(transactions, periodFilter)`
- `expensesByTransactionCategory(transactions, category, periodFilter)`
- `expensesByPaymentMethod(transactions, paymentMethod, periodFilter)`
- `remainingBudgets(transactions, budgetLimits, category, periodFilter)`

`totalExpenses` sums `OUTFLOW` transactions; `totalIncome` sums `INFLOW`
transactions. Both share a private `totalByDirection` helper so the filtering
logic (period, then direction, then optional category) stays in one place.

Filter semantics:

- `category == null` means all transaction categories.
- `paymentMethod == null` means all payment methods.
- `periodFilter == null` means all dates.
- Supplying both a category/payment method and a period applies both filters.

For compatibility with JavaFX summaries, category/payment-specific analytics
return a one-item list. All-category/all-method queries return grouped lists in
first-seen order.

```xml
<analyticsQuery name="expenseSummary">
    <input name="transactions"/>
    <optionalFilter name="category" nullMeans="all categories"/>
    <optionalFilter name="periodFilter" nullMeans="all dates"/>
    <logic>
        <step>Keep only transactions inside the period, if one is supplied.</step>
        <step>Keep only OUTFLOW transactions.</step>
        <step>Keep only the named category, if one is supplied.</step>
        <step>Sum amounts using BigDecimal.</step>
    </logic>
</analyticsQuery>
```

## Controller Layer

`BudgetController` is the runtime state boundary for the app. It owns private
mutable JavaFX `ObservableList`s and exposes unmodifiable observable views for
binding:

- transactions
- budget limits
- transaction categories
- payment methods

Mutation methods:

- `addTransaction(Transaction transaction)`
- `updateTransaction(Transaction oldTransaction, Transaction newTransaction)`
- `deleteTransaction(Transaction transaction)`
- `setBudgetLimit(BudgetLimit budgetLimit)`
- `removeBudgetLimit(TransactionCategory category)`

Persistence methods:

- `load()`
- `saveOnClose()`

Query methods:

- `queryTransactions(PeriodFilter periodFilter)`
- `getTotalExpenses(TransactionCategory category, PeriodFilter periodFilter)`
- `getTotalIncome(TransactionCategory category, PeriodFilter periodFilter)`
- `getExpensesByTransactionCategory(TransactionCategory category, PeriodFilter periodFilter)`
- `getExpensesByPaymentMethod(PaymentMethod paymentMethod, PeriodFilter periodFilter)`
- `getRemainingBudgets(TransactionCategory category, PeriodFilter periodFilter)`

The no-filter case is expressed with null filters. For example, all-time total
expenses uses `getTotalExpenses(null, null)`.

```xml
<controllerFlow name="addTransaction">
    <actor>UI</actor>
    <call>BudgetController.addTransaction(transaction)</call>
    <stateChange>
        <list name="transactions">append transaction</list>
        <list name="transactionCategories">add category if display name is new</list>
        <list name="paymentMethods">add payment method if display name is new</list>
    </stateChange>
    <persistence timing="app close">saveOnClose writes current lists</persistence>
</controllerFlow>
```

```xml
<controllerFlow name="loadOnStart">
    <step>Read transactions from TransactionStorage.</step>
    <step>Read budget limits from BudgetLimitStorage.</step>
    <step>Only after both reads succeed, replace observable state.</step>
    <step>Reset known category/payment lists to presets.</step>
    <step>Add custom categories and payment methods discovered in loaded data.</step>
</controllerFlow>
```

## Storage Layer

Storage classes use `org.json` directly and keep data in the project-relative
`data/` folder.

### TransactionStorage

Default file:

```text
data/budgetdata.json
```

Schema:

```xml
<jsonFile path="data/budgetdata.json">
    <rootObject>
        <array name="transactions">
            <object>
                <string name="id"/>
                <string name="date" format="ISO_LOCAL_DATE"/>
                <string name="amount" format="BigDecimal plain string"/>
                <string name="direction" values="INFLOW|OUTFLOW"/>
                <object name="transactionCategory">
                    <string name="name"/>
                    <boolean name="isPreset"/>
                </object>
                <object name="paymentMethod">
                    <string name="name"/>
                    <boolean name="isPreset"/>
                </object>
                <string name="description"/>
            </object>
        </array>
    </rootObject>
</jsonFile>
```

`saveTransactions(...)` creates the parent folder if needed and writes through
a sibling temp file before replacing the live file. `loadTransactions()` returns
an empty list for missing, malformed, or unexpected-format files.

### BudgetLimitStorage

Default file:

```text
data/limits.JSON
```

Schema:

```xml
<jsonFile path="data/limits.JSON">
    <rootObject>
        <array name="limits">
            <object>
                <object name="category">
                    <string name="name"/>
                    <boolean name="isPreset"/>
                </object>
                <string name="monthlyLimit" format="BigDecimal plain string"/>
            </object>
        </array>
    </rootObject>
</jsonFile>
```

`saveBudgetLimits(...)` creates the parent folder and writes limits only when
the list is non-empty. Saving an empty list deletes any existing limits file, so
missing `limits.JSON` means there are no configured limits. `loadBudgetLimits()`
returns an empty list for missing, malformed, or unexpected-format files.

## UI Layer

The UI layer uses FXML files and JavaFX controller classes under
`com.budgetmax.ui`. UI controllers should stay thin:

- gather user input
- construct validated model objects
- call `BudgetController`
- bind or refresh visible controls from controller state

Business rules should stay out of UI controllers. For example, category
normalization belongs in `Category`, and budget calculations belong in
`BudgetAnalytics`.

### Application Entry Point

`Launcher` (a plain class with `main`, required for fat-jar packaging - see
Build And Packaging) delegates to `BudgetMaxApp`, the JavaFX `Application`.
`BudgetMaxApp.start(...)` builds one `BudgetController`, calls `load()` before
showing the window, loads `MainView.fxml`, and wires `saveOnClose()` to
`primaryStage`'s close request. Load and save failures are shown as an
`Alert` rather than crashing the app.

### Controllers

`MainViewController` is the root FXML controller: it holds the dashboard and
transaction list as includes and forwards the shared `BudgetController` to
each on init.

- `DashboardController` - month selector, the two pie charts (Inflow/Outflow
  and Outflow by Category) with their custom legends, and the budget-progress
  rows. Recomputes everything from `BudgetController` query methods scoped to
  the selected month's `PeriodFilter`.
- `TransactionListController` - filterable, sortable transaction table.
- `TransactionEditorController` - shared add/edit dialog for transactions.
- `BudgetLimitDialogController` - shared add/edit dialog for budget limits,
  opened from the dashboard's `+ Add Budget` button or by clicking an
  existing budget row. The category field is locked while editing, since
  `BudgetController.setBudgetLimit` upserts by category name - allowing a
  category change here would silently orphan the old category's limit.

### PieChart Implementation Notes

Two behaviors worth knowing if touching `DashboardController`'s charts:

- `PieChart.Data` objects are created once and reused across refreshes
  (`setPieValue(...)` on the existing object) rather than replaced via
  `getData().setAll(...)` with brand-new objects every time. The latter
  makes JavaFX treat the update as "remove all slices, add all new slices",
  whose default animated transition visibly lags behind the data.
- After all chart/label data is updated for a refresh, `DashboardController`
  calls `root.layout()` exactly once, on the shared root `VBox` - not on each
  `PieChart` individually. JavaFX layout is top-down; forcing two sibling
  `PieChart`s in the same row to self-layout separately and out of order
  left them resolving against stale bounds and failing to repaint after a
  data change. This only appeared once both charts shared one row - one pass
  on the shared parent avoids it. See `logs/PromptSummary.md` for the full
  debugging history.
- When a chart has nothing to plot (both flow totals are zero, or there are
  no outflow transactions to break down by category), it shows a single grey
  "No Record" slice via a `StackPane`-overlaid `Label` instead of rendering
  blank, with the legend cleared - keeps the visual style consistent across
  every month.

```xml
<uiFlow name="manualTransactionEntry">
    <view>TransactionEditorDialog.fxml</view>
    <controller>TransactionEditorController</controller>
    <step>User enters date, amount, direction, category, payment method, and description.</step>
    <step>UI constructs a Transaction, allowing model constructors to validate input.</step>
    <step>UI calls BudgetController.addTransaction or updateTransaction.</step>
    <step>Observable transaction list notifies bound tables and dashboard listeners.</step>
</uiFlow>
```

## Error Handling

BudgetMax validates data at the domain boundary:

- null required fields fail fast with `NullPointerException`
- invalid domain values fail with `IllegalArgumentException`
- missing data files load as empty lists
- malformed JSON files load as empty lists
- file I/O errors are surfaced as `IOException` so the application layer can
  report them clearly

Controller `load()` stages data from both storage classes before mutating
observable lists. This prevents a partially loaded in-memory state if one file
read succeeds and the other fails.

## Testing Strategy

Tests mirror the source layout:

```xml
<testLayout>
    <source path="src/main/java/com/budgetmax/model/BudgetAnalytics.java"/>
    <test path="src/test/java/com/budgetmax/model/BudgetAnalyticsTest.java"/>
    <source path="src/main/java/com/budgetmax/controller/BudgetController.java"/>
    <test path="src/test/java/com/budgetmax/controller/BudgetControllerTest.java"/>
</testLayout>
```

The project uses test-driven development for non-trivial behavior:

```xml
<process name="TDD">
    <step name="red">Write a focused failing JUnit test for the intended behavior.</step>
    <step name="green">Add the smallest production code needed to pass.</step>
    <step name="refactor">Clean up while keeping tests green.</step>
    <step name="verify">Run affected tests, then the full build when applicable.</step>
</process>
```

Current high-value test areas:

- category and payment method normalization
- budget-limit validation
- transaction validation and id preservation during restore
- analytics filtering by category/payment/period
- storage round trips and corrupted-file recovery
- controller observable access, mutation methods, load, and save-on-close

Useful commands:

```shell
.\gradlew test
.\gradlew test --tests com.budgetmax.model.BudgetAnalyticsTest
.\gradlew test --tests com.budgetmax.controller.BudgetControllerTest
.\gradlew build
```

When frontend files are in active development, targeted model/controller tests
can be used to verify backend slices without evaluating incomplete UI behavior.

## Build And Packaging

The Gradle build applies:

- `application`
- `checkstyle`
- JavaFX plugin
- Shadow JAR plugin

The plain `jar` task is disabled so the Shadow JAR owns the packaged app
artifact name. Distribution tasks depend on `shadowJar`.

Generated build outputs under `build/` should not be committed. The
submission-ready jar lives at `release/BudgetMax.jar` and is rebuilt with:

```shell
.\gradlew clean shadowJar
copy build\libs\BudgetMax.jar release\BudgetMax.jar
```

Running the packaged jar requires JDK 25 specifically - it is built with the
Java 25 toolchain and fails immediately with
`UnsupportedClassVersionError` under an older `java`. If the default `java`
on PATH isn't 25 (`java -version`), invoke the JDK 25 executable directly,
e.g. `"C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot\bin\java.exe" -jar BudgetMax.jar`.

## Development Workflow

1. Keep changes small and reviewable.
2. Read existing code before choosing an implementation style.
3. Add or update tests with the behavior change.
4. Run targeted tests for the changed slice.
5. Run `.\gradlew build` before claiming a buildable state, unless a known
   unrelated work-in-progress area is intentionally excluded.
6. Do not commit generated files or personal data under `data/`.
7. Append prompt/work summaries to `logs/PromptSummary.md` after each completed
   prompt.

## Future Extension Points

Phase 1 intentionally avoids external AI dependencies. A future phase can add
AI-assisted parsing or receipt upload as a separate package that produces
validated transaction drafts, then hands accepted transactions to
`BudgetController`.

Remaining gaps, not yet done:

- `test/ui-test-plan.md` - a manual/scripted test plan for JavaFX flows that
  are impractical to unit test (dialog interactions, chart rendering), per
  AGENTS.md's testing requirements. Does not exist yet.
- `.github/workflows/ci.yml` - checkstyle and unit tests on push/PR. Does not
  exist yet.
- storage schema versioning if JSON formats evolve

Already-built seams a Phase 2 AI package would hang off of:

- `BudgetMaxApp`/`Launcher` as the entry point calling `BudgetController.load()`
  on startup and `saveOnClose()` on shutdown
- the dashboard's month selector, which already threads a `PeriodFilter` into
  every controller query method it calls

## Acknowledgements

- Project architecture and workflow requirements are based on the BudgetMax
  design notes in `logs/specs/2026-08-18-budgetmax-design.md` and repository
  instructions in `AGENTS.md`.
- Java coding style follows SE-EDU's Java coding standard and Checkstyle
  configuration.
- JSON persistence uses the published `org.json` library.
- Tests use JUnit 5.
