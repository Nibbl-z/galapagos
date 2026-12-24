package xyz.nibblz.galapagos.screens.history

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.*
import xyz.nibblz.galapagos.util.mcciTextureComponent

class BattleBoxHistory : BaseHistory() {
    override val game = XPInfo.XPSource.BATTLE_BOX_QUADS

    val stats = BattleBoxStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.battleBoxHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val card = GameCard("textures/battle_box/${when(it.map) {
                "Canal" -> "canal"
                "Paint Factory" -> "paint_factory"
                "Train Station" -> "train_station"
                "Gold Mine" -> "gold_mine"
                "Pipes" -> "pipes"
                "Haunted House" -> "haunted_house"
                "Slay" -> "slay"
                "Watermill" -> "watermill"
                "Ships" -> "ships"
                "Prison" -> "prison"
                "Villa" -> "villa"
                "Pumpkin Patch" -> "pumpkin_patch"
                "Spa" -> "spa"
                "Courtyard" -> "courtyard"
                "Foundry" -> "foundry"
                "Classic" -> "classic"
                "Rig" -> "rig"
                "Spaceship" -> "spaceship"
                "Trenches" -> "trenches"
                "Graffiti" -> "graffiti"
                "Dojo" -> "dojo"
                "Forts" -> "forts"
                "Santa's Slay" -> "santas_slay"
                "Ice Fishing" -> "ice_fishing"
                "Fissure" -> "fissure"
                "Ice Breaker" -> "ice_breaker"
                else -> "canal"
            }}.png", it.map)

            // rounds text (eg. [W] [L] [D])

            var roundsComponent = Component.empty()

            repeat(3) { i ->
                val round = it.rounds.getOrNull(i)

                roundsComponent = roundsComponent
                    .append(Component.literal("[").withColor(TextColor.DARK_GRAY.value))
                    .append(Component.literal(round?.scoreboardLetter?.toString() ?: "?").withColor(round?.color ?: TextColor.GRAY.value))
                    .append(Component.literal("] ").withColor(TextColor.DARK_GRAY.value))
            }

            // team placement

            val teamPlacement = GameStateHandler.GameState.BattleBox.teamPlacement(it)
            roundsComponent = roundsComponent.append(Component.literal("- ").withColor(TextColor.DARK_GRAY.value))
            roundsComponent = roundsComponent.append(when(teamPlacement) {
                1 -> Component.literal("1st").withColor(TextColor.YELLOW.value).withStyle(Style.EMPTY.withBold(true))
                2 -> Component.literal("2nd").withColor(TextColor.GRAY.value)
                3 -> Component.literal("3rd").withColor(0x9e5b39)
                4 -> Component.literal("4th").withColor(TextColor.DARK_GRAY.value)
                else -> Component.literal("?th").withColor(TextColor.DARK_GRAY.value)
            })

            card.left.child(Label(roundsComponent).shadow(true))

            card.addTimeLabel(it.timestamp)

            // kit used

            card.right.child(
                Label(
                    Component.literal("Kit: ")
                        .append(mcciTextureComponent(it.kit?.bbSprite() ?: ""))
                        .append(Component.literal(" ${it.kit?.label}")
                            .withStyle(Style.EMPTY.withBold(true).withColor(it.kit?.bbColor ?: 0xffffff))
                        )
                ).shadow(true)
            )

            val playerStats = it.player
            val indivPlacement = it.getPlacement(true)

            card.addKDA(playerStats?.kills, playerStats?.deaths, playerStats?.assists)
            card.addIndividualScore(playerStats?.score ?: 0, indivPlacement)

            historyContainer.child(card.container)
        }
    }

    override fun fillOverview(overview: Flow) {
        fillBattleBoxOverview(overview, stats)
    }
}