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

## Threading
- Never call Bukkit API from a non-main thread. Doing so causes undefined behavior or server crashes.
- Do not create raw Java threads or use `GlobalScope` directly; use the extension functions in `kr.acog.libraries.Scheduling`.
- All helpers are extension functions on `JavaPlugin`. Call them with a plugin instance in scope.
- Available helpers: `plugin.runSync {}`, `plugin.runAsync {}`, `plugin.runSyncLater(ticks) {}`, `plugin.runAsyncLater(ticks) {}`, `plugin.runSyncTimer(delay, period) {}`, `plugin.runAsyncTimer(delay, period) {}`.
- `runSync` is safe to call from any thread — it executes immediately if already on the main thread.
- Any callback or continuation that touches Bukkit API must go through `runSync`.
- `runSyncTimer` and `runAsyncTimer` return a `BukkitTask`; hold the reference if cancellation is needed.

## Package Structure
- Organize source files under the plugin's root package using the following sub-packages:
  - `commands/` — command definitions and handlers
  - `listeners/` — event listener classes
  - `models/` — data classes, sealed types, and domain models
  - `data/` — persistence logic and data access
- The main plugin class stays at the root package.
- Do not mix unrelated concerns in the same package.

## Null Safety
- Never use the `!!` operator. It indicates an unhandled null case and will throw at runtime.
- Handle nullable Bukkit API results explicitly using safe calls (`?.`), `?: return`, `?: error(...)`, or `let`/`also` blocks.
- If a null result represents a logic error, use `error(...)` or `checkNotNull(...)` with a descriptive message instead of `!!`.

## Sealed Classes and Interfaces
- Use `sealed interface` or `sealed class` to represent a finite set of outcomes, states, or error types.
- Prefer `sealed interface` over `sealed class` unless shared state or a constructor is needed.
- Use sealed types for command results, operation outcomes, and domain state machines instead of nullable returns or boolean flags.
- When a sealed type is used as a return value, always handle all branches exhaustively in `when` expressions.

## Logging
- Never use `println`, `print`, or `System.out`/`System.err` for logging.
- Always use `plugin.logger` for all log output.

## Data Persistence
- Do not use `config.yml` or Bukkit's built-in `FileConfiguration` YAML API.
- All data must be persisted as JSON using `kotlinx.serialization`.
- Bukkit types (ItemStack, Location, etc.) must be serialized using `io.typst:bukkit-kotlin-serialization`.
- Store data files inside the plugin's data folder (`plugin.dataFolder`).
- Consult `docs/Typst-io.md` for the correct serializer setup before writing persistence code.

## Restrictions / Cautions
- Do not replace the required command, GUI, or serialization stack without explicit approval.
- Do not add shading for libraries that should be handled through `compileOnlySpigot(...)` and Spigot library loading.
