At the start of the project, I had some ideas of what I wanted the application to do, and what kind of features it should have. I decided to discuss the plan with Codex to fine-tune the structure, architecture, and design of this application at a higher level. This process initially involved in me just dumping all the ideas I have. From there, Codex did a brilliant job at synthesizing the content and posed follow-up questions and ideas. 

In the original prompt, I specified for the agent to NOT fill in gaps automatically. Instead, it should propose suggestions, offer different approaches with a comparison for me to decide. In the process, the LLM did make some assumptions about gaps in my definition. For instance, I did not specify that records should include a UUID. The agent caught that early on since an ID will be very useful for querying data later on. In these cases, the LLM's assumptions have been very helpful. However, there were also times the assumptions were not helpful. For instance, when I wanted to add a date range to my queries, the LLM defaulted to overloading the methods. I decided that it is better to reuse the old function definitions, just with optional date fields instead, to keep things lean. The most important thing with using agents is to always check thorugh what they are doing, and identify bloat. Since LLMs are trained on large open-source repos, it is understandable that some decisions may favour that of large-scale production software, which is not as relevant in the case of a personal project.

Sometimes the AI also did things that were stright up wrong, as I was not specific enough. For instance, the UUID was automatically coded as a user-input value, which does not make sense as users should not be concerned with such fields. I switched it to an auto-generated ID field instead.

Verification of output is a huge thing in this project. I relied on manual code reviews, which were useful in catching some implementation bugs, as suggested above. Taking inspiration from the sharing in class, I opted for a test-driven development workflow. This involved generating test cases surrounding a new feature, then procedurally adding features and checking that the requirements are fulfilled and the tests pass. This process was helpful in keeping changes contained and made reviews easier. UI verification is conducted manually and via fxml viewer like SceneBuilder. 

Prompts never followed a fixed structure. At the very start, I was using purely natural language and kept exact details vague as I was in the brainstorming stage. The artefact of this stage was a design plan for me to reference and keep myself on task. After confirming the exact structure of the application, I decided to be a lot more systematic, working on a small feature/fix at a time, and being much more detailed with my requests. Aided by the design plan, I specified exact functions and behaviors, including tests, for the agent to develop. For prompts that served as a follow-up/correction, I mainly tried natural language. Sometimes, as I was watching the thought process of the agent and realised it is veering off-course, or entering into some very long verification loop, I will interrupt it to clarify my intentions. For this specific project, the nature of the prompts did move from design > implementation > documentation as I transitioned between the different phases. For this small project, this works, but I wonder if it is really the most efficient workflow for larger projects. I would imagine in a HUGEE project, only defining the documentation at the end has many detrimental implications. For one, it hinders collaboration - the developer documentation should be present throughout so the various parties are in the knows. For two, writing the docs entirely at the end could result in inaccuracies from the agent's context window limitations/hallucination tendencies, especially when dealing with tens of thousands of lines of code. Moving to the next project, I intend to experiment with progressive documentation updates with the completion of each confirmed feature with the Agent.

Prompts are not always necessary. The clearest example will be the creation of the Gradle files. I was lazy and asked the agent at first, but it went around checking things that were not necessary, browsing content that were irrelevant and complicating the whole process. I ended up interrupting it and just entering the single line of command myself to generate the file. Fine UI adjustments were also easier by hand. Things like centering a header is just more straightforward than writing it out and waiting for the agent to do something. 

As Agents are naturally very "supportive" of the user, if I am not careful I could be led down a path that does not follow common software engineering principles. The biggest example of this was probably KISS and YAGNI. At the brainstorming stage, I had visions to include AI to parse receipts and enter records automatically. The agent happily went along with it and did not point out any issues with that implementation, even after I specified it is a starter project. In fact, it actively encoureaged me, saying that it is a great structure. Of course, what I view as a "starter project" and what the agent sees as one could be vastly different. Objectively, adding AI should not be a first milestone type of goal. In the end, I decided to just stick to manual inputs for the first release. KISS was also a big thing when it comes to coding decisions, with a small example being mentioned earlier about the choice of overloading functions as opposed to modifying existing functions to take in an optional date range. 

In the next project, aside from the change in documentation style, I will also be more mindful in the brainstorming stage to ask more questions and investigate the requirements of each feature and behavior in much more depth before asking the agent to implement things in order to reduce potential changes further. Keeping changes smaller, like I had attempted, worked well, but the later on I make changes, the more files it will touch and the larger the changes. As such, this ties in with my previous point on how I should clarify my own requirements a lot more prior to starting, to avoid such things from happening.

