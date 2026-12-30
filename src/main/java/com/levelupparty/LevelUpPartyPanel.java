package com.levelupparty;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;

/**
 * The sidebar panel, made for somebody who opens it for the first time: the message card, whose top row ends with the
 * support pair; a big button to see a party now; and below it what can be chosen, one thing under another, each under its
 * name. The rest is in the settings menu the settings icon opens (STANDARD A4 and A5).
 */
public class LevelUpPartyPanel extends PluginPanel
{
	/** The plugin's GitHub page, what the menu header's fourth mark opens. */
	static final String GITHUB_URL = "https://github.com/2hBuilds/level-up-party";

	/** The menu's rows. */
	static final String RESET_TEXT = "Reset to default";
	static final String OK_TEXT = "OK";
	static final String HIDE_TEXT = "Hide the sidebar button...";

	/** What the player is asked before the button goes: where to find it again. */
	static final String HIDE_ASK = "This hides Level Up Party's button in the sidebar.\n"
		+ "Your parties go on with the settings you picked.\n\n"
		+ "To show it again, open RuneLite's settings, find 2h Level Up Party\n"
		+ "and turn on \"Show the sidebar button\".";

	/** The two buttons' words. */
	private static final String PARTY_TEXT = "Throw a party";
	private static final String BIG_PARTY_TEXT = "Throw a 99 party";
	/** The pause button's words: what a press does. */
	private static final String PAUSE_TEXT = "Pause until logout";
	private static final String RESUME_TEXT = "Resume parties";

	/** Under them, for whoever sees them for the first time. */
	private static final String HINT = "Try it now. Only you can see it.";
	private static final String LEVELS_HINT = "Only these levels get a party.";

	/** Between the blocks, between the parts of one, and between two buttons side by side, in px. */
	private static final int BLOCK_GAP = 12;
	private static final int ROW_GAP = 6;
	private static final int BUTTON_GAP = 7;
	private static final int FIRST_HEIGHT = 38;
	private static final int CONTROL_HEIGHT = 28;
	private static final String LIST_STYLE = "arc: 4; focusWidth: 0; borderColor: #5a5a5a; buttonBackground: #373737;"
		+ " buttonArrowColor: #ffffff; buttonHoverArrowColor: #ffffff";
	/** The sliders in grey: the first button is the view's one orange thing. */
	private static final String SLIDER_STYLE = "trackWidth: 4; thumbSize: 14,14; trackColor: #5a5a5a; trackValueColor: #dcdcdc; thumbColor: #ffffff;"
		+ " hoverThumbColor: #ffffff; pressedThumbColor: #ffffff; focusedColor: #ffffff00";
	/** The card's padding, in px. */
	private static final int PADDING = 8;
	/** The card's bold line. */
	private static final String HEADLINE = "Level Up Party";
	/** The settings icon's size, in px. */
	private static final int ICON_SIZE = 12;
	/** A press on the settings icon this soon after the menu closed is the press that closed it, not a new open. */
	private static final long REOPEN_GUARD_NANOS = 250_000_000L;

	private final LevelUpPartyConfig config;
	private final Runnable resetToDefault;
	/** Why there is no party, or that there is one. At 12 px the longest line is 217 px wide, at 11 px 193. */
	private final JLabel words = line(Verdict.LOGGED_OUT.words(), FontManager.getDefaultFont().deriveFont(11f),
		ColorScheme.LIGHT_GRAY_COLOR);
	private final JButton pause = Look.second(PAUSE_TEXT);
	private final SupportLinks support;
	private final SidebarIconMenu<LevelUpPartyConfig.SidebarIcon> iconMenu;
	/** What the icon menu's rows show; painted again when the coin comes or goes. */
	private final Map<LevelUpPartyConfig.SidebarIcon, BufferedImage> iconPictures =
		new EnumMap<>(LevelUpPartyConfig.SidebarIcon.class);
	private final BiConsumer<String, Object> write;
	private final ThemeGrid themes;
	private final JComboBox<Dance> dance = new JComboBox<>(Dance.values());
	private final JTextField levels = new JTextField();
	private final JSlider guests = new JSlider(1, PartyPlan.MAX_GUESTS);
	private final JSlider seconds = new JSlider(LevelUpPartyConfig.SHORTEST, LevelUpPartyConfig.LONGEST);
	private final JLabel guestsNow = new JLabel();
	private final JLabel secondsNow = new JLabel();
	private final JPanel danceRow;
	private final JPanel levelsRow = new JPanel(new BorderLayout(0, 4));
	/** Each puts one switch or slider name as the setting is. */
	private final List<Runnable> shown = new ArrayList<>();
	/** True while {@link #refresh} sets the controls, so that none of them writes back. */
	private boolean refreshing;
	/** Asks whether to hide the sidebar button; true for yes. */
	BooleanSupplier hideQuestion = this::mayHide;
	/** The settings menu; it is no child of the panel, so its tests take it from here. */
	final JPopupMenu menu;
	private long closedAtNanos = System.nanoTime() - 2 * REOPEN_GUARD_NANOS;

