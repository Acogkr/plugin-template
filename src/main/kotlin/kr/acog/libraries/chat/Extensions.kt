package kr.acog.libraries.chat

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import org.bukkit.entity.Player

private val serializer = LegacyComponentSerializer.legacyAmpersand()

fun ChatComponent.withClick(action: Click) = copy(click = action)
fun ChatComponent.withHover(action: Hover) = copy(hover = action)
fun ChatComponent.withInsertion(text: String) = copy(insertion = text)

operator fun ChatComponent.plus(other: ChatComponent): ChatComponent =
    ChatComponent(content = "", children = listOf(this, other))

fun combine(vararg nodes: ChatComponent): ChatComponent =
    ChatComponent(content = "", children = nodes.toList())

fun ChatComponent.build(): Component =
    children.fold(applyEvents()) { acc, child -> acc.append(child.build()) }

fun ChatComponent.toSend(player: Player) =
    player.sendMessage(build())

private fun ChatComponent.applyEvents(): Component {
    var component = if (content.isEmpty()) Component.empty() else serializer.deserialize(content)

    if (click != null) {
        component = component.clickEvent(click.toAdventure())
    }
    if (hover != null) {
        component = component.hoverEvent(hover.toAdventure())
    }
    if (insertion != null) {
        component = component.insertion(insertion)
    }

    return component
}

private fun Click.toAdventure(): ClickEvent = when (this) {
    is Click.RunCommand -> ClickEvent.runCommand(command)
    is Click.SuggestCommand -> ClickEvent.suggestCommand(command)
    is Click.OpenUrl -> ClickEvent.openUrl(url)
    is Click.CopyToClipboard -> ClickEvent.copyToClipboard(text)
}

private fun Hover.toAdventure(): HoverEvent<*> = when (this) {
    is Hover.ShowText -> HoverEvent.showText(component.build())
    is Hover.ShowItem -> item.asHoverEvent()
}