Three particular prompt examples are as follows:
1. The prompt I used when I revisited my original idea and wanted to critique its direction:
```markdown
Let's think through the plan step by step, and critique for its complexity as a first project. For design decisions, generate at least 2 other approaches to tackling the issue, of which can differ in complexity and level of functionality so we can compare and contrast, before deciding on the best approach.
An idea I have to start off is: for the part on gemini, maybe I should save it for later - focus on manual input first to keep things simple, and the project small - allowing me to build something that works faster. While gemini integration will be a huge improvement in usability, aiming for it as a first milestone is a bit of a stretch.
```
- I already knew that my old plan was too large, and I specifically asked the agent to critique it. This prevents the agent from being overly supportive
- I provided an example of a major issue I identified for the agent to reference and build on from it
- I specified I want the agent to conduct the critique step by step, and directly offer me multiple alternatives and options for design imperfections, essentially keeping me informed and in the loop.

This prompt successfully routed the agent into critique mode that identified seams, questionable design decisions and offered various approaches with pros and cons for me to evaluate. An excerpt is as follows:

```markdown
Approach 1 — Manual-first MVP, AI as Phase 2 (your idea)
Phase 1 ships: model, storage, ui (dashboard, category breakdown chart, budget bars, transaction list with manual add/edit/delete, filter/sort, category & budget management). No ai package, no receipt upload, no NL text box — the "+Add" button opens the manual editor directly. The right-column upload/text panels are simply absent from the UI until Phase 2 adds them.

Pro: Genuinely complete, demoable, useful app after Phase 1 — it's a real budget tracker, just without the AI shortcut for data entry. Cuts the highest-risk, least-familiar work (async HTTP calls off the JavaFX UI thread, external API error taxonomy, prompt engineering, gated-secret test infra) out of the first milestone entirely.
Con: The most distinctive/impressive feature ships later — if momentum stalls after Phase 1 (common on solo/course projects), the AI half might never land.
Approach 2 — Full scope, single continuous build (original spec, no formal phase gate)
Keep everything in one plan. The task order still naturally builds core CRUD/dashboard before AI (since AI needs transactions to exist conceptually), but there's no "declare victory and ship" checkpoint — it's all one push to the full feature set.

Pro: No spec rewrite, no risk of the AI half getting permanently deprioritized.
Con: Doesn't actually reduce first-project complexity — you still need to solve async API calls, error handling, and prompt engineering before you have anything working end-to-end, since "continuous" means no early stopping point. Doesn't address the concern you raised at all, just reorders tasks within one long push.
Approach 3 — Slimmer still: defer budget limits too, pure tracking first
Phase 1: transactions only (no budget limits/bars). Phase 1.5: add budget limits. Phase 2: AI.

Pro: Smallest possible first working slice.
Con: Budget limits are cheap once Category exists — one more small model class (BudgetLimit) plus an inline field in the category dialog and a progress-bar widget on the dashboard. It's not where the real complexity is, so splitting it out mostly adds process overhead (an extra phase boundary, extra doc updates) without meaningfully shrinking the hard part of Phase 1. It also means Phase 1 isn't really "a budget tracker" yet, undercutting the project's own name/identity.
My recommendation: Approach 1. The complexity that's genuinely risky for a first JavaFX/Gradle project — off-thread HTTP calls so Gemini requests don't freeze the UI, a typed exception taxonomy for network/auth/malformed-response failures, prompt design that reliably returns parseable JSON, and the gated-secret CI/test setup — is exactly the part Approach 1 defers. What's left for Phase 1 (JSON persistence with corruption recovery, JavaFX charts, table filtering/sorting, budget-vs-actual logic) is substantial but is "normal" first-project GUI/data work, not new categories of problem. Approach 3's cut doesn't target that risk at all, so it's not worth the extra phase.
```
Such a third-party view was helpful in keeping me grounded and guiding my development.

