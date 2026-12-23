package xyz.nibblz.galapagos.screens.history

import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.Flow

class SkyBattleQuadsHistory : BaseHistory() {
    override val game = XPInfo.XPSource.SKY_BATTLE_QUADS

    val stats = SkyBattleStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.skyBattleQuadsHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val card = createSkyBattleGameCard(it)
            historyContainer.child(card.container)
        }
    }

    override fun fillOverview(overview: Flow) {
        fillSkyBattleOverview(overview, stats)
    }
}