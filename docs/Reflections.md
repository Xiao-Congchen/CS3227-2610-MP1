# Reflection Framework

This framework uses the BudgetMax prompt record as evidence for reflecting on
how the project was developed with LLM support. Each section can be answered
with concrete examples from `logs/PromptSummary.md`, the generated code, the
tests, and the documentation changes.

## 1. Why Was The Prompt Formulated That Way?

Use this section to explain the intention behind each major prompt.

Guiding questions:
- What was I trying to achieve at that point in the project?
- Was the prompt asking for design thinking, implementation, testing, review,
  or documentation?
- Did I constrain the LLM deliberately, such as "work one by one", "stop after
  each step", "prefer TDD", or "ignore UI files"?
- Did the prompt provide enough context about architecture, tools, and scope?

BudgetMax examples to consider:
- The initial project overview was detailed because Gradle, JavaFX, layered
  architecture, org.json storage, and no AI dependencies were all important
  constraints.
- The "work one by one" instruction was used to keep model development small,
  reviewable, and easier to verify.
- Later prompts became more specific when earlier outputs revealed design
  choices that needed correction, such as UUID handling, javadoc suppression,
  storage timing, and analytics API shape.


At the start of the project, I had some ideas of what I wanted the application to do, and what kind of features it should have. I decided to discuss the plan with Codex to fine tune the structure, architecture, and design of this application at a higher level. This process initially involved in me just dumping all the ideas I have. From there, Codex did a brilliant job at synthesizing the content, and posed follow-up questions and ideas. 

In the original prompt I specified for the agent to NOT fill in gaps automatically, instead, it should propose suggestions, offer different approaches with a comparison for me to decide. 


## 2. What Assumptions Did The LLM Make?

Use this section to identify where the LLM filled in gaps.

Guiding questions:
- What did the LLM infer from common project conventions?
- Which assumptions matched the intended design?
- Which assumptions needed correction?
- Did the LLM assume more automation, abstraction, or completeness than was
  actually needed?

BudgetMax examples to consider:
- It initially treated persistence as closer to auto-save or snapshot recovery
  before the prompt narrowed it to save-on-close and load-on-open.
- It used overloads for analytics before the prompt clarified that nullable
  optional filters were preferred for a simpler UI-facing API.
- It assumed javadocs were useful until the project suppression choice made
  obvious javadocs unnecessary.

## 3. What Did It Get Wrong?

Use this section to separate genuine mistakes from acceptable design
alternatives.

Guiding questions:
- Did the LLM implement a behavior that contradicted the prompt?
- Did it add unnecessary complexity?
- Did it misunderstand a domain rule?
- Did it miss a UI behavior that was only visible by reading the FXML or
  controller code?

BudgetMax examples to consider:
- UUIDs were initially user-provided in the model before being corrected to
  auto-generated ids with a restore path only for storage.
- The first analytics interface used overloads, but the simpler nullable
  filter API was a better fit for the UI.
- Documentation needed follow-up clarification that dashboard pie charts are
  monthly-only while the transaction table shows all records with filtering.

## 4. How Did I Verify The Result?

Use this section to document the evidence used before accepting each change.

Guiding questions:
- Did I run unit tests, full Gradle tests, or build checks?
- Did I inspect generated JSON files, UI FXML, or documentation text?
- Did I compare behavior against the original requirement?
- Was verification automated, manual, or both?

BudgetMax examples to consider:
- Model and storage slices were verified with targeted JUnit tests and the full
  Gradle test/build tasks.
- TDD was used for `Direction`, category normalization, `BudgetLimit`,
  `Transaction`, storage, analytics, and the controller integration point.
- Documentation changes were verified by reading the updated sections and, for
  UI documentation, cross-checking the UI controllers and FXML files.
- UI layout changes were verified with `./gradlew test`, but still benefit
  from manual visual inspection because layout correctness is partly visual.

## 5. How Did The Prompt Evolve?

Use this section to trace how broad ideas became precise implementation
instructions.

Guiding questions:
- Which prompts started broad and became narrower?
- Which prompts corrected the previous output?
- Which prompts added missing constraints after seeing the implementation?
- Did the conversation move from product design to implementation to
  documentation?

