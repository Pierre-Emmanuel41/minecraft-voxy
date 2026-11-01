package fr.pederobien.minecraft.voxy;

import java.util.Optional;

import org.bukkit.Location;
import org.bukkit.block.Biome;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import fr.pederobien.minecraft.voxy.events.PlayerHeadStateChangedEvent;
import fr.pederobien.voxy.common.impl.effects.HelmetEffect;
import fr.pederobien.voxy.server.interfaces.IVoxyEffect;
import fr.pederobien.voxy.server.interfaces.IVoxyPlayer;
import fr.pederobien.voxy.server.interfaces.IVoxyServer;

public class VoxyMinecraftEventListener implements Listener {
	private static final double _PI = Math.PI;
	private static final double _2_PI = 2 * _PI;

	private final Plugin plugin;
	private final PluginManager manager;
	private final PlayerHeadChecker headChecker;
	private IVoxyServer server;

	/**
	 * Creates an event listener to update player's sound volume when they are moving in game.
	 * 
	 * @param manager  The manager used to handle event.
	 * @param plugin   The plugin for which this listener is associated.
	 * @param supplier The supplier to call to access the voxy server to update.
	 */
	public VoxyMinecraftEventListener(Plugin plugin, PluginManager manager) {
		this.plugin = plugin;
		this.manager = manager;

		headChecker = new PlayerHeadChecker(plugin, manager, 500);
		headChecker.setHelmetStateChangedHandler(this::onPlayerHelmetStateChanged);
	}

	/**
	 * True if the plugin is enabled, false if the plugin is disabled.
	 * 
	 * @param isEnabled
	 */
	public void onPluginEnabledChanged(boolean isEnabled) {
		headChecker.onPluginEnabledChanged(isEnabled);
	}

	/**
	 * Set the server associated to this listener. If the server is null, the listener is disabled.
	 * 
	 * @param server The server associated to this listener.
	 */
	public void setVoxyServer(IVoxyServer server) {
		this.server = server;

		if (server == null) {
			PlayerMoveEvent.getHandlerList().unregister(this);
			headChecker.stop();
		} else {
			manager.registerEvents(this, plugin);
			headChecker.start();
		}
	}

	@EventHandler
	private void onPlayerMove(PlayerMoveEvent event) {
		updatePlayerCoordinates(event.getPlayer().getName(), event.getTo());
	}

	/**
	 * Get the player associated to the given name if the server is opened and update its coordinates.
	 * 
	 * @param name The player name.
	 * @param loc  The actual player position.
	 */
	private void updatePlayerCoordinates(String name, Location loc) {
		IVoxyServer server = getServer();

		if (server == null)
			return;

		Optional<IVoxyPlayer> player = server.getPlayerByName(name);
		if (player.isEmpty())
			return;

		player.get().getSoundSphere().setEnabled(true);

		double yaw = inRange(Math.toRadians(-loc.getYaw() - 90));
		player.get().getCoordinates().update(loc.getX(), -loc.getZ(), loc.getY(), yaw, Math.toRadians(loc.getPitch()), 0);
	}

	private void onPlayerHelmetStateChanged(PlayerHeadStateChangedEvent event) {
		if (server == null)
			return;

		Optional<IVoxyPlayer> optional = server.getPlayerByName(event.getPlayer().getName());

		// Player not connected on the voxy server
		if (optional.isEmpty())
			return;

		IVoxyPlayer player = optional.get();

		// Player is wearing a helmet
		if (event.isWearing()) {
			float frequency = 1000;
			float qualityFactor = 1.8f;

			// Checking helmet material to apply the corresponding effect
			// switch (helmet.getType()) {

			// }

			IVoxyEffect effect = server.getEffectManager().get(HelmetEffect.NAME);
			effect.update(HelmetEffect.FREQUENCY, frequency);
			effect.update(HelmetEffect.QUALITY_FACTOR, qualityFactor);
			effect.update(HelmetEffect.GAIN, 0.9f);

			// Player shall hear itself
			server.addOrUpdateEffect(player, effect);

			// Adding an effect for each player that can talk to this player
			server.addOrUpdateEffectForEachSpeakingPlayer(player, effect);

			sleep(100);

			// Enabling play back
			player.setPlayback(true, server);
		}

		// Player is not wearing a helmet
		else {

			// Removing player's play back depending player's location
			Biome biome = event.getPlayer().getLocation().getBlock().getBiome();
			if (biome != Biome.DRIPSTONE_CAVES && biome != Biome.LUSH_CAVES)
				player.setPlayback(false, server);

			// A small delay to let the playback status change on the client side
			sleep(100);

			// Removing effect on player's play back
			server.removeEffect(player, HelmetEffect.NAME);

			// Removing an effect for each player that can talk to this player
			server.removeEffectForEachSpeakingPlayer(player, HelmetEffect.NAME);
		}
	}

	/**
	 * Check the value of the given angle in order to put it in given range. The range must be centered in 0.
	 * 
	 * @param angle the angle in radians to check.
	 * 
	 * @return The same angle but in the right range.
	 */
	private double inRange(double angle) {
		return angle > _PI ? angle - _2_PI : angle < -_PI ? angle + _2_PI : angle;
	}

	/**
	 * @return The server associated to this event listener.
	 */
	private IVoxyServer getServer() {
		return server;
	}

	/**
	 * Sleeps for a certain amount of time
	 * 
	 * @param millis The number of millisecond to sleep.
	 */
	private void sleep(int millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			// Do nothing
		}
	}
}
