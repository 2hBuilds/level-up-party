package com.levelupparty;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSlider;
import javax.swing.JTextField;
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
 * The sidebar panel: the message card, whose top row ends with the support pair; the two party buttons; the themes;
 * the party's settings; and the settings menu the settings icon opens (STANDARD A4 and A5).
 */
public class LevelUpPartyPanel extends PluginPanel
{
	/** The plugin's GitHub page, what the menu header's fourth mark opens. */
	static final String GITHUB_URL = "https://github.com/2hBuilds/level-up-party";

	/** The menu's rows. */
	static final String RESET_TEXT = "Reset to default";
	static final String OK_TEXT = "OK";

	/** The two buttons' words. */
	private static final String PARTY_TEXT = "Throw a party";
	private static final String BIG_PARTY_TEXT = "Throw a 99 party";

	/** Between the blocks, between the rows of the last one, and between the two buttons, in px. */
	private static final int BLOCK_GAP = 10;
	private static final int ROW_GAP = 6;
	private static final int BUTTON_GAP = 7;
	/** A settings row: the name's column and the control beside it, together the sidebar's 213 px. */
	private static final int NAME_WIDTH = 70;
	private static final int CONTROL_WIDTH = 143;
	/** The sliders in grey: the chosen theme is the view's one orange thing. */
	private static final String SLIDER_STYLE = "trackValueColor: #a5a5a5; thumbColor: #a5a5a5; hoverThumbColor: #ffffff;"
		+ " pressedThumbColor: #ffffff; focusedColor: #a5a5a500";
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
	private final SupportLinks support;
	private final SidebarIconMenu<LevelUpPartyConfig.SidebarIcon> iconMenu;
	private final BiConsumer<String, Object> write;
	private final ThemeGrid themes;
	private final JComboBox<Dance> dance = new JComboBox<>(Dance.values());
	private final JComboBox<LevelUpPartyConfig.When> when = new JComboBox<>(LevelUpPartyConfig.When.values());
	private final JTextField levels = new JTextField();
	private final JSlider guests = new JSlider(1, PartyPlan.MAX_GUESTS);
	private final JSlider seconds = new JSlider(LevelUpPartyConfig.SHORTEST, LevelUpPartyConfig.LONGEST);
	private final JLabel guestsName = name("");
	private final JLabel secondsName = name("");
	private final JPanel danceRow;
	private final JPanel levelsRow;
	/** Each puts one switch or slider name as the setting is. */
	private final List<Runnable> shown = new ArrayList<>();
	/** True while {@link #refresh} sets the controls, so that none of them writes back. */
	private boolean refreshing;
	/** The settings menu; it is no child of the panel, so its tests take it from here. */
	final JPopupMenu menu;
	private long closedAtNanos = System.nanoTime() - 2 * REOPEN_GUARD_NANOS;