BudgetMax examples to consider:
- The project began as an AI-assisted budget tracker, then shifted to a
  manual-first Phase 1 to reduce complexity.
- The model evolved from general categories to separate transaction categories
  and payment methods.
- Persistence evolved from a general snapshot idea into two simple JSON
  storage classes: transactions and budget limits.
- Analytics evolved from basic totals to period-aware queries and then to one
  compact nullable-filter API.
- Documentation prompts came after enough UI and backend behavior existed to
  describe the product accurately.

## 6. When Was Prompting Less Effective Than Manual Work?

Use this section to identify places where direct inspection or human judgment
was more reliable than another prompt.

Guiding questions:
- Was the issue visual, contextual, or dependent on local project state?
- Did manual reading of files reveal something a prompt could easily miss?
- Did the LLM need correction because the intended behavior was obvious only
  from using the app?
- Would a smaller manual edit have been faster than asking for a generated
  redesign?

BudgetMax examples to consider:
- Fine UI layout adjustments, such as removing one label or right-aligning a
  button, were simple FXML edits once the exact file was inspected.
- User guide accuracy depended on reading the actual UI controllers, not just
  assuming the intended feature list from the design spec.
- Deciding that pie charts and transaction records needed clearer distinction
  came from product understanding and likely manual UI review.

## 7. What Engineering Judgement Was Still Required?

Use this section to show where the human and LLM had to make trade-offs.

Guiding questions:
- What was kept simple on purpose?
- What was deferred to avoid unnecessary risk?
- Which APIs were shaped for future UI compatibility?
- Which design choices balanced correctness, maintainability, and course
  project scope?

BudgetMax examples to consider:
- Deferring AI integration kept Phase 1 achievable while preserving an
  architecture that can support Phase 2 later.
- Using immutable model objects and pure analytics functions kept business
  logic testable and separate from JavaFX.
- Keeping JSON storage hand-rolled with `org.json` matched the project
  constraints and avoided hidden framework complexity.
- Returning one-item lists for filtered analytics preserved compatibility with
  UI views that expect list-like results.
- The controller owns ObservableLists and mutations so the UI can bind to
  state without directly mutating domain collections.

## 8. What Would I Do Differently Next Time?

Use this section to convert the reflection into future process improvements.

Guiding questions:
- What context should be included earlier in the prompt?
- Which constraints should be stated before implementation starts?
- Which verification steps should be planned up front?
- Where should the prompt ask for alternatives before code is written?
- What should be documented immediately to avoid drift?

Possible improvements:
- State API style preferences earlier, such as preferring nullable optional
  filters over method overloads for UI-facing query methods.
- Clarify persistence timing before designing storage behavior.
- Specify which documentation files should be updated as part of each visible
  feature.
- Separate visual UI changes from backend changes so verification can include
  both automated tests and manual screenshots or app inspection.
- Continue using small, reviewable increments, because the strongest prompts
  in this project were the ones that constrained scope and required
  verification before moving on.

## Three Prompt Case Studies

### 1. Phasing Revision: Manual-First MVP, AI Deferred

This prompt was interesting because it changed the project from an ambitious
AI-assisted budget tracker into a more achievable Phase 1 product. The
original idea included receipt uploads, natural-language transaction entry,
Gemini parsing, API-key handling, manual review of parsed results, dashboard
analytics, persistence, and JavaFX UI work. That was useful as a long-term
vision, but it was too much risk for the first working version.

The prompt was formulated as a critique request rather than a direct
implementation request. It asked the LLM to think through the plan step by
step, compare alternatives, and explain complexity trade-offs. That mattered
because the goal was not simply to generate code. The goal was to decide what
scope would make the project shippable.

The LLM made a helpful assumption that the original architecture could still
support AI later if the AI-specific code stayed isolated. This assumption
worked because the design already separated model, storage, controller, UI,
and future AI responsibilities. The main outcome was that Phase 1 became a
manual-entry app with budget limits and analytics, while Gemini integration
became Phase 2.

This prompt shows that prompting was effective for architectural judgement and
scope negotiation. The useful part was not that the LLM picked the user's
suggestion automatically, but that it compared the user's idea against other
possible cuts. Deferring budget limits as well was considered, but rejected
because budget limits were relatively cheap and central to the app's value.

