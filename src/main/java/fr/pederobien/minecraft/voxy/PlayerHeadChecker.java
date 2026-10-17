package fr.pederobien.minecraft.voxy;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import fr.pederobien.minecraft.voxy.events.PlayerHeadStateChangedEvent;
import fr.pederobien.utils.event.Logger;

public class PlayerHeadChecker implements Listener {
	private final Plugin plugin;
	private final PluginManager manager;
	private final int period;
	private final List<Wrapper> wrappers;
	private final Object lock;
	private Thread checkPlayerHead;
	private Consumer<PlayerHeadStateChangedEvent> handler;

	/**
	 * Creates an object that checks periodically the head of each player to add / update / remove audio effect
	 * 
	 * @param manager The manager used to handle event.
	 * @param plugin  The plugin for which this listener is associated.
	 * @param period  The period at which player's head are checked.
	 */
	public PlayerHeadChecker(Plugin plugin, PluginManager manager, int period) {
		this.plugin = plugin;
		this.manager = manager;
		this.period = period;

		lock = new Object();
		wrappers = new ArrayList<Wrapper>();
	}

	/**
	 * True if the plugin is enabled, false if the plugin is disabled.
	 * 
	 * @param isEnabled
	 */
	public void onPluginEnabledChanged(boolean isEnabled) {
		if (isEnabled)
			manager.registerEvents(this, plugin);
		else {
			PlayerJoinEvent.getHandlerList().unregister(this);
			PlayerQuitEvent.getHandlerList().unregister(this);
		}
	}

	/**
	 * Start checking periodically the head of each player.
	 */
	public void start() {
		if (checkPlayerHead != null)
			return;

		checkPlayerHead = new Thread(this::check);
		checkPlayerHead.setDaemon(true);
		checkPlayerHead.start();
	}

	/**
	 * Stop checking periodically the head of each player.
	 */
	public void stop() {
		if (checkPlayerHead == null)
			return;

		checkPlayerHead.interrupt();
		try {
			checkPlayerHead.join();
		} catch (InterruptedException e) {
			// Do nothing
		}

		checkPlayerHead = null;
	}

	/**
	 * Set the handler to execute when the player wear / does not wear a helmet.
	 * 
	 * @param handler The handler to execute.
	 */
	public void setHelmetStateChangedHandler(Consumer<PlayerHeadStateChangedEvent> handler) {
		this.handler = handler;
	}

	@EventHandler
	private void onPlayerJoined(PlayerJoinEvent event) {
		register(event.getPlayer());
	}

	@EventHandler
	private void onPlayerQuit(PlayerQuitEvent event) {
		unregister(event.getPlayer());
	}

	private void check() {
		Logger.info("Starting asynchronous check of player head");
		while (!Thread.currentThread().isInterrupted()) {
			try {
				synchronized (lock) {
					for (Wrapper wrapper : wrappers) {
						ItemStack helmet = wrapper.getPlayer().getInventory().getHelmet();

						if (helmet.getType() != wrapper.getHead()) {
							Logger.info("%s's head state changed: %s", wrapper.getPlayer().getName(), helmet.getType());
							wrapper.setHead(helmet.getType());

							if (handler != null)
								handler.accept(new PlayerHeadStateChangedEvent(wrapper.getPlayer(), false));
						}
					}
				}

			} catch (Exception e) {
				Logger.error("The following exception occurred while checking player's head: %s", e.getMessage());
			} finally {
				if (!sleep(period))
					break;
			}
		}

		Logger.info("Stopping asynchronous check of player head");
	}

	/**
	 * Sleep for n milliseconds.
	 * 
	 * @param millis The number of milliseconds to sleep.
	 * @return True if not interrupted, false otherwise.
	 */
	private boolean sleep(int millis) {
		try {
			Thread.sleep(millis);
		} catch (Exception e) {
			return false;
		}

		return true;
	}

	/**
	 * Register a player to check periodically.
	 * 
	 * @param player The player to add for checking.
	 */
	private void register(Player player) {
		synchronized (lock) {
			wrappers.add(new Wrapper(player));
		}
	}

	/**
	 * Removes the given player from the underlying tracking list.
	 * 
	 * @param player The player to un-track.
	 */
	private void unregister(Player player) {
		boolean removed = false;

		synchronized (lock) {
			Iterator<Wrapper> iterator = wrappers.iterator();
			while (iterator.hasNext()) {
				Wrapper current = iterator.next();
				if (current.getPlayer().getName().equals(player.getName())) {
					iterator.remove();
					removed = true;
				}
			}
		}

		if (removed && (handler != null))
			handler.accept(new PlayerHeadStateChangedEvent(player, true));
	}

	private class Wrapper {
		private final Player player;
		private Material last;

		public Wrapper(Player player) {
			this.player = player;
			last = Material.AIR;
		}

		/**
		 * @return The player associated to this head.
		 */
		public Player getPlayer() {
			return player;
		}

		/**
		 * @return The material of the helmet or null if no helmet.
		 */
		public Material getHead() {
			return last;
		}

		/**
		 * Set the material of the helmet the user is wearing.
		 * 
		 * @param material The material of the helmet or null.
		 */
		public void setHead(Material material) {
			this.last = material;
		}
	}
}
