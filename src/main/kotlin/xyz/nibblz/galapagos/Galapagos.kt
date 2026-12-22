package xyz.nibblz.galapagos

import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.minecraft.network.chat.FontDescription
import net.minecraft.resources.Identifier
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import xyz.nibblz.galapagos.config.Config
import xyz.nibblz.galapagos.data.ConstantIslandData
import xyz.nibblz.galapagos.features.*
import xyz.nibblz.galapagos.features.core.DataCollection
import xyz.nibblz.galapagos.features.core.GalapagosCommand
import xyz.nibblz.galapagos.features.core.GameStateHandler
import xyz.nibblz.galapagos.features.core.OOBE
import xyz.nibblz.galapagos.features.core.PlayerData
import xyz.nibblz.galapagos.features.core.Save
import java.text.DecimalFormat

object Galapagos : ModInitializer {
	const val MOD_ID: String = "galapagos"

	val logger: Logger = LoggerFactory.getLogger(MOD_ID)
	var save: Save.PlayerSave = Save.PlayerSave()
	val font = FontDescription.Resource(Identifier.fromNamespaceAndPath(MOD_ID, "main"))
	var decimalFormat = DecimalFormat("#.###")

	val features: List<Feature> = listOf(
		// configurable
		CoinTracking,
		QuestTracking,
		TrophyTracking,
		AverageIncome,
		CrateChances,
		CosmeticMachineChances,
		RewardChances,
		ExchangeUnitPrice,
		CraftingInstructions,
		BlueprintAssemblerInfo,
		WeeklyVaultInfo,
		XPInfo,
		EventFeatures,

		// non-configurable
		Save,
		PlayerData,
		OOBE,
		GalapagosCommand,
		DataCollection,
		GameStateHandler
	)

	override fun onInitialize() {
		Config.handler.load()
		features.forEach(Feature::init)
		decimalFormat = DecimalFormat("#${if (Config.values::decimalPoints.get() > 0) "." else ""}${"#".repeat(Config.values::decimalPoints.get())}")
		ConstantIslandData.load()

		ClientLifecycleEvents.CLIENT_STOPPING.register { onShutdown() }

		logger.info("Galapagos initialized!")
	}

	private fun onShutdown() {
		GameStateHandler.saveState()
		Save.save()
	}

	fun id(path: String): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, path)
}