2. When I defined how I want a new feature to be built:
```markdown
Next, model an entire transaction. Each transaction should contain:
1. Date
2. Amount
3. Direction
4. TransactionCategory (if not in the preset is provided, it will run through the same normalisation to ensure consistency)
5. PaymentMethod (same as above, non-presets will run through normalisation)
6. Description
Steps:
1. Ideate on test cases with me. For each field, start with the tests for valid, invalid and boundary values.
2. Using the tests and test-driven-development, generate the code for a Transaction model
```
- Based on an earlier design plan, I dictated exactly what fields I want included, as well as how some behaviors should be like
- I tried to ask the agent to ideate on the test cases with me, which it did:
```markdown
For `Transaction`, I’d model it as an immutable `record`:

public record Transaction(
        LocalDate date,
        BigDecimal amount,
        Direction direction,
        TransactionCategory transactionCategory,
        PaymentMethod paymentMethod,
        String description) {
    ...
}

**Recommended Validation Design**
- `date`: non-null. No “future date” restriction unless you want one.
- `amount`: non-null and strictly positive, so `> 0`. This matches the earlier spec saying transaction amount must be positive.
- `direction`: non-null.
- `transactionCategory`: non-null. Constructor receives a `TransactionCategory`, so custom categories are already normalized by that class.
- `paymentMethod`: non-null. Same: custom methods are already normalized by `PaymentMethod`.
- `description`: non-null, trimmed, non-empty after trimming. Preserve user casing instead of category-style capitalization.

**Test Cases**
`date`
- valid: normal date, e.g. `2026-09-01`
- boundary valid: `LocalDate.MIN` or a very old date, if we only require non-null
- invalid: `null`

`amount`
- valid: `1.00`
- boundary valid: `0.01`
- invalid boundary: `0`
- invalid: `-0.01`
- invalid: `null`

`direction`
- valid: `Direction.INFLOW`
- valid: `Direction.OUTFLOW`
- invalid: `null`

`transactionCategory`
- valid preset: `new TransactionCategory("Food", true)`
- valid custom normalized: `new TransactionCategory("  groceries  ", false)` becomes `Groceries`
- invalid: `null`

`paymentMethod`
- valid preset: `new PaymentMethod("Cash", true)`
- valid custom normalized: `new PaymentMethod("  paynow  ", false)` becomes `Paynow`
- invalid: `null`

`description`
- valid: `"Lunch at cafe"`
- boundary valid: `"A"`
- valid with surrounding spaces: `"  Lunch  "` stored as `"Lunch"`
- invalid: `""`
- invalid: `"   "`
- invalid: `null`

One design question before I write the tests: should `Transaction` include an `id` now for future CRUD, or should I follow your six-field list exactly and leave identity for a later controller/storage slice?
```
- The agent was able to provide an overview of the class for me to conduct a first round of review, including suggestions that concretised my original specifications
- The agent proposed a set of basic test cases which I can build off of [given the very small nature of this class, I accepted the suggested test cases and proceeded with them]
- The agent identified a potential issue with the lack of ID, which may be important for future CRUD operations, an area which I genuinely missed out on. 
- Such an interaction allowed me to fine-tune my specifications and guide the agent better prior to implementation.

3. When I faced issues with the front-end, but the agent is unable to replicate the issue:
```markdown
The UI issue is persisting. could this be due to the addition of the in/outflow bar? caues the animation stopped after that. Is it because they are put into the same row, and the bar is affecting the animation somehow? animation was working fine at first
```
- I saw that the agent is struggling to replicate and identify the UI issue I am experiencing
- I knew when the issue emerged, and I also knew how the "bar" was added [since I reviewed it after all], and I do have an educated guess for what could have led to the UI refresh issue
- This pointed the agent in the right direction, and it was able to apply a fix much faster than what it was doing before.
```markdown
Your hypothesis was right. Confirmed fix, verified across four separate month transitions (forward, back to a $0 blank month, forward again) — all rendered correctly and immediately.

Root cause: I was calling .layout() on the two PieCharts individually and independently — one call in refreshInflowOutflowBreakdown, a separate call in refreshCategoryBreakdown — right after each chart's own data changed. JavaFX's layout system is strictly top-down: a parent decides its children's bounds, then children lay out within them. Forcing a child to self-layout on demand, before its shared parent HBox has had its own pass for that pulse, makes it resolve against bounds that haven't been finalized yet. Doing this twice in a row for two siblings in the same row compounds it. That's exactly why it broke specifically when the two pie charts landed in the same row together, and worked fine before that.

Fix: removed both individual .layout() calls, gave the Dashboard's root VBox an fx:id, and call root.layout() once, at the very end of refresh(), after all data (flow summary, both charts, budget bars) has already been updated. One clean top-down pass instead of two out-of-order bottom-up pokes.

compileJava, checkstyleMain, and test all still pass. The app's running now if you want to do your own pass over it.
```

AI-Use Declaration: A framework was generated by Codex, but all reflections are from me personally.
