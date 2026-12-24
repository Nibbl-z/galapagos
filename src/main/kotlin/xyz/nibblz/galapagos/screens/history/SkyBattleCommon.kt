package xyz.nibblz.galapagos.screens.history

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.TextColor
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.ui.Flow
import xyz.nibblz.galapagos.ui.Insets
import xyz.nibblz.galapagos.ui.Label
import xyz.nibblz.galapagos.ui.margins
import xyz.nibblz.galapagos.util.Glyphs
import xyz.nibblz.galapagos.util.secondsToTimeString
import kotlin.collections.forEach

data class SkyBattleDataPoint(
    val pvpDataPoint: BasicPVPDataPoint,
    val placement: Int,
) : PVPDataPoint by pvpDataPoint

data class SkyBattleStats(
    val mapData: HashMap<String, MutableList<SkyBattleDataPoint>> = hashMapOf(),
    val kills: HashMap<DeathCause, Int> = hashMapOf(),
    val deaths: HashMap<DeathCause, Int> = hashMapOf(),
) {
    fun update(
        placement: Int,
        eliminations: Int,
        map: String,
        killCauses: List<DeathCause>,
        deathCause: DeathCause,
    ) {
        val dataPoint = SkyBattleDataPoint(
            BasicPVPDataPoint(
                eliminations,
                if (placement == 1) 0 else 1,
                placement == 1
            ),
            placement,
        )

        mapData.putIfAbsent(map, mutableListOf())
        mapData[map]?.add(dataPoint)

        killCauses.forEach { cause -> kills[cause] = (kills[cause] ?: 0) + 1 }
        if (deathCause != DeathCause.UNKNOWN) deaths[deathCause] = (deaths[deathCause] ?: 0) + 1
    }

    fun update(game: GameStateHandler.GameState.SkyBattleQuads) = update(
        game.survivalPlacement,
        game.eliminations,
        game.map,
        game.killCauses,
        game.deathCause
    )

    fun update(game: GameStateHandler.GameState.SkyBattleSolo) = update(
        game.placement,
        game.kills,
        game.map,
        game.killCauses,
        game.deathCause
    )
}

fun createSkyBattleGameCard(
    bgTexture: String,
    mapName: String,
    timeSurvived: Int,
    timestamp: Long,
    kills: HashMap<DeathCause, Int>,
    assists: Int?,
    deathCause: DeathCause,
    placement: Int
): GameCard {
    val card = GameCard(
        bgTexture,
        mapName,
        35,
        65
    )

    card.left.child(Label(
        Component.literal("Survived ${secondsToTimeString(timeSurvived)}")
    ))

    card.addTimeLabel(timestamp)

    card.right.child(
        Label(
            with(Component.empty()) {
                append(Component.literal("${kills.size} "))
                append(Glyphs.getGlyphComponent("_fonts/icon/kills.png"))

                if (kills.isNotEmpty()) {
                    append(Component.literal(" (").withColor(TextColor.DARK_GRAY.value))

                    var i = 1
                    kills.forEach { (cause, count) ->
                        append(cause.createIconAndCountComponent(true, count))
                        if (i < kills.size) append(Component.literal(" "))
                        i++
                    }

                    append(Component.literal(")").withColor(TextColor.DARK_GRAY.value))
                }

                if (assists != null) {
                    append(" $assists ")
                    append(Glyphs.getGlyphComponent("_fonts/icon/assists.png"))
                }

                append(Component.empty()) // ughhghghgh
            }
        )
    )

    if (deathCause != DeathCause.UNKNOWN) {
        card.right.child(
            Label(Component.literal("Died from ").append(deathCause.createIconAndLabelComponent()))
        )
    }

    card.addPlacement(placement)

    return card
}

fun createSkyBattleGameCard(game: GameStateHandler.GameState.SkyBattleSolo): GameCard {
    val gameKills: HashMap<DeathCause, Int> = hashMapOf()
    game.killCauses.forEach { cause ->
        gameKills[cause] = (gameKills[cause] ?: 0) + 1
    }

    return createSkyBattleGameCard(
        "textures/sky_battle_solos/${when(game.map) {
            "Air Port" -> "air_port"
            "Candy Land Solos" -> "candy_land_solos"
            "Grasslands Solos" -> "grasslands_solos"
            "Roundabout" -> "roundabout"
            "Sandcastle Solos" -> "sandcastle_solos"
            "Dirt House" -> "dirt_house"
            "Bastion" -> "bastion"
            else -> "roundabout"
        }}.png",
        game.map,
        game.timeSurvived,
        game.timestamp,
        gameKills,
        null,
        game.deathCause,
        game.placement
    )
}

fun createSkyBattleGameCard(game: GameStateHandler.GameState.SkyBattleQuads): GameCard {
    val gameKills: HashMap<DeathCause, Int> = hashMapOf()
    game.killCauses.forEach { cause ->
        gameKills[cause] = (gameKills[cause] ?: 0) + 1
    }

    return createSkyBattleGameCard(
        "textures/sky_battle_quads/${when(game.map) {
            "Candy Land" -> "candy_land"
            "Red House" -> "red_house"
            "Celestial" -> "celestial"
            "Grasslands" -> "grasslands"
            "Valhalla" -> "valhalla"
            "Blue House" -> "blue_house"
            "Loothaven" -> "loothaven"
            "Greenhouse" -> "greenhouse"
            "Sandcastle" -> "sandcastle"
            "Yellow House" -> "yellow_house"
            "Tropical" -> "tropical"
            "Fairy Ring" -> "fairy_ring"
            "Palace" -> "palace"
            "Winter Circus" -> "winter_circus"
            "Winter Lodge" -> "winter_lodge"
            else -> "yellow_house"
        }}.png",
        game.map,
        game.timeSurvived,
        game.timestamp,
        gameKills,
        game.assists,
        game.deathCause,
        game.survivalPlacement
    )
}

fun fillSkyBattleOverview(overview: Flow, stats: SkyBattleStats) {
    val mapWinRateData = RateData(stats.mapData.mapWinRateData(), RateDataType.PERCENT)
    val mapKDRData = RateData(stats.mapData.mapKDRData(), RateDataType.RATIO)

    mapWinRateData.createBestDataPointLabel(overview, "Map", "WLR")
    mapKDRData.createBestDataPointLabel(overview, "Map", "KDR")

    if (stats.kills.isNotEmpty()) {
        overview.child(
            createCauseGraph(stats.kills, "Kills: ")
                .margins(Insets.top(5))
        )
    }

    if (stats.deaths.isNotEmpty()) {
        overview.child(
            createCauseGraph(stats.deaths, "Deaths: ")
                .margins(Insets.top(3))
        )
    }
}
