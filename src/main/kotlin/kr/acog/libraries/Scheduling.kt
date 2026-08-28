package kr.acog.libraries

import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask

fun JavaPlugin.runSync(block: () -> Unit) {
    if (Bukkit.isPrimaryThread()) {
        block()
    } else {
        Bukkit.getScheduler().runTask(this, Runnable { block() })
    }
}

fun JavaPlugin.runAsync(block: () -> Unit) {
    Bukkit.getScheduler().runTaskAsynchronously(this, Runnable { block() })
}

fun JavaPlugin.runSyncLater(delayTicks: Long, block: () -> Unit): BukkitTask =
    Bukkit.getScheduler().runTaskLater(this, Runnable { block() }, delayTicks)

fun JavaPlugin.runAsyncLater(delayTicks: Long, block: () -> Unit): BukkitTask =
    Bukkit.getScheduler().runTaskLaterAsynchronously(this, Runnable { block() }, delayTicks)

fun JavaPlugin.runSyncTimer(delayTicks: Long, periodTicks: Long, block: () -> Unit): BukkitTask =
    Bukkit.getScheduler().runTaskTimer(this, Runnable { block() }, delayTicks, periodTicks)

fun JavaPlugin.runAsyncTimer(delayTicks: Long, periodTicks: Long, block: () -> Unit): BukkitTask =
    Bukkit.getScheduler().runTaskTimerAsynchronously(this, Runnable { block() }, delayTicks, periodTicks)
