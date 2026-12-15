# Branches, commits and pull requests

- **Before this:** [setup](../SETUP.md)
- **Afterwards you can:** make a change the way this project does
- **Plan task:** 6

## What and why

**Git** records the history of the files. A **commit** is one saved step. A **branch** is a separate
line of work, so unfinished changes do not disturb `main`, the version everyone trusts. A **pull
request** (PR) asks to merge a branch, and is where **CI** (a server that builds and tests) and a
reviewer check it.

```mermaid
flowchart LR
  M[main] --> B[new branch] --> C[commit] --> P[push] --> R[pull request] --> K{CI passes?}
  K -->|yes| G[merge into main]
  K -->|no| C
```

## Try it

This stays on your computer: nothing is pushed. Start with no unsaved changes (`git status`).

**Do, one line at a time:**

```bash
git switch -c docs/practice
echo "practice" > note.txt
git status --short
git add note.txt
git commit -m "docs(practice): add a note"
git log --oneline -1
git switch -
ls note.txt
```

**Expect:**

| After | You see | Why |
|---|---|---|
| `git status --short` | `?? note.txt` | Git sees a new file it is not tracking |
| `git commit` | `1 file changed, 1 insertion(+)` | The step is saved on your branch |
| `git log --oneline -1` | a short code and your message | The code identifies the commit |
| `ls note.txt` | `No such file or directory` | The file belongs to the other branch, not this one |

**Now do:** `git branch -d docs/practice`. **Expect** `error: the branch 'docs/practice' is not fully
merged`. **Why:** Git will not silently throw away a commit that exists nowhere else. Because this
is only practice, `git branch -D docs/practice` deletes it anyway.

## How this project does it

- Branch name: `<type>/LP-<task number>-<short-name>`, such as `feat/LP-07-first-message`.
- Commit message: `type(area): what it does`, such as `fix(spring): reject a blank objective`. The
  types say what kind of change it is: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `ci`.
- Push, open a PR, wait for CI, then merge. See [CONTRIBUTING](../../CONTRIBUTING.md).

Never commit passwords or keys. Deleting them later does not remove them from history.

## Check yourself

1. What is the difference between commit and push?

<details><summary>Answer</summary>A commit saves on your computer. Push copies commits to GitHub.</details>

2. CI fails on your PR. What do you do?

<details><summary>Answer</summary>Read the first failed step, fix it on the same branch, commit and push. CI runs again.</details>
