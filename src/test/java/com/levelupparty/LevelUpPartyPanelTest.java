package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.laf.RuneLiteLAF;
import org.junit.BeforeClass;
import org.junit.Test;

/** The sidebar: its controls show the settings and write them, and nothing in it is cut in any state. */
public class LevelUpPartyPanelTest
{
	/** The panel's own width, and the width left inside its border. */
	private static final int WIDTH = PluginPanel.PANEL_WIDTH;
	private static final int CONTENT = 213;

	/** Settings a test can change. */
	static final class Settings implements LevelUpPartyConfig
	{
		final Map<String, Object> values = new HashMap<>();

		@SuppressWarnings("unchecked")
		private <T> T get(String key, T otherwise)
		{
			return (T) values.getOrDefault(key, otherwise);
		}

		@Override
		public Theme theme()
		{
			return get(THEME, LevelUpPartyConfig.super.theme());
		}

		@Override
		public Dance dance()
		{
			return get(DANCE, LevelUpPartyConfig.super.dance());
		}

		@Override
		public When when()
		{
			return get(WHEN, LevelUpPartyConfig.super.when());
		}

		@Override
		public String levels()
		{
			return get(LEVELS, LevelUpPartyConfig.super.levels());
		}

		@Override
		public int guests()
		{
			return get(GUESTS, LevelUpPartyConfig.super.guests());
		}

		@Override
		public int seconds()
		{
			return get(SECONDS, LevelUpPartyConfig.super.seconds());
		}

		@Override
		public boolean hugeAt99()
		{
			return get(HUGE_AT_99, LevelUpPartyConfig.super.hugeAt99());
		}

		@Override
		public boolean duringFights()
		{
			return get(DURING_FIGHTS, LevelUpPartyConfig.super.duringFights());
		}

		@Override
		public boolean inRaids()
		{
			return get(IN_RAIDS, LevelUpPartyConfig.super.inRaids());
		}

		@Override
		public boolean inPvp()
		{
			return get(IN_PVP, LevelUpPartyConfig.super.inPvp());
		}

		@Override
		public boolean speech()
		{
			return get(SPEECH, LevelUpPartyConfig.super.speech());
		}

		@Override
		public boolean textEffects()
		{
			return get(TEXT_EFFECTS, LevelUpPartyConfig.super.textEffects());
		}

		@Override
		public boolean past99()
		{
			return get(PAST_99, LevelUpPartyConfig.super.past99());
		}

		@Override
		public SidebarIcon sidebarIcon()
		{
			return get(SIDEBAR_ICON, LevelUpPartyConfig.super.sidebarIcon());
		}

		@Override
		public boolean sidebarIconCoin()
		{
			return get(SIDEBAR_COIN, LevelUpPartyConfig.super.sidebarIconCoin());
		}
	}

	/** A panel as the plugin wires it: a write changes the setting and the panel shows the settings again. */
	static final class Sidebar
	{
		final Settings settings = new Settings();
		final List<Map.Entry<String, Object>> writes = new ArrayList<>();
		final List<Boolean> parties = new ArrayList<>();
		int resets;
		int pauses;
		LevelUpPartyPanel panel;

		Sidebar()
		{
			panel = new LevelUpPartyPanel(settings, (key, value) ->
			{
				writes.add(new SimpleEntry<>(key, value));
				settings.values.put(key, value);
				panel.refresh();
			}, parties::add, () -> pauses++, () -> resets++);
		}

		/** Lays the panel out at its full height. */
		void layOut()
		{
			forget(panel);
			panel.setSize(WIDTH, panel.getPreferredSize().height);
			layOut(panel);
		}

		/** Off the screen nothing tells a layout that a part changed: its cached sizes are dropped here. */
		private static void forget(Component component)
		{
			component.invalidate();
			if (component instanceof Container)
			{
				for (Component child : ((Container) component).getComponents())
				{
					forget(child);
				}
			}
		}

