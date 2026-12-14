---
name: spec
description: Spec-first workflow of the repositories of the [wip] suite. Write a complete, testable specification in docs/spec/ in the suite's one format before any code, get it approved, then keep spec and code bijective (every behaviour described, nothing described that does not exist) and trace every micro-decision. Use before implementing anything (feature, fix, refactor), when writing or reviewing a spec, when the user describes something to build, and when checking that a spec and the code say the same thing.
---

# Spec-first workflow

This skill is shared by the three repositories of the suite. It is maintained in SKOHscripts/wip, in
`.claude/skills/spec/`; the other repositories hold a copy that their CI compares with wip. Never edit a copy in
place: change the skill in wip, then refresh the copies (`docs/spec/shared-skills.md` in SKOHscripts/wip).

The suite has one spec format (decision 0004 of SKOHscripts/wip): the template is `template.md`, next to this file.
What differs from one repository to another is in that repository's `CLAUDE.md`, which always wins over this skill:

- how to **locate code** (a code map command, the source folders to search);
- the **test paths** and how a test **cites its requirement** (KDoc, docstring);
- the **checks** to run before pushing;
- where **user documentation** goes (site pages, feature catalogue) and in which languages;
- any **older spec format** still present, and the companion skills (screens, simulations).

Follow the steps **in order**, and don't write production code before step 3. A spec is complete when another
developer could implement it without asking a question, and a tester could write every test from it without reading
the code.

## 0. Search before designing

Never re-decide what is already decided.

1. Read the spec index (`docs/spec/README.md`, when the repository has one) and find the domains involved.
2. Locate the code with the code map of `CLAUDE.md` when there is one, then `grep -rn "<keyword>" docs/spec/` and the
   source folders: code comments carry the local "why".
3. Read the "Decisions and pitfalls" and "Out of scope" sections of each domain involved, and the decision files of
   `docs/decisions/` when the repository has them. If the request contradicts a recorded decision, **say so** and
   offer to reopen it explicitly. Never work around it silently.

## 1. Frame the need with the user

Before writing anything:

- **State your assumptions**: platform, users, data volume, permissions, what "done" means. Ambiguity resolved
  silently is the most expensive kind of bug.
- **Ask the questions** whose answers change the spec, in one batch. Give each one a recommended answer, so the user
  can reply "ok". Don't ask what the code or the existing specs already answer.
- **Turn vague words into measurable criteria.** For example, "fast" becomes "the list of 2,000 items renders in
  under 1 s". "Robust" becomes a list of error cases and the behaviour for each one. Then ask "are these the right
  targets?".
- **Size the change.** A small change is a few lines added to the existing domain spec. A project is a new spec,
  `docs/spec/<domain>.md`, added to the index. A spec covers one functional domain. Split one that covers two.

## 2. Write the spec

Copy `template.md`. Fill both parts, in this order, in English.

**Part 1, business need**: the "what" and the "why". No class or file names. Writing it is where the questions about
the content get asked, before any code.

- **Requirements** are numbered `R1`, `R2`… One observable behaviour each, written as "When <trigger>, <the tool>
  <response>". IDs are never renumbered or reused. A dropped requirement stays, marked "(withdrawn on YYYY-MM-DD:
  reason)".
- When the repository keeps an inventory of features with IDs (`CLAUDE.md` says so), a requirement cites the IDs it
  covers in plain text, not in a code span ("… (GRD-03, GRD-05)").
- Cover the **unhappy paths** for each requirement: empty input, huge input, duplicates, concurrent edits, an external
  service that is down or slow, an unauthorised user, malformed data, partial failure. Each one gets a defined
  behaviour that the user can see.
- Write **every default and every bound** ("26 weeks by default, ≥ 1"), every limit, and every unit.
- Add **non-functional requirements** only when they apply, and make each one measurable: performance budget,
  security and privacy (what data leaves the machine, who can see what), accessibility, i18n, compatibility,
  observability, retention.
