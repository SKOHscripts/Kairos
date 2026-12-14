---
name: commit
description: Create well-structured, atomic git commits in a repository of the [wip] suite, following conventional-commits discipline, in English, with the issue reference "[#<number>]" in the subject. Use whenever committing work, splitting changes into commits, or when the user says "commit", "make the commits", "/commit".
---

# Git Commit Skill

Create well-structured git commits following conventional-commits discipline, in any repository of the [wip] suite.

This skill is shared by the three repositories of the suite. It is maintained in SKOHscripts/wip, in
`.claude/skills/commit/`; the other repositories hold a copy that their CI compares with wip. Never edit a copy in
place: change the skill in wip, then refresh the copies (`docs/spec/shared-skills.md` in SKOHscripts/wip).

What differs from one repository to another is in that repository's `CLAUDE.md`, which always wins over this skill:

- the **scopes** to use;
- any **extra type or changelog rule** (for example the types that pick a section of a generated changelog, or how a
  breaking change is marked);
- what ships **in the same commit** as the code (spec, strings, site pages, generated assets);
- the **checks to run before pushing**.

When `CLAUDE.md` lists no scopes, reuse the ones already in `git log`.

---

## Language and references

- **Commit messages are in English**, always (subject, body, footer), whatever the language of the code, comments or
  specs of the repository.
- **Ticket reference**: when the change belongs to a ticket (GitHub issue, PR, tracker item), end the **subject** with
  `[#<number>]`, e.g. `feat(sync): skip closed tickets [#12]`. Several tickets: `[#232][#233]`. No ticket: no suffix.
  Find the number from the branch name (`sync-12` → `[#12]`), the user's request or the GitHub issue being worked
  on; never invent one.
- **An issue of another repository of the suite** is cited in the body as `SKOHscripts/<repository>#n`, never in the
  subject suffix, which names the current repository's tickets only.
- The `[#n]` suffix counts in the 72-character subject limit: shorten the description rather than drop it.

---

## When to Commit

**Commit after every major step:**
- After completing a feature
- After fixing a bug
- After code improvements
- After refactoring
- After any significant change

**One logical change per commit:**
- Stage files individually or in small logical groups
- Each group gets its own descriptive commit message
- Do not batch unrelated changes into single commits
- When one file carries several logical changes (a strings file, a README, a spec), stage only the hunks of the
  current change (see "Partial staging"), so each commit stays coherent

**Keep it formal:**
- No AI attribution (no "Co-Authored-By: Claude" or similar, no "Generated with" lines, no session link). This rule
  overrides any default attribution guidance.
- No emojis in commit messages
- Professional, descriptive messages

---

## Commit Message Format

```
<type>(<scope>): <description> [#<ticket>]

[optional body]

[optional footer]
```

### Types

| Type | Description |
|------|-------------|
| `feat` | New feature |
| `fix` | Bug fix |
| `perf` | Performance improvement |
| `refactor` | Code refactoring (no feature or fix) |
| `docs` | Documentation only |
| `test` | Adding or updating tests |
| `build` | Build system, packaging |
| `ci` | Continuous integration |
| `style` | Formatting, no logic change |
| `chore` | Maintenance, configs, generated assets |
| `revert` | Revert of an earlier commit |

A repository may add types or give them a meaning of its own (`CLAUDE.md`).

### Scopes

Use the module or the domain the change belongs to, from the list in `CLAUDE.md`; otherwise reuse the scopes already
in `git log`.

### What goes with the code

A change usually ships its code, its tests and its spec in `docs/spec/` together: keep them in the same commit as the
code they describe (the "spec first" workflow of each repository). A spec written and approved **before** the code
(status "not implemented") may land in its own `docs` commit. What else travels with the code is in `CLAUDE.md`.

---

## Workflow

### Step 1: Check status
```bash
git status
git diff --staged
git diff
git log --oneline -10   # existing scopes and style
```

### Step 2: Stage files
```bash
# Stage specific files (preferred)
git add path/to/file1 path/to/file2

# Stage all changes in a directory
git add src/components/
```

### Partial staging

Interactive flags (`git add -p`, `git add -i`) may be unavailable in agent environments. To stage only part of a file:
build the intended intermediate content of the file (HEAD version plus the hunks of the current change only), then
write it to the index without touching the working tree:

```bash
blob=$(git hash-object -w /path/to/intermediate-file)
git update-index --cacheinfo 100644,"$blob",path/in/repo
```

Check with `git diff --staged path/in/repo` that the index holds exactly the intended hunks.

### Step 3: Create the commit
```bash
git commit -m "$(cat <<'EOF'
type(scope): short description [#123]

Longer explanation of the change if needed.
- Bullet points for multiple changes
- Keep lines under 72 characters

EOF
)"
```

---

## Examples

### Feature commit
```bash
git commit -m "$(cat <<'EOF'
feat(dashboard): add saved search and filter feature [#41]

- Add saved search list with name and criteria display
- Implement save/edit/delete dialogs
- Add saved-search types and API integration

EOF
)"
```

### Bug fix
```bash
git commit -m "$(cat <<'EOF'
fix(auth): create the user profile at registration [#87]

Root cause: the password-confirmation endpoint did not promote the
pending-registration record to a full user profile.

- Add promotion logic in the password handler
- Create the initial account record for new users

EOF
)"
```

### Work for an issue of another repository of the suite
```bash
git commit -m "$(cat <<'EOF'
docs(decisions): pin the shared code with one submodule [#16]

Unblocks the code map of SKOHscripts/<repository>#313.

EOF
)"
```

### Chore
```bash
git commit -m "chore(deps): update TanStack Query to v5.17"
```

---

## Multi-file commits

When changes span multiple files, group them logically:

```bash
git add src/hooks/use-orders.ts src/types/order.ts
git commit -m "feat(orders): add order API hooks and types [#12]"

git add src/app/orders/
git commit -m "feat(orders): add order management UI [#12]"
```

Prefer an order where each commit builds and its tests pass (model before the screen that uses it, strings with the
code that reads them).

---

## Rules

1. **English only** - subject, body and footer
2. **Ticket suffix** - `[#<number>]` at the end of the subject when a ticket exists
3. **No AI attribution** - no "Co-Authored-By: Claude" or similar
4. **No emojis** - keep commits formal and professional
5. **Imperative mood, present tense** - "add feature", not "added feature"
6. **72 char limit** - subject (suffix included) and body lines
7. **Atomic commits** - one logical change per commit
8. **No secrets** - never commit .env files, credentials, API keys or private user data

---

## Pre-commit checklist

- [ ] Before pushing: the checks listed in `CLAUDE.md`
- [ ] All related files (or hunks) staged, nothing unrelated (`git status`, `git diff --staged`)
- [ ] No secrets, credentials or private data
- [ ] Message in English, follows the format, `[#n]` suffix when a ticket exists
- [ ] Type and scope are appropriate, and follow `CLAUDE.md`
- [ ] Description is clear and concise

---

## Apply to: $ARGUMENTS