		static void layOut(Component component)
		{
			if (component instanceof Container)
			{
				((Container) component).doLayout();
				for (Component child : ((Container) component).getComponents())
				{
					layOut(child);
				}
			}
		}
	}

	@BeforeClass
	public static void runeLiteLook() throws Exception
	{
		onSwing(RuneLiteLAF::setup);
	}

	/** Runs on the Swing thread; a failure there fails the test with its own message. */
	static void onSwing(Runnable body) throws Exception
	{
		final Throwable[] failed = new Throwable[1];
		SwingUtilities.invokeAndWait(() ->
		{
			try
			{
				body.run();
			}
			catch (RuntimeException | Error e)
			{
				failed[0] = e;
			}
		});
		if (failed[0] instanceof Error)
		{
			throw (Error) failed[0];
		}
		if (failed[0] != null)
		{
			throw (RuntimeException) failed[0];
		}
	}

	/** Every component of a class under {@code root}; a control's own insides are not looked into. */
	private static <T> List<T> all(Container root, Class<T> type)
	{
		final List<T> found = new ArrayList<>();
		for (Component child : root.getComponents())
		{
			if (type.isInstance(child))
			{
				found.add(type.cast(child));
			}
			if (child instanceof Container && !isControl(child))
			{
				found.addAll(all((Container) child, type));
			}
		}
		return found;
	}

	private static boolean isControl(Component component)
	{
		return component instanceof JComboBox || component instanceof JSlider || component instanceof JTextField;
	}

	private static <T extends Component> T named(Container root, Class<T> type, String name)
	{
		for (T component : all(root, type))
		{
			if (name.equals(component.getName()))
			{
				return component;
			}
		}
		throw new AssertionError("no " + type.getSimpleName() + " named " + name);
	}

	private static JLabel label(Container root, String text)
	{
		for (JLabel label : all(root, JLabel.class))
		{
			if (text.equals(label.getText()))
			{
				return label;
			}
		}
		return null;
	}

	private static List<String> texts(Container root)
	{
		final List<String> texts = new ArrayList<>();
		for (AbstractButton button : all(root, AbstractButton.class))
		{
			texts.add(button.getText());
		}
		return texts;
	}

	private static AbstractButton button(Container root, String text)
	{
		for (AbstractButton button : all(root, AbstractButton.class))
		{
			if (text.equals(button.getText()))
			{
				return button;
			}
		}
		throw new AssertionError("no button " + text);
	}

	private static boolean shown(Component component, Component root)
	{
		for (Component c = component; c != root; c = c.getParent())
		{
			if (!c.isVisible())
			{
				return false;
			}
		}
		return true;
	}

	/** A settings row is the control's parent. */
	private static boolean rowShown(Sidebar s, Class<? extends JComponent> type, String key)
	{
		return shown(named(s.panel, type, key).getParent(), s.panel);
	}

	private static SimpleEntry<String, Object> write(String key, Object value)
	{
		return new SimpleEntry<>(key, value);
	}

