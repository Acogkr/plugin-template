package kr.acog.libraries.chat

import org.bukkit.inventory.ItemStack

data class ChatComponent(
    val content: String,
    val click: Click? = null,
    val hover: Hover? = null,
    val insertion: String? = null,
    val children: List<ChatComponent> = emptyList(),
)

sealed interface Click {
    data class RunCommand(val command: String) : Click
    data class SuggestCommand(val command: String) : Click
    data class OpenUrl(val url: String) : Click
    data class CopyToClipboard(val text: String) : Click
}

sealed interface Hover {
    data class ShowText(val component: ChatComponent) : Hover
    data class ShowItem(val item: ItemStack) : Hover
}
