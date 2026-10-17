package fr.pederobien.minecraft.voxy;

import java.util.List;
import java.util.StringJoiner;

import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

import fr.pederobien.commandtree.interfaces.IResult;
import fr.pederobien.commandtree.interfaces.ITree;
import fr.pederobien.utils.event.EventHandler;
import fr.pederobien.utils.event.EventManager;
import fr.pederobien.utils.event.IEventListener;
import fr.pederobien.utils.event.Logger;
import fr.pederobien.voxy.server.commandline.VoxyCommandTree;
import fr.pederobien.voxy.server.event.VoxyServerCloseEvent;
import fr.pederobien.voxy.server.event.VoxyServerOpenEvent;
import fr.pederobien.voxy.server.interfaces.IVoxyServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class VoxyMinecraftPlugin extends JavaPlugin implements IEventListener {
	private final ITree<IVoxyServer> tree;
	private VoxyMinecraftEventListener listener;

	/**
	 * Creates a minecraft plugin that handle player move event to update player's audio volume depending on their relative position.
	 */
	public VoxyMinecraftPlugin() {
		Logger.setPrintTimeStamp(false);
		Logger.setPrintDebugLevel(4);

		tree = new VoxyCommandTree().getTree();
		listener = new VoxyMinecraftEventListener(this, getServer().getPluginManager());
	}

	@Override
	public void onEnable() {
		EventManager.registerListener(this);
		listener.onPluginEnabledChanged(true);
	}

	@Override
	public void onDisable() {
		EventManager.unregisterListener(this);
		listener.onPluginEnabledChanged(false);

		if (tree.getSeed() == null)
			return;

		try {
			tree.getSeed().close();
			tree.getSeed().dispose();
		} catch (Exception e) {
			// Server already closed or disposed
		}
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		IResult result = tree.execute(args);
		if (isCommandFeedbackEnabled(sender)) {
			StringJoiner joiner = new StringJoiner("\n");
			for (String feedback : result.getFeedbacks())
				joiner.add(feedback);

			NamedTextColor color = result.isSuccess() ? NamedTextColor.GREEN : NamedTextColor.DARK_RED;
			sender.sendMessage(Component.text(joiner.toString(), color));
		}

		return result.isSuccess();
	}

	@Override
	public @Nullable List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		return tree.getCompletions(args);
	}

	@EventHandler
	private void onServerOpened(VoxyServerOpenEvent event) {
		if (event.getServer() != tree.getSeed())
			return;

		listener.setVoxyServer(event.getServer());
	}

	@EventHandler
	private void onServerClose(VoxyServerCloseEvent event) {
		if (event.getServer() != tree.getSeed())
			return;

		listener.setVoxyServer(null);
	}

	/**
	 * Check if the given command sender is a player, if so get the value of the game rule in the player's world. If the sender is not
	 * a player, the game rule value is check against the Overworld.
	 * 
	 * @param sender the command sender. Used to get the game rule value.
	 * @return true if the command feedback is enabled, false otherwise.
	 */
	private boolean isCommandFeedbackEnabled(CommandSender sender) {
		if (sender instanceof Player player)
			return player.getWorld().getGameRuleValue(GameRules.SEND_COMMAND_FEEDBACK);

		World overworld = Bukkit.getWorlds().stream().filter(w -> w.getEnvironment() == World.Environment.NORMAL).findFirst().orElse(null);

		// Should never be the case
		if (overworld == null)
			return false;

		return overworld.getGameRuleValue(GameRules.SEND_COMMAND_FEEDBACK);
	}
}
