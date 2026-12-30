package com.levelupparty;

import com.google.inject.Guice;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The real plugin class, started and stopped with mocked RuneLite services: the flow a player's client runs, without
 * a client. Every field the plugin injects gets a mock through Guice, the way RuneLite injects it. Add a mock here
 * for each field the plugin gains, and a test beside these for what its start-up does.
 */
public class LevelUpPartyPluginFlowTest
{
	private ClientToolbar clientToolbar;
	private Client client;
	private ItemManager itemManager;
	private ConfigManager configManager;
	private OverlayManager overlayManager;
	private LevelUpPartyPlugin plugin;
	/** Set, the client thread only collects its tasks here; else it runs each at once. */
	private List<Runnable> collected;
	/** What the config answers for the "Sidebar icon" setting. */
	private LevelUpPartyConfig.SidebarIcon chosen = LevelUpPartyConfig.SidebarIcon.GOBLIN;
	/** And for the coin on it. */
	private boolean coin = true;
	private final LevelUpPartyConfig config = new LevelUpPartyConfig()
	{
		@Override
		public SidebarIcon sidebarIcon()
		{
			return chosen;
		}

		@Override
		public boolean sidebarIconCoin()
		{
			return coin;
		}

		@Override
		public boolean showSidebar()
		{
			return shown;
		}
	};
	/** What the config answers for "Show the sidebar button". */
	private boolean shown = true;

	@Before
	public void setUp()
	{
		clientToolbar = Mockito.mock(ClientToolbar.class);
		client = Mockito.mock(Client.class);
		itemManager = Mockito.mock(ItemManager.class);
		configManager = Mockito.mock(ConfigManager.class);
		overlayManager = Mockito.mock(OverlayManager.class);
		collected = null;
		// The client thread runs a task at once, in the caller's thread, so a start-up that hands work to it is seen.
		final ClientThread clientThread = Mockito.mock(ClientThread.class);
		Mockito.doAnswer(call ->
		{
			final Runnable task = call.getArgument(0);
			if (collected != null)
			{
				collected.add(task);
			}
			else
			{
				task.run();
			}
			return null;
		}).when(clientThread).invoke(any(Runnable.class));
		Mockito.doAnswer(call ->
		{
			final Runnable task = call.getArgument(0);
			task.run();
			return null;
		}).when(clientThread).invokeLater(any(Runnable.class));

		plugin = new LevelUpPartyPlugin();
		Guice.createInjector(binder ->
		{
			binder.bind(ClientToolbar.class).toInstance(clientToolbar);
			binder.bind(ConfigManager.class).toInstance(configManager);
			binder.bind(Client.class).toInstance(client);
			binder.bind(ClientThread.class).toInstance(clientThread);
			binder.bind(ItemManager.class).toInstance(itemManager);
			binder.bind(OverlayManager.class).toInstance(overlayManager);
			binder.bind(LevelUpPartyConfig.class).toInstance(config);
		}).injectMembers(plugin);
	}

	@Test
	public void startUpAddsTheSidebarButtonAndShutDownTakesItAway()
	{
		plugin.startUp();
		final ArgumentCaptor<NavigationButton> added = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar).addNavigation(added.capture());
		assertNotNull("the button carries the panel", added.getValue().getPanel());
		final ArgumentCaptor<Overlay> overlay = ArgumentCaptor.forClass(Overlay.class);
		verify(overlayManager).add(overlay.capture());

