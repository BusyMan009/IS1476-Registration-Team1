# D7 · Quality report

**Ibrahim Al-Obaid · Student ID 445009640 · Section 171 · IS 1476 · Team 1**

[Open the Word report](Deliverables/D7_Quality_Report.docx).

## Interpreting the results

| Scope | Recorded result |
| --- | --- |
| Merged JUnit suite, one run | 73 executions, 57 passes (78.1%), 16 failures (21.9%) |
| Distinct defects exercised by those failures | 6 |
| Full team defect log | 8, including the cross-year drop and rule-order defects |
| R4 comparison | Team: 18 executions, 4 failures. AI: 47 executions, 9 failures. Both found the same endpoint-contact defect. |

The two JUnit runs reproduced the same outcomes. The AI comparison and the N1–N3 measurements use separate denominators. The report documents the extra F, D+ and warning-plus-graduating fixtures, the quality metrics, and the fixes to retest before release.

## Follow the evidence

- Compare [run 1](evidence/reports_run1/TEST-junit-jupiter.xml) with [run 2](evidence/reports_run2/TEST-junit-jupiter.xml).
- Review [rejection clarity](evidence/N1.csv), [browser timings](evidence/Browser-network.json) and the [offline workflow](evidence/N3.json).
- Open the [AI appendix](evidence/ai/) for the prompt, original generated suite, compiled-source version, tool declaration and execution logs.
