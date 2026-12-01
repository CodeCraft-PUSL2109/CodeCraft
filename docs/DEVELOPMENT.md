# Development guide

How every member works on CodeCraft. Your own part is described in your guide in `docs/guides/`, and the API
between the services in `docs/API.md`. The short team rules are in `CONTRIBUTING.md`.

## 1. Set up your computer

- [ ] Accept the invitation to the GitHub organization (it is in your email, and as a banner on github.com).
- [ ] Install what you do not have yet:
  - **Git for Windows**: https://git-scm.com/download/win (the default options are fine).
  - **IntelliJ IDEA** (the free Community Edition is enough). Add **JDK 21** in it: **File > Project Structure >
    SDKs > + > Download JDK**, version 21, any vendor (for example Eclipse Temurin).
  - **Postman**: https://www.postman.com/downloads/ (make a free account and sign in).
- [ ] Turn off AI code completion in IntelliJ, so that no AI-written code slips into your files: **File > Settings >
  Editor > General > Inline Completion**, and clear the box for full-line suggestions (the menu can differ a little
  between versions). Do not use AI plugins such as GitHub Copilot or AI Assistant for this project.
- [ ] Tell Git who you are, with the **email of your GitHub account** (otherwise GitHub does not count your commits
  as yours):

  ```
  git config --global user.name "Your Name"
  git config --global user.email "the-email-of-your-github-account@example.com"
  ```

- [ ] Clone the repository into a folder that is not inside OneDrive. Copy its address from the green **Code**
  button on the repository's page, then in PowerShell:

  ```
  mkdir C:\projects
  cd C:\projects
  git clone <address of codecraft>
  ```

- [ ] Read the README (the architecture picture) and `docs/API.md` sections 1 to 3, so that you know how the whole
  system fits together.
- [ ] Open the folder `C:\projects\codecraft` in IntelliJ (**File > Open**, choose the folder). Each service is its
  own Maven project: right-click its `pom.xml` and choose **Add as Maven Project**.

## 2. Daily development setup

Everything runs on your PC, on localhost, started from IntelliJ:

1. Start your own service with the green arrow next to its `main` method. Until the discovery server is in `main`
   it warns that Eureka is not reachable; that is fine.
2. Test it **directly on its own port** in Postman or Swagger UI (`http://localhost:<port>/swagger-ui.html`). Where
   the contract needs a login, type the headers that the gateway would add yourself, for example `X-User-Id: 1`,
   `X-User-Name: alice` and `X-User-Role: STUDENT` (`docs/API.md` section 2).
3. Until a teammate's part is merged, mock it in your unit tests (Mockito), and make sure your running service
   answers as the contract says when it is missing (usually a 503 with a clear message). Your guide lists the
   services that yours works with.
4. As soon as a teammate's part is in `main` (`git switch main`, `git pull`), start theirs too. Once the discovery
   server and the gateway are merged, start `DiscoveryServerApplication` first and `ApiGatewayApplication` last, and
   test through the gateway (`http://localhost:8080/api/...`), with real login tokens once user-service is merged.
5. To try a teammate's work before it is merged, check out their branch in a second folder or ask them for a demo.

If your PC has 8 GB of memory, add `-Xmx256m` to each run configuration's VM options (**Run > Edit Configurations >
Modify options > Add VM options**), and start only the services you need.

## 3. Git workflow

Every change goes through a pull request; `main` is protected. Your guide says which pull requests you make; each
one has its own sub-issue on GitHub.

1. Start from the newest `main` and make a branch, named `member-<number>/<topic>`:

   ```
   cd C:\projects\codecraft
   git switch main
   git pull
   git switch -c member-3/grading-submit
   ```

2. Work in small steps. Each time something works, commit it, at least once on every day you work:

   ```
   git add grading-service
   git commit -m "Grade outputs in EXACT and TRIMMED mode"
   ```

   A good message says what the commit does. Not "update", "changes" or "final".
3. Push. The first push of a branch needs `-u`: `git push -u origin member-3/grading-submit`.
4. On the repository page press **Compare & pull request**, then use the arrow next to the green button to choose
   **Create draft pull request**. Fill in the template and write `Closes #` with the number of the sub-issue it
   completes, so that merging closes it. A draft shows the team your progress; keep pushing to it.
5. When it is finished and the **Build and test** check is green, press **Ready for review**. Under **Reviewers**
   choose a teammate whose part talks to yours, and post the link in the group chat.
6. If they ask for changes, commit them on the same branch and push again. The pull request updates itself.
7. When it is approved and the check is green, press **Merge pull request** (keep "Create a merge commit"), then
   **Delete branch**. GitHub closes the sub-issue, and the parent issue shows the progress.
