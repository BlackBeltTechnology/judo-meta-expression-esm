# Development Versioning and Branch Handling

This document describes the branching strategy, version numbering, and CI/CD pipeline workflows used in this project. The strategy is based on [GitFlow](https://www.atlassian.com/git/tutorials/comparing-workflows/gitflow-workflow).

## Branch Strategy

The repository uses a structured branching model where each branch type has a specific purpose and lifecycle:

```mermaid
gitGraph
    commit id: "init"
    branch develop
    checkout develop
    commit id: "dev-1"
    branch feature/JNG-1
    commit id: "feat-1a"
    commit id: "feat-1b"
    checkout develop
    merge feature/JNG-1 id: "merge-feat-1"
    branch feature/JNG-2
    commit id: "feat-2a"
    checkout develop
    merge feature/JNG-2 id: "merge-feat-2"
    branch release/1.0-beta1
    commit id: "rc-1"
    branch bugfix/JNG-4
    commit id: "bugfix-4"
    checkout release/1.0-beta1
    merge bugfix/JNG-4 id: "merge-bugfix"
    checkout develop
    merge release/1.0-beta1 id: "merge-release"
    checkout master
    merge release/1.0-beta1 id: "release-1.0"
```

| Branch Pattern | Base Branch | Purpose |
|---------------|-------------|---------|
| `develop` | — | Main development branch. Contains the latest development sources of the active version. All features merge here. |
| `feature/JNG-<number>_<summary>` | `develop` | New feature development. Named after the JIRA ticket. Merged back into `develop` when complete. |
| `(release/)X.Y-betaN` | `develop` | Release candidate branches. The `release/` prefix is reserved for CI automation. Created when preparing a new release. |
| `bugfix/JNG-<number>_<summary>` | `release/*` | Bug fixes discovered during release testing. Applied to the release branch and must also be applied to `develop` and any newer release branches. |
| `support/JNG-<number>_<summary>` | `release/*` | Minor enhancements to a previous release. Merged back to the release branch when the update is ready. |
| `master` | — | Contains the latest released (production) sources of the active version. Only receives merges from release branches. |

## Version Numbers

Version numbers follow semantic versioning with these rules:

| Event | Version Change | Example |
|-------|---------------|---------|
| Start a `feature/` branch | No version change | Inherits from `develop` |
| Start a `release/` branch | Increment 2nd number on `develop` | `1.0` → `1.1` on develop |
| Start a `bugfix/` branch | No version change | Inherits from release branch |
| Start a `support/` branch | Increment 3rd number | `1.0.0` → `1.0.1` |
| Start a `hotfix/` branch | Increment 4th number | `1.0.0.0` → `1.0.0.1` |
| Non-master builds | Append timestamp + commit + branch | `1.0.2.20260225_120000_abc1234_develop` |
| Master/release builds | Use base version as-is | `1.0.2` |

## CI/CD Workflows

The project uses GitHub Actions with several interconnected workflows:

### Build Pipeline Overview

```mermaid
flowchart LR
    subgraph Triggers
        Push[Push to develop]
        PR[PR to develop/master/<br/>increment/release]
    end

    subgraph build.yml
        Version[Calculate Version]
        Build[Maven Build + Test]
        Deploy[Deploy to Nexus]
        Tag[Create Version Tag]
        Release[Create GitHub Release]
    end

    subgraph Conditional
        MergeTag[Create merge-pr tag]
        Sonar[Sonar Analysis]
    end

    Push --> Version
    PR --> Version
    Version --> Build --> Deploy --> Tag
    Tag -->|develop branch| Release
    Tag -->|increment/release PR| MergeTag
    Deploy -->|develop only| Sonar

    MergeTag -->|triggers| MPT[merge-pr-tagged.yml]
```

### build.yml — Main Build Workflow

This is the primary workflow, triggered on pushes to `develop` and pull requests targeting `develop`, `master`, `increment/*`, or `release/*` branches.

**What it does:**

1. **Version calculation** — For `master`/`release/*` branches, uses the POM version directly (without `-SNAPSHOT`). For all other branches, appends a timestamp, short commit ID, and branch name to create a unique version.
2. **Maven build** — Runs `./mvnw deploy` with the `-Psign-artifacts` and `-Prelease-judong` profiles, which builds, tests, signs, and deploys artifacts to the JuDong Nexus repository.
3. **P2 repository release** — Deploys Eclipse P2 repository artifacts separately.
4. **Sonar analysis** — Runs on `develop` branch only (non-blocking).
5. **Version tagging** — Creates a `v<version>` git tag.
6. **PR merge tag** — For `increment/*` and `release/*` PRs, creates a `merge-pr/<pr-number>` tag to trigger the merge workflow.
7. **GitHub release** — For `develop` builds, creates a pre-release with generated changelog.

### merge-pr-tagged.yml — PR Merge Automation

Triggered when a `merge-pr/*` tag is pushed (by the build workflow).

```mermaid
flowchart TD
    Start[merge-pr tag pushed]
    Start --> CheckVersion{Version format?}
    CheckVersion -->|major.minor.qualifier| MergeMaster[Merge PR to master]
    CheckVersion -->|other format| SquashDevelop[Squash PR to develop]
    MergeMaster --> TriggerRelease[Trigger create-release-on-master.yml]
    SquashDevelop --> TriggerBuild[Trigger build.yml]
    MergeMaster --> Cleanup[Delete merge-pr tag]
    SquashDevelop --> Cleanup
```

### create-release-on-master.yml — Master Release

Triggered when code is pushed to `master` (after a release branch merge). Creates a final (non-prerelease) GitHub release with a generated changelog.

### release.yml — Manual Release Trigger

Manually triggered workflow for creating release branches:

```mermaid
flowchart TD
    Start[Manual trigger with version input]
    Start --> CheckInput{Given version?}
    CheckInput -->|'auto'| AutoVersion[Use POM version without -SNAPSHOT]
    CheckInput -->|specific version| UseVersion[Use given version]
    AutoVersion --> CalcNext[Next version = qualifier + 1]
    UseVersion --> CalcNext
    CalcNext --> PRMaster[Create PR to master<br/>with release version]
    CalcNext --> PRDevelop[Create PR to develop<br/>with next version]
    PRMaster --> BuildTrigger1[Trigger build.yml]
    PRDevelop --> BuildTrigger2[Trigger build.yml]
```

## Development Rules

> **Important:** There is no commit without a ticket number. Every pull request and commit message must contain a JIRA ticket reference (e.g., `JNG-xxx`).

Issue tracking is managed in [JIRA](https://blackbelt.atlassian.net/jira/dashboards).
