package xyz.nibblz.galapagos.features.core.game_state_handlers

import com.noxcrew.noxesium.core.mcc.ClientboundMccGameStatePacket
import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.core.GameStateHandler.GameState
import xyz.nibblz.galapagos.features.core.GameStateHandler.currentState
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.mixin.PlayerTabOverlayAccessor
import xyz.nibblz.galapagos.util.getBossbarLines
import xyz.nibblz.galapagos.util.getInt
import kotlin.math.max
import kotlin.text.contains

object SkyBattleQuads : Handler {
    val playersAliveRegex = Regex("(?<placement>\\d+)/(?<total>\\d+) PLAYERS ALIVE")
    val teamsAliveRegex = Regex("(?<placement>\\d+)/(?<total>\\d+) TEAMS ALIVE")
    val timerRegex = Regex("0(?<min>\\d):(?<sec>\\d\\d)")
    var dead = false

    override fun init() {
        dead = false
    }

    override fun handleGameStatePacket(packet: ClientboundMccGameStatePacket) {
        val state: GameState.SkyBattleQuads = currentState as GameState.SkyBattleQuads
        if (state.map != "Unknown") return
        state.map = packet.mapName
    }

    override fun handleSystemChatPacket(packet: ClientboundSystemChatPacket) {
        val state: GameState.SkyBattleQuads = currentState as GameState.SkyBattleQuads
        val message = packet.content.string

        if (message.contains("you were eliminated")) {
            dead = true
            return
        }

        if (message.contains("You assisted")) {
            state.assists++
        }

        if (message.contains("[+")) {
            state.outlastedPlayers++
        }

        if (message.contains("you survived the battle")) {
            state.outlastedPlayers = state.totalSurvivalPlacement - 1
        }

        if (!message.contains(Minecraft.getInstance().user.name, true)) return
        val cause = DeathCause.entries.find { it.messages.any { phrase -> message.contains(phrase, true) } } ?: DeathCause.UNKNOWN
        val isDeath = !message.contains("[+") // when you die, there is no score gain. sooo...

        if (isDeath) {
            state.deathCause = cause
        } else {
            state.killCauses.add(cause)
        }


    }

    override fun update() {
        val state: GameState.SkyBattleQuads = currentState as GameState.SkyBattleQuads

        // lowk, im not even gonna bother tracking all the players in your game, you can't even see their scores/kills/anything with the ui
        // plus... the 16 player skb? i dont wanna account for that for data you dont even need to track anyway

        if (dead) return

        val tabListFooter = (Minecraft.getInstance().gui.hud.tabList as PlayerTabOverlayAccessor).`galapagos$getFooter`()?.string ?: return
        val playersAliveMatch = playersAliveRegex.find(tabListFooter)?.groups
        state.totalSurvivalPlacement = playersAliveMatch?.getInt("total") ?: 32

        val teamsAliveMatch = teamsAliveRegex.find(tabListFooter)?.groups
        state.teamPlacement = teamsAliveMatch?.getInt("placement") ?: 8
        state.totalTeams = teamsAliveMatch?.getInt("total") ?: 8

        val timeMatch = getBossbarLines().firstNotNullOfOrNull {
            if (it.contains("STARTING IN")) return@firstNotNullOfOrNull null
            if (it.contains("HUB")) return@firstNotNullOfOrNull null
            timerRegex.find(it)?.groups
        }

        val minutes = timeMatch?.getInt("min") ?: 5
        val seconds = timeMatch?.getInt("sec") ?: 0

        Galapagos.logger.info("timer: $minutes:$seconds")

        state.timeSurvived = max(state.timeSurvived, 300 - (minutes * 60 + seconds))
    }
}