package com.levelupparty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Skill;
import net.runelite.client.ui.FontManager;
import org.junit.Test;

/** {@link Frenzy}: a huge party goes crazy. The roar, the chaos, the chant, the wave and the end. */
public class FrenzyTest
{
	private static final String NAME = "Zezima 2h";
	private static final int[] LENGTHS = {750, 760, 1000};

	/** One huge party. */
	private static final class Party
	{
		private final Theme theme;
		private final int length;
		private final Skill skill;
		private final List<Role> roles;
		private final List<SpokenLine> script;

		private Party(Theme theme, int guests, int length, int seed, String name, Heard heard)
		{
			this.theme = theme;
			this.length = length;
			skill = Skill.values()[seed % Skill.values().length];
			final Celebration what = new Celebration(skill, 99, true);
			final Random random = new Random(seed);
			roles = PartyPlan.roles(what, theme, Dance.JIG, guests, Fixtures.open(), 0, random, Fixtures.WEIGHTS);
			script = Speech.script(roles, theme, what, name, length, true, heard, random);
		}

		private boolean isSpecial(SpokenLine line)
		{
			return roles.get(line.speaker).guest == theme.special();
		}

		private int crowd()
		{
			return roles.size() - (theme.special() == null ? 0 : 1);
		}

		private int early()
		{
			return (int) roles.stream().filter(role -> role.firstWave() && role.guest != theme.special()).count();
		}

		private List<SpokenLine> at(int from, int to)
		{
			return script.stream().filter(line -> line.starts >= from && line.starts < to).collect(Collectors.toList());
		}

		/** The lines between the roar and the chant. */
		private List<SpokenLine> chaos()
		{
			return at(140, length - 380);
		}

		@Override
		public String toString()
		{
			return theme + ", " + roles.size() + " guests, " + length + " ticks, " + skill;
		}
	}

	private interface Check
	{
		void of(Party party);
	}

	private static void each(Check check)
	{
		for (final Theme theme : Theme.values())
		{
			for (int seed = 0; theme != Theme.SURPRISE_ME && seed < 96; seed++)
			{
				check.of(new Party(theme, new int[]{12, 24, 30}[seed % 3], LENGTHS[seed / 3 % 3], seed, NAME, new Heard()));
			}
		}
	}

	@Test
	public void f1_theRoarTheChantTheWaveAndTheEnd()
	{
		each(party ->
		{
			final int end = party.length;
			final List<SpokenLine> roar = party.at(0, 140);
			assertEquals(party + ": the first wave roars", party.early(), roar.size());
			for (final SpokenLine line : roar)
			{
				assertEquals("99 " + party.skill.getName().toUpperCase(Locale.ROOT) + "!!", line.text);
				assertEquals("all at the same moment", 50, line.starts);
				assertTrue("it has come by then", party.roles.get(line.speaker).arrives + Role.SEEN_AFTER <= line.starts);
				assertTrue(line.large);
			}

			final List<SpokenLine> chant = party.at(end - 380, end - 260);
			assertEquals(party + ": everybody chants three times", 3 * party.crowd(), chant.size());
			assertTrue(chant.stream().allMatch(line -> line.text.equals("ZEZIMA 2H!") && (line.starts - end + 380) % 40 == 0));

			final List<SpokenLine> wave = party.at(end - 260, end - 85);
			assertEquals(party + ": the wave goes round twice", 2 * party.crowd(), wave.size());
			final List<SpokenLine> last = party.at(end - 85, end);
			final SpokenLine words = last.stream().filter(line -> line.large).findFirst().get();
			assertEquals("CONGRATS ON 99 " + party.skill.getName().toUpperCase(Locale.ROOT) + "!", words.text);
			assertTrue("the special guest has the last word", party.theme.special() == null || party.isSpecial(words));
			assertEquals("until the smoke has taken everybody", end + Role.SEEN_AFTER, words.starts + words.ticks);
			assertEquals(party + ": all together, and one more", party.crowd() + 1, last.size());
			assertEquals("when all the others are silent", end - 40, words.starts);
			final String news = "99 " + party.skill.getName().toUpperCase(Locale.ROOT) + "!!";
			assertTrue(last.stream().allMatch(line -> line == words || line.starts == end - 85
				&& (line.text.matches("GZ{6,12}!!") || line.text.equals(news)) && line.starts + line.ticks == words.starts));
			assertTrue(party + ": half of them name it", last.stream().filter(line -> line.text.equals(news)).count() * 2
				>= party.crowd() - 2);
			assertEquals("nothing else", party.script.size(),
				roar.size() + party.chaos().size() + chant.size() + wave.size() + last.size());
			assertTrue("all in capitals", party.script.stream()
				.allMatch(line -> line.text.equals(line.text.toUpperCase(Locale.ROOT))));
			for (int i = 1; i < party.script.size(); i++)
			{
				assertTrue("in order", party.script.get(i - 1).starts <= party.script.get(i).starts);
			}
		});
	}

