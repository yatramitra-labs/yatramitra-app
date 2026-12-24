# Contributing to YatraMitra

## 1. Start from an issue
Every change starts with an issue (Bug report or Change request).
Pick an issue from the YatraMitra Delivery board.

## 2. Branch naming
type/<issue-number>-short-description
Examples: feat/12-hotel-filter, fix/15-route-timeout, docs/3-contributing-guide
Types: feat, fix, docs, chore, refactor, test, ci

## 3. Commits
- Use Conventional Commits: feat: ..., fix: ..., docs: ..., chore: ...
- Every commit must be signed (main only accepts verified commits)
- Never commit secrets, keys or .env files

## 4. Pull requests
- Open a PR into main and fill in the PR template
- Write "Closes #<issue-number>" in the description
- CODEOWNERS adds the right team as reviewer
- 1 approval is needed, and all review comments must be resolved
- Merge with "Squash and merge" and delete the branch

## 5. After merge
git switch main && git pull && git fetch --prune
git branch -D <your-branch>

## 6. Local checks (one time per laptop)
python -m pip install pre-commit
pre-commit install

Never use git commit --no-verify to skip the checks.

## 7. Troubleshooting (Windows, Git Bash)

### npm ci fails with ERR_INVALID_ARG_TYPE
Cause: the ComSpec variable is empty in Git Bash, so npm cannot run package install scripts.
Check: echo "$ComSpec"
Fix: add this line to ~/.bashrc, then open a new Git Bash window:
[ -z "$ComSpec" ] && export ComSpec='C:\Windows\System32\cmd.exe'

### npm ci fails with EPERM on node_modules
Cause: another program (VS Code, a dev server, Explorer, antivirus) is holding files.
Fix: close them, run rm -rf node_modules inside frontend, then run npm ci again.
