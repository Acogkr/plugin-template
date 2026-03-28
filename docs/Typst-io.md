# typst-io Library Reference

This document is a complete reference for `io.typst:view`, `io.typst:command`, and `io.typst:bukkit-kotlin-serialization`, written for use in this project (Paper 1.21.4, Kotlin).
All source code was read directly from the repositories. Do not guess — follow this document exactly.

---

## Table of Contents

1. [Gradle Setup](#gradle-setup)
2. [bukkit-kotlin-serialization](#bukkit-kotlin-serialization)
3. [view — Inventory GUI](#view--inventory-gui)
   - [Initialization](#initialization)
   - [BukkitView](#bukkitview)
   - [ChestView](#chestview)
   - [ViewContents](#viewcontents)
   - [ViewControl](#viewcontrol)
   - [ViewAction](#viewaction)
   - [PageViewLayout](#pageviewlayout)
   - [PageContext](#pagecontext)
   - [Events (ClickEvent / CloseEvent / OpenEvent)](#events)
   - [Kotlin Type Aliases](#kotlin-type-aliases)
   - [Kotlin Builder Helper](#kotlin-builder-helper)
   - [BukkitView Internal Behaviors](#bukkitview-internal-behaviors)
3. [command — Command Framework](#command--command-framework)
   - [Core Concept](#core-concept)
   - [Command Constructors](#command-constructors)
   - [Argument Types](#argument-types)
   - [Parsing](#parsing)
   - [BukkitCommands Registration](#bukkitcommands-registration)
   - [Tab Completion](#tab-completion)
   - [Error Handling](#error-handling)
   - [BukkitCommandConfig](#bukkitcommandconfig)
4. [Full Examples](#full-examples)

---

## Gradle Setup

> **Note on bukkit-kotlin-serialization section:** Based on README only — source files were inaccessible. API beyond what is shown here is unverified.

```kotlin
// build.gradle.kts
dependencies {
    // view: use view-bukkit-kotlin which transitively includes view-core and view-bukkit
    implementation("io.typst:view-bukkit-kotlin:VERSION")

    // command
    implementation("io.typst:command-bukkit:VERSION")

    // serialization
    implementation("io.typst:bukkit-kotlin-serialization:VERSION")
}
```

Check Maven Central for the latest version:
- `io.typst:view-bukkit-kotlin` — https://central.sonatype.com/artifact/io.typst/view-bukkit-kotlin
- `io.typst:command-bukkit` — https://central.sonatype.com/artifact/io.typst/command-bukkit

---

---

## bukkit-kotlin-serialization

> **Source files were inaccessible — this section is based on the README only.**
> API not shown here is unverified. Do not assume behavior beyond what is documented below.

`kotlinx.serialization` 기반으로 Bukkit 타입(`ItemStack`, `UUID` 등)을 JSON/YAML로 직렬화하는 라이브러리.

### 핵심 개념

`ItemStack` 같은 Bukkit 타입은 `@Serializable`을 붙일 수 없으므로, 라이브러리가 제공하는 **타입 별칭**을 필드 타입으로 사용한다.

```kotlin
// ItemStackSerializable = @Serializable(ItemStackSerializer::class) ItemStack
typealias ItemStackSerializable = @Serializable(ItemStackSerializer::class) ItemStack
```

### 기본 사용법

```kotlin
import io.typst.bukkit.kotlin.serialization.ItemStackSerializable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ShopConfig(
    val shopName: String,
    val item: ItemStackSerializable?
)

class MyPlugin : JavaPlugin() {
    private var shopConfig: ShopConfig = ShopConfig("", null)

    private val configJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    override fun onEnable() {
        val file = File(dataFolder, "config.json")
        shopConfig = configJson.decodeFromString(file.readText())
    }

    override fun onDisable() {
        val file = File(dataFolder, "config.json")
        file.writeText(configJson.encodeToString(shopConfig))
    }
}
```

### 제공되는 타입 별칭 (README 확인)

| 별칭 | 실제 타입 | 설명 |
|---|---|---|
| `ItemStackSerializable` | `ItemStack` | 아이템 스택 |
| `UUIDSerializable` | `UUID` | UUID |
| `VectorSerializable` | `Vector` | 벡터 |
| `IntRangeAsString` | `IntRange` | Int 범위 |
| `LongRangeAsString` | `LongRange` | Long 범위 |
| `DurationAsString` | `Duration` | Java Duration |

### 주의사항

- `kotlinx.serialization` 플러그인이 `build.gradle.kts`에 반드시 적용되어 있어야 한다.
- `encodeDefaults = true` 를 설정하지 않으면 기본값 필드가 JSON에 포함되지 않는다.
- 이 섹션에 없는 API(`readConfigOrCreate` 등)는 소스 미확인 상태이므로 사용 전 직접 IDE에서 확인할 것.

---

## view — Inventory GUI

### Initialization

Call once in `onEnable()`. This registers the inventory event listener.

```kotlin
override fun onEnable() {
    BukkitView.register(this)

    // If using custom ItemStackOps (e.g. for ItemsAdder isSimilar):
    // BukkitView.register(MyCustomItemStackOps(), this)
}
```

---

### BukkitView

Static utility class. All methods are static.

```kotlin
// Open a new inventory for a player.
// Triggers InventoryCloseEvent (previous) and InventoryOpenEvent.
BukkitView.openView(view: ChestView<ItemStack, Player>, player: Player, plugin: Plugin)

// Update an already-open inventory in-place WITHOUT triggering close/open events.
// Returns false if the player's open inventory has a different title or size than newView.
BukkitView.updateView(newView: ChestView<ItemStack, Player>, player: Player): Boolean
```

---

### ChestView

```
io.typst.view.ChestView<I, P>
```

Immutable value class (`@Value @Builder @With` via Lombok). `I` = `ItemStack`, `P` = `Player` in Bukkit context.

#### Fields (with defaults)

| Field | Type | Default | Description |
|---|---|---|---|
| `title` | `String` | `""` | Inventory title |
| `row` | `Int` | `6` | Number of rows (inventory size = row × 9) |
| `contents` | `ViewContents<I, P>` | empty controls | Slot contents |
| `onClose` | `Function<CloseEvent<I,P>, ViewAction<I,P>>` | `ViewAction.nothing()` | Called on inventory close |
| `onContentsUpdate` | `Consumer<UpdateEvent<I,P>>` | no-op | Called when contents update |
| `overrideMoveToOtherInventorySlots` | `List<InputSlot>` | empty | Override shift-click target slots |
| `parent` | `ChestView<I, P>?` | `null` | If set, reopens this view when the child closes (modal) |
| `itemOps` | `ItemStackOps<I>` | required | Item operations; use `BukkitItemStackOps.INSTANCE` |

#### Construction

```kotlin
val view: BukkitChestView = ChestView.builder<ItemStack, Player>()
    .title("Daily Shop")
    .row(6)
    .contents(ViewContents.ofControls(controls))
    .onClose { ViewAction.nothing() }
    .itemOps(BukkitItemStackOps.INSTANCE)
    .build()
```

Or with the Kotlin helper (from `view-bukkit-kotlin`):

```kotlin
val view: BukkitChestView = chestViewBuilder()  // sets itemOps automatically
    .title("Daily Shop")
    .row(6)
    .contents(ViewContents.ofControls(controls))
    .build()
```

#### Copying with modified fields (`@With`)

```kotlin
val updatedView = view.withContents(newContents)
val updatedView = view.withTitle("New Title")
```

---

### ViewContents

```
io.typst.view.ViewContents<I, P>
```

Holds two maps:
- `controls` — fixed, readonly slots (`Map<Int, ViewControl<I, P>>`). Players cannot pick these up.
- `items` — player-accessible slots (`Map<Int, I>`). Players can interact with these.

#### Construction

```kotlin
// Controls only (most common case for shop GUIs)
val contents: BukkitViewContents = ViewContents.ofControls(controls)

// Controls + player-accessible items
val contents: BukkitViewContents = ViewContents.of(controls, items)
```

---

### ViewControl

```
io.typst.view.ViewControl<I, P>
```

Represents a single slot in the inventory. Has an item and an optional click handler.

#### Construction — 3 patterns

```kotlin
// 1. Display only. No click reaction.
ViewControl.just(itemStack)

// 2. Click handler that returns a ViewAction (most common).
ViewControl.of(itemStack) { clickEvent: BukkitClickEvent ->
    ViewAction.Open(otherView)
}

// 3. Click handler with side effects, returns nothing.
ViewControl.consumer(itemStack) { clickEvent: BukkitClickEvent ->
    player.sendMessage("clicked!")
    // implicitly returns ViewAction.nothing()
}

// 4. Dynamic item (item resolved at open time via OpenEvent) + click handler.
ViewControl.of(
    { openEvent: BukkitOpenEvent -> buildItemStack(openEvent.player) },
    { clickEvent: BukkitClickEvent -> ViewAction.nothing() }
)
```

#### Getting the item

```kotlin
val item: ItemStack = control.getItem(openEvent)
```

---

### ViewAction

```
io.typst.view.ViewAction<I, P>  (sealed interface)
```

Return value from click/close handlers. Tells the library what to do next.

| Action | How to create | Effect |
|---|---|---|
| `Nothing` | `ViewAction.nothing()` | Do nothing |
| `Open` | `ViewAction.Open(view)` | Open another ChestView |
| `OpenAsync` | `ViewAction.OpenAsync(future)` | Open a ChestView loaded asynchronously (30s timeout) |
| `Update` | `ViewAction.Update(contents)` | Replace current inventory contents in-place (no close/open events) |
| `UpdateAsync` | `ViewAction.UpdateAsync(contentsFuture)` | Same as Update but async (30s timeout) |
| `Close` | `ViewAction.Close(giveBackItems)` | Close the inventory. `giveBackItems = true` drops items back to player |
| `Reopen` | `ViewAction.reopen()` | Reopen the current view |

`Nothing` and `Reopen` are singletons. `Open`, `OpenAsync`, `Update`, `UpdateAsync`, `Close` are data classes constructed with `new` / constructor call.

```kotlin
// Kotlin examples
ViewAction.nothing<ItemStack, Player>()
ViewAction.Open<ItemStack, Player>(targetView)
ViewAction.Update<ItemStack, Player>(newContents)
ViewAction.Close<ItemStack, Player>(true)   // give items back
ViewAction.Close<ItemStack, Player>(false)  // do not give items back
```

With Kotlin type aliases (`BukkitViewAction`), the generics are implicit:

```kotlin
val action: BukkitViewAction = ViewAction.Open(targetView)
```

---

### PageViewLayout

```
io.typst.view.page.PageViewLayout<I, P>
```

Produces paginated `ChestView` instances from a list of elements.

#### Elements type

Each element is a **function** that receives a `PageContext` and returns a `ViewControl`:

```kotlin
val elements: List<(BukkitPageContext) -> BukkitViewControl> = itemList.map { shopItem ->
    { context: BukkitPageContext ->
        ViewControl.of(shopItem.toItemStack()) { clickEvent ->
            handlePurchase(clickEvent.player, shopItem)
            ViewAction.nothing()
        }
    }
}
```

#### Default construction (auto prev/next buttons)

```kotlin
val layout: BukkitPageViewLayout = PageViewLayout.ofDefault(
    BukkitItemStackOps.INSTANCE,
    "Daily Shop",   // title
    6,              // rows
    "stone_button", // material key for prev/next buttons
    elements
)
```

The default layout:
- Item slots: all slots in rows 1 to (row-1), i.e. indices `0` to `(row-1)*9 - 1`
- Previous page button: slot `(row-1)*9 + 3`
- Next page button: slot `(row-1)*9 + 5`
- Button item amount is set to current page number
- Button label format: `"<- page/maxPage"` / `"page/maxPage ->"`

#### Full construction

```kotlin
val slots: List<Int> = (0 until 45).toList()  // which slots to fill with elements
val controls: Map<Int, (BukkitPageContext) -> BukkitViewControl> = mapOf(
    49 to { context ->
        ViewControl.of(closeButton) { ViewAction.Close(false) }
    }
)

val layout: BukkitPageViewLayout = PageViewLayout.of(
    "Daily Shop",
    6,
    elements,
    slots,
    controls,
    { context -> { closeEvent -> ViewAction.Close(true) } },  // onClose factory
    BukkitItemStackOps.INSTANCE
)
```

#### Opening a page

```kotlin
val page = 1  // 1-indexed; automatically clamped to [1, maxPage]
val view: BukkitChestView = layout.toView(page)
BukkitView.openView(view, player, plugin)
```

#### Navigating pages inside a click handler

```kotlin
// Return Update action with the contents of the target page
ViewControl.of(nextButtonItem) { clickEvent ->
    ViewAction.Update(layout.toView(context.page + 1).contents)
}
```

---

### PageContext

```
io.typst.view.page.PageContext<I, P>
```

Passed to each element and control function during `toView(page)`.

| Field | Type | Description |
|---|---|---|
| `layout` | `PageViewLayout<I, P>` | The parent layout |
| `maxPage` | `Int` | Total number of pages |
| `page` | `Int` | Current page (1-indexed, already clamped) |

---

### Events

All events carry `player` and `view` fields.

**`ClickEvent<I, P>`**

| Field | Type | Description |
|---|---|---|
| `view` | `ChestView<I, P>` | The view that was clicked |
| `player` | `P` | The player who clicked |
| `click` | `String` | Click type name, e.g. `"LEFT"`, `"RIGHT"`, `"SHIFT_LEFT"` |
| `action` | `String` | Inventory action name |
| `hotbarButton` | `Int` | Hotbar slot index (-1 if not applicable) |

**`CloseEvent<I, P>`**

| Field | Type |
|---|---|
| `player` | `P` |
| `view` | `ChestView<I, P>` |

**`OpenEvent<I, P>`**

| Field | Type |
|---|---|
| `player` | `P` |
| `view` | `ChestView<I, P>` |

---

### Kotlin Type Aliases

Defined in `io.typst.view.bukkit.kotlin.Types`. Import this package to avoid writing `<ItemStack, Player>` generics everywhere.

```kotlin
import io.typst.view.bukkit.kotlin.*

typealias BukkitViewControl   = ViewControl<ItemStack, Player>
typealias BukkitViewAction    = ViewAction<ItemStack, Player>
typealias BukkitPageContext    = PageContext<ItemStack, Player>
typealias BukkitPageViewLayout = PageViewLayout<ItemStack, Player>
typealias BukkitChestView      = ChestView<ItemStack, Player>
typealias BukkitViewContents   = ViewContents<ItemStack, Player>
typealias BukkitClickEvent     = ClickEvent<ItemStack, Player>
typealias BukkitCloseEvent     = CloseEvent<ItemStack, Player>
typealias BukkitOpenEvent      = OpenEvent<ItemStack, Player>
typealias BukkitUpdateEvent    = UpdateEvent<ItemStack, Player>
```

---

### Kotlin Builder Helper

Defined in `io.typst.view.bukkit.kotlin.Builders`:

```kotlin
fun chestViewBuilder(
    itemOps: ItemStackOps<ItemStack> = BukkitItemStackOps.INSTANCE
): ChestView.ChestViewBuilder<ItemStack, Player>
```

Use this instead of `ChestView.builder<ItemStack, Player>().itemOps(...)` — saves typing.

---

### BukkitView Internal Behaviors

Read from `BukkitView.java` source. These affect how you design views.

**Click handling rules:**
- `LEFT` / `RIGHT` on a control slot → fires `onClick`, inventory action is cancelled.
- `SHIFT_LEFT` from player inventory into a view that has a control at the first-empty target slot → cancelled.
- All other click types (drag, number key, drop, etc.) → cancelled automatically.

**Modal (parent view):**
If a `ChestView` has `parent != null`, closing the child view without the `dirty` flag (i.e. not navigating to another view) will automatically reopen the parent view.

```kotlin
val childView = chestViewBuilder()
    .title("Sub Menu")
    .parent(parentView)  // ← reopens parentView on close
    .contents(...)
    .build()
```

**`ViewAction.Open` and dirty flag:**
When an `Open` action fires, the holder is marked dirty. This prevents the `onClose` from reopening the parent view (since the close was intentional navigation, not a back-press).

**Async timeout:**
`OpenAsync` and `UpdateAsync` have a hard 30-second timeout. If the future does not complete in time, the action is silently ignored.

**Item return on close:**
`ViewAction.Close(giveBackItems = true)` returns all items in the `contents.items` map back to the player's inventory. Items that don't fit are dropped at the player's eye location.

---

## command — Command Framework

### Core Concept

Parsing and execution are completely separated.

1. Define a **sealed interface** (sum type) for all possible commands.
2. Define a `Command<A>` tree that maps argument strings to values of type `A`.
3. Parse `String[] args` → `Optional<A>`.
4. Pattern-match on the result and execute.

This means the `Command` tree is pure — no side effects, safe to share, testable.

---

### Command Constructors

All methods are static on `io.typst.command.Command`.

#### `Command.mapping` — subcommand routing

```kotlin
Command.mapping(
    Command.pair("create",  subCommandA),
    Command.pair("delete",  subCommandB),
    Command.pair("reload",  subCommandC)
)
```

`Command.pair(key, value)` is just a `Tuple2` convenience constructor.

#### `Command.present` — zero-argument leaf

Produces a fixed value when the subcommand name is matched with no further arguments.

```kotlin
Command.present(MyCommand.Reload)
```

#### `Command.argument` — typed argument leaf

Supports **1 to 7 arguments**. Pass a constructor reference and `Argument<T>` instances.

```kotlin
// 1 argument
Command.argument(::MyCommand.Create, strArg)

// 2 arguments
Command.argument(::MyCommand.Open, strArg, strArg)

// 3 arguments
Command.argument(::MyCommand.AddItem, strArg, intArg, strArg)
```

The constructor reference must match the argument count and types exactly.

---

### Argument Types

Built-in arguments are static fields on `io.typst.command.StandardArguments`:

```kotlin
import io.typst.command.StandardArguments.*
```

| Field | Type | Parses |
|---|---|---|
| `strArg` | `Argument<String>` | Any single token (never fails) |
| `intArg` | `Argument<Int>` | Integer (`Integer.parseInt`) |
| `longArg` | `Argument<Long>` | Long |
| `floatArg` | `Argument<Float>` | Float |
| `doubleArg` | `Argument<Double>` | Double |
| `boolArg` | `Argument<Boolean>` | Boolean (tab-completes `true`/`false`) |
| `strsArg` | `Argument<List<String>>` | Consumes **all remaining tokens** as a list |

All numeric parsers return `Optional.empty()` on parse failure (no exception thrown — the command just fails with a `ParsingFailure`).

**Custom argument:**

```kotlin
val playerArg: Argument<Player> = Argument.ofUnary(
    "player",
    Player::class.java,
    { name -> Optional.ofNullable(Bukkit.getPlayerExact(name)) },
    { Bukkit.getOnlinePlayers().map { it.name } }  // tab completions
)
```

**Optional argument:**

```kotlin
val optionalPageArg: Argument<Optional<Int>> = intArg.asOptional()
```

**Mapped argument:**

```kotlin
val upperStrArg: Argument<String> = strArg.map { it.uppercase() }
```

**Tab completions on an existing argument:**

```kotlin
val shopNameArg: Argument<String> = strArg.withTabCompletes { shopNames() }
```

---

### Parsing

```kotlin
// Returns Optional<A> — simplest form
val result: Optional<MyCommand> = Command.parseO(args, commandTree)

// Returns Either<CommandFailure<A>, CommandSuccess<A>> — for manual failure handling
val result = Command.parse(args, commandTree)
result.toJavaOptional().ifPresent { success ->
    executeCommand(success.command)
}
```

---

### BukkitCommands Registration

```
io.typst.command.bukkit.BukkitCommands  (@UtilityClass — all static)
```

**The command must be registered in `plugin.yml` (or via `spigot {}` DSL in `build.gradle.kts`).**

#### Simple registration

```kotlin
BukkitCommands.register(
    "일일상점",        // must match plugin.yml command name
    commandTree,
    { sender, command ->
        when (command) {
            is MyCommand.Create -> handleCreate(sender, command)
            is MyCommand.Delete -> handleDelete(sender, command)
            MyCommand.Reload    -> handleReload(sender)
        }
    },
    plugin  // must be JavaPlugin, not Plugin
)
```

#### Full registration (with tab completer and config)

```kotlin
BukkitCommands.registerPrime(
    "일일상점",
    commandTree,
    { sender, command -> execute(sender, command) },
    { sender, command -> tabComplete(sender, command) },  // BiFunction<CommandSender, A, List<String>>
    BukkitCommandConfig.empty,
    plugin
)
```

---

### Tab Completion

Tab completion for `Mapping` nodes (subcommand names) is **automatic** — no extra work needed.

For `Parser` leaf nodes (argument values), add completions to the `Argument`:

```kotlin
val shopNameArg = strArg.withTabCompletes { shopRepository.allNames() }
```

For context-aware completions (access to sender info):

```kotlin
val shopNameArg = strArg.withContextualTabCompleter { context: ParseContext ->
    shopRepository.allNames()
}
```

For dynamic completions based on the parsed command value, use the `tabCompleter` parameter in `registerPrime`:

```kotlin
BukkitCommands.registerPrime(
    "일일상점",
    commandTree,
    { sender, cmd -> execute(sender, cmd) },
    { sender, cmd ->
        when (cmd) {
            is MyCommand.Open -> Bukkit.getOnlinePlayers().map { it.name }
            else -> emptyList()
        }
    },
    BukkitCommandConfig.empty,
    plugin
)
```

---

### Error Handling

`BukkitCommands` handles errors automatically:

| Failure type | Message sent to sender |
|---|---|
| `FewArguments` | Usage list |
| `UnknownSubCommand` | Usage list + `"Command 'X' doesn't exists!"` |
| `ParsingFailure` | Usage list + `"Wrong command!"` |

Korean locale (`ko_kr`) gets Korean error messages automatically.

`CommandCancellationException` thrown inside the executor is caught and its message is sent to the sender.

---

### BukkitCommandConfig

```kotlin
BukkitCommandConfig.empty  // default config, no customization needed in most cases
```

Options available (use builder):
- `hideNoPermissionCommands: Boolean` — hide commands in usage output if sender lacks permission
- `formatter: Function<BukkitCommandHelp, String>` — custom help line formatter

---

## Full Examples

### Simple ChestView

```kotlin
fun buildShopView(items: List<ShopItem>, player: Player, plugin: JavaPlugin): BukkitChestView {
    val controls = mutableMapOf<Int, BukkitViewControl>()

    items.forEachIndexed { index, shopItem ->
        controls[index] = ViewControl.of(shopItem.toItemStack()) { clickEvent ->
            val success = purchaseItem(clickEvent.player, shopItem)
            if (success) {
                ViewAction.Update(buildShopContents(items, clickEvent.player))
            } else {
                ViewAction.nothing()
            }
        }
    }

    return chestViewBuilder()
        .title("Daily Shop")
        .row(3)
        .contents(ViewContents.ofControls(controls))
        .build()
}
```

### PageView with dynamic elements

```kotlin
fun buildPagedShopView(allItems: List<ShopItem>): BukkitPageViewLayout {
    val elements = allItems.map { shopItem ->
        Function<BukkitPageContext, BukkitViewControl> { context ->
            ViewControl.of(shopItem.toItemStack()) { clickEvent ->
                purchaseItem(clickEvent.player, shopItem)
                ViewAction.Update(context.layout.toView(context.page).contents)
            }
        }
    }

    return PageViewLayout.ofDefault(
        BukkitItemStackOps.INSTANCE,
        "Daily Shop",
        6,
        "gray_stained_glass_pane",
        elements
    )
}

// Opening:
BukkitView.openView(layout.toView(1), player, plugin)
```

### Command tree

```kotlin
sealed interface DailyShopCommand {
    data class Create(val shopName: String) : DailyShopCommand
    data class Delete(val shopName: String) : DailyShopCommand
    data class Open(val shopName: String, val targetPlayerName: String) : DailyShopCommand
    data class RefreshItems(val target: String) : DailyShopCommand  // "all" or shop name
    object Reload : DailyShopCommand
}

val dailyShopCommand: Command<DailyShopCommand> = Command.mapping(
    Command.pair("생성",      Command.argument(DailyShopCommand::Create, strArg)),
    Command.pair("삭제",      Command.argument(DailyShopCommand::Delete, strArg)),
    Command.pair("열기",      Command.argument(DailyShopCommand::Open, strArg, strArg)),
    Command.pair("아이템변경", Command.argument(DailyShopCommand::RefreshItems, strArg)),
    Command.pair("리로드",    Command.present(DailyShopCommand.Reload))
)

// In onEnable:
BukkitCommands.register(
    "일일상점",
    dailyShopCommand,
    { sender, command ->
        when (command) {
            is DailyShopCommand.Create       -> createShop(sender, command.shopName)
            is DailyShopCommand.Delete       -> deleteShop(sender, command.shopName)
            is DailyShopCommand.Open         -> openShop(sender, command.shopName, command.targetPlayerName)
            is DailyShopCommand.RefreshItems -> refreshItems(sender, command.target)
            DailyShopCommand.Reload          -> reloadPlugin(sender)
        }
    },
    this
)
```

---

## Common Mistakes

| Mistake | Correct approach |
|---|---|
| Using `BukkitView.updateView()` expecting open/close events | `updateView` fires no events. Use `openView` if events are needed. |
| Returning `null` from a click handler | Always return a `ViewAction`. Use `ViewAction.nothing()` for no-op. |
| Calling `toView(0)` for page 1 | Pages are **1-indexed**. Use `toView(1)`. Out-of-range values are clamped automatically. |
| Passing `Plugin` to `BukkitCommands.register` | The parameter type is `JavaPlugin`, not `Plugin`. |
| Using FQN in code | Always use `import` statements. See `CLAUDE.md`. |
| Registering a command not declared in plugin.yml | `BukkitCommands.register` throws `IllegalArgumentException` if the command name is unknown. |