		plugin.shutDown();
		final ArgumentCaptor<NavigationButton> removed = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar).removeNavigation(removed.capture());
		assertSame(added.getValue(), removed.getValue());
		verify(overlayManager).remove(overlay.getValue());
	}

	@Test
	public void thePluginStartsAgainAfterItWasShutDown()
	{
		plugin.startUp();
		plugin.shutDown();
		plugin.startUp();
		verify(clientToolbar, times(2)).addNavigation(any(NavigationButton.class));
	}

	@Test
	public void buildingThePanelAndStartingUpCallNothingOnTheClientOrTheItemManager()
	{
		final LevelUpPartyPanel panel = new LevelUpPartyPanel(config, (key, value) ->
		{
		}, big ->
		{
		}, () ->
		{
		}, () ->
		{
		});
		assertNotNull(panel);
		collected = new ArrayList<>();
		plugin.startUp();
		plugin.shutDown();
		verifyNoInteractions(client, itemManager);
	}

	/** Delivers a ConfigChanged for the sidebar icon on the Swing thread and waits until it has been handled. */
	private void changeIcon(LevelUpPartyConfig.SidebarIcon value) throws InterruptedException
	{
		chosen = value;
		changed(LevelUpPartyConfig.SIDEBAR_ICON);
	}

	/** The same for "Show the sidebar button". */
	private void showSidebar(boolean value) throws InterruptedException
	{
		shown = value;
		changed(LevelUpPartyConfig.SHOW_SIDEBAR);
	}

	private void changed(String key) throws InterruptedException
	{
		final ConfigChanged event = new ConfigChanged();
		event.setGroup(LevelUpPartyConfig.GROUP);
		event.setKey(key);
		final CountDownLatch done = new CountDownLatch(1);
		SwingUtilities.invokeLater(() ->
		{
			plugin.onConfigChanged(event);
			done.countDown();
		});
		assertTrue(done.await(10, TimeUnit.SECONDS));
		// A task queued behind the handler on the Swing thread runs after anything the handler queued.
		final CountDownLatch after = new CountDownLatch(1);
		SwingUtilities.invokeLater(after::countDown);
		assertTrue(after.await(10, TimeUnit.SECONDS));
	}

	@Test
	public void aChangedChoiceSwapsTheButtonAndKeepsThePanel() throws InterruptedException
	{
		plugin.startUp();
		final ArgumentCaptor<NavigationButton> added = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar).addNavigation(added.capture());
		final NavigationButton first = added.getValue();

		changeIcon(LevelUpPartyConfig.SidebarIcon.SKELETON);
		verify(clientToolbar).removeNavigation(first);
		final ArgumentCaptor<NavigationButton> again = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar, times(2)).addNavigation(again.capture());
		final NavigationButton second = again.getAllValues().get(1);
		assertNotSame(first, second);
		assertNotNull(second.getPanel());
		assertSame(first.getPanel(), second.getPanel());
		assertEquals(first.getTooltip(), second.getTooltip());
		assertEquals(first.getPriority(), second.getPriority());
		// The panel was not showing, so nothing is opened.
		verify(clientToolbar, never()).openPanel(any(NavigationButton.class));
	}

	@Test
	public void theCoinAloneSwapsTheButtonToo() throws InterruptedException
	{
		plugin.startUp();
		coin = false;
		changed(LevelUpPartyConfig.SIDEBAR_COIN);
		verify(clientToolbar, times(2)).addNavigation(any(NavigationButton.class));
		verify(clientToolbar, times(1)).removeNavigation(any(NavigationButton.class));
	}

	@Test
	public void theSameChoiceAgainChangesNothing() throws InterruptedException
	{
		plugin.startUp();
		changeIcon(LevelUpPartyConfig.SidebarIcon.GOBLIN);
		verify(clientToolbar, times(1)).addNavigation(any(NavigationButton.class));
		verify(clientToolbar, never()).removeNavigation(any(NavigationButton.class));
	}

	@Test
	public void nothingHappensAfterShutDown() throws InterruptedException
	{
		plugin.startUp();
		plugin.shutDown();
		changeIcon(LevelUpPartyConfig.SidebarIcon.SKELETON);
		verify(clientToolbar, times(1)).addNavigation(any(NavigationButton.class));
		verify(clientToolbar, times(1)).removeNavigation(any(NavigationButton.class));
	}

	@Test
	public void startingWithTheCoinlessChoiceAddsTheCoinlessButton()
	{
		coin = false;
		plugin.startUp();
		final ArgumentCaptor<NavigationButton> added = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar).addNavigation(added.capture());
		final BufferedImage expected = NavIcon.create(LevelUpPartyConfig.SidebarIcon.GOBLIN, false);
		final BufferedImage icon = added.getValue().getIcon();
		for (int y = 0; y < NavIcon.SIZE; y++)
		{
			for (int x = 0; x < NavIcon.SIZE; x++)
			{
				assertEquals("pixel " + x + "," + y, expected.getRGB(x, y), icon.getRGB(x, y));
			}
		}
	}

	/** The user, 2026-12-24: the sidebar can be hidden, the plugin works on, and it comes back with the settings as they are. */
	@Test
	public void theButtonCanBeHiddenAndComesBackWithTheSamePanel() throws InterruptedException
	{
		plugin.startUp();
		final ArgumentCaptor<NavigationButton> added = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar).addNavigation(added.capture());
		showSidebar(false);
		verify(clientToolbar).removeNavigation(added.getValue());
		verify(overlayManager, never()).remove(any(Overlay.class));

		// another picture while it is hidden touches nothing, and is on the button when it comes back
		changeIcon(LevelUpPartyConfig.SidebarIcon.SKELETON);
		verify(clientToolbar, times(1)).addNavigation(any(NavigationButton.class));
		verify(clientToolbar, times(1)).removeNavigation(any(NavigationButton.class));
		showSidebar(true);
		final ArgumentCaptor<NavigationButton> again = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar, times(2)).addNavigation(again.capture());
		final NavigationButton back = again.getAllValues().get(1);
		assertSame(added.getValue().getPanel(), back.getPanel());
		assertEquals(NavIcon.create(LevelUpPartyConfig.SidebarIcon.SKELETON, true).getRGB(9, 9), back.getIcon().getRGB(9, 9));

		plugin.shutDown();
		verify(clientToolbar).removeNavigation(back);
	}

	@Test
	public void hiddenFromTheStartItIsNeverAdded()
	{
		shown = false;
		plugin.startUp();
		verify(overlayManager).add(any(Overlay.class));
		plugin.shutDown();
		verify(clientToolbar, never()).addNavigation(any(NavigationButton.class));
		verify(clientToolbar, never()).removeNavigation(any(NavigationButton.class));
	}

	@Test
	public void resetWritesEveryDefault()
	{
		plugin.startUp();
		plugin.resetSettings();
		verify(configManager).setDefaultConfiguration(config, true);
	}
}