	/** Nobody has two lines over its head at once, and nobody speaks before it is there. */
	@Test
	public void f2_oneLineAHead()
	{
		each(party ->
		{
			final Map<Integer, Integer> silent = new HashMap<>();
			for (final SpokenLine line : party.script)
			{
				assertTrue(party + ": two lines over guest " + line.speaker + " at " + line.starts,
					silent.getOrDefault(line.speaker, 0) <= line.starts);
				silent.put(line.speaker, line.starts + line.ticks);
				assertTrue(party + ": it is not there yet",
					party.roles.get(line.speaker).arrives + Role.SEEN_AFTER <= line.starts);
			}
		});
	}

	@Test
	public void f3_theChaosHasAtLeastOneOfEverything()
	{
		final int[] most = new int[1];
		each(party ->
		{
			final List<SpokenLine> chaos = party.chaos();
			final Set<String> jokes = SkillJokes.about(party.skill).stream().map(joke -> joke.toUpperCase(Locale.ROOT))
				.collect(Collectors.toSet());
			final List<SpokenLine> joke = chaos.stream().filter(line -> jokes.contains(line.text)).collect(Collectors.toList());
			assertEquals(party + ": one joke", 1, joke.size());
			assertTrue("the second wave may never come", party.roles.get(joke.get(0).speaker).firstWave());
			final List<SpokenLine> named = chaos.stream().filter(line -> line.text.contains("ZEZIMA 2H")).collect(Collectors.toList());
			assertTrue(party + ": the name " + named.size(), named.size() >= 1 && named.size() <= 2);
			assertTrue("the second wave may never come",
				named.stream().anyMatch(line -> party.roles.get(line.speaker).firstWave()));
			// said again and again, and never the same words
			final String skill = "99 " + party.skill.getName().toUpperCase(Locale.ROOT);
			final List<String> levels = chaos.stream().map(line -> line.text).filter(text -> text.matches(".*\\b99\\b.*"))
				.collect(Collectors.toList());
			assertTrue(party + ": " + levels, levels.size() >= (party.crowd() < 13 ? 3 : 5));
			assertTrue(party + ": " + levels, levels.stream().filter(text -> text.contains(skill)).count()
				>= Math.min(4, levels.size() - 2));
			assertEquals(party + ": " + levels, Math.min(6, levels.size()),
				levels.stream().map(text -> text.replaceAll("Z+", "Z")).distinct().count());
			assertTrue(party + ": a long one", chaos.stream().anyMatch(line -> line.text.matches("GZ{3,50}")));
			final List<SpokenLine> special = chaos.stream().filter(party::isSpecial).collect(Collectors.toList());
			assertEquals(party.toString(), party.theme.special() == null ? 0 : 2, special.size());
			assertTrue("it loses it too, twice as big", special.isEmpty() || special.get(1).large && !special.get(0).large);

			// no plain words twice
			final Set<String> said = new HashSet<>();
			for (final SpokenLine line : chaos)
			{
				if (Theme.LINES_AT_99.stream().anyMatch(words -> words.toUpperCase(Locale.ROOT).equals(line.text)))
				{
					assertTrue(party + " says it twice: " + line.text, said.add(line.text));
				}
			}
			for (int t = 0; party.roles.size() >= 24 && t < party.length - 380; t++)
			{
				final int now = t;
				most[0] = Math.max(most[0], (int) chaos.stream()
					.filter(line -> now >= line.starts && now < line.starts + line.ticks).count());
			}
		});
		assertTrue("lines at once: " + most[0], most[0] >= 12 && most[0] <= 15);
	}

