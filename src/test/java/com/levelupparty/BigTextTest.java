package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.runelite.api.Skill;
import net.runelite.client.ui.FontManager;
import org.junit.Test;

/** {@link BigText}: it slams in, lands where the words belong, and shines. */
public class BigTextTest
{
	private static final Font LARGE = FontManager.getRunescapeBoldFont().deriveFont(32f);

	@Test
	public void i1_itFallsLandsAndShakes()
	{
		assertEquals(2.5, BigText.size(0), 0);
		for (int c = 1; c < 200; c++)
		{
			assertTrue("never larger again", BigText.size(c) <= BigText.size(c - 1));
			assertEquals("still while it falls and when it is over, at " + c, c >= 25 && c < 39, BigText.jolt(c) != 0);
			assertTrue(Math.abs(BigText.jolt(c)) <= 3);
		}
		assertEquals("landed after half a second", 1, BigText.size(25), 0);
	}

	@Test
	public void i2_goldAndAShineThatRunsOverIt()
	{
		assertEquals("light at the top", 0xFFF08C, BigText.colour(TextFx.GOLD, 0, 50, 0, 200));
		assertEquals("dark at the bottom", 0xC86E00, BigText.colour(TextFx.GOLD, 0, 50, 24, 200));
		int last = -1;
		for (int c = 26; c < 70; c++)
		{
			int brightest = 0;
			int at = 0;
			for (int x = 0; x < 200; x++)
			{
				final int blue = BigText.colour(TextFx.GOLD, c, x, 24, 200) & 0xFF;
				if (blue > brightest)
				{
					brightest = blue;
					at = x;
				}
			}
			assertTrue("it runs to the right: " + last + " and " + at, brightest == 0 || at >= last);
			last = brightest == 0 ? last : at;
		}
		assertEquals("it has passed", 199, last, 3);
	}

	/** Landed, it stands exactly where the words would, with an edge round them. */
	@Test
	public void i3_itLandsWhereTheWordsBelong()
	{
		for (final TextFx look : TextFx.values())
		{
			if (look.big())
			{
				landsWhereTheWordsBelong(look);
			}
		}
	}

	private static void landsWhereTheWordsBelong(TextFx look)
	{
		final BufferedImage picture = new BufferedImage(400, 120, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = picture.createGraphics();
		final FontMetrics metrics = g.getFontMetrics(LARGE);
		final int width = metrics.stringWidth("99 COOKING!!");
		new BigText("99 COOKING!!", LARGE, look).draw(g, 80, 60, 80);
		g.dispose();
		final BufferedImage plain = new BufferedImage(400, 120, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D p = plain.createGraphics();
		p.setFont(LARGE);
		p.setColor(Color.WHITE);
		p.drawString("99 COOKING!!", 60, 80);
		p.dispose();
		int gold = 0;
		for (int y = 0; y < 120; y++)
		{
			for (int x = 0; x < 400; x++)
			{
				final int is = picture.getRGB(x, y);
				final boolean letter = plain.getRGB(x, y) != 0;
				assertEquals("a letter at " + x + ", " + y, letter, is != 0 && is != Color.BLACK.getRGB());
				gold += letter ? 1 : 0;
				assertTrue("nothing but the edge outside the words", is == 0 || x >= 57 && x < 60 + width + 3);
			}
		}
		assertTrue(gold > 500);
	}

	/** At a 99 the first shouts all look different and the last words are gold; with the effects off they are plain. */
	@Test
	public void i4_theFirstShoutAndTheLastWords()
	{
		for (final boolean effects : new boolean[]{true, false})
		{
			final Celebration what = new Celebration(Skill.COOKING, 99, true);
			final Random random = new Random(1);
			final List<Role> roles = PartyPlan.roles(what, Theme.HUMAN_PARTY, Dance.JIG, 24, Fixtures.open(), 0, random,
				Fixtures.WEIGHTS);
			final List<String> big = new ArrayList<>();
			final List<TextFx> looks = new ArrayList<>();
			for (final SpokenLine line : Speech.script(roles, Theme.HUMAN_PARTY, what, null, 750, effects, new Heard(), random))
			{
				if (line.fx.big())
				{
					assertTrue(line.large);
					big.add(line.text);
					looks.add(line.fx);
				}
				assertTrue(effects || line.fx == TextFx.YELLOW);
			}
			assertEquals(effects ? 9 : 0, big.size());
			assertTrue(!effects || big.subList(0, 8).stream().allMatch("99 COOKING!!"::equals));
			assertTrue(!effects || big.get(8).equals("CONGRATS ON 99 COOKING!"));
			assertTrue("the user, 2026-12-24: everybody another one", !effects || new HashSet<>(looks.subList(0, 8)).size() == 8);
			assertTrue("the last words stay gold", !effects || looks.get(8) == TextFx.GOLD);
		}
	}

	/** The eight looks: each its own colours, and none that is lost in the black edge. */
	@Test
	public void i5_theLooks()
	{
		final Set<Integer> seen = new HashSet<>();
		for (int number = 0; number < 8; number++)
		{
			final TextFx look = TextFx.ofShout(number);
			assertTrue(look.big());
			assertEquals("and round again", look, TextFx.ofShout(number + 8));
			assertTrue(look + " is like another", seen.add(BigText.colour(look, 0, 50, 20, 200)));
			for (int c = 0; c < 150; c++)
			{
				for (int down = 0; down <= 24; down++)
				{
					final int rgb = BigText.colour(look, c, 77, down, 200);
					assertEquals(0, rgb >>> 24);
					assertTrue(look + " is dark", Math.max(rgb >> 16 & 255, Math.max(rgb >> 8 & 255, rgb & 255)) >= 120);
				}
			}
		}
		assertEquals(TextFx.GOLD, TextFx.ofShout(0));
		assertFalse(TextFx.RAINBOW.big());
	}
}