8. For your next pull request start again at step 1 with a new branch name.

**Review your teammates' pull requests** within a day of being asked: pull their branch, build it, try it, read the
code and comment on anything unclear. An approval means "I checked it", not "I trust you".

**Conflicts** with `main`: see `CONTRIBUTING.md`.

**Tests:** run your unit tests before every push: right-click `src/test/java` in your service and choose **Run 'All
Tests'**, or run `.\mvnw.cmd test` in the service's folder.

## 4. Postman collections

Every member who builds endpoints keeps a Postman collection; your guide gives its name, file and requests.

1. In Postman make the collection. In its **Variables** tab add `baseUrl` = `http://localhost:8080/api`, and write
   every URL as `{{baseUrl}}/...`.
2. Write the requests and their tests **from the contract first**, before your code exists: that is how you learn
   the API. Then run it against your service; it must pass, which proves that you kept the contract. Until the
   gateway and user-service are merged, set `baseUrl` to your own port and add the X-User headers by hand; afterwards
   switch back to the gateway and real tokens.
3. For requests that need a login, register a fresh user inside the collection, with `{{$timestamp}}` in the username
   and email (for example `m3s{{$timestamp}}` and `m3s{{$timestamp}}@example.com`, with your member number) so that
   every run makes new users. In that request's **Scripts > Post-response** tab save `token` from the answer in a
   collection variable, and use it in later requests under **Authorization > Bearer Token** as `{{studentToken}}`. A
   tutor registers with `"role": "TUTOR"` and `"tutorCode": "tutor123"`. Save ids you need later in the same way.
4. Create the data you need inside the collection (a lesson, a submission) instead of relying on demo data.
5. Give every request at least two tests: the status code and one field of the answer (the **Snippets** list next to
   the script editor writes them for you).
6. Run the whole collection twice in a row: every test must pass both times. Take a screenshot of the run.
7. Export it (**...** next to the collection > **Export** > Collection v2.1) to the file your guide names, and commit
   it.

## 5. Rules: AI tools and the repository

The module allows AI tools only in an assistive role: A1 ideas, A2 planning, A3 code architecture, A4 research,
A5 the language of documents, A6 code review suggestions and A9 test ideas. It does **not** allow A7 (AI-generated
code, even "to learn from") or A8 (AI explaining errors or fixing your code).

| Allowed (note each use for the GenAI declaration) | Not allowed |
|---|---|
| Asking an AI tool for ideas and planning (A1, A2) | Asking an AI tool to write, complete or fix code (ChatGPT, Claude, Copilot, IntelliJ AI and similar) |
| Asking an AI tool how a service could be split into layers and classes, without code (A3) | Asking an AI tool for example code "to learn from" |
| Asking an AI tool to find documentation or articles (A4) | Copying code from anywhere without a comment that links to its source |
| Asking an AI tool to review your finished code and suggest improvements that you then make yourself (A6) | Pasting an error message into an AI tool and asking what is wrong |
| Asking an AI tool for more test cases or edge cases (A9) | Committing anything that you cannot explain line by line |

- Learn from official documentation, guides and your teammates: the Spring guides (https://spring.io/guides), the
  Spring Boot reference (https://docs.spring.io/spring-boot/) and Baeldung (https://www.baeldung.com). Code that you
  take from any outside source (documentation, Stack Overflow, a tutorial) needs a comment with its link above it.
- Keep a short private AI log (date, tool, what you asked, what you used it for) for the GenAI declaration.
- Change only the files you own (the table in `CONTRIBUTING.md`). If you need a change in someone else's file, ask
  them in their issue.
- The API contract is shared. To change it, open an issue, agree with the members it affects, and update
  `docs/API.md` in the same pull request as the code.
- Never commit `.env`, passwords or API keys. The repository is public.
- Keep your history honest: commit as you go, and do not delete and re-add files, squash commits, or commit someone
  else's work under your name. Attempts that did not work stay in the history.

## 6. If you are stuck

1. Compare your answer with the contract, field by field: the path, the status code and every JSON name.
2. Read your service's log in IntelliJ's Run window. A call through the gateway carries an `X-Request-Id`, which you
   can search for in the gateway's log and in yours.
3. Look it up: the Spring guides, the Spring Boot reference and Baeldung cover nearly every task in the guides.
4. Still stuck after 30 minutes? Comment on your issue with what you tried, the exact error text and a screenshot,
   and mention a teammate (type @ and their username). Do not paste the error into an AI tool: debugging help (A8) is
   not allowed.