	/**
	 * @param config the settings the panel shows
	 * @param write writes one setting: its key and its new value
	 * @param party throws a party to try it: the huge one at 99 when true
	 * @param resetToDefault what "Reset to default" does: puts the plugin's settings back to their defaults
	 */
	LevelUpPartyPanel(LevelUpPartyConfig config, BiConsumer<String, Object> write, Consumer<Boolean> party,
		Runnable resetToDefault)
	{
		super();
		this.config = config;
		this.write = write;
		this.themes = new ThemeGrid(theme -> write.accept(LevelUpPartyConfig.THEME, theme));
		this.danceRow = row(name("Dance"), dance);
		this.levelsRow = row(name("My levels"), levels);
		this.resetToDefault = resetToDefault;
		this.iconMenu = new SidebarIconMenu<>(LevelUpPartyConfig.SidebarIcon.values(), NavIcon::create,
			icon -> write.accept(LevelUpPartyConfig.SIDEBAR_ICON, icon));
		this.support = new SupportLinks("2h Level Up Party", Version.CURRENT, GITHUB_URL, LinkBrowser::browse, this::closeMenu);
		this.menu = buildMenu();

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARKER_GRAY_COLOR);
		setBorder(new EmptyBorder(BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET, BORDER_OFFSET));
		add(column(messageCard(), buttons(party), themeBlock(), rows()), BorderLayout.NORTH);
		refresh();
	}

	/** The card's grey line (Swing thread). */
	void say(String line)
	{
		words.setText(line);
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
			when.setSelectedItem(config.when());
			// Not set when it is there already: that would move the caret while the player types.
			if (!levels.getText().equals(config.levels()))
			{
				levels.setText(config.levels());
			}
			shown.forEach(Runnable::run);
			iconMenu.select(config.sidebarIcon());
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

	/** The two buttons that try a party. */
	private static JPanel buttons(Consumer<Boolean> party)
	{
		final JPanel pair = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		pair.setOpaque(false);
		for (boolean big : new boolean[]{false, true})
		{
			final JButton button = button(big ? BIG_PARTY_TEXT : PARTY_TEXT);
			// The look's own side margins leave no room for the words in half the sidebar.
			button.setMargin(new Insets(4, 0, 4, 0));
			button.addActionListener(e -> party.accept(big));
			pair.add(button);
		}
		return pair;
	}

	/** The caption "Theme" over the grid. */
	private JPanel themeBlock()
	{
		final JPanel block = new JPanel(new BorderLayout(0, ROW_GAP));
		block.setOpaque(false);
		final JLabel caption = new JLabel("Theme");
		caption.setFont(FontManager.getDefaultFont().deriveFont(11f));
		caption.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		block.add(caption, BorderLayout.NORTH);
		block.add(themes, BorderLayout.CENTER);
		return block;
	}

	/** The party's settings, one row each. */
	private JPanel rows()
	{
		dance.setName(LevelUpPartyConfig.DANCE);
		dance.addActionListener(e -> changed(LevelUpPartyConfig.DANCE, dance.getSelectedItem()));
		when.setName(LevelUpPartyConfig.WHEN);
		when.addActionListener(e -> changed(LevelUpPartyConfig.WHEN, when.getSelectedItem()));
		for (JComboBox<?> box : new JComboBox<?>[]{dance, when})
		{
			box.setFont(FontManager.getDefaultFont().deriveFont(12f));
			box.setFocusable(false);
		}
		levels.setName(LevelUpPartyConfig.LEVELS);
		levels.setFont(FontManager.getDefaultFont().deriveFont(12f));
		// A text box wants to be as wide as its text; this one scrolls instead.
		levels.setPreferredSize(new Dimension(CONTROL_WIDTH, levels.getPreferredSize().height));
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
		slider(guests, LevelUpPartyConfig.GUESTS, guestsName, value -> "Guests " + value, config::guests);
		slider(seconds, LevelUpPartyConfig.SECONDS, secondsName, value -> "Length " + value + " s", config::seconds);

		final JPanel[] rows = {danceRow, row(name("When"), when), levelsRow, row(guestsName, guests),
			row(secondsName, seconds)};
		final JPanel block = new JPanel(new GridBagLayout());
		block.setOpaque(false);
		for (int i = 0; i < rows.length; i++)
		{
			block.add(rows[i], under(i, 0, i == rows.length - 1 ? 0 : ROW_GAP));
		}
		return block;
	}

	/**
	 * Wires one slider: its number follows it while it is dragged, its value is written when it is let go.
	 *
	 * @param words the row's name with the number in it
	 * @param stored the setting as it is
	 */
	private void slider(JSlider slider, String key, JLabel name, IntFunction<String> words, IntSupplier stored)
	{
		slider.setName(key);
		slider.setOpaque(false);
		slider.setFocusable(false);
		slider.putClientProperty("FlatLaf.style", SLIDER_STYLE);
		slider.setPreferredSize(new Dimension(CONTROL_WIDTH, slider.getPreferredSize().height));
		slider.addChangeListener(e ->
		{
			name.setText(words.apply(slider.getValue()));
			if (!slider.getValueIsAdjusting() && slider.getValue() != stored.getAsInt())
			{
				changed(key, slider.getValue());
			}
		});
		shown.add(() ->
		{
			slider.setValue(stored.getAsInt());
			name.setText(words.apply(slider.getValue()));
		});
	}

	/** A row's name, in its column. */
	private static JLabel name(String text)
	{
		final JLabel label = new JLabel(text);
		label.setFont(FontManager.getDefaultBoldFont().deriveFont(12f));
		label.setForeground(Color.WHITE);
		label.setPreferredSize(new Dimension(NAME_WIDTH, label.getPreferredSize().height));
		return label;
	}

	/** One settings row: the name at the left, the control in the rest. */
	private static JPanel row(JLabel name, JComponent control)
	{
		final JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.add(name, BorderLayout.WEST);
		row.add(control, BorderLayout.CENTER);
		return row;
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
		popup.add(switchRow(LevelUpPartyConfig.SPEECH, "Guests talk", config::speech));
		popup.add(switchRow(LevelUpPartyConfig.TEXT_EFFECTS, "Glow and wave text", config::textEffects));
		popup.add(switchRow(LevelUpPartyConfig.PAST_99, "Levels past 99", config::past99));
		popup.addSeparator();
		popup.add(iconMenu);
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
