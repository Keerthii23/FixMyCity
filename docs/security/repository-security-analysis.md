# Repository Security Analysis

The repository runs CodeQL for Java/Kotlin and JavaScript/TypeScript on pull requests and pushes to main, with a weekly scheduled scan. The analysis uses source extraction for this multi-project repository and uploads findings to GitHub code scanning.

The Dependency Review workflow examines dependency changes introduced by each pull request and blocks newly introduced high-severity advisories. It also posts a concise summary to the pull request.

These workflows complement, rather than replace, application-level authorization tests, secret scanning, dependency updates, and manual security review.
