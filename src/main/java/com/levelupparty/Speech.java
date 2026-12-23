package com.levelupparty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.annotation.Nullable;
import net.runelite.api.Skill;

/** Who says what, and when. */
final class Speech
{
	private static final int FIRST_LINE = 25;
	private static final int SHORTEST_GAP = 25;
	/** What the gap leaves out of the party's length: the first wait and the last line. */
	private static final int NOT_SPREAD = 175;
	/** Of a hundred lines that are no toast this many are nothing but a long "Gzzzz": about four in ten of all. */
	private static final int WILD = 45;
	private static final int FEWEST_Z = 3;
	private static final int MOST_Z = 50;
	/** One guest in so many, and always one, names the level and the skill. */
	private static final int GUESTS_A_TOAST = 10;
	/** A toast is among the first so many lines of its part of the party. */
	private static final int TOAST_BY = 3;

	private Speech()
	{
	}

	/** The ticks at which a party's lines begin, each one early enough to be read to the end. */
	static int[] starts(int guests, int length)
	{
		if (guests <= 0)
		{
			return new int[0];
		}
		final int gap = Math.max(SHORTEST_GAP, (length - NOT_SPREAD) / guests);
		int count = 0;
		while (count < guests && FIRST_LINE + count * gap + SpokenLine.TICKS <= length)
		{
			count++;
		}
		final int[] starts = new int[count];
		for (int i = 0; i < count; i++)
		{
			starts[i] = FIRST_LINE + i * gap;
		}
		return starts;
	}

	/**
	 * Every line of one party, in the order they begin; each guest speaks once at most, in random order. Those who give
	 * the toasts are chosen before all others, from the first wave: the second one may never come.
	 * <p>
	 * Choice: a guest with lines of its own tosses the coin first, and "a line nobody has said yet" is looked for on the
	 * side the coin chose. The special guest gives no toast: it has a line of its own.
	 *
	 * @param effects whether the text glows and waves
	 */
	static List<SpokenLine> script(List<Role> roles, Theme theme, Celebration what, int length, boolean effects,
		Random random)
	{
		final List<Role> quiet = new ArrayList<>(roles);
		final Set<String> said = new HashSet<>();
		final List<SpokenLine> script = new ArrayList<>();
		final int[] starts = starts(roles.size(), length);
		final Set<Integer> toasts = toasts(roles.size(), starts.length, random);
		final Map<Integer, Role> toasters = toasters(quiet, toasts, starts, theme.special(), random);
		for (int i = 0; i < starts.length; i++)
		{
			final boolean toast = toasts.contains(i);
			Role speaker = toasters.get(i);
			if (speaker == null)
			{
				speaker = speaker(toast ? others(quiet, theme.special()) : quiet, starts[i], random);
				quiet.remove(speaker);
			}
			final boolean special = speaker.guest == theme.special();
			final String text;
			if (!toast && !special && random.nextInt(100) < WILD)
			{
				text = wild(what.big, random);
			}
			else
			{
				final String line = line(toast && !special ? toasts(speaker, theme) : lines(speaker, theme, random), what,
					said, random);
				said.add(line);
				text = fill(line, what.skill, what.level);
			}
			final TextFx fx = effects ? fx(text, i) : TextFx.YELLOW;
			script.add(new SpokenLine(speaker.number, text, fx, starts[i]));
		}
		return script;
	}

	/** Which of a party's lines are toasts: spread over the party, and the first one among its first lines. */
	private static Set<Integer> toasts(int guests, int lines, Random random)
	{
		final int count = Math.min(lines, (guests + GUESTS_A_TOAST - 1) / GUESTS_A_TOAST);
		final Set<Integer> toasts = new HashSet<>();
		for (int i = 0; i < count; i++)
		{
			final int from = i * lines / count;
			final int to = (i + 1) * lines / count;
			toasts.add(from + random.nextInt(Math.min(TOAST_BY, to - from)));
		}
		return toasts;
	}

