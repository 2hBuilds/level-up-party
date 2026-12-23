package com.levelupparty;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * The sidebar button's icon, 16 x 16 px: a goblin blowing a party horn, bottom-right, and, unless the player chose
 * "Goblin only", the 2hBuilds coin top-left ({@link CoinGlyph}) laid on top of it as the LAST layer, so the coin is
 * always whole. Drawn in code, so it needs no image file.
 */
public final class NavIcon
{
	/** The sidebar icon size. */
	public static final int SIZE = 16;

	/** The picture's lowest rows, a letter a pixel; a dot is clear. */
	private static final String[] PICTURE = {
		".............PPP",
		".............P.P",
		".............PPP",
		"...............P",
		".....EEEEEE....P",
		".....EEKEKE....P",
		".....EEEEEEYRYRR",
		".....EEEEE......",
		".....EEEEE......",
		"......eee......."
	};

	private NavIcon()
	{
	}

	/** A new 16 x 16 ARGB image of the icon the choice asks for. */
	public static BufferedImage create(LevelUpPartyConfig.SidebarIcon choice)
	{
		final BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		try
		{
			for (int row = 0; row < PICTURE.length; row++)
			{
				for (int x = 0; x < SIZE; x++)
				{
					final char letter = PICTURE[row].charAt(x);
					if (letter != '.')
					{
						g.setColor(colour(letter));
						g.fillRect(x, SIZE - PICTURE.length + row, 1, 1);
					}
				}
			}
			if (choice.coin())
			{
				CoinGlyph.paint(g);
			}
		}
		finally
		{
			g.dispose();
		}
		return img;
	}

	private static Color colour(char letter)
	{
		switch (letter)
		{
			case 'E':
				return new Color(122, 160, 62);
			case 'K':
				return new Color(38, 28, 22);
			case 'P':
				return new Color(240, 122, 176);
			case 'R':
				return new Color(226, 58, 58);
			case 'Y':
				return new Color(255, 208, 74);
			default:
				return new Color(84, 116, 40);
		}
	}
}
