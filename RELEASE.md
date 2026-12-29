# SonarBraket 1.0.0-rc3

**Release candidate** for static analysis of Amazon Braket Python source in SonarQube Server.

- Registers 35 file measurements. QCR05 flags a discarded circuit composition. QCR09 reports disjoint duplicate windows.
- Provides scope and diagnostic evidence in a TSV sidecar, including partial results.
- Includes its own grammar, parser and measurement algorithms under `lab.braket`. No other quantum plugin is required.
- Selects files by explicit imports and skips recognized mixed-SDK files.
- Defaults to SDK 1.125.0. Use `sonar.braket.sdk=1.25.2` for the alternative profile.

See [installation and rollback](INSTALL.md), [tested versions and limitations](README.md#tested-configuration), [catalog](CATALOG.md) and [attribution](NOTICE). A registered metric can be absent on a particular file. This release reports measurements only. Scoring and cross-technology comparisons require separate evidence and evaluation.

Attached assets: `sonar-braket-1.0.0-rc3.jar` and `sonar-braket-1.0.0-rc3.jar.sha256`. The corresponding source is available at tag `v1.0.0-rc3`.
