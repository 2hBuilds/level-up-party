package com.levelupparty;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.ImageUtil;

/** The sidebar's themes, two across: each one's picture over its words, the chosen one in an orange border. */
final class ThemeGrid extends JPanel
{
	/** Between two tiles, across and down, in px. */
	private static final int GAP = 7;
	private static final int BORDER = 2;
	private static final int WORDS_GAP = 3;

	private final Map<Theme, Tile> tiles = new EnumMap<>(Theme.class);

	/** @param onPick what a click on a theme does: writes the setting */
	ThemeGrid(Consumer<Theme> onPick)
	{
		super(new GridLayout(0, 2, GAP, GAP));
		setOpaque(false);
		for (Theme theme : Theme.values())
		{
			final Tile tile = new Tile(theme, onPick);
			tiles.put(theme, tile);
			add(tile);
		}
	}

	/** Shows {@code theme} as the chosen one. */
	void choose(Theme theme)
	{
		tiles.forEach((of, tile) -> tile.setChosen(of == theme));
	}

	private static final class Tile extends JLabel
	{
		private boolean chosen;
		private boolean hovered;

		Tile(Theme theme, Consumer<Theme> onPick)
		{
			super(theme.toString(), new ImageIcon(ImageUtil.loadImageResource(ThemeGrid.class,
				"theme_" + theme.name().toLowerCase(Locale.ROOT) + ".png")), SwingConstants.CENTER);
			setName(theme.name());
			setFont(FontManager.getDefaultFont().deriveFont(12f));
			setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			setVerticalAlignment(SwingConstants.TOP);
			setVerticalTextPosition(SwingConstants.BOTTOM);
			setHorizontalTextPosition(SwingConstants.CENTER);
			setIconTextGap(WORDS_GAP);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					if (SwingUtilities.isLeftMouseButton(e) && !e.isPopupTrigger())
					{
						onPick.accept(theme);
					}
				}

				@Override
				public void mouseEntered(MouseEvent e)
				{
					hovered = true;
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e)
				{
					hovered = false;
					repaint();
				}
			});
		}

		void setChosen(boolean chosen)
		{
			this.chosen = chosen;
			setForeground(chosen ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR);
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			super.paintComponent(g);
			if (!chosen && !hovered)
			{
				return;
			}
			// Over the picture's own edge, so a tile is as big with a border as without.
			final int width = getIcon().getIconWidth();
			final int height = getIcon().getIconHeight();
			final int left = (getWidth() - width) / 2;
			g.setColor(chosen ? ColorScheme.BRAND_ORANGE : ColorScheme.LIGHT_GRAY_COLOR);
			g.fillRect(left, 0, width, BORDER);
			g.fillRect(left, height - BORDER, width, BORDER);
			g.fillRect(left, 0, BORDER, height);
			g.fillRect(left + width - BORDER, 0, BORDER, height);
		}
	}
}
