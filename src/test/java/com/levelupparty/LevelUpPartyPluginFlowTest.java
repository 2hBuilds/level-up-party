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
	private LevelUpPartyConfig.SidebarIcon chosen = LevelUpPartyConfig.SidebarIcon.WITH_COIN;
	private final LevelUpPartyConfig config = new LevelUpPartyConfig()
	{
		@Override
		public SidebarIcon sidebarIcon()
		{
			return chosen;
		}
	};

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
		final ConfigChanged event = new ConfigChanged();
		event.setGroup(LevelUpPartyConfig.GROUP);
		event.setKey(LevelUpPartyConfig.SIDEBAR_ICON);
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

		changeIcon(LevelUpPartyConfig.SidebarIcon.NO_COIN);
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
	public void theSameChoiceAgainChangesNothing() throws InterruptedException
	{
		plugin.startUp();
		changeIcon(LevelUpPartyConfig.SidebarIcon.WITH_COIN);
		verify(clientToolbar, times(1)).addNavigation(any(NavigationButton.class));
		verify(clientToolbar, never()).removeNavigation(any(NavigationButton.class));
	}

	@Test
	public void nothingHappensAfterShutDown() throws InterruptedException
	{
		plugin.startUp();
		plugin.shutDown();
		changeIcon(LevelUpPartyConfig.SidebarIcon.NO_COIN);
		verify(clientToolbar, times(1)).addNavigation(any(NavigationButton.class));
		verify(clientToolbar, times(1)).removeNavigation(any(NavigationButton.class));
	}

	@Test
	public void startingWithTheCoinlessChoiceAddsTheCoinlessButton()
	{
		chosen = LevelUpPartyConfig.SidebarIcon.NO_COIN;
		plugin.startUp();
		final ArgumentCaptor<NavigationButton> added = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar).addNavigation(added.capture());
		final BufferedImage expected = NavIcon.create(LevelUpPartyConfig.SidebarIcon.NO_COIN);
		final BufferedImage icon = added.getValue().getIcon();
		for (int y = 0; y < NavIcon.SIZE; y++)
		{
			for (int x = 0; x < NavIcon.SIZE; x++)
			{
				assertEquals("pixel " + x + "," + y, expected.getRGB(x, y), icon.getRGB(x, y));
			}
		}
	}

	@Test
	public void resetWritesEveryDefault()
	{
		plugin.startUp();
		plugin.resetSettings();
		verify(configManager).setDefaultConfiguration(config, true);
	}
}
