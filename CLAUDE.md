# Agent instructions

Only what a build check cannot enforce. If a rule here can become a check, move it there and delete it here.

## How we work

- The owner must be able to explain every part in an interview. Understanding comes before speed.
- Write the design and plan for a phase before its code. Then work through the steps without stopping.
- Stop only for something the owner must decide or provide, such as accounts, money or publishing.
- Record each step in the learning note for its phase in `docs/learning/`: what we did, why, how it works, whether it is production practice, common mistakes, and the interview angle.
- End each phase with scenario questions and answers in `docs/interview/`.
- Use simple English and short sentences. Explain a technical word the first time it appears.
- Check versions and cloud facts on official sites, not from memory. Record the date.
- If something fails, find the cause before trying again.

## Code

- Follow `docs/engineering-standards.md`.
- Copy the shape of the Catalog service. To change a pattern, suggest it first.
- Show proof that a change works: test results, and a real request and response.

## Git and documents

- Commit in small, logical steps with linear history. Every commit builds. Ask before pushing or opening a pull request.
- No "Co-authored-by" lines. No AI-sounding wording. No em dashes.
- Do not add Markdown files that were not asked for.

## Where things are

- Current plan: `docs/plans/`
- Service boundaries and flows: `docs/architecture/`
- Why we chose something: `docs/decisions/`
