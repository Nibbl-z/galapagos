package xyz.nibblz.galapagos.screens.history

import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.ui.Flow
import xyz.nibblz.galapagos.ui.Insets
import xyz.nibblz.galapagos.ui.margins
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
