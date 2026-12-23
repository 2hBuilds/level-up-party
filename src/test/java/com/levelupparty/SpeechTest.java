package com.levelupparty;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import net.runelite.api.Skill;
import net.runelite.client.ui.FontManager;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** {@link Speech}: who says what, and when. */
public class SpeechTest
{
	/** The widest a line may be, in px. */
	private static final int WIDEST = 260;

	@Test
	public void t25_everybodyGetsATurn()
	{
		final int[] eight = Speech.starts(8, 500);
		assertEquals(8, eight.length);
		assertEquals(25, eight[0]);
		assertEquals(65, eight[1]);
		assertEquals(305, eight[7]);
		final int[] many = Speech.starts(24, 750);
		assertEquals(24, many.length);
		assertEquals(50, many[1]);
		final int[] brief = Speech.starts(8, 250);
		assertEquals(4, brief.length);
		assertEquals(50, brief[1]);

		final int[][] cases = {{8, 500, 8}, {24, 750, 24}, {8, 250, 4}};
		for (final int[] c : cases)
		{
			for (int seed = 0; seed < 50; seed++)
			{
				final Random random = new Random(seed);
				final Celebration what = new Celebration(Skill.FISHING, c[0] > 8 ? 99 : 50, c[0] > 8);
				final Theme theme = Theme.values()[seed % 6];
				final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, c[0], Fixtures.open(), 0, random,
					Fixtures.WEIGHTS);
				final List<SpokenLine> script = Speech.script(roles, theme, what, c[1], true, random);
				assertEquals(c[2], script.size());
				final Set<Integer> speakers = new HashSet<>();
				for (final SpokenLine line : script)
				{
					assertTrue("speaks twice", speakers.add(line.speaker));
					assertTrue(line.starts + SpokenLine.TICKS <= c[1]);
				}
				for (int tick = 0; tick < c[1]; tick++)
				{
					int up = 0;
					for (final SpokenLine line : script)
					{
						up += tick >= line.starts && tick < line.starts + SpokenLine.TICKS ? 1 : 0;
					}
					assertTrue("lines at " + tick + ": " + up, up <= 6);
				}
			}
		}
	}

	/** A long "Gz" has 3 to 50 z's, another number each time. */
	@Test
	public void b8_theLongGzIsAnotherLengthEachTime()
	{
		final Set<Integer> lengths = new HashSet<>();
		int shouted = 0;
		for (int seed = 0; seed < 3000; seed++)
		{
			final String line = Speech.wild(false, new Random(seed));
			assertTrue(line, line.matches("G(z{3,50}|Z{3,50})"));
			assertEquals("the same seed, the same line", line, Speech.wild(false, new Random(seed)));
			assertTrue(Speech.wild(true, new Random(seed)).matches("GZ{3,50}"));
			lengths.add(line.length() - 1);
			shouted += line.endsWith("Z") ? 1 : 0;
		}
		assertEquals("every length from 3 to 50 comes up", 48, lengths.size());
		assertTrue("some shout: " + shouted, shouted > 800 && shouted < 1200);

		// the longest still fits the smallest game window, 512 px
		final Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		final FontMetrics bold = g.getFontMetrics(FontManager.getRunescapeBoldFont());
		g.dispose();
		assertTrue(bold.stringWidth("G" + "Z".repeat(50)) <= 420);

		for (final Theme theme : Theme.values())
		{
			if (theme == Theme.SURPRISE_ME)
			{
				continue;
			}
			int all = 0;
			int wild = 0;
			for (int seed = 0; seed < 200; seed++)
			{
				final boolean big = seed % 2 == 1;
				final Celebration what = new Celebration(Skill.FISHING, big ? 99 : 50, big);
				final Random random = new Random(seed);
				final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, big ? 24 : 8, Fixtures.open(), 0,
					random, Fixtures.WEIGHTS);
				for (final SpokenLine line : Speech.script(roles, theme, what, big ? 750 : 500, true, random))
				{
					final boolean isWild = line.text.matches("G(z{3,50}|Z{3,50})");
					all++;
					wild += isWild ? 1 : 0;
					if (isWild)
					{
						for (final Role role : roles)
						{
							assertFalse("the special guest has a line of its own",
								role.number == line.speaker && role.guest == theme.special());
						}
					}
				}
			}
			final int share = wild * 100 / all;
			assertTrue(theme + ": " + share + " %", share >= 34 && share <= 46);
		}
	}

	/** At least one guest always says what was gained, like "99 Fishing". */
	@Test
	public void b11_somebodyAlwaysNamesTheLevelAndTheSkill()
	{
		final int[][] parties = {{1, 500}, {2, 250}, {8, 250}, {8, 500}, {10, 500}, {11, 500}, {20, 500}, {20, 1000},
			{12, 750}, {20, 750}, {24, 750}};
		for (final Theme theme : Theme.values())
		{
			for (int i = 0; theme != Theme.SURPRISE_ME && i < parties.length; i++)
			{
				for (int seed = 0; seed < 60; seed++)
				{
					final boolean big = i >= 8;
					final int guests = parties[i][0];
					final Skill skill = seed % 2 == 0 ? Skill.FISHING : Skill.RUNECRAFT;
					final Celebration what = new Celebration(skill, big ? 99 : 91, big);
					final Random random = new Random(seed);
					final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, guests, Fixtures.open(), 0, random,
					Fixtures.WEIGHTS);
					final List<SpokenLine> script = Speech.script(roles, theme, what, parties[i][1], true, random);
					final String news = (what.level + " " + skill.getName()).toLowerCase(Locale.ROOT);
					int named = 0;
					int first = -1;
					for (int k = 0; k < script.size(); k++)
					{
						if (script.get(k).text.toLowerCase(Locale.ROOT).contains(news))
						{
							named++;
							first = first < 0 ? k : first;
						}
					}
					final String party = theme + ", " + guests + " guests, seed " + seed + ": ";
					assertTrue(party + named, named >= Math.max(1, (guests + 9) / 10));
					assertTrue(party + "only line " + first, first < 3);
				}
			}
		}
	}

	@Test
	public void e3_theLevelIsSaidByTheFirstWave()
	{
		for (final Theme theme : Theme.values())
		{
			for (final int guests : new int[]{9, 12, 24, 30})
			{
				for (int seed = 0; theme != Theme.SURPRISE_ME && seed < 200; seed++)
				{
					final boolean big = seed % 2 == 1;
					final Celebration what = new Celebration(Skill.FISHING, big ? 99 : 91, big);
					final Random random = new Random(seed);
					final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, guests, Fixtures.open(), 0, random,
						Fixtures.WEIGHTS);
					final String news = (what.level + " fishing").toLowerCase(Locale.ROOT);
					final Set<Integer> speakers = new HashSet<>();
					int toasts = 0;
					for (final SpokenLine line : Speech.script(roles, theme, what, big ? 750 : 500, true, random))
					{
						assertTrue("speaks twice", speakers.add(line.speaker));
						final Role speaker = roles.get(line.speaker);
						// guest 0 is the one who comes soonest
						if (line.text.toLowerCase(Locale.ROOT).contains(news) && speaker.firstWave()
							&& speaker.guest != theme.special()
							&& (speaker.arrives + Role.SEEN_AFTER <= line.starts || speaker.number == 0))
						{
							toasts++;
						}
					}
					final int due = (roles.size() + 9) / 10;
					assertTrue(theme + ", " + guests + " guests, seed " + seed + ": " + toasts, toasts >= due);
				}
			}
		}
	}

	@Test
	public void t26_everyLineFits()
	{
		final List<String> lines = new ArrayList<>(Theme.LINES_AT_99);
		lines.addAll(Theme.TOASTS_AT_99);
		for (final Theme theme : Theme.values())
		{
			lines.addAll(theme.lines());
			lines.addAll(theme.toasts());
			for (final Guest guest : theme.cast())
			{
				lines.addAll(guest.lines());
			}
			if (theme.special() != null)
			{
				lines.addAll(theme.special().lines());
			}
		}
		final Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		final FontMetrics bold = g.getFontMetrics(FontManager.getRunescapeBoldFont());
		g.dispose();
		final List<String> tooWide = new ArrayList<>();
		for (final String line : lines)
		{
			for (final Skill skill : Skill.values())
			{
				for (final int level : new int[]{2, 80, 99, 126})
				{
					final String text = Speech.fill(line, skill, level);
					assertFalse(text, text.contains("{"));
					if (bold.stringWidth(text) > WIDEST)
					{
						tooWide.add(bold.stringWidth(text) + " px: " + text);
					}
				}
			}
		}
		assertEquals(new ArrayList<String>(), tooWide);

		for (final int level : new int[]{99, 126})
		{
			final Celebration what = new Celebration(Skill.FISHING, level, false);
			for (int seed = 0; seed < 50; seed++)
			{
				final Random random = new Random(seed);
				final List<Role> roles = PartyPlan.roles(what, Theme.HUMAN_PARTY, Dance.JIG, 30, Fixtures.open(), 0,
					random, Fixtures.WEIGHTS);
				for (final SpokenLine line : Speech.script(roles, Theme.HUMAN_PARTY, what, 1500, true, random))
				{
					assertFalse(line.text, line.text.endsWith(" next!"));
				}
			}
		}
	}
}
