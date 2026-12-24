package com.levelupparty;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.zip.CRC32;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link NavIcon}, in memory: the size, the coin laid on top exactly as {@link CoinGlyph} draws it, the pictures, and
 * the coin-less choice.
 */
public class NavIconTest
{
	private static BufferedImage coinAlone()
	{
		final BufferedImage img = new BufferedImage(NavIcon.SIZE, NavIcon.SIZE, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		try
		{
			CoinGlyph.paint(g);
		}
		finally
		{
			g.dispose();
		}
		return img;
	}

	@Test
	public void bothIconsAreSixteenBySixteenArgb()
	{
		for (LevelUpPartyConfig.SidebarIcon choice : LevelUpPartyConfig.SidebarIcon.values())
		{
			final BufferedImage icon = NavIcon.create(choice, true);
			assertEquals(16, icon.getWidth());
			assertEquals(16, icon.getHeight());
			assertEquals(BufferedImage.TYPE_INT_ARGB, icon.getType());
		}
	}

	@Test
	public void theCoinIsTheTopLayerAndWhole()
	{
		final BufferedImage icon = NavIcon.create(LevelUpPartyConfig.SidebarIcon.GOBLIN, true);
		final BufferedImage coin = coinAlone();
		int coinPixels = 0;
		for (int y = 0; y < NavIcon.SIZE; y++)
		{
			for (int x = 0; x < NavIcon.SIZE; x++)
			{
				if ((coin.getRGB(x, y) >>> 24) == 255)
				{
					coinPixels++;
					assertEquals("coin pixel " + x + "," + y, coin.getRGB(x, y), icon.getRGB(x, y));
				}
			}
		}
		assertTrue("the coin drew something", coinPixels > 0);
		final BufferedImage over = NavIcon.create(LevelUpPartyConfig.SidebarIcon.GOBLIN, false);
		final Graphics2D g = over.createGraphics();
		try
		{
			CoinGlyph.paint(g);
		}
		finally
		{
			g.dispose();
		}
		for (int y = 0; y < NavIcon.SIZE; y++)
		{
			for (int x = 0; x < NavIcon.SIZE; x++)
			{
				assertEquals("pixel " + x + "," + y, over.getRGB(x, y), icon.getRGB(x, y));
			}
		}
	}

	/** Every pixel of the pictures, as {@code docs/pictures/party_icons.py} drew them: 56, 69 to 72, 67, 77 and 80. */
	@Test
	public void thePicturesAreTheseEight()
	{
		final long[] sums = {1619469751L, 2719303143L, 3366138647L, 1284405542L, 986182612L, 2435449928L, 4289278302L, 2559586980L};
		for (LevelUpPartyConfig.SidebarIcon choice : LevelUpPartyConfig.SidebarIcon.values())
		{
			final BufferedImage icon = NavIcon.create(choice, false);
			final CRC32 sum = new CRC32();
			for (int y = 0; y < NavIcon.SIZE; y++)
			{
				for (int x = 0; x < NavIcon.SIZE; x++)
				{
					final int argb = icon.getRGB(x, y);
					for (int shift = 24; shift >= 0; shift -= 8)
					{
						sum.update(argb >>> shift & 255);
					}
				}
			}
			assertEquals(choice.name(), sums[choice.ordinal()], sum.getValue());
		}
	}

	/** Painting over a picture that had the coin leaves nothing of it. */
	@Test
	public void theCoinComesAndGoesOnTheSameImage()
	{
		for (LevelUpPartyConfig.SidebarIcon choice : LevelUpPartyConfig.SidebarIcon.values())
		{
			final BufferedImage image = NavIcon.create(choice, true);
			NavIcon.paint(image, choice, false);
			final BufferedImage without = NavIcon.create(choice, false);
			boolean differs = false;
			for (int y = 0; y < NavIcon.SIZE; y++)
			{
				for (int x = 0; x < NavIcon.SIZE; x++)
				{
					assertEquals(choice + " " + x + "," + y, without.getRGB(x, y), image.getRGB(x, y));
					differs |= NavIcon.create(choice, true).getRGB(x, y) != without.getRGB(x, y);
				}
			}
			assertTrue("the two icons differ", differs);
			assertEquals("clear beside the picture", 0, image.getRGB(0, 0) >>> 24);
		}
	}
}
