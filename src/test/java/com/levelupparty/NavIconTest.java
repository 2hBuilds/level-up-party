package com.levelupparty;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.zip.CRC32;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link NavIcon}, in memory: the size, the coin laid on top exactly as {@link CoinGlyph} draws it, the picture clear
 * of it, and the coin-less choice.
 */
public class NavIconTest
{
	/** The coin's centre and the farthest its jittered rim reaches from it, with a pixel of margin. */
	private static final double COIN_CENTRE = 4.5;
	private static final double CLEAR_DISTANCE = 6.0;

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
			final BufferedImage icon = NavIcon.create(choice);
			assertEquals(16, icon.getWidth());
			assertEquals(16, icon.getHeight());
			assertEquals(BufferedImage.TYPE_INT_ARGB, icon.getType());
		}
	}

	@Test
	public void theCoinIsTheTopLayerAndWhole()
	{
		final BufferedImage icon = NavIcon.create(LevelUpPartyConfig.SidebarIcon.WITH_COIN);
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
		final BufferedImage over = NavIcon.create(LevelUpPartyConfig.SidebarIcon.NO_COIN);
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

	/**
	 * The default picture lies clear of the coin's circle. A picture the user picks to run under the coin drops this
	 * test and keeps {@link #theCoinIsTheTopLayerAndWhole()}.
	 */
	@Test
	public void thePictureLiesClearOfTheCoinsCircle()
	{
		final BufferedImage icon = NavIcon.create(LevelUpPartyConfig.SidebarIcon.NO_COIN);
		int pictureOnly = 0;
		for (int y = 0; y < NavIcon.SIZE; y++)
		{
			for (int x = 0; x < NavIcon.SIZE; x++)
			{
				if ((icon.getRGB(x, y) >>> 24) != 0)
				{
					pictureOnly++;
					final double dx = x + 0.5 - COIN_CENTRE;
					final double dy = y + 0.5 - COIN_CENTRE;
					assertTrue("picture pixel " + x + "," + y + " is too near the coin",
						Math.sqrt(dx * dx + dy * dy) >= CLEAR_DISTANCE);
				}
			}
		}
		assertTrue("the picture drew something", pictureOnly > 0);
	}

	/** The picture, every pixel of it. */
	@Test
	public void thePictureIsTheGoblinWithAPartyHorn()
	{
		final BufferedImage icon = NavIcon.create(LevelUpPartyConfig.SidebarIcon.NO_COIN);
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
		assertEquals(3550902624L, sum.getValue());
	}

	@Test
	public void theCoinlessIconHasNoCoinAndTheSamePicture()
	{
		final BufferedImage with = NavIcon.create(LevelUpPartyConfig.SidebarIcon.WITH_COIN);
		final BufferedImage without = NavIcon.create(LevelUpPartyConfig.SidebarIcon.NO_COIN);
		final BufferedImage coin = coinAlone();
		boolean differs = false;
		for (int y = 0; y < NavIcon.SIZE; y++)
		{
			for (int x = 0; x < NavIcon.SIZE; x++)
			{
				if ((coin.getRGB(x, y) >>> 24) != 0)
				{
					assertEquals("coin pixel " + x + "," + y + " is clear without the coin", 0, without.getRGB(x, y) >>> 24);
				}
				differs |= with.getRGB(x, y) != without.getRGB(x, y);
			}
		}
		assertTrue("the two icons differ", differs);
		assertEquals(with.getRGB(15, 15), without.getRGB(15, 15));
	}
}
