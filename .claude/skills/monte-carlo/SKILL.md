---
name: monte-carlo
description: Method to write, test and display the probabilistic simulations of a [wip] tool (Monte Carlo delivery forecasts from throughput or effort, percentiles, probability of meeting a date, what-if scenarios) in pure, reproducible Kotlin Multiplatform code. Use for any forecasting code, its statistical tests, its performance, or any other random computation added to a tool of the suite.
---

# Monte Carlo simulations in the [wip] suite

This skill is shared by the three repositories of the suite. It is maintained in SKOHscripts/wip, in
`.claude/skills/monte-carlo/`; the other repositories hold a copy that their CI compares with wip. Never edit a copy in
place: change the skill in wip, then refresh the copies (`docs/spec/shared-skills.md` in SKOHscripts/wip).

What belongs to one repository is in that repository's `CLAUDE.md` and in its forecasting spec, which always win over
this skill:

- the **forecasting spec** and the code it describes (paths, existing models, structure of the engine);
- the **performance budget** and where simulations run (screen, server, robot);
- the **design charter** for charts and figures, and its companion skill;
- any **reference implementation** whose results the tool must match.

Read the forecasting code of the other tool of the suite before designing a new model: record in the spec what is
reused or not.

## Non-negotiable principles

1. **Pure functions in `commonMain`.** The simulation never reads the clock, the database, the network or the
   settings. It receives samples, the remaining work, the trial count, the seed and "today". The caller picks the
   seed, passes it in, and **shows it** next to the result.
2. **Reproducible to the bit, on every target.** Use one `kotlin.random.Random(seed)` instance passed along: its
   algorithm is the same on every Kotlin target. Never use `Random.Default`, `java.util.Random`, `ThreadLocalRandom`,
   `Math.random()` or `SecureRandom`.
3. **No hidden order.** Never derive a seed or an order from `hashCode()`. Never let the iteration order of a
   `HashMap` or `HashSet` reach an output: use sorted or insertion-ordered collections, or sort before producing
   output. Sum floating-point values in a fixed order.
4. **Common random numbers.** For a what-if scenario to be comparable with reality, trial `i`, and each item, member or
   week inside it, gets its own generator **derived from a stable identity** (seed, `i`, item ID), never from
   processing order. Derive it with SplitMix64 applied to those values, and hash text by hand (FNV-1a), never with a
   platform hash. Then reality and scenarios see the same random draws.
5. **One scheduling engine.** A simulation that needs an order replays the existing deterministic planner with drawn
   values. Never write a second scheduler "for the simulation". With no randomness, the simulation equals the
   deterministic plan exactly.
6. **Honesty.** Every output carries the trial count, the seed, the data source ("history of n weeks" or "default
   assumption"), and "unreliable" below the minimum sample size. Never give a single date: give P50 · P85 (· P95).
   P85 is the cautious commitment.

## Statistics

- **Throughput model**: sample past weeks with replacement, **zero weeks included** (they are real variability), and
  accumulate them until the remaining work is covered.
- **Effort model**: draw an error factor per item (actual / estimate) from the history, bounded, and replay the plan
  with the drawn efforts and capacities.
- **Below the minimum sample**, mix the history with a stated default law, and say so in the output.
- **Percentiles**: nearest rank. The value is the `ceil(p × n)`-th of the sorted results, with the rank clamped to
  [1, n]. Never interpolate between dates. A reference implementation that ranks differently is a divergence to
  settle in the spec, never to change silently: displayed forecasts would move.
- **Parity with another implementation**: different generators give different draws for the same seed. Compare
  percentiles within a tolerance justified by their standard error, never draw by draw.
- **Guards**: an all-zero history is "beyond horizon", not an infinite loop. Bound every trial (for example 520
  weeks) and report how many trials hit the bound.
- **Incremental aggregation**: when trials run in chunks, the result does not depend on the chunking.

## Tests to write

Fixed seed everywhere. No test may depend on luck.

- **Reproducibility**: same input and same seed give equal results (equality on the whole structure). One chunk and
  twenty chunks give equal results. A `commonTest` test with expected values written out catches a divergence between
  targets.
- **Exact degenerate cases**: a constant throughput of 5 per week with 20 items gives exactly 4 weeks at every
  percentile. With no randomness, the result equals the deterministic plan. Zero remaining work gives 0.
- **Convergence** against a known law: for a single draw from a known distribution with 20,000 trials, P50 and P85
  land within a tolerance of the analytic values. **Justify the tolerance in a comment**, with the standard error of
  the empirical quantile, √(p(1−p)/n) / f(xₚ), times 4.
- **Properties with common random numbers**: more remaining work never brings an end date earlier, a lower throughput
  or capacity never brings it earlier, and a scenario that changes nothing gives the same result as reality.
- **Poor data**: an empty history gives the default law and "unreliable". All-zero throughput gives "beyond horizon"
  within the bound, with no hang.
- Each test that proves a requirement starts its doc comment with it (`/** forecast R3: … */`), as the `spec` skill
  says.

## Performance and execution

- Write a budget in the spec. **Measure before optimising**, in a test kept out of the default run if it is slow.
- Hot loop: primitive arrays (`IntArray`, `DoubleArray`) indexed by a compact item index, no collection copied per
  trial, no object per item per trial. Precompute orders, capacities and the dependency graph **once**.
- A simulation is CPU-bound: never block a request or UI thread. Run it in chunks on a background dispatcher, yield
  between chunks where there is a single thread (web), show progress, and cancel it cleanly when the screen or page
  goes away (partial results marked "interrupted"). Cache it by a fingerprint of its inputs.

## Display

- Follow the repository's design charter. Colour states something, never decorates; figures use tabular digits.
- Histogram with the value written on each bar, and percentiles as labelled lines. Provide a full text description for
  screen readers.
- Show probabilities as whole percentages. "At risk" is shown with an outline and an icon, never by hue alone.
- When the fingerprint of the data changes, mark the result "stale" (text and icon); do not recompute on its own.

## Trace

Every numeric decision goes into "Decisions and pitfalls" of the forecasting spec, with its justification: bound, law,
minimum sample, tolerance, chunk size, window.
