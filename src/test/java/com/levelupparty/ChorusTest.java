package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.runelite.api.Skill;
import net.runelite.client.ui.FontManager;
import org.junit.Test;

/** {@link Chorus}: nobody is silent, at least half of those who would be congratulate, and nothing else changes. */
public class ChorusTest
{
	/** Too short to be read. */
	private static final int SHORT = 50;

	/** One party, before and after. */
	private static final class Party
	{
		private final Theme theme;
		private final Celebration what;
		private final int length;
		private final List<Role> roles;
		private final List<SpokenLine> script;
		private final List<SpokenLine> all;
		/** What there was before, and what came to it. */
		private final List<SpokenLine> kept;
		private final List<SpokenLine> added;

		private Party(Theme theme, boolean big, int guests, int length, int seed, boolean effects)
		{
			this.theme = theme;
			this.length = length;
			what = new Celebration(Skill.values()[seed % Skill.values().length], big ? 99 : 56, big);
			final Random random = new Random(seed);
			roles = PartyPlan.roles(what, theme, Dance.JIG, guests, Fixtures.open(), 0, random, Fixtures.WEIGHTS);
			final Heard heard = new Heard();
			script = Speech.script(roles, theme, what, "Zezima", length, effects, heard, random);
			all = Chorus.join(script, roles, theme, what, length, effects, heard, random);
			kept = new ArrayList<>();
			added = new ArrayList<>();
			for (final SpokenLine line : all)
			{
				final boolean was = script.stream().anyMatch(old -> old.speaker == line.speaker && old.starts == line.starts);
				(was ? kept : added).add(line);
			}
		}

		private boolean isSpecial(Role role)
		{
			return what.big && role.guest == theme.special();
		}

		/** Until the chant, at a 99: from then on everybody shouts together. */
		private int end()
		{
			return what.big ? length - 380 : length;
		}

		/** The tick a silent guest speaks next, or the end. */
		private int next(Role role, int t)
		{
			return all.stream().filter(line -> line.speaker == role.number && line.starts > t).mapToInt(line -> line.starts)
				.min().orElse(end());
		}

		@Override
		public String toString()
		{
			return theme + ", " + what.level + ", " + roles.size() + " guests, " + length + " ticks: ";
		}
	}

	private interface Check
	{
		void of(Party party);
	}

	private static void each(Check check)
	{
		final int[][] parties = {{8, 350}, {8, 250}, {3, 350}, {1, 250}, {8, 1000}, {20, 500}, {30, 1000}, {12, 350}};
		for (final Theme theme : Theme.values())
		{
			for (int seed = 0; theme != Theme.SURPRISE_ME && seed < 24; seed++)
			{
				final int[] size = parties[seed % parties.length];
				check.of(new Party(theme, false, size[0], size[1], seed, true));
				check.of(new Party(theme, true, new int[]{12, 24, 30}[seed % 3], seed % 2 == 0 ? 750 : 1000, seed, true));
			}
		}
	}

	private static boolean up(SpokenLine line, int t)
	{
		return line.starts <= t && t < line.starts + line.ticks;
	}

	private static boolean congratulates(SpokenLine line, Party party)
	{
		return line.text.toLowerCase(Locale.ROOT).matches("(gz+|grat[sz]|congrat).*|.*\\b" + party.what.level + "\\b.*");
	}

	/** Nobody is silent, but for less than a second between coming and the first word; and half of the added congratulate. */
	@Test
	public void h1_nobodyIsSilentAndHalfOfThemCongratulate()
	{
		final int[] others = new int[1];
		each(party ->
		{
			for (int t = 0; t < party.end(); t++)
			{
				final int now = t;
				int quiet = 0;
				int other = 0;
				int singing = 0;
				for (final Role role : party.roles)
				{
					final int seen = role.arrives + Role.SEEN_AFTER;
					if (party.isSpecial(role) || seen > t)
					{
						continue;
					}
					final SpokenLine line = party.all.stream().filter(said -> said.speaker == role.number && up(said, now))
						.findFirst().orElse(null);
					if (line == null)
					{
						quiet++;
						assertTrue(party + "guest " + role.number + " is silent at " + t, party.next(role, seen - 1) - seen < SHORT
							&& t < party.next(role, seen - 1));
					}
					else if (party.added.contains(line))
					{
						quiet++;
						singing += congratulates(line, party) ? 1 : 0;
						other += congratulates(line, party) ? 0 : 1;
					}
				}
				others[0] += other;
				assertTrue(party + "at " + t + " " + singing + " of " + quiet, singing * 2 >= quiet || other == 0);
			}
		});
		assertTrue("some say something of their own", others[0] > 0);
	}

