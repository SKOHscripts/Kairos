# Rules of the [wip] suite

These rules are shared by the three repositories of the suite: SKOHscripts/wip, SKOHscripts/hermes and
SKOHscripts/Kairos. Each repository's `CLAUDE.md` imports this file, then adds its own rules. **When the repository's
`CLAUDE.md` says otherwise, it wins.**

This file is maintained in SKOHscripts/wip, as `.claude/suite.md`; the other repositories hold a copy that their CI
compares with wip. Never edit a copy in place: change the file in wip, then refresh the copies
(`docs/spec/shared-skills.md` in SKOHscripts/wip).

## The suite

- Two tools, HERMES and Kairos, work together while each stays usable on its own; SKOHscripts/wip holds what both
  share, and nothing that belongs to only one of them (decision 0001 of SKOHscripts/wip).
- Shared code is a build dependency, never a service needed at run time, and neither tool reads the other's data or
  internals.
- Each tool pins what it takes from wip with one submodule at `wip/`; only the `.github/` templates and the shared
  `.claude/` files are copied, and checked against it (decision 0003 of SKOHscripts/wip). Cloud sessions do not
  initialise submodules: run `git submodule update --init` when a task needs `wip/`.

## Seeing what the owner does not see

HERMES must show the person who steers what they do not see, with the figures that prove it, and suggest what to do, on
one tracker or on several (owner, 2026-12-26). Whoever works in one of the three repositories, person or model, keeps
this in mind, for the product and in their own work.

- **In the product**: when a change adds data, a figure or a page, ask what it would let the tools point out by
  themselves, how often that would be right, and what it would change. Use machine learning and Monte Carlo wherever a
  replay on real history shows that they beat a simple count, and only there. What needs several trackers, or serves
  both tools, is said in the spec.
- **While working**: tell the owner, as you go and without being asked, what you see that they may not: a blocker nobody
  looks at, two issues that are the same work, a decision the plan contradicts, a cost that grows, a simpler way.
- **A suggestion has four parts**: the fact with its figure and its source, what it changes, what to do, and what it
  costs or risks. Without a figure, say that it is an intuition.
- **Few and useful**: three at most in an answer, the one that changes most first, at the end. With nothing worth it, say
  nothing.
- **The owner decides.** A suggestion outside the request is never carried out before their agreement. One they keep
  becomes an issue; one they refuse is recorded with its reason (§ Questions to the owner) and not made again unless
  its figures change.

## The four steps

Every contribution follows these steps, in this order (skill `spec`):

1. **Specify first.** Before implementing, write the spec in `docs/spec/`, in the one format of the suite (template of
   the `spec` skill): a few lines added to an existing domain spec for a small change, a new domain spec for a
   project. A new spec is approved by the owner before any code.
2. **Implement.** Write the tests named by the spec's success criteria first, then the code.
3. **Trace in the spec.** The spec stays **exhaustive and bijective** with the code: every behaviour of the code is
   described, and nothing in the spec describes code that does not exist. Small decisions that must not be re-decided
   go to its "Decisions and pitfalls"; the code comment carries the local "why".
4. **Document on the site if, and only if, it is user-facing.** Users read the sites, not GitHub (decision 0002 of
   SKOHscripts/wip): a README keeps only headings, one sentence and a link per user section. A fix, a refactor or an
   internal decision is traced in the spec only.

## Traceability

- **Bijectivity**: every behaviour of the code has a spec trace, and every spec statement matches real code. Fix a gap
  you notice in the same change.
- **Never re-decide** a recorded decision without reopening it explicitly. Search `docs/spec/`, `docs/decisions/`
  and the code comments before redesigning anything.
- Requirement IDs are stable, and each test that proves a requirement cites it at the start of its doc comment.

## Language

English for commits, pull requests, issues, review answers, specs and decisions. Each repository's `CLAUDE.md` says
the language of its code comments, its interface and its site.

## Public repositories

The three repositories are public. Never commit customer, employer or instance-specific data: no organisation names,
server names, internal URLs, ticket contents, tokens or real exports. Examples use invented data.

## Commits and pull requests

- **Commits** follow the `commit` skill: English conventional commits, `type(scope): description [#n]`, one logical
  change each, no AI attribution, no emojis. An issue of another repository is cited in the body as
  `SKOHscripts/<repository>#n`. The scopes are in each repository's `CLAUDE.md`.
- **Every change reaches `main` through a pull request**, whose title, description and review answers are in English
  and fill the repository's template.
- **Changelogs are written by Release Please**, in the three repositories, from the commit subjects: it keeps a
  release pull request open on `main`, the owner merges it, then starts the repository's release workflow. Nobody
  edits that pull request or `CHANGELOG.md` by hand. So a subject says what changes for whoever reads the changelog,
  and its type chooses the section; each repository's `CLAUDE.md` says which types it lists and where its version
  number comes from.

## Planning

- **Every action is an issue**, in the repository where the work happens. A choice to make is an issue labelled
  `decision`; work or a choice postponed on purpose also carries `deferred`. Nothing is left implicit.
- **Labels**: the common families (type, state, suite step) come from `.github/labels.json` in SKOHscripts/wip and are
  the same in the three repositories; domain labels stay local. Every issue gets one type, a state label while it
  cannot start (`needs-decision`, `needs-spec`, `deferred`), and its `suite: N` label when it belongs to the plan of
  the suite.
- **Order**: work of the suite plan is a sub-issue of its step's epic in SKOHscripts/wip; GitHub "blocked by" links
  give the order within and across steps. Milestones are each tool's versions or phases.
- When an issue is done: tick its "Done when" boxes and close it.

## Questions to the owner

The owner keeps a private register of open questions about the three repositories:
<https://github.com/SKOHscripts/dotfiles/issues/76>, readable only with access to that private repository.

- Before asking the owner a question, read the register: the answer may be there.
- Add every question that the conversation does not answer as a new row (number, date, repository, question, context
  and options, answer, state). The register is in French, the owner's language.
- When a question is answered, record the answer where it belongs (decision, issue, spec), then mark the row
  « appliquée » with the link. Never ask again a question that has an answer.
- A session that cannot reach the register asks the owner directly and says the question belongs in it.

## Licence

Code under the GNU Affero General Public License v3.0 or later, in the three repositories, so that code moves between
them without a licence change. Each repository's `CLAUDE.md` names any other licence it uses (documentation, assets).