	/** The whole crowd jumps with each beat and at the end, and one after another in the wave; the special guest never. */
	@Test
	public void f4_theJumps()
	{
		each(party ->
		{
			final int end = party.length;
			final Set<Integer> waved = new HashSet<>();
			for (int t = 0; t < end + 60; t++)
			{
				final Set<Integer> heights = new HashSet<>();
				for (final Role role : party.roles)
				{
					final int height = Frenzy.jump(role, t, end);
					assertTrue(height >= 0 && height <= 60);
					if (role.guest == party.theme.special())
					{
						assertEquals(0, height);
						continue;
					}
					heights.add(height);
					if (t >= end - 260 && t < end - 190 && height > 50)
					{
						waved.add(role.number);
					}
				}
				if (t < end - 380)
				{
					assertEquals("before the chant nobody jumps", Set.of(0), heights);
				}
				else if (t < end - 260 || t >= end - 85)
				{
					assertEquals(party + ": all together at " + t, 1, heights.size());
				}
			}
			assertTrue(party + ": the wave reaches nearly all in its first round", waved.size() >= party.crowd() * 8 / 10);
		});
	}

	/** Two guests behind one another jump at the same moment, and the one a quarter round comes a quarter later. */
	@Test
	public void f5_theWaveRunsRoundTheCircle()
	{
		final int[] peak = new int[3];
		final int[][] places = {{0, -256}, {0, -512}, {-256, 0}};
		for (int i = 0; i < places.length; i++)
		{
			final Role role = new Role(Theme.CAPE_DANCERS.get(0), i, 0, Move.of(1), 0, null, false, places[i][0], places[i][1],
				true);
			for (int t = 490; t < 560; t++)
			{
				peak[i] = Frenzy.jump(role, t, 750) > Frenzy.jump(role, peak[i], 750) ? t : peak[i];
			}
		}
		assertEquals(peak[0], peak[1]);
		assertEquals(17, peak[2] - peak[0], 1);
	}

	/** Few free tiles, no name, no room for much: still a party, and never an error. */
	@Test
	public void f6_aSmallCrowdAndNoName()
	{
		for (int guests = 1; guests <= 6; guests++)
		{
			final Party party = new Party(Theme.HUMAN_PARTY, guests, 750, guests, null, new Heard());
			assertEquals(guests, party.roles.size());
			assertEquals(3 * guests, party.at(370, 490).stream().filter(line -> line.text.equals("GZ!")).count());
			assertFalse(party.script.stream().anyMatch(line -> line.text.contains("NULL") || line.text.contains("{")));
		}
	}

	/** In capitals the lines are wider; only the last words may be a little wider than the longest "Gzzz". */
	@Test
	public void f7_theLinesFitInCapitals()
	{
		final Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		final FontMetrics bold = g.getFontMetrics(FontManager.getRunescapeBoldFont());
		g.dispose();
		final int longest = bold.stringWidth("G" + "Z".repeat(50));
		final List<String> tooWide = new ArrayList<>();
		each(party ->
		{
			for (final SpokenLine line : party.script)
			{
				final int width = bold.stringWidth(line.text) * (line.large ? 2 : 1);
				if (width > (line.starts == party.length - 40 && line.large ? 420 : longest))
				{
					tooWide.add(width + " px: " + line.text);
				}
			}
		});
		assertEquals(new ArrayList<String>(), tooWide);
	}
}