- **Success criteria**: every requirement has at least one, and each criterion names the test that will prove it, as
  `<test file>::<test name>` in the test paths of `CLAUDE.md`. Name the test even before it exists. That is the
  contract.
- **Out of scope**: what a reader could expect and will not get, and why.
- Quote user-facing text in double quotes, exactly as it will appear.

**Part 2, technical solution**: the real "how".

- "Files covered" and "Traceability" cite the real paths in backticks. Code maps link files to specs through these
  citations, and their checks fail when one points at nothing.
- Data model and migrations, interfaces (routes, CLI, configuration keys with type, default and bounds), algorithms,
  error handling, security.
- **Decisions and pitfalls**: each entry gives what was chosen, why, the alternatives rejected, and the date.
- **Open questions**: allowed while drafting, and must be empty before the status says implemented.

**A spec that is not implemented yet** carries "Status: specified on YYYY-MM-DD, not implemented". It does **not**
modify existing specs. Instead, it lists "Impacts on existing specs" at the end, to report at implementation. This
keeps the registry bijective: existing specs keep describing the code that exists.

**A spec in an older format** (`CLAUDE.md` says which repositories still have some) stays as it is while nothing needs
to change in it. When it must change, it is **rewritten whole** in this format, in English, in the same pull request
as the change, and stays bijective with the code. Never one section in the new format and the rest in the old one.

### Self-review before showing the spec

- [ ] Each requirement is testable and unambiguous. No "fast", "simple", "user-friendly", "etc.", "and so on",
      "if needed", "appropriately".
- [ ] Each requirement has its unhappy paths, its success criterion and a named test.
- [ ] Defaults, bounds and units are written everywhere.
- [ ] Part 1 contains no implementation, and part 2 names real files.
- [ ] No contradiction with a recorded decision, unless that decision is reopened explicitly.
- [ ] Nothing private: no customer, employer, server name, internal URL or real data (the repositories are public).

## 3. Get approval

Show the user a short summary: requirements, key decisions, open questions. Then **wait for approval** before writing
production code. A small change to an existing spec can go ahead once you have stated it. A new spec cannot.

## 4. Implement

Write the tests named in the success criteria first, then the code that makes them pass. Each test that proves a
requirement starts its doc comment with the spec's domain and the requirement (`sync R3: …`), so code → spec is
greppable; the form of the comment is in `CLAUDE.md`. Keep the local "why" in code comments.

## 5. Trace in the spec (bijectivity)

Checklist before pushing:

- [ ] Every behaviour added or changed is described in part 1 **and** part 2.
- [ ] Nothing in the spec describes code that does not exist. Re-read each statement you touched and check the file
      name, function, default value and bound against the code.
- [ ] The checks of `CLAUDE.md` pass, code map and documentation site included when the repository has them; a file
      without a spec is a gap.
- [ ] The status is up to date ("not implemented" becomes "implemented in vX.Y.Z" or "implemented on YYYY-MM-DD"),
      and the open questions are empty.
- [ ] The "Impacts on existing specs" have been reported into those specs and then removed from the list.
- [ ] Micro-decisions made while coding (threshold, rounding, edge case, library pitfall) are in "Decisions and
      pitfalls", and the matching code comment carries the local "why".
- [ ] Every success criterion names a test that exists and passes.
- [ ] The spec index is up to date.
- [ ] A spec/code gap noticed on the way is fixed in the same change, in the spec or in the code. For a behaviour that
      is intended and tested, the code is the reference.

## 6. User documentation: only for a feature

- Users read the sites (decision 0002 of SKOHscripts/wip). A user-facing feature is documented where `CLAUDE.md`
  says, in the languages it names; the README only points to the site.
- A fix, a refactor or a technical decision is traced in the spec only, never on the site or in the README.

## Style of specs

- English, short sentences, no filler. Write dates as YYYY-MM-DD.
- Write defaults and bounds every time.
- A decision states what was chosen, why, and what was rejected.
- Cross-cutting references (architecture, design charter) are cited, not copied.
