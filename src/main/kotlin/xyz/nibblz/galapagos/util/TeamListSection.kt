package xyz.nibblz.galapagos.util

import net.minecraft.client.Minecraft
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.features.core.GameStateHandler.usernameRegex
import xyz.nibblz.galapagos.mixin.PlayerTabOverlayAccessor

data class TeamListSection(
    val teamIndex: Int,
    val players: List<TabListPair>
) {
    data class TabListPair(val playerSection: Int, val statsSection: Int)

    companion object {
        val twoTeamsGame = listOf(
            TeamListSection(0, listOf(
                TabListPair(1, 21),
                TabListPair(2, 22),
                TabListPair(3, 23),
                TabListPair(4, 24)
            )),
            TeamListSection(40, listOf(
                TabListPair(41, 61),
                TabListPair(42, 62),
                TabListPair(43, 63),
                TabListPair(44, 64)
            ))
        )

        val fourTeamsGame = listOf(
            *twoTeamsGame.toTypedArray(),
            TeamListSection(6, listOf(
                TabListPair(7, 27),
                TabListPair(8, 28),
                TabListPair(9, 29),
                TabListPair(10, 30)
            )),
            TeamListSection(46, listOf(
                TabListPair(47, 67),
                TabListPair(48, 68),
                TabListPair(49, 69),
                TabListPair(50, 70)
            ))
        )

        fun <T : GameStateHandler.PlayerState> getPVPGamePlayerStates(
            sections: List<TeamListSection>,
            construct: (ctx: PVPStateContext) -> T
        ) : List<T>? {
            val tabList = (Minecraft.getInstance().gui.hud.tabList as PlayerTabOverlayAccessor).`galapagos$getPlayerInfos`() ?: return null

            val players: MutableList<T> = mutableListOf()

            sections.forEach { teamSection ->
                val teamIndex = teamSection.teamIndex
                val teamName = Regex("(?<team>[a-zA-Z]+) Team").find(tabList.getOrNull(teamIndex)?.tabListDisplayName?.string ?: "")
                    ?.groups?.get("team")?.value ?: return@forEach

                teamSection.players.forEach { player ->
                    val usernameIndex = player.playerSection
                    val statsIndex = player.statsSection
                    val username = usernameRegex.find(tabList[usernameIndex].tabListDisplayName?.string ?: "")
                        ?.groups?.get("username")?.value ?: return@forEach

                    val statsMatch = Regex("(?<kills>\\d+).+?(?<deaths>\\d+).+?(?<assists>\\d+).+?(?<score>\\d+)").find(tabList.getOrNull(statsIndex)?.tabListDisplayName?.string ?: "")
                        ?.groups ?: return@forEach

                    val kills = statsMatch["kills"]?.value?.toIntOrNull() ?: return@forEach
                    val deaths = statsMatch["deaths"]?.value?.toIntOrNull() ?: return@forEach
                    val assists = statsMatch["assists"]?.value?.toIntOrNull() ?: return@forEach
                    val score = statsMatch["score"]?.value?.toIntOrNull() ?: return@forEach

                    players.add(construct(PVPStateContext(username, score, kills, deaths, assists, teamName)))
                }
            }

            return players
        }

        data class PVPStateContext(
            val username: String,
            val score: Int,
            val kills: Int,
            val deaths: Int,
            val assists: Int,
            val teamName: String
        )
    }
}