	/** The lines there were stay as they are, but that one may stay a little longer when there is no time for another. */
	@Test
	public void h2_nothingElseChanges()
	{
		each(party ->
		{
			assertEquals(party.toString(), party.script.size(), party.kept.size());
			for (int i = 0; i < party.script.size(); i++)
			{
				final SpokenLine was = party.script.get(i);
				final SpokenLine is = party.kept.get(i);
				assertTrue(party + was.text, was.text.equals(is.text) && was.speaker == is.speaker && was.starts == is.starts
					&& was.fx == is.fx && was.large == is.large && is.ticks >= was.ticks && is.ticks < was.ticks + SHORT);
			}
			int last = 0;
			final int[] silent = new int[party.roles.size()];
			for (final SpokenLine line : party.all)
			{
				assertTrue(party + "in order", last <= line.starts);
				last = line.starts;
				assertTrue(party + "two lines over one head", silent[line.speaker] <= line.starts);
				silent[line.speaker] = line.starts + line.ticks;
			}
			final int fifth = party.script.get(Math.min(4, party.script.size() - 1)).starts;
			for (final SpokenLine line : party.added)
			{
				final Role role = party.roles.get(line.speaker);
				assertTrue(party + "it is not there yet", role.arrives + Role.SEEN_AFTER <= line.starts);
				assertFalse("the special guest says its own lines only", party.isSpecial(role));
				assertTrue(party + "too short or too long", line.ticks >= SHORT && line.ticks <= 225);
				assertTrue(party + "the last words are the last to be seen", line.starts + line.ticks <= party.end());
				assertTrue(party + "first of all everybody congratulates: " + line.text,
					line.starts >= fifth || congratulates(line, party));
			}
		});
	}

	@Test
	public void h3_theWordsFit()
	{
		final Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		final FontMetrics bold = g.getFontMetrics(FontManager.getRunescapeBoldFont());
		g.dispose();
		each(party ->
		{
			for (final SpokenLine line : party.added)
			{
				assertFalse(line.text, line.text.matches(".*[{<>].*"));
				assertTrue(line.text, bold.stringWidth(line.text) <= 270);
				assertTrue("a 99 is shouted", !party.what.big || line.text.equals(line.text.toUpperCase(Locale.ROOT)));
			}
		});
		for (final boolean big : new boolean[]{false, true})
		{
			final Party plain = new Party(Theme.GOBLIN_MOB, big, 24, 1000, 1, false);
			assertFalse(plain.added.isEmpty());
			assertTrue(plain.all.stream().allMatch(line -> line.fx == TextFx.YELLOW));
		}
	}

	/** Two guests never say the very same congratulation at the same moment, unless there are more guests than words. */
	@Test
	public void h6_notTheSameWordsAtOnce()
	{
		each(party ->
		{
			for (final SpokenLine line : party.roles.size() > 12 ? new ArrayList<SpokenLine>() : party.added)
			{
				for (final SpokenLine other : party.all)
				{
					assertFalse(party + "two say " + line.text, line != other && congratulates(line, party)
						&& !line.text.matches("[Gg][Zz]{3,}.*") && line.text.equals(other.text)
						&& line.starts < other.starts + other.ticks && other.starts < line.starts + line.ticks);
				}
			}
		});
	}

	/** Whether a line is drawn in one go: only when all its letters look alike and stand where they are. */
	@Test
	public void h7_whatIsDrawnInOneGo()
	{
		for (final TextFx fx : TextFx.values())
		{
			boolean alike = true;
			for (int c = 0; c < 150; c++)
			{
				for (int i = 0; i < 12; i++)
				{
					alike &= fx.colour(c, i, 12) == fx.colour(c, 0, 12) && fx.shiftX(c, i) == 0 && fx.shiftY(c, i) == 0;
				}
			}
			assertEquals(fx.toString(), !alike, fx.byLetter());
		}
	}

	/** A line may stay longer than the glow lasts: it glows again, in the same colours. */
	@Test
	public void h5_aLongLineGlowsAgain()
	{
		for (final TextFx fx : TextFx.values())
		{
			for (int c = 0; c < 150; c++)
			{
				assertEquals(fx + " at " + c, fx.colour(c, 1, 8), fx.colour(c + 150, 1, 8));
			}
		}
	}

	/** Nobody came, or the guests do not talk: nothing is added. */
	@Test
	public void h4_nobodyThere()
	{
		assertTrue(Chorus.join(new ArrayList<>(), new ArrayList<>(), Theme.HUMAN_PARTY,
			new Celebration(Skill.COOKING, 56, false), 350, true, new Heard(), new Random(1)).isEmpty());
	}
}
