# BudgetMax User Guide

## Introduction

BudgetMax is a desktop budget tracker for manually recording income and
expenses. It helps you view monthly cash flow, break spending down by category,
track budget limits, and browse or edit your transaction history.

BudgetMax stores data locally in the project's `data/` folder. Transactions and
budget limits are loaded when the app opens and saved when the app closes.

## Starting The App

BudgetMax requires Java 25. Check your version with `java -version` before
running it either way below.

### From Source

Run the app from the project root:

```shell
.\gradlew run
```

### From The Packaged Jar

A ready-to-run jar is at `release/BudgetMax.jar`. From the folder containing
it:

```shell
java -jar BudgetMax.jar
```

If your default `java` isn't version 25, the jar fails immediately with an
`UnsupportedClassVersionError`. Point at a JDK 25 install directly instead,
e.g. `"C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot\bin\java.exe" -jar BudgetMax.jar`.

The jar creates its own `data/` folder next to wherever you run it from, the
same way `.\gradlew run` does relative to the project root - the two do not
share data unless run from the same folder.

### Either Way

The app opens a window titled `BudgetMax`.

If saved data cannot be loaded, BudgetMax shows an error alert and starts with
an empty budget. If data cannot be saved while closing, BudgetMax shows an
error alert.

## Main Screen

The main screen contains two areas:

- Dashboard: monthly summary, charts, and budget progress.
- Transactions: filters, add button, and transaction table.

These areas show related information, but they are distinct. The dashboard pie
charts are monthly summaries for the selected month, while the transaction
table below is the full transaction record and can be narrowed with filters.

The page is scrollable, so smaller windows can still access both sections.

## Dashboard

The dashboard displays information for one selected month. Its totals, pie
charts, and budget bars are calculated only for that selected month.

### Change Month

Use the left and right month buttons beside the month label:

- Left button: view the previous month.
- Right button: view the next month.

All dashboard totals, charts, and budget progress bars update to the selected
month.

### Cash Flow Summary

The dashboard shows three monthly totals:

- Inflow: total income recorded for the selected month.
- Outflow: total expenses recorded for the selected month.
- Netflow: inflow minus outflow.

Positive values are shown in green. Negative values are shown in red.

### Inflow / Outflow Chart

The `Inflow / Outflow` pie chart compares income and expenses for the selected
month. The legend uses green for inflow and red for outflow.

If the selected month has no recorded inflow or outflow, the chart shows a
grey circle labeled `No Record` instead, with no legend below it.

### Outflow By Category Chart

The `Outflow by Category` pie chart groups expenses by transaction category for
the selected month. Each category is shown with a stable color so the chart is
easier to read across refreshes.

Income transactions are not included in this category spending chart. If the
selected month has no expenses to break down - including a month with income
but no spending - the chart shows the same grey `No Record` circle, with no
legend below it.

## Budgets

The dashboard includes a `Budgets` section and a `+ Add Budget` button.

Budget limits are monthly limits attached to transaction categories.

### Add A Budget Limit

1. Click `+ Add Budget`.
2. Choose an existing category or type a new category.
3. Enter the monthly limit.
4. Click `OK`.

Budget categories are normalized automatically. For example, `  food  ` becomes
`Food`.

Budget limits must be zero or greater. Invalid input keeps the dialog open and
shows an error message.

### View Budget Progress

Each budget appears as a progress row:

```text
Category: $spent / $limit
```

The progress bar is green when spending is within the limit and red when the
category is over budget.

If no budget limits are set, the dashboard shows:

```text
No budget limits set yet.
```

### Edit Or Delete A Budget Limit

Click an existing budget row to open the edit dialog.

In edit mode:

- The category is fixed.
- Change the monthly limit and click `OK` to save.
- Click `Delete` to remove the budget limit.
- Click `Cancel` to close without changing it.

To move a budget limit to a different category, delete the old limit and add a
new one.

## Transactions

The transaction section contains:

- Category filter
- From date filter
- To date filter
- `+ Add` button
- Transaction table

The table columns are:

- Date
- Description
- Category
- Direction
- Amount

Click table column headers to sort the table.

Unlike the dashboard charts, the transaction table starts from all transactions
in your record. Use the category and date filters to narrow what appears in the
table.

## Add A Transaction

1. Click `+ Add`.
2. Fill in the transaction fields.
3. Click `OK`.

Transaction fields:

- Date
- Description
- Amount
- Direction: `INFLOW` or `OUTFLOW`
- Category
- Payment Method

Categories and payment methods can be selected from existing values or typed
manually. Typed values are normalized automatically.

Examples:

- `  groceries  ` becomes `Groceries`
- `credit card` becomes `Credit card`

Invalid input keeps the dialog open and shows an error message.

Common invalid inputs include:

- missing date
- missing direction
- missing category
- missing payment method
- blank description
- non-numeric amount
- zero or negative transaction amount

## Edit Or Delete A Transaction

Click a transaction record in the table to select it. Double-click the record
to open the edit dialog.

In edit mode:

- Existing values are pre-filled.
- Change fields and click `OK` to save.
- Click `Delete` to remove the transaction.
- Click `Cancel` to close without changing it.

Editing a transaction keeps its internal id, so the same transaction remains
stable across saves and later edits.

## Filter Transactions

The transaction table can be filtered by category and date range.

### Category Filter

Use the category dropdown:

- `All Categories`: show every category.
- A specific category: show only transactions in that category.

### Date Filters

Use the `From` and `To` date pickers:

- `From`: hides transactions before this date.
- `To`: hides transactions after this date.

Dates can be selected from the picker or typed in this format:

```text
yyyy-MM-dd
```

Example:

```text
2026-09-01
```

The date range is inclusive, so transactions on the `From` and `To` dates are
included.

Filters can be combined. For example, selecting category `Food`, `From`
`2026-09-01`, and `To` `2026-09-30` shows only Food transactions in September
2026.

## Saving And Loading Data

BudgetMax loads saved data on startup and saves when the app closes.

Local data files:

- `data/budgetdata.json`: transactions
- `data/limits.JSON`: budget limits

If there are no budget limits, BudgetMax does not keep a `limits.JSON` file.

The `data/` folder is ignored by Git because it may contain personal budget
information.

## Current Limitations

- Data is saved on app close, not after every edit.
- Receipt upload and AI transaction parsing are not part of Phase 1.
- The dashboard is month-based; custom dashboard date ranges are not exposed in
  the UI yet.
- Budget limits are monthly and category-based.
