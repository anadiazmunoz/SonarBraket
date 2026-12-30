# SonarBraket output reference

## 35 registered file metrics

All registered metrics are integer values. Availability depends on trace completeness and the scope of each measurement. The TSV uses the symbol shown in the second column. Respect exact casing. A single functional unit or instance can yield a scalar. Multiple units or instances can yield only scoped rows. Do not sum those rows to manufacture a file value.

| SonarQube key | Symbol | Definition and unit |
| --- | --- | --- |
| `sbk_cd` | CD | Depth in logical layers of the eligible unitary trace. |
| `sbk_parallel_layers` | parallel_layers | Layers containing more than one unitary operation. |
| `sbk_npue` | NPUE | Unitary gate occurrences with quantum operands. |
| `sbk_np_cp1` | NP_CP1 | Gates on at least three operands, including controls. |
| `sbk_np_cp2` | NP_CP2 | Gates on two operands, including controls. |
| `sbk_np_cp3` | NP_CP3 | Gates on one operand. |
| `sbk_n` | N | Effective dependency graph nodes. |
| `sbk_e` | E | Distinct directed dependency edges. |
| `sbk_p` | P | Weakly connected components of the dependency graph. |
| `sbk_c` | C | Distinct quantum control wires. |
| `sbk_igdq` | IGDQ | Elementary dependency graph index E − N + 2P + C. This integer is not a property score. |
| `sbk_nrec` | NREC | Distinct effectively used wires in the analyzed trace. |
| `sbk_quantum_source_statements` | quantum_source_statements | Distinct recognized operation sites plus circuit constructions. |
| `sbk_npc_q` | NPC_Q | Eligible three-operation windows in local segments. |
| `sbk_npd_q` | NPD_Q | Eligible windows with a disjoint normalized match. |
| `sbk_opd_q` | OPD_Q | Distinct operation occurrences covered by duplicate windows. |
| `sbk_opt_q` | OPT_Q | Evaluable logical operations in the duplication analysis. |
| `sbk_ncpa` | NCPA | Maximal candidate pattern classes with parameter variation. |
| `sbk_ncpr` | NCPR | Candidate classes with distinct configurations at a common sequence of source sites. |
| `sbk_ncpd` | NCPD | Classes demonstrating multiple configurations of one implementation. This profile uses the same witness as NCPR. |
| `sbk_o` | O | Local operation count per scope instance. |
| `sbk_d` | D | Local dependency depth in layers per scope instance. |
| `sbk_nufq` | NUFQ | Participating functional units in the recovered interaction graph. |
| `sbk_npi` | NPI | Distinct neighboring units per unit, excluding self. |
| `sbk_npe` | NPE | Local operations touching a resource shared with another unit. |
| `sbk_nopslocal` | NOPSLOCAL | Local operations accumulated for a functional unit. |
| `sbk_nq_mfin` | NQ_MFIN | Used wires with unconditional final measurement and retained result. |
| `sbk_nmi` | NMI | Intermediate measurement events with subsequent wire use or result dependency. |
| `sbk_nodm` | NODM | Subsequent operations on a path following measurement. |
| `sbk_irq_analiz_napp` | IRQ_ANALIZ_NAPP | Applicable analyzability rule opportunities within a verified unit. |
| `sbk_irq_analiz_nirq` | IRQ_ANALIZ_NIRQ | Violations among the applicable analyzability opportunities. |
| `sbk_irq_modul_napp` | IRQ_MODUL_NAPP | Applicable modularity rule opportunities within a verified unit. |
| `sbk_irq_modul_nirq` | IRQ_MODUL_NIRQ | Violations among the applicable modularity opportunities. |
| `sbk_irq_modif_napp` | IRQ_MODIF_NAPP | Applicable modifiability rule opportunities within a verified unit. |
| `sbk_irq_modif_nirq` | IRQ_MODIF_NIRQ | Violations among the applicable modifiability opportunities. |

Gate groups use arity. They do not estimate implementation cost. The elementary graph index is distinct from historical cyclomatic complexity. Reuse candidates alone do not establish reuse or a violation. Declared width (CW), ancilla counts (NAnc, N_Anc_named, N_Anc_typed) and the IRQ_REUT and IRQ_PROB families have no registered scalar here. Diagnostic rows can still record their status.

## Rule coverage

Only the two rows marked **Issue and evidence** are registered SonarQube rules. Their repository key is `braketsubset`. Issue emission requires activation in the current Python profile. All other entries describe evidence or limits of the model projection. They cannot be enabled as additional SonarQube rules.

| ID | Check or opportunity | Treatment |
| --- | --- | --- |
| QCR01 | Repeated measurement without a qualifying state change | Evidence |
| QCR02 | Unnecessary additional classical register | Outside scope |
| QCR03 | Unused declared qubit | Outside scope |
| QCR04 | Inappropriate structural insertion | Outside scope |
| QCR05 | Discarded composition result | Issue and evidence |
| QCR06 | Public API import binding | Evidence for recognized imports |
| QCR07 | Gate after optimized transpilation | Outside scope |
| QCR08 | API lifecycle | Evidence for profiled references |
| QCR09 | Disjoint repeated unitary window | Issue and evidence |
| QCR10 | Parameter variation and reuse candidates | Observation only, never a violation |
| QCR11 | Encapsulation of reused subcircuits | Partial evidence, may require review |
| QCR12 | Missing required seed | Outside scope |
| QCR13 | Uncontrolled extension randomness | Outside scope |

## Reading evidence

The tab-separated output is a projection for inspection. Interpret the key before reading the value-or-line column. For a metric the number is a value, for a rule it may be a source location. The witness may identify an operation, unit, import or site. Group records by both path hash and source hash. Preserve the SDK profile and scan identity alongside the file.

| State or condition | Interpretation |
| --- | --- |
| RESOLVED | Supported analysis or a measured integer. Zero is observed only when explicitly supplied. |
| PARTIAL | Use only the available measurements. Coverage differs by readout form. |
| OBSERVED / SCOPED | A fact or a value tied to a specific scope. |
| COMPLIANT / VIOLATION | Outcome at a known applicable opportunity. |
| EMPTY_POPULATION | Verified absence of relevant events in this scope. No automatic score. |
| NOT_APPLICABLE | Outside the declared scientific or technological scope. |
| UNRESOLVED / INDETERMINATE | Evidence insufficient to resolve a construct or a metric. |
| SDK_INCOMPATIBLE | A recognized incompatibility with a selected profile when reported. |
| No row | A skipped file, unavailable instrument or missing output must be investigated separately. |
| Scanner or background task failure | Technical failure. Reject the run as a source of measurements. |

Analysis status and individual metric status can differ. The external evaluator alone determines whether an empty population permits a conventional score and whether two implementations can be compared.
