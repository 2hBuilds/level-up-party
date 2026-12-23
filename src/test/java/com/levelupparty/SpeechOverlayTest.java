package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

/** What the text over a head looks like, and where it is. */
public class SpeechOverlayTest
{
	private static final int YELLOW = 0xFFFFFF00;
	private static final int BLACK = 0xFF000000;

	private final FakeClient fake = new FakeClient();
	private final SpeechOverlay speech = new SpeechOverlay(fake.client);

	private static final class Head implements SpeechOverlay.Speaker
	{
		private boolean seen = true;
		private LocalPoint point = new LocalPoint(FakeClient.HERE.getX(), FakeClient.HERE.getY() + 320);
		private int top = FakeClient.HEIGHT;
		private int lift;

		@Override
		public boolean isSeen()
		{
			return seen;
		}

		@Override
		public LocalPoint point()
		{
			return point;
		}

		@Override
		public int level()
		{
			return 0;
		}

		@Override
		public int top()
		{
			return top + lift;
		}

		@Override
		public int lift()
		{
			return lift;
		}
	}

	private BufferedImage picture()
	{
		final BufferedImage picture = new BufferedImage(765, 503, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = picture.createGraphics();
		speech.render(graphics);
		graphics.dispose();
		return picture;
	}

	/** The box round the yellow pixels, or null. */
	private static Rectangle letters(BufferedImage picture)
	{
		return letters(picture, YELLOW);
	}

	private static Rectangle letters(BufferedImage picture, int colour)
	{
		Rectangle box = null;
		for (int x = 0; x < picture.getWidth(); x++)
		{
			for (int y = 0; y < picture.getHeight(); y++)
			{
				if (picture.getRGB(x, y) == colour)
				{
					if (box == null)
					{
						box = new Rectangle(x, y, 1, 1);
					}
					else
					{
						box.add(new Rectangle(x, y, 1, 1));
					}
				}
			}
		}
		return box;
	}

	@Test
	public void b9_aLineMakesRoomForTheOneBeforeIt()
	{
		final int red = 0xFFFF0000;
		final Head left = new Head();
		final Head right = new Head();
		right.point = new LocalPoint(left.point.getX() + 256, left.point.getY());
		final String loud = "GZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZ";
		// the second flashes, and is red at the ticks looked at, so that the two can be told apart
		speech.open(Arrays.asList(new SpokenLine(0, loud, TextFx.YELLOW, 0), new SpokenLine(1, loud, TextFx.FLASH1, 0)),
			Arrays.asList(left, right));
		speech.at(5);
		final Rectangle first = letters(picture());
		final Rectangle second = letters(picture(), red);
		right.seen = false;
		assertEquals("the line said first keeps its place", first, letters(picture()));
		right.seen = true;
		assertTrue("side by side they would lie over each other", second.x < first.x + first.width);
		assertEquals("one line higher", first.y - 16, second.y);

		// while they hop out of step the second never drops below the first, and never jumps
		int before = second.y;
		for (int t = 0; t < 100; t++)
		{
			left.lift = Moves.lift(Move.Extra.HOP, t);
			right.lift = Moves.lift(Move.Extra.HOP, t + 13);
			final BufferedImage drawn = picture();
			final int under = letters(drawn).y;
			final int over = letters(drawn, red).y;
			assertTrue("tick " + t + ": " + over + " over " + under, over <= under - 16);
			assertTrue("tick " + t + ": from " + before + " to " + over, t == 0 || Math.abs(over - before) <= 5);
			before = over;
		}

		// far enough apart nobody has to make room
		left.lift = 0;
		right.lift = 0;
		speech.open(Arrays.asList(new SpokenLine(0, "Gz!", TextFx.YELLOW, 0), new SpokenLine(1, "Gz!", TextFx.FLASH1, 0)),
			Arrays.asList(left, right));
		speech.at(5);
		assertEquals(letters(picture()).y, letters(picture(), red).y);
	}

	@Test
	public void b5_yellowWithABlackShadowCentredAboveTheHead()
	{
		final Head head = new Head();
		speech.open(Collections.singletonList(new SpokenLine(0, "GZZ GZ!", TextFx.YELLOW, 25)),
			Collections.singletonList(head));
		speech.at(25);
		final BufferedImage drawn = picture();
		final Point at = Perspective.localToCanvas(fake.client, head.point, 0, FakeClient.HEIGHT + 15);
		final Rectangle box = letters(drawn);
		assertEquals(at.getX(), box.getCenterX(), 1.0);
		assertTrue("the letters stand on the point: " + box + " " + at,
			box.getMaxY() <= at.getY() + 1 && box.getMaxY() >= at.getY() - 2);
		for (int x = box.x; x < box.x + box.width; x++)
		{
			for (int y = box.y; y < box.y + box.height; y++)
			{
				if (drawn.getRGB(x, y) == YELLOW)
				{
					final int under = drawn.getRGB(x + 1, y + 1);
					assertTrue("a shadow right and below", under == BLACK || under == YELLOW);
				}
			}
		}

		head.top = FakeClient.HEIGHT + 45;
		final Point higher = Perspective.localToCanvas(fake.client, head.point, 0, FakeClient.HEIGHT + 60);
		assertTrue(higher.getY() < at.getY());
		assertEquals(box.y - (at.getY() - higher.getY()), letters(picture()).y);

		head.seen = false;
		assertNull(letters(picture()));
		head.seen = true;
		speech.at(24);
		assertNull(letters(picture()));
		speech.at(25 + SpokenLine.TICKS);
		assertNull(letters(picture()));
		speech.at(25 + SpokenLine.TICKS - 1);
		assertTrue(letters(picture()) != null);
		// behind the camera
		head.point = new LocalPoint(FakeClient.HERE.getX(), FakeClient.HERE.getY() - 2048);
		assertNull(letters(picture()));
	}
}