	/**
	 * Who gives each toast, by the line's number: a guest of the first wave, never the special one. They are taken out of
	 * {@code quiet}. A toast with nobody left to choose from has no entry.
	 */
	private static Map<Integer, Role> toasters(List<Role> quiet, Set<Integer> toasts, int[] starts,
		@Nullable Guest special, Random random)
	{
		final Map<Integer, Role> toasters = new HashMap<>();
		for (int i = 0; i < starts.length; i++)
		{
			if (!toasts.contains(i))
			{
				continue;
			}
			final List<Role> could = new ArrayList<>(quiet);
			could.removeIf(role -> !role.firstWave() || role.guest == special);
			if (!could.isEmpty())
			{
				final Role toaster = speaker(could, starts[i], random);
				toasters.put(i, toaster);
				quiet.remove(toaster);
			}
		}
		return toasters;
	}

	/** Everybody but the special guest, or everybody when there is nobody else. */
	private static List<Role> others(List<Role> roles, @Nullable Guest special)
	{
		final List<Role> others = new ArrayList<>(roles);
		others.removeIf(role -> role.guest == special);
		return others.isEmpty() ? roles : others;
	}

	/** A random guest already seen, or the one who comes soonest. */
	private static Role speaker(List<Role> quiet, int start, Random random)
	{
		final List<Role> seen = new ArrayList<>();
		Role soonest = quiet.get(0);
		for (final Role role : quiet)
		{
			if (role.arrives + Role.SEEN_AFTER <= start)
			{
				seen.add(role);
			}
			if (role.arrives < soonest.arrives)
			{
				soonest = role;
			}
		}
		return seen.isEmpty() ? soonest : seen.get(random.nextInt(seen.size()));
	}

	/** The toasts this guest can give: the theme's, and its own lines that name both. */
	private static List<String> toasts(Role role, Theme theme)
	{
		if (role.cape != null)
		{
			return Theme.TOASTS_AT_99;
		}
		final List<String> toasts = new ArrayList<>(theme.toasts());
		for (final String line : role.guest.lines())
		{
			if (line.contains("{level}") && line.contains("{skill}") && !toasts.contains(line))
			{
				toasts.add(line);
			}
		}
		return toasts;
	}

	private static List<String> lines(Role role, Theme theme, Random random)
	{
		final List<String> own = role.guest.lines();
		if (role.cape != null)
		{
			return Theme.LINES_AT_99;
		}
		if (role.guest == theme.special())
		{
			return own;
		}
		return !own.isEmpty() && (theme.lines().isEmpty() || random.nextBoolean()) ? own : theme.lines();
	}

	/** One of these that nobody has said yet, or any of them when all have been said. */
	private static String line(List<String> pool, Celebration what, Set<String> said, Random random)
	{
		final boolean noNext = what.level == 99 || what.level == 126;
		final List<String> could = new ArrayList<>();
		final List<String> fresh = new ArrayList<>();
		for (final String line : pool)
		{
			if (noNext && line.contains("{next}"))
			{
				continue;
			}
			could.add(line);
			if (!said.contains(line))
			{
				fresh.add(line);
			}
		}
		final List<String> from = fresh.isEmpty() ? could : fresh;
		return from.get(random.nextInt(from.size()));
	}

	/** "G" and 3 to 50 z's, another number each time, the way people really type it; a 99 is always shouted. */
	static String wild(boolean big, Random random)
	{
		final int count = FEWEST_Z + random.nextInt(MOST_Z - FEWEST_Z + 1);
		return "G" + (big || random.nextInt(3) == 0 ? "Z" : "z").repeat(count);
	}

	/** The line with the level and the skill put in. */
	static String fill(String line, Skill skill, int level)
	{
		return line.replace("{level}", Integer.toString(level))
			.replace("{skill}", skill.getName())
			.replace("{SKILL}", skill.getName().toUpperCase(Locale.ROOT))
			.replace("{next}", Integer.toString(level + 1));
	}

	/** The effect of a party's line number {@code number}; three lines always have their own. */
	private static TextFx fx(String text, int number)
	{
		switch (text)
		{
			case "RED!":
				return TextFx.FLASH1;
			case "GREEN!":
				return TextFx.GLOW3;
			case "NOT YET.":
				return TextFx.YELLOW;
			default:
				return TextFx.ofLine(number);
		}
	}
}
