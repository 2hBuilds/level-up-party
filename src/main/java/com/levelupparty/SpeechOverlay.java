package com.levelupparty;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Draws what the guests say over their heads; the client's own overhead text does not work on our objects. */
final class SpeechOverlay extends Overlay
{
	/** A guest that can talk. */
	interface Speaker
	{
		boolean isSeen();

		LocalPoint point();

		int level();

		/** How high its head is above the ground now. */
		int top();

		/** How much of that is its hop. */
		int lift();
	}

	/** Where one line goes on the screen. */
	private static final class Place
	{
		/** Where it would be if nobody hopped; who has to make room for whom is told from this, so nothing flickers. */
		private final Rectangle rest;
		private final int x;
		/** What its letters stand on. */
		private int y;

		private Place(Rectangle rest, int x, int y)
		{
			this.rest = rest;
			this.x = x;
			this.y = y;
		}
	}

	private static final int ABOVE_HEAD = 15;
	/** The game's bold font at twice its size: every dot of it four. */
	private static final Font LARGE = FontManager.getRunescapeBoldFont().deriveFont(32f);

	private final Client client;
	private List<SpokenLine> lines = Collections.emptyList();
	private List<Speaker> speakers = Collections.emptyList();
	private int tick;
	/** The big words of this party, by their look and what they say. */
	private final Map<String, BigText> big = new HashMap<>();

	SpeechOverlay(Client client)
	{
		this.client = client;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	/** A line's speaker is a place in {@code who}. */
	void open(List<SpokenLine> said, List<? extends Speaker> who)
	{
		lines = new ArrayList<>(said);
		speakers = new ArrayList<>(who);
		big.clear();
		tick = 0;
	}

	/** The party's tick now. */
	void at(int now)
	{
		tick = now;
	}

	void clear()
	{
		lines = Collections.emptyList();
		speakers = Collections.emptyList();
		big.clear();
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (lines.isEmpty())
		{
			return null;
		}
		final List<Place> taken = new ArrayList<>();
		for (final SpokenLine line : lines)
		{
			final int c = tick - line.starts;
			if (c < 0 || c >= line.ticks || line.speaker < 0 || line.speaker >= speakers.size())
			{
				continue;
			}
			final Speaker speaker = speakers.get(line.speaker);
			if (!speaker.isSeen())
			{
				continue;
			}
			final Point still = above(speaker, speaker.top() - speaker.lift());
			final Point at = above(speaker, speaker.top());
			if (still != null && at != null)
			{
				final Font font = line.large ? LARGE : FontManager.getRunescapeBoldFont();
				graphics.setFont(font);
				final FontMetrics metrics = graphics.getFontMetrics();
				final int width = metrics.stringWidth(line.text);
				final Place place = new Place(new Rectangle(still.getX() - width / 2,
					still.getY() - metrics.getHeight(), width, metrics.getHeight()), at.getX() - width / 2, at.getY());
				makeRoom(place, taken);
				taken.add(place);
				if (line.fx.big())
				{
					big.computeIfAbsent(line.fx + line.text, key -> new BigText(line.text, font, line.fx))
						.draw(graphics, c, place.x, place.y);
				}
				else
				{
					draw(graphics, metrics, line, c, place);
				}
			}
		}
		return null;
	}

	private Point above(Speaker speaker, int top)
	{
		return Perspective.localToCanvas(client, speaker.point(), speaker.level(), top + ABOVE_HEAD);
	}

	/** Lifts a line above those it would lie over, as the game does; the line said first keeps its place. */
	private static void makeRoom(Place place, List<Place> taken)
	{
		boolean moved = true;
		while (moved)
		{
			moved = false;
			for (final Place other : taken)
			{
				if (place.rest.intersects(other.rest))
				{
					place.rest.y = other.rest.y - place.rest.height;
					place.y = Math.min(place.y, other.y - place.rest.height);
					moved = true;
				}
			}
		}
	}

	private static void draw(Graphics2D graphics, FontMetrics metrics, SpokenLine line, int c, Place place)
	{
		final Object smoothing = graphics.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
		final char[] letters = line.text.toCharArray();
		// every black copy first, so that no shadow lies over a neighbour's letter
		for (int pass = 0; pass < 2; pass++)
		{
			final int shadow = pass != 0 ? 0 : line.large ? 2 : 1;
			if (!line.fx.byLetter())
			{
				graphics.setColor(pass == 0 ? Color.BLACK : new Color(line.fx.colour(c, 0, letters.length)));
				graphics.drawChars(letters, 0, letters.length, place.x + shadow, place.y + shadow);
				continue;
			}
			int x = place.x;
			for (int i = 0; i < letters.length; i++)
			{
				graphics.setColor(pass == 0 ? Color.BLACK : new Color(line.fx.colour(c, i, letters.length)));
				graphics.drawChars(letters, i, 1, x + line.fx.shiftX(c, i) + shadow,
					place.y + line.fx.shiftY(c, i) + shadow);
				x += metrics.charWidth(letters[i]);
			}
		}
		if (smoothing != null)
		{
			graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, smoothing);
		}
	}
}