	/** Whether a tile is painted as the chosen one: the white edge, and a tick at the top right. */
	private static boolean chosen(Sidebar s, Theme theme)
	{
		final JLabel tile = named(s.panel, JLabel.class, theme.name());
		final BufferedImage image = new BufferedImage(tile.getWidth(), tile.getHeight(), BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		tile.paint(g);
		g.dispose();
		final boolean edge = image.getRGB(0, 0) == Color.WHITE.getRGB();
		assertEquals("the border and the tick of " + theme, edge,
			image.getRGB(tile.getWidth() - 13, 7) == Color.WHITE.getRGB());
		return edge;
	}

	private static void checkNothingCut(Sidebar s, String state)
	{
		s.layOut();
		final List<Component> parts = new ArrayList<>();
		parts.addAll(all(s.panel, JLabel.class));
		for (AbstractButton button : all(s.panel, AbstractButton.class))
		{
			final int words = button.getFontMetrics(button.getFont()).stringWidth(button.getText());
			assertTrue(state + ": " + button.getText() + " needs " + words + " px of " + button.getWidth(),
				words + 12 <= button.getWidth());
			assertEquals("looks as if it can be clicked", Cursor.HAND_CURSOR, button.getCursor().getType());
		}
		parts.addAll(all(s.panel, JComboBox.class));
		parts.addAll(all(s.panel, JTextField.class));
		for (Component part : parts)
		{
			if (!shown(part, s.panel))
			{
				continue;
			}
			final String what = state + ": " + part.getName() + " "
				+ (part instanceof JLabel ? ((JLabel) part).getText() : "");
			assertTrue(what + " is " + part.getWidth() + " wide and wants " + part.getPreferredSize().width,
				part.getWidth() >= part.getPreferredSize().width);
		}
		final int left = (WIDTH - CONTENT) / 2;
		for (Component part : all(s.panel, Component.class))
		{
			if (!shown(part, s.panel))
			{
				continue;
			}
			final Rectangle at = SwingUtilities.convertRectangle(part.getParent(), part.getBounds(), s.panel);
			assertTrue(state + ": " + part + " reaches past the " + CONTENT + " px",
				at.x >= left && at.x + at.width <= left + CONTENT);
		}
		final List<Container> rows = new ArrayList<>(all(s.panel, JPanel.class));
		rows.add(s.panel);
		for (Container row : rows)
		{
			final Component[] children = row.getComponents();
			for (int i = 0; i < children.length; i++)
			{
				for (int j = i + 1; j < children.length; j++)
				{
					if (children[i].isVisible() && children[j].isVisible())
					{
						assertFalse(state + ": " + children[i] + " lies over " + children[j],
							children[i].getBounds().intersects(children[j].getBounds()));
					}
				}
			}
		}
	}

	@Test
	public void t33_nothingIsCutInAnyState() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			for (Theme theme : Theme.values())
			{
				for (LevelUpPartyConfig.When when : LevelUpPartyConfig.When.values())
				{
					s.settings.values.put(LevelUpPartyConfig.THEME, theme);
					s.settings.values.put(LevelUpPartyConfig.WHEN, when);
					s.settings.values.put(LevelUpPartyConfig.GUESTS, PartyPlan.MAX_GUESTS);
					s.settings.values.put(LevelUpPartyConfig.SECONDS, LevelUpPartyConfig.LONGEST);
					s.panel.refresh();
					checkNothingCut(s, theme + " / " + when);
				}
			}
			final List<String> lines = new ArrayList<>();
			for (Verdict verdict : Verdict.values())
			{
				lines.add(verdict.words());
			}
			lines.add(Verdict.PICKED_LEVELS);
			lines.add(Verdict.PARTY_ON);
			for (String line : lines)
			{
				s.panel.say(line);
				checkNothingCut(s, line);
				assertNotNull(line, label(s.panel, line));
			}
			s.panel.showPaused(true);
			checkNothingCut(s, "paused");
		});
	}

	@Test
	public void d1_aClickChoosesTheTheme() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			s.layOut();
			// The default is the last of them, so every click changes the theme.
			assertEquals(Theme.values()[Theme.values().length - 1], s.settings.theme());
			for (Theme theme : Theme.values())
			{
				final JLabel tile = named(s.panel, JLabel.class, theme.name());
				s.writes.clear();
				tile.dispatchEvent(new MouseEvent(tile, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), 0, 5, 5,
					1, false, MouseEvent.BUTTON1));
				assertEquals(Arrays.asList(write(LevelUpPartyConfig.THEME, theme)), s.writes);
				for (Theme other : Theme.values())
				{
					assertEquals(theme + " was clicked, looking at " + other, other == theme, chosen(s, other));
				}
			}
		});
	}

	@Test
	public void d2_aSettingChangedElsewhereIsShown() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			final Map<String, Object> values = s.settings.values;
			values.put(LevelUpPartyConfig.THEME, Theme.GOBLIN_MOB);
			values.put(LevelUpPartyConfig.DANCE, Dance.TWIRL);
			values.put(LevelUpPartyConfig.WHEN, LevelUpPartyConfig.When.LEVELS_I_PICK);
			values.put(LevelUpPartyConfig.LEVELS, "12, 34");
			values.put(LevelUpPartyConfig.GUESTS, 17);
			values.put(LevelUpPartyConfig.SECONDS, 6);
			values.put(LevelUpPartyConfig.HUGE_AT_99, false);
			values.put(LevelUpPartyConfig.DURING_FIGHTS, false);
			values.put(LevelUpPartyConfig.IN_RAIDS, true);
			values.put(LevelUpPartyConfig.IN_PVP, true);
			values.put(LevelUpPartyConfig.SPEECH, false);
			values.put(LevelUpPartyConfig.TEXT_EFFECTS, false);
			values.put(LevelUpPartyConfig.PAST_99, true);
			values.put(LevelUpPartyConfig.SIDEBAR_ICON, LevelUpPartyConfig.SidebarIcon.PENGUIN);
			s.panel.refresh();
			s.layOut();

			assertTrue(chosen(s, Theme.GOBLIN_MOB));
			assertFalse(chosen(s, Theme.HUMAN_PARTY));
			assertEquals(Dance.TWIRL, named(s.panel, JComboBox.class, LevelUpPartyConfig.DANCE).getSelectedItem());
			assertTrue(named(s.panel, JToggleButton.class, "LEVELS_I_PICK").isSelected());
			assertFalse(named(s.panel, JToggleButton.class, "EVERY_LEVEL").isSelected());
			assertEquals("12, 34", named(s.panel, JTextField.class, LevelUpPartyConfig.LEVELS).getText());
			assertEquals(17, named(s.panel, JSlider.class, LevelUpPartyConfig.GUESTS).getValue());
			assertEquals(6, named(s.panel, JSlider.class, LevelUpPartyConfig.SECONDS).getValue());
			assertNotNull(label(s.panel, "17"));
			assertNotNull(label(s.panel, "6 seconds"));
			assertFalse(rowShown(s, JComboBox.class, LevelUpPartyConfig.DANCE));
			assertTrue(rowShown(s, JTextField.class, LevelUpPartyConfig.LEVELS));
			assertFalse(tick(s, LevelUpPartyConfig.HUGE_AT_99).isSelected());
			assertFalse(tick(s, LevelUpPartyConfig.DURING_FIGHTS).isSelected());
			assertTrue(tick(s, LevelUpPartyConfig.IN_RAIDS).isSelected());
			assertTrue(tick(s, LevelUpPartyConfig.IN_PVP).isSelected());
			assertFalse(tick(s, LevelUpPartyConfig.SPEECH).isSelected());
			assertFalse(tick(s, LevelUpPartyConfig.TEXT_EFFECTS).isSelected());
			assertTrue(tick(s, LevelUpPartyConfig.PAST_99).isSelected());
			assertNotNull(button(s.panel.menu, "Sidebar icon: Penguin"));
			assertEquals(new ArrayList<>(), s.writes);
		});
	}

	@Test
	public void d3_theRowsThatAreShown() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			for (Theme theme : Theme.values())
			{
				s.settings.values.put(LevelUpPartyConfig.THEME, theme);
				s.panel.refresh();
				assertEquals(theme.toString(), theme == Theme.HUMAN_PARTY || theme == Theme.SURPRISE_ME,
					rowShown(s, JComboBox.class, LevelUpPartyConfig.DANCE));
			}
			for (LevelUpPartyConfig.When when : LevelUpPartyConfig.When.values())
			{
				s.settings.values.put(LevelUpPartyConfig.WHEN, when);
				s.panel.refresh();
				assertEquals(when.toString(), when == LevelUpPartyConfig.When.LEVELS_I_PICK,
					rowShown(s, JTextField.class, LevelUpPartyConfig.LEVELS));
			}

			// Both rows shown, then each taken away: the panel is shorter by the row and its gap.
			s.settings.values.put(LevelUpPartyConfig.THEME, Theme.HUMAN_PARTY);
			s.panel.refresh();
			s.layOut();
			final int both = s.panel.getPreferredSize().height;
			final int danceRow = named(s.panel, JComboBox.class, LevelUpPartyConfig.DANCE).getParent().getHeight();
			final int levelsRow = named(s.panel, JTextField.class, LevelUpPartyConfig.LEVELS).getParent().getHeight();
			s.settings.values.put(LevelUpPartyConfig.THEME, Theme.GOBLIN_MOB);
			s.panel.refresh();
			assertEquals(both - danceRow - 12, s.panel.getPreferredSize().height);
			s.settings.values.put(LevelUpPartyConfig.WHEN, LevelUpPartyConfig.When.EVERY_LEVEL);
			s.panel.refresh();
			assertEquals(both - danceRow - levelsRow - 18, s.panel.getPreferredSize().height);
		});
	}

	/** "Pause until logout": one button, which says what it does next. */
	@Test
	public void d12_thePause() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			button(s.panel, "Pause until logout").doClick(0);
			assertEquals(1, s.pauses);
			assertTrue("no setting is written", s.writes.isEmpty());
			assertTrue(s.parties.isEmpty());

			s.panel.showPaused(true);
			assertFalse(texts(s.panel).contains("Pause until logout"));
			button(s.panel, "Resume parties").doClick(0);
			assertEquals(2, s.pauses);

			s.panel.showPaused(false);
			assertFalse(texts(s.panel).contains("Resume parties"));
			assertTrue(texts(s.panel).contains("Pause until logout"));
		});
	}

	/** The two buttons for which levels get a party. */
	@Test
	public void d8_everyLevelOrMyOwn() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			named(s.panel, JToggleButton.class, "LEVELS_I_PICK").doClick(0);
			assertEquals(Arrays.asList(write(LevelUpPartyConfig.WHEN, LevelUpPartyConfig.When.LEVELS_I_PICK)), s.writes);
			assertTrue(rowShown(s, JTextField.class, LevelUpPartyConfig.LEVELS));
			named(s.panel, JToggleButton.class, "EVERY_LEVEL").doClick(0);
			assertEquals(write(LevelUpPartyConfig.WHEN, LevelUpPartyConfig.When.EVERY_LEVEL), s.writes.get(1));
			assertFalse(rowShown(s, JTextField.class, LevelUpPartyConfig.LEVELS));
		});
	}

	/** The reset is the last thing in the sidebar, whether the player's own levels are shown or not. */
	@Test
	public void d9_theResetIsAtTheBottom() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			for (LevelUpPartyConfig.When when : LevelUpPartyConfig.When.values())
			{
				s.settings.values.put(LevelUpPartyConfig.WHEN, when);
				s.panel.refresh();
				s.layOut();
				final AbstractButton reset = button(s.panel, LevelUpPartyPanel.RESET_TEXT);
				final int top = SwingUtilities.convertPoint(reset, 0, 0, s.panel).y;
				for (JComponent part : Arrays.asList(named(s.panel, JToggleButton.class, "EVERY_LEVEL"),
					named(s.panel, JTextField.class, LevelUpPartyConfig.LEVELS), label(s.panel, "Only these levels get a party.")))
				{
					assertTrue(when + ": " + part.getName(), !shown(part, s.panel)
						|| SwingUtilities.convertPoint(part, 0, part.getHeight(), s.panel).y <= top);
				}
			}
		});
	}

	@Test
	public void d4_theSliders() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			drag(s, LevelUpPartyConfig.GUESTS, 13, "13", "8");
			drag(s, LevelUpPartyConfig.SECONDS, 17, "17 seconds", "5 seconds");
		});
	}

	private static void drag(Sidebar s, String key, int to, String after, String before)
	{
		final JSlider slider = named(s.panel, JSlider.class, key);
		final int from = slider.getValue();
		assertNotNull(label(s.panel, before));
		s.writes.clear();

		// Dragged away and back: nothing changed, nothing written.
		slider.setValueIsAdjusting(true);
		slider.setValue(to);
		slider.setValue(from);
		slider.setValueIsAdjusting(false);
		assertEquals(new ArrayList<>(), s.writes);

		slider.setValueIsAdjusting(true);
		slider.setValue(to);
		assertNotNull(label(s.panel, after));
		assertEquals(new ArrayList<>(), s.writes);
		slider.setValueIsAdjusting(false);
		assertEquals(Arrays.asList(write(key, to)), s.writes);
		assertEquals(to, slider.getValue());
	}

	@Test
	public void d5_myLevelsAreWrittenAsTyped() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			s.settings.values.put(LevelUpPartyConfig.WHEN, LevelUpPartyConfig.When.LEVELS_I_PICK);
			s.panel.refresh();
			final JTextField field = named(s.panel, JTextField.class, LevelUpPartyConfig.LEVELS);
			assertEquals("50, 60, 70, 80, 90, 99", field.getText());
			field.setCaretPosition(2);

			field.replaceSelection("5");
			assertEquals(Arrays.asList(write(LevelUpPartyConfig.LEVELS, "505, 60, 70, 80, 90, 99")), s.writes);
			assertEquals(3, field.getCaretPosition());
			field.replaceSelection(",");
			assertEquals(write(LevelUpPartyConfig.LEVELS, "505,, 60, 70, 80, 90, 99"), s.writes.get(1));
			assertEquals(2, s.writes.size());
			s.panel.refresh();
			assertEquals(4, field.getCaretPosition());

			// Emptied: written as empty, and the box stays empty.
			field.selectAll();
			field.replaceSelection("");
			assertEquals(write(LevelUpPartyConfig.LEVELS, ""), s.writes.get(s.writes.size() - 1));
			assertEquals("", field.getText());
		});
	}

	private static JCheckBoxMenuItem tick(Sidebar s, String key)
	{
		return named(s.panel.menu, JCheckBoxMenuItem.class, key);
	}

	/** Shows the menu far off the screen, so that whether it is open can be asked. */
	private static void openOffScreen(Sidebar s)
	{
		s.panel.menu.setLocation(-4000, -4000);
		s.panel.menu.setVisible(true);
		assertTrue(s.panel.menu.isVisible());
	}

	@Test
	public void d6_theSwitches() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			final String[] keys = {LevelUpPartyConfig.HUGE_AT_99, LevelUpPartyConfig.DURING_FIGHTS,
				LevelUpPartyConfig.IN_RAIDS, LevelUpPartyConfig.IN_PVP, LevelUpPartyConfig.SPEECH, LevelUpPartyConfig.TEXT_EFFECTS,
				LevelUpPartyConfig.PAST_99};
			final boolean[] stored = {false, false, true, true, false, false, true};
			for (int i = 0; i < keys.length; i++)
			{
				s.settings.values.put(keys[i], stored[i]);
			}
			// The menu opens: the listeners are what an opening runs.
			for (PopupMenuListener listener : s.panel.menu.getPopupMenuListeners())
			{
				listener.popupMenuWillBecomeVisible(new PopupMenuEvent(s.panel.menu));
			}
			for (int i = 0; i < keys.length; i++)
			{
				assertEquals(keys[i], stored[i], tick(s, keys[i]).isSelected());
			}

			openOffScreen(s);
			try
			{
				for (int i = 0; i < keys.length; i++)
				{
					final JCheckBoxMenuItem item = tick(s, keys[i]);
					item.setSize(item.getPreferredSize());
					s.writes.clear();
					final MouseEvent release = new MouseEvent(item, MouseEvent.MOUSE_RELEASED,
						System.currentTimeMillis(), 0, 3, 3, 1, false, MouseEvent.BUTTON1);
					item.dispatchEvent(release);
					assertEquals(Arrays.asList(write(keys[i], !stored[i])), s.writes);
					assertEquals(!stored[i], item.isSelected());
					assertTrue("taken before Swing's own handling, which closes the menu", release.isConsumed());
					assertTrue(s.panel.menu.isVisible());
				}
			}
			finally
			{
				s.panel.closeMenu();
			}
		});
	}

	/** The icon menu: the coin's switch first, then the pictures, and their rows show the coin only while it is on. */
	@Test
	public void d11_theIconMenu() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			final JMenu icons = (JMenu) button(s.panel.menu, "Sidebar icon: Goblin");
			assertEquals(LevelUpPartyConfig.SidebarIcon.values().length + 1, icons.getItemCount());
			assertTrue(icons.getItem(0).isSelected());
			icons.getItem(3).doClick(0);
			assertEquals(write(LevelUpPartyConfig.SIDEBAR_ICON, LevelUpPartyConfig.SidebarIcon.COW), s.writes.get(0));
			assertEquals("Sidebar icon: Cow", icons.getText());

			final int[] withCoin = corner(icons.getItem(1));
			icons.getItem(0).doClick(0);
			assertEquals(write(LevelUpPartyConfig.SIDEBAR_COIN, false), s.writes.get(1));
			assertFalse(Arrays.equals(withCoin, corner(icons.getItem(1))));
			icons.getItem(0).doClick(0);
			assertTrue(Arrays.equals(withCoin, corner(icons.getItem(1))));
		});
	}

	/** The pixels of a row's picture where the coin lies. */
	private static int[] corner(JMenuItem row)
	{
		row.setSize(row.getPreferredSize());
		final BufferedImage image = new BufferedImage(row.getWidth(), row.getHeight(), BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		row.paint(graphics);
		graphics.dispose();
		return image.getRGB(row.getWidth() - row.getInsets().right - 16, (row.getHeight() - 16) / 2, 9, 9, null, 0, 9);
	}

	/** The menu's last row but one hides the sidebar button, but asks first and says where to find it again. */
	@Test
	public void d10_hidingTheSidebar() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			final boolean[] answer = {false};
			s.panel.hideQuestion = () -> answer[0];
			button(s.panel.menu, LevelUpPartyPanel.HIDE_TEXT).doClick(0);
			assertEquals(new ArrayList<>(), s.writes);
			answer[0] = true;
			button(s.panel.menu, LevelUpPartyPanel.HIDE_TEXT).doClick(0);
			assertEquals(write(LevelUpPartyConfig.SHOW_SIDEBAR, false), s.writes.get(0));
			assertTrue(LevelUpPartyPanel.HIDE_ASK.contains("\"Show the sidebar button\""));
		});
	}

	@Test
	public void d7_theButtons() throws Exception
	{
		onSwing(() ->
		{
			final Sidebar s = new Sidebar();
			button(s.panel, "Throw a party").doClick(0);
			assertEquals(Arrays.asList(false), s.parties);
			button(s.panel, "Throw a 99 party").doClick(0);
			assertEquals(Arrays.asList(false, true), s.parties);

			button(s.panel.menu, LevelUpPartyPanel.RESET_TEXT).doClick(0);
			assertEquals(1, s.resets);
			button(s.panel, LevelUpPartyPanel.RESET_TEXT).doClick(0);
			assertEquals(2, s.resets);

			openOffScreen(s);
			button(s.panel.menu, LevelUpPartyPanel.OK_TEXT).doClick(0);
			assertFalse(s.panel.menu.isVisible());
		});
	}
}
