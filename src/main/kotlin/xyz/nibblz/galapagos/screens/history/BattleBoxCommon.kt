package xyz.nibblz.galapagos.screens.history

import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.data.game.BattleBoxKit
import xyz.nibblz.galapagos.data.game.BattleBoxRound
import xyz.nibblz.galapagos.data.game.DeathCause
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.ui.Flow
import xyz.nibblz.galapagos.ui.Insets
import xyz.nibblz.galapagos.ui.margins

data class BattleBoxStats(
    val mapData: HashMap<String, MutableList<BasicPVPDataPoint>> = hashMapOf(),
    val kitData: HashMap<BattleBoxKit, MutableList<BasicPVPDataPoint>> = hashMapOf(),
    val kills: HashMap<DeathCause, Int> = hashMapOf(),
    val deaths: HashMap<DeathCause, Int> = hashMapOf()
) {
    fun update(
        killCount: Int,
        deathCount: Int,
        win: Boolean,
        map: String,
        kit: BattleBoxKit?,
        killCauses: List<DeathCause>,
        deathCauses: List<DeathCause>
    ) {
        val dataPoint = BasicPVPDataPoint(killCount, deathCount, win)

        mapData.putIfAbsent(map, mutableListOf())
        mapData[map]?.add(dataPoint)

        if (kit != null) {
            kitData.putIfAbsent(kit, mutableListOf())
            kitData[kit]?.add(dataPoint)
        }

        killCauses.forEach { cause -> kills[cause] = (kills[cause] ?: 0) + 1 }
        deathCauses.forEach { cause -> deaths[cause] = (deaths[cause] ?: 0) + 1 }
    }

    fun update(game: GameStateHandler.GameState.BattleBox) = update(
        game.player?.kills ?: 0,
        game.player?.deaths ?: 0,
        GameStateHandler.GameState.BattleBox.teamPlacement(game) == 1,
        game.map,
        game.kit,
        game.killCauses,
        game.deathCauses
    )

    fun update(game: GameStateHandler.GameState.BattleBoxArena) = update(
        game.player?.kills ?: 0,
        game.player?.deaths ?: 0,
        game.rounds.count { round -> round == BattleBoxRound.WIN } == 5,
        game.map,
        game.kits.groupingBy { it.kit }.eachCount().maxByOrNull { it.value }?.key,
        game.killCauses,
        game.deathCauses
    )
}

fun fillBattleBoxOverview(overview: Flow, stats: BattleBoxStats, arena: Boolean = false) {
    val mapWinRateData = RateData(stats.mapData.mapWinRateData(), RateDataType.PERCENT)
    Galapagos.logger.info(mapWinRateData.rates.toString())
    val mapKDRData = RateData(stats.mapData.mapKDRData(), RateDataType.RATIO)
    val kitWinRateData = RateData(stats.kitData.mapWinRateData(), RateDataType.PERCENT) { if (arena) it.bbaComponent else it.component }
    val kitKDRData = RateData(stats.kitData.mapKDRData(), RateDataType.RATIO) { if (arena) it.bbaComponent else it.component }

    mapWinRateData.createBestDataPointLabel(overview, "Map", "WLR")
    mapKDRData.createBestDataPointLabel(overview, "Map", "KDR")
    kitWinRateData.createBestDataPointLabel(overview, "Kit", "WLR")
    kitKDRData.createBestDataPointLabel(overview, "Kit", "KDR")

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