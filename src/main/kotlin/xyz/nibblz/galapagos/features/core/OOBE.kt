package xyz.nibblz.galapagos.features.core

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.TextColor
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import net.minecraft.world.inventory.Slot
import xyz.nibblz.galapagos.Galapagos
import xyz.nibblz.galapagos.events.*
import xyz.nibblz.galapagos.features.Feature
import xyz.nibblz.galapagos.screens.Intro
import xyz.nibblz.galapagos.util.onIsland
import xyz.nibblz.galapagos.util.sendGalapagosChatMessage
import kotlin.math.sin

object OOBE : Feature {
    override fun init() {
        if (Galapagos.save.finishedOOBE) return

        JoinMCCIEvent.EVENT.register { closedInitialContainer = false }
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(Galapagos.MOD_ID, "oobe"), hotbarOOBELayer())
        ClientTickEvents.END_CLIENT_TICK.register {
            if (openIntroScreen) {
                openIntroScreenDelay--
                if (openIntroScreenDelay > 0) return@register
                Minecraft.getInstance().gui.setScreen(Intro())
                openIntroScreen = false
            }
            ticks++
        }
        ContainerOpenEvent.EVENT.register { containerOpen() }
        ContainerCloseEvent.EVENT.register { containerClose() }
        ContainerSetSlotEvent.EVENT.register { updateAPIToggleState() }
        ContainerRenderEvent.EVENT.register { _, graphics, x, y, w, _ -> containerRender(graphics, x, y, w) }
        SlotRenderEvent.EVENT.register { graphics, slot -> slotRender(graphics, slot) }
    }

    enum class OOBEState(val drawContainer: Boolean) {
        JOIN(false) {
            override fun renderHotbar(graphics: GuiGraphicsExtractor) {
                graphics.fill(10, 10, 340, 50, ARGB.color(0.5f, 0x000000))
                graphics.text(Minecraft.getInstance().font, "Let's make sure you have the required API features enabled!", 20, 20, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "Navigate to the ", 20, 35, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "Pocket Menu", 100, 35, ARGB.opaque(TextColor.AQUA.value))
                graphics.text(Minecraft.getInstance().font, "in your hotbar.", 165, 35, ARGB.opaque(0xFFFFFF))

                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/back.png"),
                    graphics.guiWidth() / 2 + 93 + (sin(ticks / 3.0) * 5).toInt(), graphics.guiHeight() - 19,
                    0f, 0f, 16, 16, 16, 16
                )
            }
        },
        NONE(false),
        POCKET_MENU(true) {
            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
                graphics.text(Minecraft.getInstance().font, "Navigate to", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "Settings...", x + 70, y - 53, ARGB.opaque(TextColor.AQUA.value))
            }

            override fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {
                if (slot.item.itemName.string != "Settings") return
                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/select.png"),
                    slot.x - 8, slot.y - 8,
                    0f, 0f, 32, 32, 32, 32
                )
            }
        },
        SETTINGS(true) {
            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
                graphics.text(Minecraft.getInstance().font, "Navigate to", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                graphics.text(
                    Minecraft.getInstance().font, "API Settings...", x + 70, y - 53, ARGB.opaque(
                        TextColor.AQUA.value))
            }

            override fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {
                if (slot.item.itemName.string != "API Settings") return
                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/select.png"),
                    slot.x - 8, slot.y - 8,
                    0f, 0f, 32, 32, 32, 32
                )
            }
        },
        API_SETTINGS(true) {
            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) =
                apiSettingsContainerRender(graphics, x, y)

            override fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {
                if (slot.index != 14 && slot.index != 32 && slot.index != 19) return
                if (slot.index == 14 && collectionEnabled) return
                if (slot.index == 32 && infinibagEnabled) return
                if (slot.index == 19 && statisticsEnabled) return

                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/select.png"),
                    slot.x - 8, slot.y - 8,
                    0f, 0f, 32, 32, 32, 32
                )
            }
        },
        API_SETTINGS_GOOD(true) {
            override fun containerClose(): Boolean {
                if(hasAPIKey) return false

                sendGalapagosChatMessage(
                    Component.literal("It may take a few minutes for API changes to go into effect. If an error occurs, run /galapagos api manualFetch after a few minutes!")
                        .withColor(TextColor.AQUA.value)
                )
                PlayerData.fetchAPI()
                finishedApiSettings = true
                state = JOIN_STYLE_PERKS
                return true
            }

            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) =
                apiSettingsContainerRender(graphics, x, y)
        },
        SET_API_KEY(false) {
            override fun containerClose(): Boolean {
                return true
            }

            override fun renderHotbar(graphics: GuiGraphicsExtractor) {
                graphics.fill(10, 10, 340, 50, ARGB.color(0.5f, 0x000000))
                graphics.text(Minecraft.getInstance().font, "Next, set your API key by running", 20, 20, ARGB.opaque(0xFFFFFF))
                graphics.text(
                    Minecraft.getInstance().font, "/galapagos api set <API_KEY>!", 20, 35, ARGB.opaque(
                        TextColor.AQUA.value))
            }
        },
        JOIN_STYLE_PERKS(false) {
            override fun containerClose(): Boolean {
                return true
            }

            override fun renderHotbar(graphics: GuiGraphicsExtractor) {
                graphics.fill(10, 10, 340, 50, ARGB.color(0.5f, 0x000000))
                graphics.text(Minecraft.getInstance().font, "Next, Galapagos needs to know your Style Perk levels!", 20, 20, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "Navigate to the ", 20, 35, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "Pocket Menu", 100, 35, ARGB.opaque(TextColor.AQUA.value))
                graphics.text(Minecraft.getInstance().font, "in your hotbar.", 165, 35, ARGB.opaque(0xFFFFFF))

                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/back.png"),
                    graphics.guiWidth() / 2 + 93 + (sin(ticks / 3.0) * 5).toInt(), graphics.guiHeight() - 19,
                    0f, 0f, 16, 16, 16, 16
                )
            }
        },
        POCKET_MENU_STYLE_PERKS(true) {
            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
                graphics.text(Minecraft.getInstance().font, "Navigate to", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "My Profile...", x + 70, y - 53, ARGB.opaque(TextColor.AQUA.value))
            }

            override fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {
                if (slot.item.itemName.string != "My Profile") return
                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/select.png"),
                    slot.x - 8, slot.y - 8,
                    0f, 0f, 32, 32, 32, 32
                )
            }
        },
        PROFILE(true) {
            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
                graphics.text(Minecraft.getInstance().font, "Navigate to", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "Cosmetic Collection...", x + 70, y - 53, ARGB.opaque(TextColor.AQUA.value))
            }

            override fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {
                if (slot.item.itemName.string != "Cosmetic Collection") return
                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/select.png"),
                    slot.x - 8, slot.y - 8,
                    0f, 0f, 32, 32, 32, 32
                )
            }
        },
        COSMETIC_COLLECTION(true) {
            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
                graphics.text(Minecraft.getInstance().font, "Navigate to", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "Style Perks...", x + 70, y - 53, ARGB.opaque(TextColor.AQUA.value))
            }

            override fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {
                if (slot.item.itemName.string != "Style Perks") return
                graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    Identifier.fromNamespaceAndPath("mcc", "textures/island_interface/generic/select.png"),
                    slot.x - 8, slot.y - 8,
                    0f, 0f, 32, 32, 32, 32
                )
            }
        },
        STYLE_PERKS(true) {
            override fun containerClose(): Boolean {
                state = NONE
                active = false
                Galapagos.save.finishedOOBE = true

                return false
            }

            override fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
                graphics.text(Minecraft.getInstance().font, "Everything is now set up!", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                graphics.text(Minecraft.getInstance().font, "You're good to go!", x + 10, y - 43, ARGB.opaque(TextColor.AQUA.value))
            }
        };

        /**
         * Ran whenever a container is closed
         *
         * @return if the function should return after executing
         */
        open fun containerClose(): Boolean {
            return false
        }

        /** Renders content when a container is open */
        open fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {}

        /** Renders content on each inventory slot when a container is open */
        open fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {}

        /** Renders HUD content on top of the hotbar */
        open fun renderHotbar(graphics: GuiGraphicsExtractor) {}

        protected fun apiSettingsContainerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int) {
            when {
                // YYY
                collectionEnabled && infinibagEnabled && statisticsEnabled -> {
                    graphics.text(Minecraft.getInstance().font, "Good! Everything is", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(Minecraft.getInstance().font, "enabled! Now, close this menu...", x + 10, y - 43, ARGB.opaque(0xFFFFFF))
                }

                // YNN
                collectionEnabled && !infinibagEnabled && !statisticsEnabled -> {
                    graphics.text(Minecraft.getInstance().font, "Enable ", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(
                        Minecraft.getInstance().font, "Infinibag and Statistics...", x + 47, y - 53, ARGB.opaque(
                            TextColor.AQUA.value))
                }

                //NYN
                !collectionEnabled && infinibagEnabled && !statisticsEnabled -> {
                    graphics.text(Minecraft.getInstance().font, "Enable ", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(
                        Minecraft.getInstance().font, "Collections and ", x + 47, y - 53, ARGB.opaque(
                            TextColor.AQUA.value))
                    graphics.text(
                        Minecraft.getInstance().font, "Statistics...", x + 10, y - 43, ARGB.opaque(
                            TextColor.AQUA.value))
                }

                //NNY
                !collectionEnabled && !infinibagEnabled && statisticsEnabled -> {
                    graphics.text(Minecraft.getInstance().font, "Enable ", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(
                        Minecraft.getInstance().font, "Collections and", x + 47, y - 53, ARGB.opaque(
                            TextColor.AQUA.value))
                    graphics.text(
                        Minecraft.getInstance().font, "Infinibag...", x + 10, y - 43, ARGB.opaque(
                            TextColor.AQUA.value))
                }

                //YNY
                collectionEnabled && !infinibagEnabled && statisticsEnabled -> {
                    graphics.text(Minecraft.getInstance().font, "Enable ", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(
                        Minecraft.getInstance().font, "Infinibag...", x + 47, y - 53, ARGB.opaque(
                            TextColor.AQUA.value))
                }
                //NYY
                !collectionEnabled && infinibagEnabled && statisticsEnabled -> {
                    graphics.text(Minecraft.getInstance().font, "Enable ", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(
                        Minecraft.getInstance().font, "Collections...", x + 47, y - 53, ARGB.opaque(
                            TextColor.AQUA.value))
                }
                //YYN
                collectionEnabled && infinibagEnabled && !statisticsEnabled -> {
                    graphics.text(Minecraft.getInstance().font, "Enable ", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(
                        Minecraft.getInstance().font, "Statistics...", x + 47, y - 53, ARGB.opaque(
                            TextColor.AQUA.value))
                }

                else -> {
                    graphics.text(Minecraft.getInstance().font, "Enable ", x + 10, y - 53, ARGB.opaque(0xFFFFFF))
                    graphics.text(
                        Minecraft.getInstance().font, "Collections,", x + 47, y - 53, ARGB.opaque(
                            TextColor.AQUA.value))
                    graphics.text(
                        Minecraft.getInstance().font, "Infinibag, and Statistics...", x + 10, y - 43, ARGB.opaque(
                            TextColor.AQUA.value))
                }
            }
        }
    }

    var active = true
    var closedInitialContainer = false
    var openIntroScreen = false
    var openIntroScreenDelay = 5
    var state: OOBEState = OOBEState.JOIN
    var ticks = 0
    var collectionEnabled = false
    var infinibagEnabled = false
    var statisticsEnabled = false
    var finishedApiSettings = false
    var hasAPIKey = false

    fun updateAPIToggleState() {
        if (!active) return

        if (state == OOBEState.API_SETTINGS) {
            val statisticsSlot = Minecraft.getInstance().player?.containerMenu?.getSlot(22) ?: return
            val collectionSlot = Minecraft.getInstance().player?.containerMenu?.getSlot(17) ?: return
            val infinibagSlot = Minecraft.getInstance().player?.containerMenu?.getSlot(35) ?: return

            val statisticsToggle = statisticsSlot.item.get(DataComponents.ITEM_MODEL)
            val collectionToggle = collectionSlot.item.get(DataComponents.ITEM_MODEL)
            val infinibagToggle = infinibagSlot.item.get(DataComponents.ITEM_MODEL)

            statisticsEnabled = statisticsToggle?.path?.contains("toggle_on") == true
            collectionEnabled = collectionToggle?.path?.contains("toggle_on") == true
            infinibagEnabled = infinibagToggle?.path?.contains("toggle_on") == true

            state = if (collectionEnabled && infinibagEnabled && statisticsEnabled) OOBEState.API_SETTINGS_GOOD else OOBEState.API_SETTINGS
        }
    }

    fun containerOpen() {
        if (!active) return
        val screen = Minecraft.getInstance().gui.screen() ?: return

        if (state == OOBEState.STYLE_PERKS) {
            state = OOBEState.NONE
            active = false
            Galapagos.save.finishedOOBE = true
        }

        if (!finishedApiSettings) {
            state = when {
                screen.title.string.contains("POCKET MENU") -> OOBEState.POCKET_MENU
                screen.title.string.contains("SETTINGS") && !screen.title.string.contains("API") -> OOBEState.SETTINGS
                screen.title.string.contains("SETTINGS") && screen.title.string.contains("API") -> OOBEState.API_SETTINGS
                else -> OOBEState.NONE
            }
        } else {
            state = when {
                screen.title.string.contains("POCKET MENU") -> OOBEState.POCKET_MENU_STYLE_PERKS
                screen.title.string.contains("MY PROFILE") && !screen.title.string.contains("COSMETIC COLLECTION") -> OOBEState.PROFILE
                screen.title.string.contains("MY PROFILE") && screen.title.string.contains("COSMETIC COLLECTION") -> OOBEState.COSMETIC_COLLECTION
                screen.title.string.contains("STYLE PERKS") -> OOBEState.STYLE_PERKS
                else -> OOBEState.NONE
            }
        }

        if (state == OOBEState.API_SETTINGS) {
            updateAPIToggleState()
        }
    }

    fun containerClose() {
        if (!active) return

        if (!closedInitialContainer) {
            closedInitialContainer = true
            openIntroScreen = true
            openIntroScreenDelay = 5
        }

        if(state.containerClose()) return

        state = if (state == OOBEState.API_SETTINGS_GOOD) OOBEState.SET_API_KEY else if (finishedApiSettings) OOBEState.JOIN_STYLE_PERKS else OOBEState.JOIN
    }

    fun containerRender(graphics: GuiGraphicsExtractor, x: Int, y: Int, w: Int) {
        if (!active) return

        if(state.drawContainer) graphics.fill(x, y - 60, x + w, y - 30, ARGB.color(0.5f, 0x000000))
        state.containerRender(graphics, x, y)
    }

    fun slotRender(graphics: GuiGraphicsExtractor, slot: Slot) {
        if (!active) return

        state.slotRender(graphics, slot)
    }

    fun hotbarOOBELayer(): HudElement {
        return HudElement { graphics, _ ->
            if (!active || !onIsland()) return@HudElement

            state.renderHotbar(graphics)
        }
    }
}