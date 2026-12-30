# SonarBraket 1.0.0

Standalone static analysis of Amazon Braket Python source. This release registers 35 file metrics and 2 Python rules in SonarQube. Per-file measurements, source locations for selected violations and a scanner-side evidence file. The SDK profile applies to the whole analysis.

The first stable release retains the existing plugin key, SDK defaults, rule IDs and measurement semantics. Replace the previous JAR before restarting the server.

Tested on SonarQube Community Build 26.11.0.134175 with Python analysis. Use explicit SDK imports in separate files. Unsupported inputs can yield partial or absent measurements. Scoring requires a separate evaluator.

Download `sonar-braket-1.0.0.jar` and `sonar-braket-1.0.0.jar.sha256` together. Run `shasum -a 256 -c sonar-braket-1.0.0.jar.sha256` before installation. Verify the installed key `braketsubset` and version `1.0.0`.

[Installation and rollback](https://github.com/anadiazmunoz/SonarBraket/blob/v1.0.0/INSTALL.md) · [Metric and rule catalog](https://github.com/anadiazmunoz/SonarBraket/blob/v1.0.0/CATALOG.md) · [License](https://github.com/anadiazmunoz/SonarBraket/blob/v1.0.0/LICENSE) · [Notices](https://github.com/anadiazmunoz/SonarBraket/blob/v1.0.0/NOTICE)
