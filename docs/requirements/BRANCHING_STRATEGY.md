# Branching strategy

Project Zork uses one shared branch per feature and integrates completed features into `master` through pull requests with merge commits. The goal is to reconstruct how a feature evolved, from requirements through validation, without managing a branch for every story or contributor.

## Why this workflow fits Project Zork

The [project plan](../PROJECT_PLAN.md) defines the capabilities we deliver. The [requirements methodology](REQUIREMENTS.md) breaks each capability into stories with testable outcomes. A feature is a useful unit of integration; a story is a useful unit of traceability. They do not both need branches.

For example, a later researcher might ask whether adding Zork II geography required changing the shared engine. The feature merge identifies the integrated change. Its individual commits and the story classifications help distinguish engine changes from content additions. Commit messages should explain why an approach changed when the diff alone cannot.

| Alternative | When it helps | Why we chose differently |
| --- | --- | --- |
| Direct commits to master | Small changes that are ready to integrate immediately | Refinement and partial implementations can span several stories. A feature branch keeps that work off the stable baseline until reviewed. |
| GitFlow with development and release branches | Teams preparing a release while developing the next one | We do not currently maintain parallel release lines. Extra integration branches would add synchronization work without a separate release to protect. |
| Release → feature → story → individual branches | Multiple teams editing the same codebase concurrently | Our small collaboration needs fewer handoffs. Story IDs in commits provide traceability without repeated backmerges. |

Feature branches can drift from master and make reviews large. Push small, coherent changes, review progress by story, and integrate relevant changes from master before they accumulate. Revisit the strategy if sustained parallel work or independent releases justify additional branches.

## Naming branches

Keep `master` as the stable, integrated baseline. Name feature branches `feature/F-XXX-short-description`, using the exact feature ID and two or three lowercase, hyphen-separated words. For example, `feature/F-012-world-geography` corresponds to F-012 in the project plan.

The slash groups names in clients such as IntelliJ. It does not create a parent branch or determine ancestry. The starting commit determines what a branch inherits. Reserve the bare name `feature` for the namespace rather than creating a branch with that name.

Use `bugfix/F-012-exit-resolution` for a separate correction after integration or `experiment/agent-memory-retention` for exploratory work. These are optional namespaces, not mandatory stages. For an experiment, record the starting commit and hypothesis so the comparison can be reconstructed.

## Working on a feature

1. **Start from the current remote baseline.** Check for an existing feature branch before creating one. With a clean working tree, run the following for a new feature only:

   ```bash
   git fetch origin
   git switch -c feature/F-012-world-geography origin/master --no-track
   git push -u origin feature/F-012-world-geography
   ```

   If a collaborator already published the branch, fetch and use `git switch --track origin/feature/F-012-world-geography` on first checkout. If it already exists locally, use `git switch feature/F-012-world-geography`.

2. **Refine requirements on the branch.** Keep all stories in the feature document, such as `docs/requirements/F-012.md`. Commit scope decisions, acceptance criteria and changes to them alongside the work they govern.

3. **Commit by purpose.** Prefix feature-wide changes with `[F-012]` and story changes with the full story ID. A story can span multiple commits. Keep unrelated changes separate and use the commit body to record tradeoffs or unexpected results.

   ```text
   [F-012] Define geography requirements and scope
   [F-012-S01] Reject duplicate room identifiers within a world
   [F-012-S01] Verify independent worlds can reuse room identifiers
   ```

4. **Synchronize without rewriting shared history.** Fetch before integrating work from collaborators. If master has advanced, merge relevant updates with `git merge origin/master` from the feature branch, resolve conflicts, rerun affected tests and push. Avoid rebasing or force-pushing a shared branch.

5. **Review and validate.** Open a pull request from the feature branch into `master`. Summarize the feature, link its requirements, explain deviations and report verification results. Apply the [Definition of done](REQUIREMENTS.md#definition-of-done) to each story and verify the combined feature objective before marking it complete in the project plan.

6. **Merge and clean up.** Choose **Create a merge commit**. Verify that the feature tip is reachable from the updated remote master before deleting the merged branch. After remote deletion, `git fetch --prune origin` removes obsolete remote-tracking references, not local development branches.

## Reading the history

A squash merge would give master a single concise commit per feature but would not retain the original story commits as ancestors of master. A fast-forward would preserve those commits without an explicit feature boundary. A merge commit gives us both views, even after the feature branch is deleted.

```bash
git fetch origin
git log --first-parent --oneline origin/master
git log --oneline --fixed-strings --grep='[F-012-S01]' origin/master
```

The first log follows the integration history. The second finds commits mentioning a specific story. To inspect what a feature brought into master, replace `MERGE` with its merge commit SHA and run `git log --oneline MERGE^1..MERGE^2`. The first parent is the previous master tip; the second is the merged feature tip.