	/**
	 * @param config the settings the panel shows
	 * @param write writes one setting: its key and its new value
	 * @param party throws a party to try it: the huge one at 99 when true
	 * @param togglePause pauses the parties until the player logs out, or resumes them
	 * @param resetToDefault what "Reset to default" does: puts the plugin's settings back to their defaults
	 */
	LevelUpPartyPanel(LevelUpPartyConfig config, BiConsumer<String, Object> write, Consumer<Boolean> party,
		Runnable togglePause, Runnable resetToDefault)
	{
		super();
		this.config = config;
		this.write = write;
		this.themes = new ThemeGrid(theme -> write.accept(LevelUpPartyConfig.THEME, theme));
		this.danceRow = danceBlock();
		this.resetToDefault = resetToDefault;
		this.iconMenu = new SidebarIconMenu<>(LevelUpPartyConfig.SidebarIcon.values(), this::iconPicture,
			icon -> write.accept(LevelUpPartyConfig.SIDEBAR_ICON, icon));
		this.iconMenu.insert(switchRow(LevelUpPartyConfig.SIDEBAR_COIN, "2h coin", config::sidebarIconCoin), 0);
		this.support = new SupportLinks("2h Level Up Party", Version.CURRENT, GITHUB_URL, LinkBrowser::browse, this::closeMenu);
		this.menu = buildMenu();

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARKER_GRAY_COLOR);
		setBorder(new EmptyBorder(BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET));
		slider(guests, LevelUpPartyConfig.GUESTS, guestsNow, String::valueOf, config::guests);
		slider(seconds, LevelUpPartyConfig.SECONDS, secondsNow, value -> value + " seconds", config::seconds);
		add(column(messageCard(), buttons(party), pauseBlock(togglePause), choice("Who comes?", null, themes), danceRow,
			choice("Guests", guestsNow, guests), choice("Length", secondsNow, seconds), whenBlock(),
			resetBlock()), BorderLayout.NORTH);
		refresh();
	}

	/** The card's grey line (Swing thread). */
	void say(String line)
	{
		words.setText(line);
	}

	/** Whether the parties are paused, so what the pause button does next (Swing thread). */
	void showPaused(boolean paused)
	{
		pause.setText(paused ? RESUME_TEXT : PAUSE_TEXT);
	}

	/** Shows the settings as they are now (Swing thread). */
	void refresh()
	{
		refreshing = true;
		try
		{
			final Theme theme = config.theme();
			themes.choose(theme);
			dance.setSelectedItem(config.dance());
			// Not set when it is there already: that would move the caret while the player types.
			if (!levels.getText().equals(config.levels()))
			{
				levels.setText(config.levels());
			}
			shown.forEach(Runnable::run);
			iconMenu.select(config.sidebarIcon());
			iconPictures.forEach((icon, picture) -> NavIcon.paint(picture, icon, config.sidebarIconCoin()));
			iconMenu.getPopupMenu().repaint();
			danceRow.setVisible(theme == Theme.HUMAN_PARTY || theme == Theme.SURPRISE_ME);
			levelsRow.setVisible(config.when() == LevelUpPartyConfig.When.LEVELS_I_PICK);
		}
		finally
		{
			refreshing = false;
		}
		revalidate();
		repaint();
	}

	/** Writes a setting the player changed; what {@link #refresh} sets itself is not written. */
	private void changed(String key, Object value)
	{
		if (!refreshing)
		{
			write.accept(key, value);
		}
	}

	/** The blocks under each other, each the full width. */
	private static JPanel column(JPanel... blocks)
	{
		final JPanel column = new JPanel(new GridBagLayout());
		column.setOpaque(false);
		for (int i = 0; i < blocks.length; i++)
		{
			column.add(blocks[i], under(i, i == 0 ? 0 : BLOCK_GAP, 0));
		}
		return column;
	}

	/**
	 * The place of the {@code index}th part of a column. The gaps belong to the parts, so a hidden one takes no room.
	 */
	private static GridBagConstraints under(int index, int above, int below)
	{
		final GridBagConstraints at = new GridBagConstraints();
		at.gridx = 0;
		at.gridy = index;
		at.weightx = 1;
		at.fill = GridBagConstraints.HORIZONTAL;
		at.insets = new Insets(above, 0, below, 0);
		return at;
	}

	/** What everybody presses first: a party now, with the settings below. */
	private static JPanel buttons(Consumer<Boolean> party)
	{
		final JButton small = Look.first(PARTY_TEXT);
		small.setPreferredSize(new Dimension(0, FIRST_HEIGHT));
		small.addActionListener(e -> party.accept(false));
		final JButton big = Look.second(BIG_PARTY_TEXT);
		big.setPreferredSize(new Dimension(0, CONTROL_HEIGHT));
		big.addActionListener(e -> party.accept(true));
		final JLabel hint = line(HINT, FontManager.getDefaultFont().deriveFont(11f), ColorScheme.LIGHT_GRAY_COLOR);
		return stack(ROW_GAP, small, big, hint);
	}

	/** For whoever wants no parties for a while: they come back by themselves at the next login. */
	private JPanel pauseBlock(Runnable togglePause)
	{
		pause.setPreferredSize(new Dimension(0, CONTROL_HEIGHT));
		pause.addActionListener(e -> togglePause.run());
		return stack(0, pause);
	}

	/** The last thing in the sidebar: everything as it was in the beginning, the same as in the settings menu. */
	private JPanel resetBlock()
	{
		final JButton reset = Look.second(RESET_TEXT);
		reset.setPreferredSize(new Dimension(0, CONTROL_HEIGHT));
		reset.addActionListener(e -> resetToDefault.run());
		return stack(0, reset);
	}

	/** Parts under each other, close together: what belongs to one block. */
	private static JPanel stack(int gap, JComponent... parts)
	{
		final JPanel stack = new JPanel(new GridBagLayout());
		stack.setOpaque(false);
		for (int i = 0; i < parts.length; i++)
		{
			stack.add(parts[i], under(i, i == 0 ? 0 : gap, 0));
		}
		return stack;
	}

	/** One thing to choose: its name in bold, and at the right what it is now, over the control. */
	private static JPanel choice(String name, JLabel value, JComponent... controls)
	{
		final JPanel head = new JPanel(new BorderLayout());
		head.setOpaque(false);
		final JLabel title = new JLabel(name);
		title.setFont(FontManager.getDefaultBoldFont().deriveFont(13f));
		title.setForeground(Color.WHITE);
		head.add(title, BorderLayout.WEST);
		if (value != null)
		{
			value.setFont(FontManager.getDefaultFont().deriveFont(12f));
			value.setForeground(Color.WHITE);
			head.add(value, BorderLayout.EAST);
		}
		final JComponent[] parts = new JComponent[controls.length + 1];
		parts[0] = head;
		System.arraycopy(controls, 0, parts, 1, controls.length);
		// a slider has clear ground of its own
		return stack(controls[0] instanceof JSlider ? 0 : ROW_GAP, parts);
	}

	private JPanel danceBlock()
	{
		dance.setName(LevelUpPartyConfig.DANCE);
		dance.addActionListener(e -> changed(LevelUpPartyConfig.DANCE, dance.getSelectedItem()));
		dance.setFont(FontManager.getDefaultFont().deriveFont(12f));
		dance.setFocusable(false);
		dance.setBackground(Look.BUTTON);
		dance.setForeground(Color.WHITE);
		dance.putClientProperty("FlatLaf.style", LIST_STYLE);
		dance.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		dance.setPreferredSize(new Dimension(0, CONTROL_HEIGHT));
		return choice("Dance", null, dance);
	}

	/** Which levels get a party: two buttons, and under them the player's own list when it is used. */
	private JPanel whenBlock()
	{
		final JPanel pair = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		pair.setOpaque(false);
		final ButtonGroup one = new ButtonGroup();
		for (LevelUpPartyConfig.When value : LevelUpPartyConfig.When.values())
		{
			final JToggleButton button = Look.choice(value.toString());
			button.setName(value.name());
			button.setPreferredSize(new Dimension(0, CONTROL_HEIGHT));
			button.addActionListener(e -> changed(LevelUpPartyConfig.WHEN, value));
			one.add(button);
			pair.add(button);
			shown.add(() -> button.setSelected(config.when() == value));
		}
		levels.setName(LevelUpPartyConfig.LEVELS);
		levels.setFont(FontManager.getDefaultFont().deriveFont(12f));
		// A text box wants to be as wide as its text; this one scrolls instead.
		levels.setPreferredSize(new Dimension(0, CONTROL_HEIGHT));
		levels.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				changed(LevelUpPartyConfig.LEVELS, levels.getText());
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				changed(LevelUpPartyConfig.LEVELS, levels.getText());
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				// Only styles change here, and a text box has none.
			}
		});
		final JLabel hint = new JLabel(LEVELS_HINT);
		hint.setFont(FontManager.getDefaultFont().deriveFont(11f));
		hint.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		levelsRow.setOpaque(false);
		levelsRow.add(levels, BorderLayout.NORTH);
		levelsRow.add(hint, BorderLayout.SOUTH);
		return choice("Party for", null, pair, levelsRow);
	}

	/**
	 * Wires one slider: its number follows it while it is dragged, its value is written when it is let go.
	 *
	 * @param now where the number stands
	 * @param words the number in words
	 * @param stored the setting as it is
	 */
	private void slider(JSlider slider, String key, JLabel now, IntFunction<String> words, IntSupplier stored)
	{
		slider.setName(key);
		slider.setOpaque(false);
		slider.setFocusable(false);
		slider.putClientProperty("FlatLaf.style", SLIDER_STYLE);
		slider.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		slider.setPreferredSize(new Dimension(0, slider.getPreferredSize().height));
		slider.addChangeListener(e ->
		{
			now.setText(words.apply(slider.getValue()));
			if (!slider.getValueIsAdjusting() && slider.getValue() != stored.getAsInt())
			{
				changed(key, slider.getValue());
			}
		});
		shown.add(() ->
		{
			slider.setValue(stored.getAsInt());
			now.setText(words.apply(slider.getValue()));
		});
	}

	/** The message card: the top row with the support pair at its right end, then the two centred lines. */
	private JPanel messageCard()
	{
		final JPanel card = new JPanel(new BorderLayout());
		card.setBackground(ColorScheme.DARK_GRAY_COLOR);
		card.setBorder(new EmptyBorder(PADDING, PADDING, PADDING, PADDING));

		final JPanel topRow = new JPanel(new BorderLayout());
		topRow.setOpaque(false);
		topRow.add(support.supportPair(settingsIcon()), BorderLayout.EAST);
		card.add(topRow, BorderLayout.NORTH);

		final JPanel lines = new JPanel();
		lines.setLayout(new BoxLayout(lines, BoxLayout.Y_AXIS));
		lines.setOpaque(false);
		lines.setBorder(new EmptyBorder(PADDING, 0, PADDING, 0));
		lines.add(line(HEADLINE, FontManager.getDefaultBoldFont().deriveFont(14f), Color.WHITE));
		lines.add(Box.createVerticalStrut(4));
		lines.add(words);
		card.add(lines, BorderLayout.CENTER);
		return card;
	}

	/** One centred line of the card. */
	private static JLabel line(String text, Font font, Color colour)
	{
		final JLabel label = new JLabel(text, SwingConstants.CENTER);
		label.setFont(font);
		label.setForeground(colour);
		label.setAlignmentX(Component.CENTER_ALIGNMENT);
		return label;
	}

	/** The settings icon: grey at rest, orange under the mouse; a press opens the menu under it. */
	private JLabel settingsIcon()
	{
		final JLabel[] self = new JLabel[1];
		self[0] = SupportLinks.namedIconButton(GearGlyph.icon(ICON_SIZE, ColorScheme.LIGHT_GRAY_COLOR),
			GearGlyph.icon(ICON_SIZE, ColorScheme.BRAND_ORANGE), SupportLinks.SETTINGS_TIP, () -> openMenu(self[0]));
		self[0].setBorder(SupportLinks.iconBorder());
		return self[0];
	}

	/** Opens the menu under {@code anchor}; the press that closed it a moment ago opens nothing, so the icon toggles. */
	private void openMenu(JLabel anchor)
	{
		if (!anchor.isShowing() || System.nanoTime() - closedAtNanos < REOPEN_GUARD_NANOS)
		{
			return;
		}
		menu.show(anchor, 0, anchor.getHeight());
	}

	/** Takes the menu down: OK, a link press, or the reset. */
	void closeMenu()
	{
		menu.setVisible(false);
	}

	/** The settings menu: the header, the switches, the sidebar icon choice and the OK row, a rule between them. */
	private JPopupMenu buildMenu()
	{
		final JPopupMenu popup = new JPopupMenu();
		popup.setBorder(new EmptyBorder(5, 5, 5, 5));
		popup.add(support.header());
		popup.addSeparator();
		popup.add(switchRow(LevelUpPartyConfig.HUGE_AT_99, "Huge party at 99", config::hugeAt99));
		popup.add(switchRow(LevelUpPartyConfig.DURING_FIGHTS, "Party during fights", config::duringFights));
		popup.add(switchRow(LevelUpPartyConfig.IN_RAIDS, "Party in raids and boss fights", config::inRaids));
		popup.add(switchRow(LevelUpPartyConfig.IN_PVP, "Party in PvP areas", config::inPvp));
		popup.add(switchRow(LevelUpPartyConfig.SPEECH, "Guests talk", config::speech));
		popup.add(switchRow(LevelUpPartyConfig.TEXT_EFFECTS, "Glow and wave text", config::textEffects));
		popup.add(switchRow(LevelUpPartyConfig.PAST_99, "Levels past 99", config::past99));
		popup.addSeparator();
		popup.add(iconMenu);
		popup.add(hideRow());
		popup.addSeparator();
		popup.add(okRow());
		popup.addPopupMenuListener(new PopupMenuListener()
		{
			@Override
			public void popupMenuWillBecomeVisible(PopupMenuEvent e)
			{
				refresh();
			}

			@Override
			public void popupMenuWillBecomeInvisible(PopupMenuEvent e)
			{
				closedAtNanos = System.nanoTime();
			}

			@Override
			public void popupMenuCanceled(PopupMenuEvent e)
			{
				closedAtNanos = System.nanoTime();
			}
		});
		return popup;
	}

	/** One switch of the menu. */
	private Switch switchRow(String key, String text, Supplier<Boolean> stored)
	{
		final Switch item = new Switch(text);
		item.setName(key);
		item.addActionListener(e -> changed(key, item.isSelected()));
		shown.add(() -> item.setSelected(stored.get()));
		return item;
	}

	private BufferedImage iconPicture(LevelUpPartyConfig.SidebarIcon icon)
	{
		return iconPictures.computeIfAbsent(icon, key -> NavIcon.create(key, config.sidebarIconCoin()));
	}

	/** Unlike a switch, a click on it closes the menu, so that the question is not under it. */
	private JMenuItem hideRow()
	{
		final JMenuItem row = new JMenuItem(HIDE_TEXT);
		row.setFont(iconMenu.getFont());
		row.setForeground(Color.WHITE);
		row.addActionListener(e ->
		{
			if (hideQuestion.getAsBoolean())
			{
				write.accept(LevelUpPartyConfig.SHOW_SIDEBAR, false);
			}
		});
		return row;
	}

	private boolean mayHide()
	{
		return JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(this), HIDE_ASK, "Hide the sidebar button",
			JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
	}

	/** The menu's last row: "Reset to default" at its left, "OK" at its right. */
	private JPanel okRow()
	{
		final JPanel row = new JPanel();
		row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
		row.setOpaque(false);
		row.setBorder(new EmptyBorder(2, 6, 2, 6));
		final JButton reset = button(RESET_TEXT);
		reset.addActionListener(e -> resetToDefault.run());
		final JButton ok = button(OK_TEXT);
		ok.addActionListener(e -> closeMenu());
		row.add(reset);
		row.add(Box.createHorizontalGlue());
		row.add(ok);
		return row;
	}

	/** A small button in the menu's 12 px type, no wider than its word. */
	private static JButton button(String text)
	{
		final JButton button = new JButton(text);
		button.setFont(FontManager.getDefaultFont().deriveFont(12f));
		button.setFocusable(false);
		button.setMaximumSize(button.getPreferredSize());
		return button;
	}

	/** A tick row that takes the left release itself, so the menu stays open. */
	private static final class Switch extends JCheckBoxMenuItem
	{
		Switch(String text)
		{
			super(text);
			setFont(FontManager.getDefaultFont().deriveFont(12f));
			setForeground(Color.WHITE);
		}

		@Override
		protected void processMouseEvent(MouseEvent e)
		{
			if (e.getID() == MouseEvent.MOUSE_RELEASED && contains(e.getPoint()))
			{
				// Swing clicks a row on any button's release, so the others are swallowed here too.
				if (SwingUtilities.isLeftMouseButton(e))
				{
					doClick(0);
					getModel().setArmed(true);
				}
				e.consume();
				return;
			}
			super.processMouseEvent(e);
		}
	}
}
