package xyz.nibblz.galapagos.screens.history

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.data.game.BATTLE_BOX_ARENA_MAP_DEFAULT_KITS
import xyz.nibblz.galapagos.data.game.BattleBoxArenaCoreKitType
import xyz.nibblz.galapagos.data.game.BattleBoxKit
import xyz.nibblz.galapagos.data.game.bbaKitComponent
import xyz.nibblz.galapagos.features.XPInfo
import xyz.nibblz.galapagos.ui.*

class BattleBoxArenaHistory : BaseHistory() {
    override val game = XPInfo.XPSource.BATTLE_BOX_ARENA

    val stats = BattleBoxStats()

    override fun fillHistory(historyContainer: Flow) {
        Galapagos.save.battleBoxArenaHistory.sortedByDescending { it.timestamp }.forEach {
            stats.update(it)

            val card = GameCard(
                "textures/battle_box_arena/${when(it.map) {
                    "Cargo" -> "cargo"
                    "Cherry Blossom" -> "cherry_blossom"
                    "Classic Unboxed" -> "classic_unboxed"
                    "Courtyard Unboxed" -> "courtyard_unboxed" // Love!
                    "Fusion Core" -> "fusion_core"
                    "Gold Mine Unboxed" -> "gold_mine_unboxed"
                    "Heater" -> "heater"
                    "Penthouse" -> "penthouse"
                    "Platform" -> "platform" // Hate.
                    "Santorini" -> "santorini"
                    "Slay Unboxed" -> "slay_unboxed"
                    "Spaceship Unboxed" -> "spaceship_unboxed"
                    "Street" -> "street"
                    "Train Station Unboxed" -> "train_station_unboxed"
                    "Marine Investigation Station" -> "marine_investigation_station"
                    "Trenches Unboxed" -> "trenches_unboxed"
                    else -> "courtyard_unboxed"
                }}.png",
                it.map,
                40,
                60
            )

            // scores and rank point chance (eg. 5-3 - +35 RP)

            val scores = GameStateHandler.GameState.BattleBoxArena.getScores(it)
            val roundsComponent = Component.empty()
                    .append(Component.literal("${scores.first}").withColor(if (scores.first == 5) TextColor.GREEN.value else 0xFFFFFF))
                    .append(Component.literal(" - "))
                    .append(Component.literal("${scores.second}").withColor(if (scores.second == 5) TextColor.RED.value else 0xFFFFFF))
                    .append(Component.literal(" - ").withColor(TextColor.DARK_GRAY.value))
                    .append(
                        if (it.rankPoints != 0) Component.literal("${if (it.rankPoints > 0) "+" else ""}${it.rankPoints}")
                            .withColor(if (it.rankPoints > 0) TextColor.GREEN.value else TextColor.RED.value)
                        else Component.literal("?").withColor(TextColor.GRAY.value)
                    )
                    .append(Component.literal(" RP").withColor(TextColor.GRAY.value))


            card.left.child(Label(roundsComponent).shadow(true))

            card.addTimeLabel(it.timestamp)

            // main kit used + other kit breaks/kits chosen in the game

            val kits: HashMap<Pair<BattleBoxKit, BattleBoxArenaCoreKitType>, Int> = hashMapOf()

            it.kits.forEach { kit ->
                val type = BATTLE_BOX_ARENA_MAP_DEFAULT_KITS[it.map]?.get(kit.kit) ?: kit.core
                kits[kit.kit to type] = (kits[kit.kit to type] ?: 0) + 1
            }

            val mainKit = kits.entries.maxByOrNull { kit -> kit.value }

            if (mainKit != null) {
                card.right.child(
                    Label(
                        with(Component.literal("Kit: ")) {
                            append(bbaKitComponent(mainKit.key.first, mainKit.key.second))
                            append(Component.literal(" ${mainKit.key.second.label} ${mainKit.key.first.label}")
                                .withStyle(Style.EMPTY.withColor(mainKit.key.first.bbaColor))
                            )

                            if (kits.size > 1) append(Component.literal("\n + "))

                            kits.forEach { kit ->
                                if (kit != mainKit) append(bbaKitComponent(kit.key.first, kit.key.second).append(Component.literal(" ")))
                            }

                            append(Component.empty())
                        }
                    ).shadow(true)
                )
            }

            val playerStats = it.player
            val indivPlacement = it.getPlacement(true)

            card.addKDA(playerStats?.kills, playerStats?.deaths, playerStats?.assists)
            card.addIndividualScore(playerStats?.score ?: 0, indivPlacement)

            historyContainer.child(card.container)
        }
    }

    override fun fillOverview(overview: Flow) {
        Galapagos.logger.info(stats.mapData.mapWinRateData().toString())

        fillBattleBoxOverview(overview, stats, true)
    }
}