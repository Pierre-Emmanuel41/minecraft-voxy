package fr.pederobien.minecraft.voxy.events;

import org.bukkit.Material;
import org.bukkit.entity.Player;

public class PlayerHeadStateChangedEvent {
	private final Player player;
	private final Material helmet;

	/**
	 * Creates an event thrown when a player wear / does not wear something around his head anymore.
	 * 
	 * @param player The player involved in this event.
	 * @param True   if the event is thrown because player disconnects.
	 */
	public PlayerHeadStateChangedEvent(Player player, boolean disconnection) {
		this.player = player;
		this.helmet = disconnection ? Material.AIR : player.getInventory().getHelmet().getType();
	}

	/**
	 * @return The player whose the helmet state has changed.
	 */
	public Player getPlayer() {
		return player;
	}

	/**
	 * @return The material around the head, AIR if the player does not wear anything.
	 */
	public Material getHead() {
		return helmet;
	}

	/**
	 * @return True if the player wear something on his head, false otherwise.
	 */
	public boolean isWearing() {
		return getHead() != Material.AIR;
	}
}
