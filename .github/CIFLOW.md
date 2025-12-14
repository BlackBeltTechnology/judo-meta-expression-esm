# Development version and branch handling

## Branches

Versioning policy of JUDO NG modules are based on GitFlow: https://www.atlassian.com/git/tutorials/comparing-workflows/gitflow-workflow.

Branches:

- **develop**: development branch contains latest development sources of the last active version
- **feature/JNG-NUMBER_short_summary**: feature branches are based on **develop** and contains sources of new features that will be included in last active version
- **(release/)1_0_beta1**: release branches of 1.0-beta1 (release/ prefix is still reserved for CI)
- **bugfix/JNG-NUMBER_short_summary**, **support/JNG-NUMBER_short_summary**: bugfix and support branches are based on release branches and must be applied to release and development branches of newer versions too
- **master**: contains latest released sources of the last active version

```mermaid
graph LR
    subgraph Branch Flow
        master[master] --> develop[develop]
        develop --> feature1[feature/JNG-1]
        develop --> feature2[feature/JNG-2]
        develop --> feature3[feature/JNG-3]
        feature1 --> develop
        feature2 --> develop
        feature3 --> develop
        develop --> release1[release/1.0-beta1]
        release1 --> bugfix[bugfix/JNG-4]
        bugfix --> release1
        release1 --> develop
        release1 --> master
        develop --> release2[release/1.0-beta2]
        release2 --> support[support/JNG-5]
        support --> release2
        release2 --> develop
        release2 --> master
        master --> hotfix[hotfix/JNG-6]
        hotfix --> master
        hotfix --> develop
    end

    style master fill:#90EE90
    style develop fill:#6495ED
    style feature1 fill:#FFD700
    style feature2 fill:#FFD700
    style feature3 fill:#FFD700
    style release1 fill:#00FFFF
    style release2 fill:#00FFFF
    style bugfix fill:#FF6347
    style support fill:#7FFFD4
    style hotfix fill:#FF6347
```

## Version numbers

Version numbers are increased using semantic versioning:

- do not change version numbers on starting feature/ branches
- 2nd number in version of **develop** branch is increased when a release branch started
- do not change version numbers on bugfix/ branches - that are applied on release branches during testing before releasing it (merging to master)
- 3rd number in version of support/ branches is increased when started - it is used to support a previous release including new (minor) changes; support/ branches are merged back to release branch when update is released (without merging changes to master)
- 4th number in version of hotfix/ branches is increased when started (that are applied on both release and master branches)

## GitHub Action Flows

### build.yml

```mermaid
flowchart TD
    A[Push on develop or PR on develop/master/increment/release] --> B{Branch type?}
    B -->|master, release/*| C[Set version from pom.xml]
    B -->|develop, increment/*| D[Set version major.minor.qualifier.date_commitId_branchName]
    C --> E[Build and deploy to nexus]
    D --> E
    E --> F[Create git tag v-version]
    F --> G{Branch type?}
    G -->|increment/*, release/*| H[Create tag merge-pr/version]
    H --> I[Trigger merge-pr-tagged.yml]
    G -->|develop| J[Build change log]
    J --> K[Create GitHub release prerelease]
```

### merge-pr-tagged.yml

```mermaid
flowchart TD
    A[Push on merge-pr/* tag] --> B[Get version from tag name]
    B --> C{Version format?}
    C -->|major.minor.qualifier| D[Merge PR to master]
    D --> E[Trigger create-release-on-master.yml]
    C -->|other| F[Squash PR to develop]
    F --> G[Trigger build.yml]
    D --> H[Delete merge-pr/version tag]
    F --> H
```

### create-release-on-master.yml

```mermaid
flowchart TD
    A[Push on master branch] --> B[Get version from tag name]
    B --> C[Build change log]
    C --> D[Create GitHub release last]
```

### release.yml

```mermaid
flowchart TD
    A[Manually triggered with version] --> B{Version is?}
    B -->|auto| C[Set release version from pom.xml]
    B -->|other| D[Set release version to given version]
    C --> E[Set next version = qualifier + 1]
    D --> E
    E --> F[Create PR on master with release version]
    F --> G[Trigger build.yml]
    E --> H[Create PR on develop with next version]
    H --> I[Trigger build.yml]
```

## How to develop

For issue tracking we are using [JIRA](https://blackbelt.atlassian.net/jira/dashboards).

> **Important:** There is no commit without ticket number

So for pull request or commit `JNG-xxx` have to be presented in the commit.
