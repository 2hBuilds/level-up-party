package com.levelupparty;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * The sidebar button's icon, 16 x 16 px: one of the pictures the player can choose, and, unless they turned it off, the
 * 2hBuilds coin top-left ({@link CoinGlyph}) laid on top of it as the LAST layer, so the coin is always whole. Drawn in
 * code, so it needs no image file.
 */
public final class NavIcon
{
	/** The sidebar icon size. */
	public static final int SIZE = 16;

	private static final String[] HAT = {"   Y", "   R", "  YYY", "  RRR", " YYYYY"};
	/** A party horn, blown to the left by a face at (7, 7) and curled up under the coin. */
	private static final String[] HORN = {"PPPP", "P  P", "P qP", "PP", " PPRYRYRY"};

	private static final String[] GOBLIN = {"  EEEEE", " EEEEEEE", "EEKEEEKEE", "eEKEeEKEe", " EEEeEEE", " EEEEEEE", "  EEEEE",
		"   eee"};
	private static final String[] CHICKEN = {"  RRR", "  WWWWW", " WWWWWWW", " WKWWWKW", " WWWOWWW", " WWOOOWW", "  WWRWW",
		"   WWW"};
	private static final String[] COW = {" C     C", " CWWNNWC", "  WWNNW", "  KWNNK", "  PPPPP", "  PKPKP", "  PPPPP", "   ppp"};
	private static final String[] PENGUIN = {"   NNN", "  NNNNN", " NWWNWWN", " NWKNKWN", " NWWOWWN", " NNOOONN", "  NNNNN",
		"   NNN"};
	private static final String[] SKULL = {"  DDDDD", " DDDDDDD", " DKKDKKD", " DKKDKKD", " DDDKDDD", "  DDDDD", "  DKDKD",
		"  ddddd"};
	private static final String[] PRESENT = {"RRRRYYRRRR", "RRRRYYRRRR", " VVVYYVVV", " VVVYYVVV", " vvvyyvvv"};
	private static final String[] DANCER = {"   Y", "  RRR", "E EEE E", "E KEK E", "E EEE E", " EVVVE", "  VVV", "  VVV", "  BBB",
		"  B B", " KK KK"};
	private static final String[] DANCE_FLOOR = {"PPPYYYBBBGGGPPPY", "PPPYYYBBBGGGPPPY", "BBBGGGPPPYYYBBBG", "BBBGGGPPPYYYBBBG"};
	private static final String[] SMOKE = {"        WWW", "       WWWWW", "      WWWWWWW", " WWW WKKWKKWWW", "WWWWWWKKWKKWWW",
		"WWwWWWWWWWWWWW", " WWWWWWWWWwWW", "  wwWWWwWWWww", "    www www"};

	private NavIcon()
	{
	}

	/** A new 16 x 16 ARGB image of {@code choice}, with the coin or without it. */
	public static BufferedImage create(LevelUpPartyConfig.SidebarIcon choice, boolean coin)
	{
		final BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		paint(image, choice, coin);
		return image;
	}

	/** Paints the same over what {@code image} held: the settings menu's rows show the coin only while it is on. */
	static void paint(BufferedImage image, LevelUpPartyConfig.SidebarIcon choice, boolean coin)
	{
		final Graphics2D g = image.createGraphics();
		try
		{
			g.setComposite(AlphaComposite.Clear);
			g.fillRect(0, 0, SIZE, SIZE);
			g.setComposite(AlphaComposite.SrcOver);
			picture(g, choice);
			if (coin)
			{
				CoinGlyph.paint(g);
			}
		}
		finally
		{
			g.dispose();
		}
	}

	private static void picture(Graphics2D g, LevelUpPartyConfig.SidebarIcon choice)
	{
		switch (choice)
		{
			case CHICKEN:
				blower(g, CHICKEN);
				break;
			case COW:
				blower(g, COW);
				break;
			case PENGUIN:
				blower(g, PENGUIN);
				break;
			case SKELETON:
				blower(g, SKULL);
				break;
			case PRESENT:
				part(g, 7, 5, GOBLIN);
				part(g, 8, 0, HAT);
				part(g, 6, 11, PRESENT);
				break;
			case DANCE_FLOOR:
				part(g, 9, 1, DANCER);
				part(g, 0, 12, DANCE_FLOOR);
				break;
			case SMOKE:
				part(g, 9, 1, HAT);
				part(g, 3, 6, SMOKE);
				break;
			default:
				blower(g, GOBLIN);
				part(g, 8, 2, HAT);
				break;
		}
	}

	/** A guest who blows a party horn. */
	private static void blower(Graphics2D g, String[] face)
	{
		part(g, 7, 7, face);
		part(g, 0, 10, HORN);
	}

	/** A letter a pixel, from (x, y) on; a space is clear. */
	private static void part(Graphics2D g, int x, int y, String[] rows)
	{
		for (int row = 0; row < rows.length; row++)
		{
			for (int i = 0; i < rows[row].length(); i++)
			{
				if (rows[row].charAt(i) != ' ')
				{
					g.setColor(colour(rows[row].charAt(i)));
					g.fillRect(x + i, y + row, 1, 1);
				}
			}
		}
	}

	private static Color colour(char letter)
	{
		switch (letter)
		{
			case 'B':
				return new Color(74, 156, 232);
			case 'C':
				return new Color(124, 76, 40);
			case 'D':
				return new Color(206, 206, 196);
			case 'd':
				return new Color(120, 120, 116);
			case 'E':
				return new Color(122, 160, 62);
			case 'e':
				return new Color(84, 116, 40);
			case 'G':
				return new Color(96, 190, 90);
			case 'N':
				return new Color(24, 26, 34);
			case 'O':
				return new Color(240, 140, 30);
			case 'P':
				return new Color(240, 122, 176);
			case 'p':
				return new Color(190, 72, 128);
			case 'q':
				return new Color(255, 170, 205);
			case 'R':
				return new Color(226, 58, 58);
			case 'V':
				return new Color(160, 98, 214);
			case 'v':
				return new Color(108, 58, 156);
			case 'W':
				return new Color(245, 245, 245);
			case 'w':
				return new Color(176, 180, 190);
			case 'Y':
				return new Color(255, 208, 74);
			case 'y':
				return new Color(196, 146, 30);
			default:
				return new Color(38, 28, 22);
		}
	}
}
