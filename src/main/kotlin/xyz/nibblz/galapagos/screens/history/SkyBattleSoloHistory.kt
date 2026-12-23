package xyz.nibblz.galapagos.screens.history

import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.*

class SkyBattleSoloHistory : BaseHistory() {
    override val game = XPInfo.XPSource.SKY_BATTLE_SOLOS

    val stats = SkyBattleStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.skyBattleSoloHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val card = createSkyBattleGameCard(it)
            historyContainer.child(card.container)
        }
    }

    override fun fillOverview(overview: Flow) {
        fillSkyBattleOverview(overview, stats)
    }
}