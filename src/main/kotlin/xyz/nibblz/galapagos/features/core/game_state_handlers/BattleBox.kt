package xyz.nibblz.galapagos.features.core.game_state_handlers

import com.noxcrew.noxesium.core.mcc.ClientboundMccGameStatePacket
import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket
import xyz.nibblz.galapagos.features.core.GameStateHandler.BattleBoxPlayerState
import xyz.nibblz.galapagos.features.core.GameStateHandler.GameState
import xyz.nibblz.galapagos.features.core.GameStateHandler.currentState
import xyz.nibblz.galapagos.data.game.BattleBoxKit
import xyz.nibblz.galapagos.data.game.BattleBoxRound
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.util.TeamListSection
import xyz.nibblz.galapagos.util.findScoreboardLines
import kotlin.text.get

object BattleBox : Handler {
    override fun handleGameStatePacket(packet: ClientboundMccGameStatePacket) {
        val state: GameState.BattleBox = currentState as GameState.BattleBox
        if (state.map != "Unknown") return
        state.map = packet.mapName
    }

    override fun handleSystemChatPacket(packet: ClientboundSystemChatPacket) {
        val state: GameState.BattleBox = currentState as GameState.BattleBox
        val message = packet.content.string

        if (message.contains("You have chosen the")) {
            val kitName = Regex("You have chosen the (?<kit>[a-zA-Z]+) kit").find(message)
                ?.groups?.get("kit")?.value ?: return

            val kit = BattleBoxKit.entries.find { it.label == kitName } ?: return

            state.kit = kit
        }

        if (message.contains(Minecraft.getInstance().user.name, true)) {
            val cause = DeathCause.entries.find { it.messages.any { phrase -> message.contains(phrase, true) } } ?: DeathCause.UNKNOWN

            // is this stupid? yes. will it work? maybe.
            val nameLocation = message.indexOf(Minecraft.getInstance().user.name, 0, false)
            val causeLocation = cause.messages.firstNotNullOfOrNull {
                val index = message.indexOf(it)
                if (index == -1) null else index
            } ?: -1
            val isKill = nameLocation > causeLocation

            if (isKill) state.killCauses.add(cause) else state.deathCauses.add(cause)
        }
    }

    override fun update() {
        val state: GameState.BattleBox = currentState as GameState.BattleBox

        val players: List<BattleBoxPlayerState> = TeamListSection.getPVPGamePlayerStates(
            TeamListSection.fourTeamsGame
        ) {
            BattleBoxPlayerState(it.username, it.score, it.kills, it.deaths, it.assists, it.teamName)
        } ?: return

        state.players = players

        val roundsMatch = findScoreboardLines(Regex("\\[.]"))

        if (roundsMatch != null) {
            val rounds: MutableList<BattleBoxRound> = mutableListOf()

            roundsMatch.forEach {
                val letter = it.value[1]
                val round = BattleBoxRound.entries.find { r -> r.scoreboardLetter == letter } ?: return@forEach
                rounds.add(round)
            }

            state.rounds = rounds
        }
    }
}