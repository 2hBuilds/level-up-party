package com.levelupparty;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.ImageUtil;

/**
 * The sidebar's themes as buttons, two across: each one's picture over its words, and Surprise me as a bar under them. The
 * chosen one has a white border and a tick, and the one under the mouse is lit.
 */
final class ThemeGrid extends JPanel
{
	/** Between two tiles, across and down, in px. */
	private static final int GAP = 7;
	private static final int BORDER = 2;
	private static final int WORDS_GAP = 4;
	private static final int UNDER_WORDS = 5;
	private static final int BAR_HEIGHT = 28;
	private static final int TICK = 16;

	private final Map<Theme, Tile> tiles = new EnumMap<>(Theme.class);

	/** @param onPick what a click on a theme does: writes the setting */
	ThemeGrid(Consumer<Theme> onPick)
	{
		super(new BorderLayout(0, GAP));
		setOpaque(false);
		final JPanel pictures = new JPanel(new GridLayout(0, 2, GAP, GAP));
		pictures.setOpaque(false);
		for (Theme theme : Theme.values())
		{
			final Tile tile = new Tile(theme, onPick);
			tiles.put(theme, tile);
			if (theme != Theme.SURPRISE_ME)
			{
				pictures.add(tile);
			}
		}
		add(pictures, BorderLayout.CENTER);
		add(tiles.get(Theme.SURPRISE_ME), BorderLayout.SOUTH);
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
			super(theme.toString(), SwingConstants.CENTER);
			setName(theme.name());
			setFont(FontManager.getDefaultFont().deriveFont(12f));
			setForeground(Color.WHITE);
			if (theme == Theme.SURPRISE_ME)
			{
				setPreferredSize(new Dimension(getPreferredSize().width, BAR_HEIGHT));
			}
			else
			{
				setIcon(new ImageIcon(ImageUtil.loadImageResource(ThemeGrid.class,
					"theme_" + theme.name().toLowerCase(Locale.ROOT) + ".png")));
				setVerticalAlignment(SwingConstants.TOP);
				setVerticalTextPosition(SwingConstants.BOTTOM);
				setHorizontalTextPosition(SwingConstants.CENTER);
				setIconTextGap(WORDS_GAP);
				setBorder(BorderFactory.createEmptyBorder(0, 0, UNDER_WORDS, 0));
			}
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
			repaint();
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			final Graphics2D g = (Graphics2D) graphics.create();
			g.setColor(hovered ? Look.LIT : Look.BUTTON);
			g.fillRect(0, 0, getWidth(), getHeight());
			super.paintComponent(g);
			// over the picture's own edge, so a tile is as big with a wide border as with a thin one
			g.setColor(chosen ? Color.WHITE : hovered ? Look.WORDS : Look.EDGE);
			final int wide = chosen ? BORDER : 1;
			for (int i = 0; i < wide; i++)
			{
				g.drawRect(i, i, getWidth() - 1 - 2 * i, getHeight() - 1 - 2 * i);
			}
			if (chosen)
			{
				tick(g, getWidth() - TICK - 5, 5);
			}
			g.dispose();
		}

		private static void tick(Graphics2D g, int x, int y)
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g.setColor(Color.WHITE);
			g.fillOval(x, y, TICK, TICK);
			g.setColor(Look.ON_LIGHT);
			g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.drawPolyline(new int[]{x + 4, x + 7, x + 12}, new int[]{y + 8, y + 11, y + 5}, 3);
		}
	}
}
