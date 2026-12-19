# Requirements methodology

The [project plan](../PROJECT_PLAN.md) defines phases and features. The [architecture](../ARCHITECTURE.md) establishes design constraints and experimental guarantees. This guide explains how to break a feature into verifiable increments of work. Each feature document holds the actual stories, requirements and acceptance criteria.

## Organizing the work

Refine one feature at a time. Start with F-012, use implementation and validation to expose gaps, and apply those lessons to the next feature. Validate Zork I first. When introducing Zork II and III, distinguish new content from changes required in the shared engine.

| Level | Question |
| --- | --- |
| Phase | What major objective are we pursuing? |
| Feature | What capability are we delivering? |
| Story | What coherent increment can we implement and verify? |
| Requirement | What must the system do or preserve? |
| Acceptance criterion (AC) | What observable outcome demonstrates compliance? |
| Implementation | How do we satisfy the requirement? |
| Test | How do we repeat the verification? |

Keep all stories for a feature in one file under `docs/requirements/`, named after the feature (for example, `F-012.md`). Do not create separate story files or duplicate the backlog here.

### Feature document

Use the feature ID and project plan title as the main heading. State the objective and scope, then identify relevant architectural constraints and dependencies. Include a story index with ID, linked title, classification and status. Link each entry to its story heading in the same file. Keep the index and story statuses synchronized.

Use the [story template](STORY_TEMPLATE.md) as a starting point. Adjust heading levels to fit the feature document. Omit empty optional sections.

## Story conventions

Give each story a stable ID and a descriptive title. Number stories within a feature and requirements and criteria within a story. Do not renumber existing IDs when work is reordered or reuse retired IDs.

| Item | Full reference | Within the story |
| --- | --- | --- |
| Feature | `F-012` | — |
| Story | `F-012-S01` | — |
| Requirement | `F-012-S01-R01` | `R01` |
| Acceptance criterion | `F-012-S01-AC01` | `AC01` |

Record **status**, **classification** and **dependencies** (story or feature IDs, or None). Use **Not started**, **In progress** and **Complete**. Use **Blocked** when progress cannot continue; record the blocker and what would resolve it. The ID already identifies the parent feature. Priority, estimates, sprint assignments and numbered tasks are not required.

### Classification

Choose the primary responsibility of the story. Split independently verifiable engine and content work rather than combining them under one label.

| Classification | Responsibility |
| --- | --- |
| Engine | Reusable simulation behavior independent of a specific game |
| Content | Game-specific definitions, descriptions, geography and behavior |
| Integration | Interactions across architectural boundaries |
| Validation | Checks of original behavior or architectural guarantees |
| Infrastructure | Build, configuration, tooling and development support |

These distinctions let us examine which additions to the trilogy required engine changes. Story counts alone do not measure implementation effort.

### Story content

1. **Description:** Explain the capability and why it matters. Use plain language; a persona narrative is optional.
2. **Requirements:** Number each obligation. Include relevant functional behavior, non-functional guarantees and architectural constraints.
3. **Acceptance criteria:** Use numbered Markdown checkboxes for observable, verifiable outcomes. Check each only after verification.

Add **Out of scope** when related work could blur ownership. For example, F-012 can represent a conditional route across the rainbow without implementing the sceptre (F-013) or the puzzle that enables crossing (F-014). Reference the owning feature rather than duplicating its requirements.

Use **References** for original source files, routines, manuals, research, architecture sections, decision records and related stories. For fidelity claims, identify the game and relevant source or release so the expected behavior can be checked.

Use **Implementation notes** for useful tasks, constraints or technical considerations, not a mandatory checklist. Use **Completion notes** for observations, deviations, unresolved issues and lessons learned. Record follow-up work explicitly; an unmet requirement cannot be waived by a completion note.

## Writing requirements and acceptance criteria

A requirement states an obligation. An acceptance criterion describes the evidence that satisfies it. Prefer one obligation per requirement and use “shall” for mandatory behavior. Specify outcomes rather than Java types, data structures or patterns unless the implementation choice is itself a documented constraint.

Use Given/When/Then when it clarifies the starting state, action and expected result. A direct assertion is sufficient for a simple invariant. Cover normal behavior, relevant boundaries, failures and unintended state changes. Consider isolation, determinism, observation filtering and tracing neutrality where applicable. Each requirement needs coverage, but requirements and criteria need not correspond one-to-one.

### Example: room identity

This example illustrates the format; it does not establish the F-012 backlog.

**Requirements**

- **R01** — Room identifiers shall be unique within a world definition.
- **R02** — Independent world definitions shall be able to reuse a room identifier.

**Acceptance criteria**

- [ ] **AC01** — Given two rooms with the same identifier in one world definition, validation reports the duplicate and identifies the conflicting ID (R01).
- [ ] **AC02** — Given two otherwise valid independent worlds that each define a room named `west-of-house`, both load successfully and each lookup returns the room belonging to the selected world (R02).

Reference local requirement IDs where coverage might otherwise be ambiguous. Use the full AC identifier in test display names or validation records when useful, for example `F-012-S01-AC01 — Duplicate room identifier is reported`. No custom test framework is required.

## Definition of done

Apply this checklist to every story rather than copying it into each entry.

- [ ] All requirements are satisfied and each acceptance criterion has been verified.
- [ ] Appropriate automated tests are implemented and pass; existing regression tests pass.
- [ ] Any necessary manual verification has reproducible steps and a recorded result.
- [ ] Applicable architectural constraints and experimental guarantees are preserved.
- [ ] Relevant documentation is current and known deviations from original behavior are recorded.
- [ ] The story and its index entry are marked Complete.

Mark a feature complete in the project plan only after its stories are complete and the combined behavior meets the feature objective.