The verification here was mostly design verification rather than code
verification. The result was checked by updating the design spec to clearly
mark Phase 1 and Phase 2 responsibilities. The prompt evolved from "what
should the app do?" into "what is the smallest complete product worth
building first?"

What I would do differently next time: I would explicitly ask for a risk table
earlier, especially separating technical risk, UI risk, testing risk, and
scope risk. That would make phase decisions easier to justify later in the
developer guide and reflection.

### 2. Transaction Model: Adding Id And Correcting UUID Ownership

The transaction model prompt was interesting because it exposed the difference
between field completeness and ownership of data generation. The user first
asked for a transaction with date, amount, direction, transaction category,
payment method, and description. Then the user added that an id should be
included. The LLM initially treated id as a normal constructor field, which
was technically complete but not ideal for application design.

The prompt was formulated field-by-field because transaction is the core
domain object. Each field needed valid, invalid, and boundary-value tests:
positive amounts, null fields, custom categories, custom payment methods,
trimmed descriptions, and so on. This was a good fit for test-driven
development because the domain rules were explicit and testable before the
implementation existed.

The LLM's main wrong assumption was that if a transaction has an id, callers
should provide it. The user corrected this with the instruction that UUIDs
should be auto-generated or auto-incremented, not user-provided. That led to a
better separation: normal app code creates new transactions with generated
ids, while storage uses a restore path to preserve ids loaded from JSON.

This is a strong example of engineering judgement still being required. An id
is not just another data field. It affects editing, deletion, persistence, and
whether two transactions can be reliably distinguished after saving and
loading. The restore method was a compromise: it avoids exposing id assignment
to normal callers while still allowing persisted transactions to round-trip.

Verification was both automated and conceptual. Unit tests checked transaction
validation and id behavior. Later storage tests checked that ids could survive
a save/load cycle. The prompt evolved from "include an id" to "the model owns
new ids, storage restores old ids."

What I would do differently next time: I would specify field ownership in the
initial model prompt. For example: "Id should be generated internally for new
transactions, but storage must be able to restore existing ids." That would
avoid a predictable ambiguity.

### 3. Period-Aware Analytics: From Overloads To Nullable Filters

The analytics prompt was interesting because the first implementation worked,
but the API shape was not the best fit for the UI. The user wanted analytics
to answer several combinations: all expenses, expenses for a category,
expenses for a month or period, and expenses for both a period and category.
The LLM responded by adding overloads, which is a common Java approach for
optional parameters.

The follow-up prompt challenged that design: "can't we just use optional field
range?" This was effective because it focused on API ergonomics instead of
only behavior. The behavior was already clear, but the integration surface
needed to be easier for the JavaFX controller and UI code to use.

The LLM assumed compatibility meant preserving multiple method shapes. The
user reframed compatibility around having one accessor where omitted filters
mean the full range or all categories. That produced a cleaner controller seam:
`null` period means all dates, `null` category or payment method means all
groups, and supplying both gives the strictest query.

This prompt also shows how requirements can evolve after seeing an
implementation. The first solution satisfied the feature list, but the second
solution better matched how the UI would call the analytics layer. The
engineering judgement was deciding that nullable filters were acceptable here
because the meaning of `null` was simple, documented, and consistent across
all analytics methods.

Verification came from updated tests across the model and controller layers.
The tests needed to cover equivalent query partitions: no filter, category
only, period only, and both category plus period. This was more valuable than
testing every overloaded method because the final design reduced the number of
public access paths.

What I would do differently next time: I would ask for the intended caller
shape before implementing the analytics API. A useful prompt would be:
"Design the analytics methods from the JavaFX controller's perspective first,
then implement the model functions behind that seam."

## Reflection Entry Template

Copy this template for each major development episode.

```markdown
### Prompt / Episode

**Original prompt:**

**Why was it formulated that way?**

**Assumptions the LLM made:**

**What it got wrong or overcomplicated:**

**How I verified the result:**

**How the prompt evolved afterward:**

**Where manual work was more effective:**

**Engineering judgement required:**

**What I would do differently next time:**

**Evidence used:**
- Prompt summary entry:
- Code or documentation files:
- Tests or commands run:
```
