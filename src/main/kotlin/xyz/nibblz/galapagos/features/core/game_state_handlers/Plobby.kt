package xyz.nibblz.galapagos.features.core.game_state_handlers

import net.minecraft.network.protocol.game.ClientboundSystemChatPacket

object Plobby : Handler {
    var playerCount = 0
    val playerCountRegex = Regex("\\((?<players>\\d+)/\\d+\\)")

    override fun update() {
//        val state: GameState.Plobby = currentState as GameState.Plobby
//        state.playerCount = playerCount
//
//        val actionBar = (Minecraft.getInstance().gui.hud as HudAccessor).`galapagos$getOverlayMesssageString`() ?: Component.empty()
//        state.spectating = actionBar.string.contains("SPECTATING", true)
    }

    override fun handleSystemChatPacket(packet: ClientboundSystemChatPacket) {
//        if (!packet.content.string.contains("Private Lobby")) return
//        val match = playerCountRegex.find(packet.content.string)?.groups
//        Galapagos.logger.info(match?.getInt("players").toString())
//        playerCount = match?.getInt("players") ?: 0
    }
}