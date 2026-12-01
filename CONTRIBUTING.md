# How we work

Your guide in [`docs/guides/`](docs/guides/) has the full steps for your part, and your GitHub issue and its
sub-issues track them. The setup, the Git workflow and the AI rules are in
[`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md). This page is the short version of the team rules.

## Rules

- **Write your own code.** AI may help with ideas, planning, research, reviewing finished code and test ideas. It may
  not write, complete or debug code (brief: A7 and A8 not allowed). Turn off IntelliJ's AI completion. Keep a short
  log of your AI use for the report.
- Code taken from documentation or a tutorial gets a comment with its link.
- Never commit `.env`, passwords or API keys: this repository is public.
- Change only your own files. Need a change elsewhere? Ask the owner.

## Who owns what

`static/` means `api-gateway/src/main/resources/static/`.

| Member | Owns |
|---|---|
| 1 | `discovery-server/`, `api-gateway/` (not `static/`), `ide-service/`, `docker-compose.yml`, Dockerfiles, `.github/workflows/` |
| 2 | `lesson-service/`; `static/index.html`, `static/tutor.html`, `static/js/common.js`, `static/css/style.css` |
| 3 | `grading-service/`; `static/lesson.html` |
| 4 | `user-service/` except Member 8's files; `static/login.html`, `static/register.html` |
| 5 | `leaderboard-service/` except Member 7's files; `static/snapshots.html` |
| 6 | `ai-tutor-service/`; `static/js/hints.js`, `static/css/hints.css` |
| 7 | In `leaderboard-service/`: the ranking strategies and the leaderboard endpoints; `static/leaderboard.html` |
| 8 | In `user-service/`: the profile statistics classes; `static/profile.html` |

## Pull requests

1. Branch from the latest `main`: `git switch main`, `git pull`, `git switch -c member-3/grading-submit`.
2. Commit small working steps with clear messages, and push.
3. Open a pull request and write `Closes #<sub-issue>` with the number of the sub-issue it completes.
4. When **Build and test** is green, ask a teammate to review. Merge after approval.

**Conflicts:** run `git fetch origin` and `git merge origin/main` on your branch, fix the files IntelliJ shows under
**Git > Resolve Conflicts**, then commit and push. Ask the owner before changing their file.

**Reviewing:** run the code, check it matches `docs/API.md` and has tests, and ask about anything you don't understand.

## API changes

`docs/API.md` is the contract between services. To change it, agree with the members who use that endpoint and update
the file in the same pull request as the code.
