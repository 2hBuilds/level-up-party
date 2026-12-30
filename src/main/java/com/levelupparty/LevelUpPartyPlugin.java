package com.levelupparty;

import com.google.inject.Provides;
import java.util.Random;
import java.util.function.LongSupplier;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.StatChanged;
import net.runelite.client.RuneLiteProperties;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 2h Level Up Party: a level-up throws a party of NPCs. The plugin's frame: at start-up it adds the sidebar button and
 * the guests' speech and makes the {@link PartyManager}, hands it the game's events on the client thread, and takes it
 * all away at shut-down. It also swaps the button's picture when the "Sidebar icon" setting changes.
 */
@PluginDescriptor(
	name = "2h Level Up Party",
	internalName = "level-up-party",
	description = "Level up and NPCs turn up to throw you a party. (v" + Version.CURRENT + ")",
	tags = {"level", "levels", "99", "party", "celebrate", "npc", "emote", "fun"}
)
public class LevelUpPartyPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(LevelUpPartyPlugin.class);

	/** The sidebar button's place. */
	private static final int NAV_PRIORITY = 7;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private LevelUpPartyConfig config;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	/** The time a frame begins at; a test sets it. */
	LongSupplier clock = System::nanoTime;

	private LevelUpPartyPanel panel;
	private NavigationButton navButton;
	/** Whether the button is in RuneLite's sidebar now: not while "Show the sidebar button" is off. */
	private boolean buttonAdded;
	/** The picture the button shows now, and whether the coin is on it. */
	private LevelUpPartyConfig.SidebarIcon shownIcon;
	private boolean shownCoin;
	private SpeechOverlay speech;
	/** Null while the plugin is not running. */
	private volatile PartyManager manager;

	@Provides
	LevelUpPartyConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(LevelUpPartyConfig.class);
	}

	@Override
	protected void startUp()
	{
		panel = new LevelUpPartyPanel(config,
			(key, value) -> configManager.setConfiguration(LevelUpPartyConfig.GROUP, key, value), this::throwParty,
			this::togglePause, this::resetSettings);
		navButton = navigationButton();
		applySidebar();

		final ModelShop shop = new ModelShop(client);
		speech = new SpeechOverlay(client);
		final LevelUpPartyPanel ours = panel;
		final PartyManager made = new PartyManager(client, config, shop, new PartyStage(client, shop, speech),
			new Random(), line -> onPanel(ours, () -> ours.say(line)),
			paused -> onPanel(ours, () -> ours.showPaused(paused)));
		overlayManager.add(speech);
		manager = made;
		clientThread.invoke(made::start);
		log.info("2h Level Up Party {} started on RuneLite {}", Version.CURRENT, RuneLiteProperties.getVersion());
	}

	@Override
	protected void shutDown()
	{
		final PartyManager old = manager;
		manager = null;
		if (old != null)
		{
			overlayManager.remove(speech);
			speech = null;
			clientThread.invoke(old::stop);
		}
		if (buttonAdded)
		{
			clientToolbar.removeNavigation(navButton);
			buttonAdded = false;
		}
		navButton = null;
		shownIcon = null;
		panel = null;
	}

	/** Does {@code what} on the Swing thread, if {@code its} is still the panel there is. */
	private void onPanel(LevelUpPartyPanel its, Runnable what)
	{
		SwingUtilities.invokeLater(() ->
		{
			if (panel == its)
			{
				what.run();
			}
		});
	}

	/** The sidebar button, with the picture the settings ask for; the tooltip, place and panel are always the same. */
	private NavigationButton navigationButton()
	{
		shownIcon = config.sidebarIcon();
		shownCoin = config.sidebarIconCoin();
		return NavigationButton.builder()
			.tooltip("2h Level Up Party")
			.icon(NavIcon.create(shownIcon, shownCoin))
			.priority(NAV_PRIORITY)
			.panel(panel)
			.build();
	}

	/**
	 * Shows the picture the two icon settings ask for (Swing thread). A button's icon cannot change, so a
	 * different picture swaps the button; the settings menu is closed first. {@link IconSwap} queues the open after
	 * the add, when the panel was showing, so our tab stays selected. Nothing is swapped when the picture would not
	 * change, and nothing happens after {@code shutDown}, which has dropped the button.
	 */
	private void applyIcon()
	{
		if (navButton == null || panel == null)
		{
			return;
		}
		if (config.sidebarIcon() == shownIcon && config.sidebarIconCoin() == shownCoin)
		{
			return;
		}
		final boolean wasShowing = panel.isShowing();
		panel.closeMenu();
		final NavigationButton old = navButton;
		navButton = navigationButton();
		if (!buttonAdded)
		{
			return;
		}
		new IconSwap<NavigationButton>(clientToolbar::removeNavigation, clientToolbar::addNavigation,
			clientToolbar::openPanel, () -> navButton, SwingUtilities::invokeLater)
			.swap(old, navButton, wasShowing);
	}

	/**
	 * Puts the button in the sidebar or takes it out, as "Show the sidebar button" says (Swing thread). Hidden, the panel
	 * is kept and goes on following the settings, so it is right when it comes back; the parties do not need it.
	 */
	private void applySidebar()
	{
		if (navButton == null || config.showSidebar() == buttonAdded)
		{
			return;
		}
		buttonAdded = !buttonAdded;
		if (buttonAdded)
		{
			clientToolbar.addNavigation(navButton);
		}
		else
		{
			panel.closeMenu();
			clientToolbar.removeNavigation(navButton);
		}
	}

	/** The sidebar's two buttons. */
	void throwParty(boolean big)
	{
		final PartyManager party = manager;
		if (party != null)
		{
			clientThread.invoke(() -> party.throwParty(big));
		}
	}

	/** The sidebar's pause button. */
	void togglePause()
	{
		final PartyManager party = manager;
		if (party != null)
		{
			clientThread.invoke(party::togglePause);
		}
	}

	/**
	 * "Reset to default": every setting back to its default, by the call RuneLite's own reset makes. Unsetting the
	 * keys would leave the settings with choices without a stored value, and RuneLite's settings page does not open
	 * then ({@code Enum.valueOf(type, null)} in its {@code ConfigPanel.createComboBox}).
	 */
	void resetSettings()
	{
		configManager.setDefaultConfiguration(config, true);
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		final PartyManager party = manager;
		if (party != null)
		{
			party.xp(event.getSkill(), event.getXp());
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		final PartyManager party = manager;
		if (party != null)
		{
			party.gameTick();
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		final PartyManager party = manager;
		if (party != null)
		{
			party.clientTick();
		}
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		final PartyManager party = manager;
		if (party != null)
		{
			party.frame(clock.getAsLong());
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		final PartyManager party = manager;
		if (party != null)
		{
			party.gameState(event.getGameState());
		}
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		final PartyManager party = manager;
		if (party != null)
		{
			party.hitsplat(event.getActor() == client.getLocalPlayer() || event.getHitsplat().isMine());
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!LevelUpPartyConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		SwingUtilities.invokeLater(this::showSettings);
		final PartyManager party = manager;
		if (party != null && LevelUpPartyConfig.THEME.equals(event.getKey()))
		{
			clientThread.invoke(party::themeChanged);
		}
	}

	/** The sidebar shows the settings as they are now (Swing thread). */
	private void showSettings()
	{
		if (panel != null)
		{
			panel.refresh();
		}
		applyIcon();
		applySidebar();
	}
}
