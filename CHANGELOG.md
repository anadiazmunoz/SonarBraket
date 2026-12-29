# Release notes

## 1.0.0-rc3 · private review

The parser uses ANTLR directly, with constant guards for the same pattern syntax as rc2. The former external parser base is excluded. Source notices distinguish original project contributions, inherited measurement code and third-party components. Metric and rule identifiers are unchanged.

## 1.0.0-rc2 · unreleased

The parser and measurement packages are now private to this plugin under lab.braket.internal. No other quantum plugin is required. Unused ANTLR visitor generation is disabled.

First standalone candidate for SonarBraket. Includes per-file integer measures, scoped TSV evidence and two opt-in Python rules. Bundles the pinned parser and analysis sources. Filters SDK imports before measurement. Rejects unknown SDK profiles.

The scanner defaults to 1.125.0. Select 1.25.2 explicitly for older source. The historical Java convenience overload still uses 1.25.2 and is not the scanner entry point. Explicit measure calls require 1.125.0.

The sensor uses the existing scientific identifiers and algorithms. Review the [catalog](CATALOG.md) before interpreting missing values. The supported subset excludes mixed-SDK files and arbitrary dynamic programs. Validate on a staging server before upgrading. No migration of external evaluation reports is included.
