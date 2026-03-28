# CLAUDE.md

## Project Nature
- Freelance project starter template
- A fast-start base, not a finished product

## Working Rules
- Never use FQNs.
- Never omit braces for control statements such as `if` and `while`.
- In `when` branches, braces may be omitted if the branch can be finished cleanly in a single line.
- Prefer Kotlin higher-order functions when they clearly improve code quality, readability, and maintainability.
- Do not use overly obscure or uncommon higher-order functions when they make the code harder to understand.
- If an uncommon higher-order function may be beneficial, propose it to the user before adopting it broadly.
- Prefer result-oriented handling such as `Result<T>` when it improves maintainability, error flow clarity, and future extension.
- Do not introduce excessive wrappers, abstractions, or result layers when the added complexity is not justified.
- Favor maintainable error handling patterns, but keep the implementation proportionate to the actual complexity of the feature.
- Write comments only when the code is genuinely difficult to understand without them.
- Do not add comments to code that is already clear from the implementation itself.

## Reuse and Visibility
- If logic is reused across multiple places, expose it through first-class functions, well-named helper functions, or `object` declarations so it is easy to discover and reuse.
- Keep visibility as narrow as possible when logic is only needed in a limited scope.
- Prefer `private` for implementation details that should not be accessed outside their local file or class.
- Prefer `internal` for code that should be shared only within the same module.
- Use `protected` only when access from subclasses is intentionally required.

## Required Libraries
- Always consult `docs/Typst-io.md` before implementing commands, inventory GUIs, or JSON serialization.
- Commands must use `io.typst:command-bukkit`.
- Inventory GUIs must use `io.typst:view-bukkit-kotlin`.
- JSON serialization must use `kotlinx.serialization`.
- Bukkit type serialization for JSON persistence must use `io.typst:bukkit-kotlin-serialization`.
- Do not introduce alternative frameworks or ad-hoc implementations for these areas unless the user explicitly approves an exception.

## Gradle and Spigradle
- Use the Typst `spigradle` Gradle plugin for plugin metadata and packaging-related configuration.
- Configure plugin metadata through the `spigot {}` DSL in Gradle instead of managing `plugin.yml` manually when the plugin supports it.
- When adding libraries that are available from Maven Central and can be declared as Spigot libraries, prefer `compileOnlySpigot(...)`.
- In those cases, do not switch to `implementation` with shading unless there is a clear reason and the user approves it.
- Use Spigot's library loading feature instead of bundling those dependencies into the final jar when `compileOnlySpigot(...)` is appropriate.

## Tech Stack
- Command framework: `io.typst:command-bukkit`
- Inventory GUI: `io.typst:view-bukkit-kotlin`
- JSON serialization: `kotlinx.serialization`
- Bukkit JSON type adapters: `io.typst:bukkit-kotlin-serialization`

## Startup Checklist
- Check `docs/Typst-io.md` first when the task touches commands, inventory GUIs, or JSON serialization.
- Use the `spigot {}` Gradle DSL for plugin metadata before considering a manual `plugin.yml`.

## Restrictions / Cautions
- Do not replace the required command, GUI, or serialization stack without explicit approval.
- Do not add shading for libraries that should be handled through `compileOnlySpigot(...)` and Spigot library loading.
