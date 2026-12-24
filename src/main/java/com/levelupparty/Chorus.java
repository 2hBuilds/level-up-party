package com.levelupparty;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The last thing decided about a party's words, when everybody has got their lines from {@link Speech}: whoever has nothing
 * over its head says something all the same. At every moment at least half of those congratulate; the others say something
 * of their own.
 */
final class Chorus
{
	/** Shorter than this nobody can read it, in ticks: the line before it stays so much longer instead. */
	private static final int SHORTEST = 50;
	/** So many lines come first: until then everybody congratulates, so that the party's reason is plain. */
	private static final int NEWS = 4;
	private static final int MOST_Z = 10;
	private static final int MOST_LETTERS = 12;
	private static final int TRIES = 5;

	/** Short ones: they stand between the lines worth reading. */
	private static final List<String> WORDS = Collections.unmodifiableList(Arrays.asList("Gz!", "Grats!", "Congrats!",
		"Gratz!", "G<z>!", "G<z>", "Gz {level}!", "Level {level}!", "{level} {skill}!", "Grats on {level}!",
		"Congratulations!", "Gz on {level} {skill}!"));

	/** Time in which a guest has nothing else to say. */
	private static final class Gap
	{
		private final Role role;
		private final int from;
		private final int to;
		private boolean congratulates = true;

		private Gap(Role role, int from, int to)
		{
			this.role = role;
			this.from = from;
			this.to = to;
		}
	}

	private final List<SpokenLine> script;
	private final Celebration what;
	private final Phrases phrases;
	private final Random random;
	/** The congratulations in the order they are said: nothing comes again before all the others did. */
	private final Deque<String> words;
	private final List<Gap> gaps = new ArrayList<>();
	/** At each tick, how many have no line of the script, and how many of those congratulate. */
	private final int[] quiet;
	private final int[] congratulating;

	private Chorus(List<SpokenLine> script, Theme theme, Celebration what, int end, Heard heard, Random random)
	{
		this.script = new ArrayList<>(script);
		this.what = what;
		this.phrases = new Phrases(theme, what, null, heard, random);
		this.random = random;
		final Set<String> all = new LinkedHashSet<>(WORDS);
		all.addAll(what.big ? Theme.LEVEL_AT_99 : theme.toasts());
		if (what.big)
		{
			// it would be the same as "99 {skill}!"
			all.remove("{level} {skill}!");
		}
		final List<String> shuffled = new ArrayList<>(all);
		Collections.shuffle(shuffled, random);
		this.words = new ArrayDeque<>(shuffled);
		this.quiet = new int[end];
		this.congratulating = new int[end];
	}

	/**
	 * The script with every silence filled, in the order the lines begin.
	 *
	 * @param effects whether the text glows and waves
	 * @param heard   what this party and the last ones said; what is said here is added to it
	 */
	static List<SpokenLine> join(List<SpokenLine> script, List<Role> roles, Theme theme, Celebration what, int length,
		boolean effects, Heard heard, Random random)
	{
		if (script.isEmpty())
		{
			return script;
		}
		// from the chant on a huge party shouts all together, or one after another as the wave goes round
		final int end = what.big ? Frenzy.chant(length) : length;
		final Chorus chorus = new Chorus(script, theme, what, end, heard, random);
		for (final Role role : roles)
		{
			// a special guest says its own lines and nothing else
			if (!what.big || role.jumps)
			{
				chorus.find(role, end);
			}
		}
		chorus.share(script.get(Math.min(NEWS, script.size() - 1)).starts);
		final List<SpokenLine> all = chorus.script;
		for (final SpokenLine line : chorus.lines())
		{
			all.add(effects ? line : line.plain());
		}
		all.sort(Comparator.comparingInt(line -> line.starts));
		return all;
	}

	/** Every silence of one guest, from the moment it is seen. */
	private void find(Role role, int end)
	{
		int from = role.arrives + Role.SEEN_AFTER;
		int before = -1;
		for (int i = 0; i < script.size(); i++)
		{
			final SpokenLine line = script.get(i);
			if (line.speaker == role.number && line.starts < end)
			{
				gap(role, before, from, line.starts);
				from = line.starts + line.ticks;
				before = i;
			}
		}
		gap(role, before, from, end);
	}

	/** @param before the place in the script of the line this guest said last, or -1 */
	private void gap(Role role, int before, int from, int to)
	{
		if (to - from >= SHORTEST)
		{
			// about three seconds each, and nothing left over
			final int lines = Math.max(1, (to - from + SpokenLine.TICKS / 2) / SpokenLine.TICKS);
			for (int i = 0; i < lines; i++)
			{
				gaps.add(new Gap(role, from + i * (to - from) / lines, from + (i + 1) * (to - from) / lines));
			}
			for (int t = from; t < to; t++)
			{
				quiet[t]++;
				congratulating[t]++;
			}
		}
		else if (before >= 0 && to > from)
		{
			final SpokenLine line = script.get(before);
			script.set(before, line.until(to));
		}
		else
		{
			for (int t = from; t < to; t++)
			{
				quiet[t]++;
			}
		}
	}

	/** Lets as many say something else as can be, while at least half of the silent still congratulate. */
	private void share(int news)
	{
		Collections.shuffle(gaps, random);
		for (final Gap gap : gaps)
		{
			boolean spare = gap.from >= news;
			for (int t = gap.from; spare && t < gap.to; t++)
			{
				spare = (congratulating[t] - 1) * 2 >= quiet[t];
			}
			if (spare)
			{
				gap.congratulates = false;
				for (int t = gap.from; t < gap.to; t++)
				{
					congratulating[t]--;
				}
			}
		}
	}

	private List<SpokenLine> lines()
	{
		gaps.sort(Comparator.comparingInt(gap -> gap.from));
		final List<SpokenLine> lines = new ArrayList<>();
		for (final Gap gap : gaps)
		{
			final String text = gap.congratulates ? congratulation(gap, lines) : aside(gap, lines);
			lines.add(new SpokenLine(gap.role.number, text, TextFx.ofLine(lines.size()), gap.from, gap.to - gap.from, false));
		}
		return lines;
	}

	/**
	 * The next one that nobody else says just then.
	 *
	 * @param added the lines put in so far
	 */
	private String congratulation(Gap gap, List<SpokenLine> added)
	{
		String text = "";
		for (int i = 0; i < words.size(); i++)
		{
			final String line = words.remove();
			words.add(line);
			text = Phrases.fill(Cry.out(line, MOST_Z, random), what.skill, what.level);
			text = what.big ? text.toUpperCase(Locale.ROOT) : text;
			if (!isSaid(text, gap, added))
			{
				break;
			}
		}
		return text;
	}

	/** Something of the guest's own; some of the plain lines are congratulations too. */
	private String aside(Gap gap, List<SpokenLine> added)
	{
		String text = phrases.aside(gap.role, MOST_LETTERS);
		for (int i = 0; i < TRIES && isSaid(text, gap, added); i++)
		{
			text = phrases.aside(gap.role, MOST_LETTERS);
		}
		return text;
	}

	/** Whether somebody says this while the gap lasts. */
	private boolean isSaid(String text, Gap gap, List<SpokenLine> added)
	{
		return Stream.concat(script.stream(), added.stream()).anyMatch(line -> line.starts < gap.to
			&& line.starts + line.ticks > gap.from && line.text.equals(text));
	}
}
