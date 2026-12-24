package xyz.nibblz.galapagos.features.core

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.noxcrew.sheeplib.DialogContainer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.TextColor
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.config.Config
import xyz.nibblz.galapagos.data.Item
import xyz.nibblz.galapagos.dialogs.XPInfoDialog
import xyz.nibblz.galapagos.features.Feature
import xyz.nibblz.galapagos.mixin.PlayerTabOverlayAccessor
import xyz.nibblz.galapagos.screens.*
import xyz.nibblz.galapagos.screens.history.BattleBoxArenaHistory
import xyz.nibblz.galapagos.screens.history.BattleBoxHistory
import xyz.nibblz.galapagos.screens.history.HoleInTheWallHistory
import xyz.nibblz.galapagos.screens.history.ParkourWarriorSurvivorHistory
import xyz.nibblz.galapagos.screens.history.SkyBattleQuadsHistory
import xyz.nibblz.galapagos.screens.history.SkyBattleSoloHistory
import xyz.nibblz.galapagos.util.Command
import xyz.nibblz.galapagos.util.getBossbarLines
import xyz.nibblz.galapagos.util.getScoreboardLines
import xyz.nibblz.galapagos.util.sendGalapagosChatMessage

object GalapagosCommand : Feature {
    override fun init() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ -> register(dispatcher) }
    }

    fun register(dispatcher: CommandDispatcher<FabricClientCommandSource>) {
        Command("galapagos") {
            literal("api") {
                literal("set") {
                    argument("key") {
                        executes {
                            val key = it.getArgument("key", String::class.java)
                            Galapagos.save.apiKey = key

                            sendGalapagosChatMessage(
                                Component.literal("API key has been set!").withColor(TextColor.AQUA.value)
                            )
                            Config.values::usePersonalApiKey.set(true)

                            if (OOBE.state == OOBE.OOBEState.SET_API_KEY) {
                                sendGalapagosChatMessage(
                                    Component.literal("If you just enabled your API settings, you may have to try again in a few minutes by running /galapagos api manualFetch!")
                                        .withColor(TextColor.BLUE.value)
                                )
                                OOBE.finishedApiSettings = true
                                OOBE.state = OOBE.OOBEState.JOIN_STYLE_PERKS
                            }

                            val status = PlayerData.fetchAPI()
                            if (status) sendGalapagosChatMessage(
                                Component.literal("Successfully updated player state from API!")
                                    .withColor(TextColor.AQUA.value)
                            )
                        }
                    }
                }

                literal("reset") {
                    executes {
                        Galapagos.save.apiKey = ""
                        Config.values::usePersonalApiKey.set(false)

                        sendGalapagosChatMessage(
                            Component.literal("API key has been removed! The custom API endpoint will now be used instead.")
                                .withColor(TextColor.AQUA.value)
                        )
                    }
                }

                literal("manualFetch") {
                    executes {
                        sendGalapagosChatMessage(
                            Component.literal("Fetching MCC Island API...").withColor(TextColor.AQUA.value)
                        )
                        val status = PlayerData.fetchAPI()
                        if (status) sendGalapagosChatMessage(
                            Component.literal("Successfully updated player state from API!")
                                .withColor(TextColor.AQUA.value)
                        )
                    }
                }
            }

            literal("debug") {
                literal("dumpPlayers") {
                    executes {
                        (Minecraft.getInstance().gui.hud.tabList as PlayerTabOverlayAccessor).`galapagos$getPlayerInfos`().forEachIndexed { index, info ->
                            Galapagos.logger.info("#${index} - ${info.tabListDisplayName?.string} ${info.profile.name}")
                        }

                        Galapagos.logger.info((Minecraft.getInstance().gui.hud.tabList as PlayerTabOverlayAccessor).`galapagos$getFooter`().string)
                        Galapagos.logger.info((Minecraft.getInstance().gui.hud.tabList as PlayerTabOverlayAccessor).`galapagos$getFooter`().toString())
                        (Minecraft.getInstance().gui.hud.tabList as PlayerTabOverlayAccessor).`galapagos$getFooter`().toFlatList().forEach {
                            Galapagos.logger.info(it.toString())
                        }
                    }
                }

                literal("dumpScoreboard") {
                    executes {
                        getScoreboardLines().forEach { Galapagos.logger.info(it) }

                    }
                }

                literal("dumpBossbar") {
                    executes {
                        getBossbarLines().forEach { Galapagos.logger.info(it) }
                    }
                }

                literal("dumpGameState") {
                    executes {
                        Galapagos.logger.info("${(GameStateHandler.currentState as GameStateHandler.GameState.BattleBoxArena).rounds}")
                        Galapagos.logger.info("${(GameStateHandler.currentState as GameStateHandler.GameState.BattleBoxArena).roundStats}")
                        Galapagos.logger.info("${(GameStateHandler.currentState as GameStateHandler.GameState.BattleBoxArena).players}")
                        Galapagos.logger.info("${(GameStateHandler.currentState as GameStateHandler.GameState.BattleBoxArena).kits}")
                    }
                }


                literal("fusionforge") {
                    executes {
                        Minecraft.getInstance().gui.hud.chat.addClientSystemMessage(
                            Component.literal(Galapagos.save.fusionForge.toString())
                        )
                    }
                }

                literal("blueprintassembler") {
                    executes {
                        Minecraft.getInstance().gui.hud.chat.addClientSystemMessage(
                            Component.literal(Galapagos.save.blueprintAssembler.toString())
                        )
                    }
                }

                literal("coinhistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(CoinHistory())
                        }
                    }
                }

                literal("bbhistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(BattleBoxHistory())
                        }
                    }
                }

                literal("bbahistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(BattleBoxArenaHistory())
                        }
                    }
                }

                literal("sbshistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(SkyBattleSoloHistory())
                        }
                    }
                }

                literal("sbqhistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(SkyBattleQuadsHistory())
                        }
                    }
                }

                literal("pkwshistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(ParkourWarriorSurvivorHistory())
                        }
                    }
                }

                literal("hitwhistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(HoleInTheWallHistory())
                        }
                    }
                }

                literal("vaulthistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(VaultHistory())
                        }
                    }
                }

                literal("trophyhistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(TrophyHistory())
                        }
                    }
                }

                literal("intro_test") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(Intro())
                        }
                    }
                }

                literal("questhistory") {
                    executes {
                        Minecraft.getInstance().execute {
                            Minecraft.getInstance().gui.setScreen(QuestHistory())
                        }
                    }
                }

                literal("xpinfodialog") {
                    executes {
                        DialogContainer += XPInfoDialog(10, 10)
                    }
                }

                literal("cosmetic") {
                    argument("name") {
                        suggests { _, builder ->
                            Galapagos.save.cosmetics.keys.forEach { builder.suggest(it) }
                            builder.buildFuture()
                        }

                        executes {
                            val nameArg = it.getArgument("name", String::class.java)
                            if (Galapagos.save.cosmetics[nameArg] == null) return@executes

                            Minecraft.getInstance().gui.hud.chat.addClientSystemMessage(
                                Component.literal(Galapagos.save.cosmetics[nameArg]!!.toString())
                            )
                        }
                    }
                }

                literal("bagitem") {
                    argument("name") {
                        suggests { _, builder ->
                            Galapagos.save.infinibag.keys.forEach { builder.suggest(it) }
                            builder.buildFuture()
                        }

                        executes {
                            val nameArg = it.getArgument("name", String::class.java)
                            if (Galapagos.save.infinibag[nameArg] == null) return@executes

                            Minecraft.getInstance().gui.hud.chat.addClientSystemMessage(
                                Component.literal(Galapagos.save.infinibag[nameArg]!!.toString())
                            )
                        }
                    }
                }

                literal("setbagitem") {
                    argument("name") {
                        suggests { _, builder ->
                            Galapagos.save.infinibag.keys.forEach { builder.suggest(it) }
                            builder.buildFuture()
                        }

                        argument("count", IntegerArgumentType.integer()) {
                            executes {
                                val nameArg = it.getArgument("name", String::class.java)
                                val countArg = it.getArgument("count", Int::class.java)
                                if (Galapagos.save.infinibag[nameArg] == null) {
                                    Galapagos.save.infinibag[nameArg] = Item(
                                        name = nameArg,
                                        count = countArg,
                                        isCosmeticToken = false
                                    )
                                } else {
                                    Galapagos.save.infinibag[nameArg]!!.count = countArg
                                }


                                Minecraft.getInstance().gui.hud.chat.addClientSystemMessage(
                                    Component.literal(Galapagos.save.infinibag[nameArg]!!.toString())
                                )
                            }
                        }
                    }
                }
            }
        }.register(dispatcher)
    }
}