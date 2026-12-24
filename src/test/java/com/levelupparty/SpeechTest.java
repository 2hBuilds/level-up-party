package com.levelupparty;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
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
	private static final String NAME = "Zezima 2h";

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
		// a short party: all have begun after two seconds, so that each can be read to the end
		assertEquals(8, brief.length);
		assertEquals(35, brief[1]);
		assertEquals(95, brief[7]);
		assertEquals(20, Speech.starts(20, 350).length);

		final int[][] cases = {{8, 500, 8}, {24, 750, 24}, {8, 250, 8}};
		for (final int[] c : cases)
		{
			for (int seed = 0; seed < 50; seed++)
			{
				final Random random = new Random(seed);
				final Celebration what = new Celebration(Skill.FISHING, 50, false);
				final Theme theme = Theme.values()[seed % 6];
				final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, c[0], Fixtures.open(), 0, random,
					Fixtures.WEIGHTS);
				final List<SpokenLine> script = Speech.script(roles, theme, what, null, c[1], true, new Heard(), random);
				lastWords(script, what, c[1]);
				assertEquals(c[2], script.size());
				final Set<Integer> speakers = new HashSet<>();
				for (final SpokenLine line : script)
				{
					assertTrue("speaks twice", speakers.add(line.speaker));
					assertTrue(line.ticks == 150 && line.starts + line.ticks <= c[1]);
				}
				for (int tick = 0; tick < c[1]; tick++)
				{
					int up = 0;
					for (final SpokenLine line : script)
					{
						up += tick >= line.starts && tick < line.starts + line.ticks ? 1 : 0;
					}
					assertTrue("lines at " + tick + ": " + up, up <= (c[1] == 250 ? 8 : 6));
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
			final String line = Phrases.wild(false, new Random(seed));
			assertTrue(line, line.matches("G(z{3,50}|Z{3,50})"));
			assertEquals("the same seed, the same line", line, Phrases.wild(false, new Random(seed)));
			assertTrue(Phrases.wild(true, new Random(seed)).matches("GZ{3,50}"));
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
					final List<SpokenLine> script = Speech.script(roles, theme, what, null, parties[i][1], true, new Heard(), random);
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
					assertEquals(party + "the first line", 0, first);
				}
			}
		}
	}

	/** Every kind of line at least once a party; what is left over by weight: plain 45, cries 25, "Gzzz" 20, the name 10. */
	@Test
	public void b17_oneOfEverythingAndTheRestByWeight()
	{
		final int[][] parties = {{8, 350}, {8, 250}, {6, 350}, {12, 500}, {24, 750}, {20, 350}};
		final Set<Integer> lengths = new HashSet<>();
		for (final Theme theme : Theme.values())
		{
			final int[] left = new int[4];
			int talks = 0;
			int all = 0;
			for (int i = 0; theme != Theme.SURPRISE_ME && i < parties.length; i++)
			{
				for (int seed = 0; seed < 300; seed++)
				{
					final Skill skill = Skill.values()[seed % Skill.values().length];
					final Celebration what = new Celebration(skill, 56, false);
					final Random random = new Random(seed);
					final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, parties[i][0], Fixtures.open(), 0,
						random, Fixtures.WEIGHTS);
					final List<SpokenLine> script = Speech.script(roles, theme, what, NAME, parties[i][1], true, new Heard(), random);
					lastWords(script, what, parties[i][1]);
					final Talk talk = talk(script, theme, what);
					final int[] kinds = new int[4];
					final Set<Integer> speakers = new HashSet<>();
					int level = 0;
					int jokes = 0;
					int early = 0;
					for (int k = 0; k < script.size(); k++)
					{
						final SpokenLine line = script.get(k);
						final Role speaker = roles.get(line.speaker);
						assertTrue("speaks twice", speakers.add(line.speaker));
						assertFalse(line.text, line.text.contains("<") || line.text.contains("{"));
						final boolean named = line.text.contains(NAME);
						final boolean joke = SkillJokes.about(skill).contains(line.text);
						assertTrue("the second wave may never come", !joke || speaker.firstWave());
						early += named && speaker.firstWave() ? 1 : 0;
						if (named && line.text.matches("G(z{3,20}|Z{3,20}) " + NAME))
						{
							lengths.add(line.text.length() - NAME.length() - 2);
						}
						else if (named)
						{
							assertTrue(speaker.guest + ": " + line.text, k < 4 && line.text.equals("Congrats " + NAME + "!")
								|| calls(speaker, theme).contains(line.text));
						}
						if (talk != null && k >= 4 && k < 4 + talk.lines.size())
						{
							assertTrue(speaker.firstWave());
							level += says(line, what) ? 1 : 0;
						}
						else if (joke)
						{
							jokes++;
						}
						else if (named)
						{
							kinds[3]++;
						}
						else if (line.text.matches("G(z{3,50}|Z{3,50})"))
						{
							kinds[2]++;
						}
						else if (isCry(line.text, speaker, theme))
						{
							kinds[1]++;
						}
						else
						{
							level += says(line, what) ? 1 : 0;
							kinds[0] += says(line, what) ? 0 : 1;
						}
					}
					final String party = theme + ", " + roles.size() + " guests, seed " + seed + ": " + texts(script);
					assertEquals(party, Math.max((roles.size() + 9) / 10, talk != null && talk.namesTheLevel() ? 3 : 2), level);
					assertEquals(party, 1, jokes);
					assertTrue(party + ": the second wave may never come", early >= 1);
					// a talk stands for the plain line and the cry
					final int cry = talk == null ? 1 : 0;
					final int plain = script.size() < 7 ? 0 : cry;
					assertTrue(party, kinds[0] >= plain && kinds[1] >= cry && kinds[2] >= 1 && kinds[3] >= 1 && kinds[3] <= 2);
					talks += talk == null ? 0 : 1;
					all++;
					for (int k = 0; k < 4; k++)
					{
						left[k] += kinds[k] - (k == 0 ? plain : k == 1 ? cry : 1);
					}
				}
			}
			if (theme != Theme.SURPRISE_ME)
			{
				final int share = talks * 100 / all;
				assertTrue(theme + " talks: " + share + " %", share >= 18 && share <= 40);
				assertTrue(theme + ": " + Arrays.toString(left), left[0] > left[2]
					&& left[1] > left[2] && left[2] > left[3] && left[3] > 0);
			}
		}
		assertEquals("every length from 3 to 20 comes up before the name", 18, lengths.size());
	}

	/** Whoever comes first congratulates at once, and it is not always the same guest. */
	@Test
	public void b22_theFirstGuestSaysWhatThePartyIsFor()
	{
		final Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		final FontMetrics bold = g.getFontMetrics(FontManager.getRunescapeBoldFont());
		g.dispose();
		for (final Theme theme : Theme.values())
		{
			final Set<String> greeters = new HashSet<>();
			final Set<String> greetings = new HashSet<>();
			final Heard heard = new Heard();
			for (int seed = 0; theme != Theme.SURPRISE_ME && seed < 200; seed++)
			{
				final Celebration what = new Celebration(Skill.values()[seed % Skill.values().length], 56, false);
				final Random random = new Random(seed);
				final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, 1 + seed % 20, Fixtures.open(), 0, random,
					Fixtures.WEIGHTS);
				final SpokenLine first = Speech.script(roles, theme, what, NAME, new int[]{250, 350, 1000}[seed % 3], true, heard,
					random).get(0);
				final Role greeter = roles.get(first.speaker);
				assertTrue("nobody comes sooner", roles.stream().allMatch(role -> role.arrives >= greeter.arrives));
				assertTrue("as soon as it is seen", first.starts <= greeter.arrives + Role.SEEN_AFTER);
				assertTrue(first.text, first.text.matches("(Gz+|Grats).*") && says(first, what));
				assertTrue(bold.stringWidth(first.text) + " px: " + first.text, bold.stringWidth(first.text) <= WIDEST);
				greeters.add(String.valueOf(greeter.guest.npc()));
				greetings.add(first.text.replaceAll("[0-9]+ \\w+", "").replaceAll("z+", "z"));
			}
			assertTrue(theme + ": " + greeters, theme == Theme.SURPRISE_ME || greeters.size() >= 5);
			assertTrue(theme + ": " + greetings, theme == Theme.SURPRISE_ME || greetings.size() >= 4);
		}
	}

	/** The first four lines are nothing but congratulations, by those who came first; whatever else is said comes later. */
	@Test
	public void b24_theFirstFourCongratulate()
	{
		for (final Theme theme : Theme.values())
		{
			for (int seed = 0; theme != Theme.SURPRISE_ME && seed < 300; seed++)
			{
				final Celebration what = new Celebration(Skill.values()[seed % Skill.values().length], 56, false);
				final Random random = new Random(seed);
				final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, 1 + seed % 24, Fixtures.open(), 0, random,
					Fixtures.WEIGHTS);
				final List<SpokenLine> script = Speech.script(roles, theme, what, seed % 5 == 0 ? null : NAME,
					new int[]{250, 350, 500}[seed % 3], true, new Heard(), random);
				for (int i = 0; i < Math.min(4, roles.size()); i++)
				{
					final SpokenLine line = script.get(i);
					assertTrue(theme + ", line " + i + ": " + line.text,
						line.text.matches("(G[zZ]+|Congrats|Grats)\\b.*") || says(line, what));
					assertTrue("one of the first eight", roles.get(line.speaker).firstWave());
					assertTrue("a joke comes later", !SkillJokes.about(what.skill).contains(line.text));
				}
			}
		}
	}

	/** Everybody speaks at every length there is and however many they are; and nobody's words are lost in the smoke. */
	@Test
	public void b23_nobodyIsSilent()
	{
		for (int seconds = 5; seconds <= 20; seconds++)
		{
			for (int guests = 1; guests <= 30; guests++)
			{
				final Celebration what = new Celebration(Skill.COOKING, 56, false);
				final Random random = new Random(seconds * 100L + guests);
				final List<Role> roles = PartyPlan.roles(what, Theme.HUMAN_PARTY, Dance.JIG, guests, Fixtures.open(), 0, random,
					Fixtures.WEIGHTS);
				final List<SpokenLine> script = Speech.script(roles, Theme.HUMAN_PARTY, what, NAME, seconds * 50, true,
					new Heard(), random);
				lastWords(script, what, seconds * 50);
				final String party = guests + " guests, " + seconds + " s";
				assertEquals(party, roles.size(), script.size());
				for (final SpokenLine line : script)
				{
					final int late = roles.get(line.speaker).arrives + Role.SEEN_AFTER - line.starts;
					assertTrue(party + ": seen " + late + " ticks late", late <= (roles.get(line.speaker).firstWave() ? 30 : 0));
					// the last of a big crowd come when a short party is half over
					assertTrue(party + ": " + line.ticks + " ticks", guests <= 8 ? line.ticks == 150 : line.ticks >= 85);
				}
			}
		}
	}

	/** A small party keeps the congratulations: the level, the name, a "Gzzz", the level again; then the joke. */
	@Test
	public void b18_aShortPartySaysWhatMattersMost()
	{
		for (int guests = 1; guests <= 8; guests++)
		{
			for (int seed = 0; seed < 200; seed++)
			{
				final Celebration what = new Celebration(Skill.COOKING, 56, false);
				final Random random = new Random(seed);
				final List<Role> roles = PartyPlan.roles(what, Theme.GOBLIN_MOB, Dance.JIG, guests, Fixtures.open(), 0,
					random, Fixtures.WEIGHTS);
				final List<SpokenLine> script = Speech.script(roles, Theme.GOBLIN_MOB, what, NAME, 250, true, new Heard(), random);
				lastWords(script, what, 250);
				final List<String> texts = texts(script);
				assertEquals("everybody speaks", guests, texts.size());
				assertTrue(texts.toString(), script.stream().anyMatch(line -> says(line, what)));
				assertEquals(texts.toString(), guests >= 2, texts.stream().anyMatch(line -> line.contains(NAME)));
				assertTrue(texts.toString(), guests < 3 || texts.stream().anyMatch(line -> line.matches("G[zZ]{3,50}")));
				assertEquals(texts.toString(), guests >= 4 ? 2 : 1, script.stream().filter(line -> says(line, what)).count());
				assertEquals(texts.toString(), guests >= 5,
					texts.stream().anyMatch(SkillJokes.about(Skill.COOKING)::contains));
			}
		}
	}

	/** The game tells no name now and then, and a new skill has no jokes: the party talks all the same. */
	@Test
	public void b19_withoutANameNobodySaysIt()
	{
		for (int seed = 0; seed < 100; seed++)
		{
			final Celebration what = new Celebration(Skill.COOKING, 56, false);
			final Random random = new Random(seed);
			final List<Role> roles = PartyPlan.roles(what, Theme.ANIMAL_FARM, Dance.JIG, 8, Fixtures.open(), 0, random,
				Fixtures.WEIGHTS);
			final List<SpokenLine> script = Speech.script(roles, Theme.ANIMAL_FARM, what, null, 350, true, new Heard(), random);
			lastWords(script, what, 350);
			final List<String> texts = texts(script);
			assertEquals(8, texts.size());
			assertFalse(texts.toString(), texts.stream().anyMatch(line -> line.contains("null") || line.contains("{")));
		}
	}

	/** No words twice at one party, and none of the last party's while there are others; the jokes take turns. */
	@Test
	public void b21_theyRememberWhatWasSaid()
	{
		for (final Theme theme : Theme.values())
		{
			if (theme != Theme.SURPRISE_ME)
			{
				final Celebration what = new Celebration(Skill.COOKING, 56, false);
				final Random random = new Random(1);
				final Heard heard = new Heard();
				final List<String> jokes = new ArrayList<>();
				Set<String> last = new HashSet<>();
				int again = 0;
				int all = 0;
				for (int party = 0; party < 300; party++)
				{
					final List<Role> roles = PartyPlan.roles(what, theme, Dance.JIG, 8, Fixtures.open(), 0,
						random, Fixtures.WEIGHTS);
					final Set<String> now = new HashSet<>();
					for (final SpokenLine line : Speech.script(roles, theme, what, NAME, 350, true, heard,
						random))
					{
						final Role speaker = roles.get(line.speaker);
						if (SkillJokes.about(Skill.COOKING).contains(line.text))
						{
							jokes.add(line.text);
						}
						else if (!line.text.contains(NAME) && !line.text.matches("G[zZ]{3,50}") && !says(line, what)
							&& !isCry(line.text, speaker, theme) && !line.text.matches("GZ+!|Ohhh, gz+!|NO+T!"))
						{
							assertTrue(theme + " says it twice: " + line.text, now.add(line.text));
							all++;
							again += last.contains(line.text) ? 1 : 0;
						}
					}
					last = now;
				}
				for (int i = 3; i < jokes.size(); i++)
				{
					assertEquals("the jokes take turns", 3, new HashSet<>(jokes.subList(i - 2, i + 1)).size());
				}
				final int share = again * 100 / all;
				assertTrue(theme + ": " + share + " % was said at the last party too",
					share <= 25);
			}
		}
	}

	/** Every skill has three jokes of its own, and every guest a word to draw out; none wider than the longest "Gzzz". */
	@Test
	public void b20_everyJokeAndEveryCryFits()
	{
		final Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		final FontMetrics bold = g.getFontMetrics(FontManager.getRunescapeBoldFont());
		g.dispose();
		final int longest = bold.stringWidth("G" + "Z".repeat(50));
		final Set<String> jokes = new HashSet<>();
		for (final Skill skill : Skill.values())
		{
			assertEquals(skill.getName(), 3, SkillJokes.about(skill).size());
			for (final String joke : SkillJokes.about(skill))
			{
				assertTrue("told for two skills: " + joke, jokes.add(joke));
				assertTrue(joke, bold.stringWidth(joke) <= WIDEST);
			}
		}
		assertTrue(bold.stringWidth("G" + "Z".repeat(20) + " " + "W".repeat(12)) <= longest);
		final List<String> calls = new ArrayList<>(Theme.CALLS_AT_99);
		for (final Theme theme : Theme.values())
		{
			calls.addAll(theme.calls());
			for (final Guest guest : theme.cast())
			{
				calls.addAll(guest.calls());
				assertFalse(guest + " cannot say the name", guest.calls().isEmpty() && theme.calls().isEmpty());
			}
		}
		for (final String call : calls)
		{
			assertTrue(call, call.contains("{name}") && bold.stringWidth(call.replace("{name}", "W".repeat(12))) <= longest);
		}
		final List<String> cries = new ArrayList<>(Theme.CRIES_AT_99);
		for (final Theme theme : Theme.values())
		{
			cries.addAll(theme.cries());
			for (final Guest guest : theme.cast())
			{
				cries.addAll(guest.cries());
				assertFalse(guest + " has nothing to cry", guest.cries().isEmpty() && theme.cries().isEmpty());
			}
			for (final Talk talk : theme.talks())
			{
				for (final String line : talk.lines)
				{
					final String text = Phrases.fill(Cry.out(line, Cry.MOST, new Random(1)), Skill.CONSTRUCTION, 98);
					assertTrue(text, bold.stringWidth(text) <= longest);
				}
			}
		}
		for (final String cry : cries)
		{
			final Set<Integer> lengths = new HashSet<>();
			for (int seed = 0; seed < 500; seed++)
			{
				final String text = Cry.out(cry, Cry.MOST, new Random(seed));
				assertTrue(text, text.matches(pattern(cry)));
				assertTrue(text + ": " + bold.stringWidth(text), bold.stringWidth(text) <= longest);
				lengths.add(text.length());
			}
			assertTrue(cry + " is always as long", lengths.size() >= 8);
		}
	}

	private static List<String> texts(List<SpokenLine> script)
	{
		final List<String> texts = new ArrayList<>();
		script.forEach(line -> texts.add(line.text));
		return texts;
	}

	/** Every way this guest can say the player's name, but the "Gzzz". */
	private static List<String> calls(Role speaker, Theme theme)
	{
		final List<String> calls = new ArrayList<>(speaker.cape != null ? Theme.CALLS_AT_99
			: speaker.guest.calls().isEmpty() ? theme.calls() : speaker.guest.calls());
		calls.replaceAll(call -> call.replace("{name}", NAME));
		return calls;
	}

	private static boolean says(SpokenLine line, Celebration what)
	{
		return line.text.toLowerCase(Locale.ROOT).contains((what.level + " " + what.skill.getName()).toLowerCase(Locale.ROOT));
	}

	/** A cry with every bracket said three times or more. */
	private static String pattern(String cry)
	{
		return cry.replace("*", "\\*").replace("?", "\\?").replaceAll("<(\\w+)>", "($1){3,30}");
	}

	private static boolean isCry(String text, Role speaker, Theme theme)
	{
		final List<String> cries = speaker.cape != null ? Theme.CRIES_AT_99
			: speaker.guest.cries().isEmpty() ? theme.cries() : speaker.guest.cries();
		return cries.stream().anyMatch(cry -> text.matches(pattern(cry)));
	}

	/** The talk this party opens with, or null. */
	/** Takes the last line out: the guest who spoke first congratulates once more, when all the others are done or nearly so. */
	private static void lastWords(List<SpokenLine> script, Celebration what, int length)
	{
		final SpokenLine last = script.remove(script.size() - 1);
		assertEquals("Congrats on " + what.level + " " + what.skill.getName() + "!", last.text);
		assertEquals(script.get(0).speaker, last.speaker);
		assertTrue("one line a head", last.starts >= script.get(0).starts + script.get(0).ticks);
		assertTrue("the last to begin", script.stream().allMatch(line -> line.starts < last.starts));
		assertTrue("the last to be seen", last.starts + last.ticks == length + Role.SEEN_AFTER
			&& script.stream().allMatch(line -> line.starts + line.ticks <= length));
	}

	private static Talk talk(List<SpokenLine> script, Theme theme, Celebration what)
	{
		for (final Talk talk : theme.talks())
		{
			boolean is = script.size() >= 4 + talk.lines.size();
			for (int i = 0; is && i < talk.lines.size(); i++)
			{
				is = script.get(4 + i).text.matches(pattern(Phrases.fill(talk.lines.get(i), what.skill, what.level)));
			}
			if (is)
			{
				return talk;
			}
		}
		return null;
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
					final List<SpokenLine> script = Speech.script(roles, theme, what, null, big ? 750 : 500, true, new Heard(), random);
					if (!big)
					{
						lastWords(script, what, 500);
					}
					for (final SpokenLine line : script)
					{
						assertTrue("speaks twice", speakers.add(line.speaker) || big);
						final Role speaker = roles.get(line.speaker);
						// guest 0 is the one who comes soonest; when many speak, a talk may begin half a second too soon
						if (line.text.toLowerCase(Locale.ROOT).contains(news) && speaker.firstWave()
							&& speaker.guest != theme.special()
							&& (speaker.arrives + Role.SEEN_AFTER <= line.starts + (big ? 0 : 25) || speaker.number == 0))
						{
							toasts++;
						}
					}
					// the more there are the later they come; the first two never depend on that
					final int due = big ? (roles.size() + 9) / 10 : Math.min(2, (roles.size() + 9) / 10);
					assertTrue(theme + ", " + guests + " guests, seed " + seed + ": " + toasts, toasts >= due);
				}
			}
		}
	}

	@Test
	public void t26_everyLineFits()
	{
		final List<String> lines = new ArrayList<>(Theme.LINES_AT_99);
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
					final String text = Phrases.fill(line, skill, level);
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
				for (final SpokenLine line : Speech.script(roles, Theme.HUMAN_PARTY, what, null, 1500, true, new Heard(), random))
				{
					assertFalse(line.text, line.text.endsWith(" next!"));
				}
			}
		}
	}
}
