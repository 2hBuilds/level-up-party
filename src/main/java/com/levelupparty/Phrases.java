package com.levelupparty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import javax.annotation.Nullable;
import net.runelite.api.Skill;

/** The words of one party: what a guest can say of each kind, ready to be read. At a huge party all of it is shouted. */
final class Phrases
{
	private static final int FEWEST_Z = 3;
	private static final int MOST_Z = 50;
	/** The most z's before the player's name: the two must fit on one line. */
	private static final int MOST_Z_BY_NAME = 20;
	private static final int MOST_LARGE = 12;
	private static final int MOST_GREETING = 12;

	private final Theme theme;
	private final Celebration what;
	@Nullable
	private final String name;
	private final Heard heard;
	private final Random random;

	/**
	 * @param name  the player's name, or null when the game does not tell it: then nobody says it
	 * @param heard what this party and the last ones said; what is said from now on is added to it
	 */
	Phrases(Theme theme, Celebration what, @Nullable String name, Heard heard, Random random)
	{
		this.theme = theme;
		this.what = what;
		this.name = name;
		this.heard = heard;
		this.random = random;
	}

	boolean named()
	{
		return name != null;
	}

	boolean jokes()
	{
		return !SkillJokes.about(what.skill).isEmpty();
	}

	/** The theme's talks, the one told the longest ago first. */
	List<Talk> talks()
	{
		final List<Talk> talks = new ArrayList<>(theme.talks());
		Collections.shuffle(talks, random);
		talks.sort(Comparator.comparingInt(talk -> -heard.age(talk.lines.get(0))));
		return talks;
	}

	/** The first words of a party. */
	String greeting()
	{
		return pick(theme.greetings(), MOST_GREETING);
	}

	/** What the party was for, once more. */
	String lastWords()
	{
		return read(Theme.LAST_WORDS);
	}

	/** Every so often at a 99: what it is all about. */
	String level()
	{
		return pick(Theme.LEVEL_AT_99, MOST_GREETING);
	}

	/** The level and the skill, from the theme's lines that name them or the guest's own. */
	String toast(Role role)
	{
		final List<String> toasts = new ArrayList<>(theme.toasts());
		for (final String line : role.guest.lines())
		{
			if (line.contains("{level}") && line.contains("{skill}") && !toasts.contains(line))
			{
				toasts.add(line);
			}
		}
		return pick(toasts);
	}

	String joke()
	{
		return pick(SkillJokes.about(what.skill));
	}

	/** Congratulations with the player's name. */
	String congrats()
	{
		return random.nextBoolean() ? call(null, true) : read("Congrats {name}!");
	}

	/** The player's name, after a "Gzzz" or the way this guest says it. */
	String call(Role role, boolean gz)
	{
		return gz ? shouted(gz(what.big, MOST_Z_BY_NAME, random) + " " + name)
			: pick(role.cape != null ? Theme.CALLS_AT_99
				: role.guest.calls().isEmpty() ? theme.calls() : role.guest.calls());
	}

	/** What the crowd shouts together. */
	String chant()
	{
		return name == null ? "GZ!" : name.toUpperCase(Locale.ROOT) + "!";
	}

	String gz()
	{
		return wild(what.big, random);
	}

	String cry(Role role)
	{
		return pick(cries(role));
	}

	private List<String> cries(Role role)
	{
		return role.cape != null ? Theme.CRIES_AT_99
			: role.guest.cries().isEmpty() ? theme.cries() : role.guest.cries();
	}

	/**
	 * Something of the guest's own while it has nothing else to say: a plain line nobody has said at this party or the last
	 * one, or a short cry.
	 */
	String aside(Role role, int letters)
	{
		return age(role) > 1 && random.nextBoolean() ? plain(role) : pick(cries(role), letters);
	}

	/** What the special guest cries, short enough to be drawn twice as large. */
	String largeCry(Role role)
	{
		return shouted(Cry.out(role.guest.cries().get(0), MOST_LARGE, random));
	}

	/** One of the guest's plain lines; when all have been said at this party, rather a cry than the same words again. */
	String plain(Role role)
	{
		return age(role) > 0 ? pick(plainLines(role)) : cry(role);
	}

	/** How many parties ago the plain line this guest would say now was said last. */
	int age(Role role)
	{
		return heard.age(plainLines(role));
	}

	/** Those of these guests whose plain lines were said the longest ago. */
	List<Role> freshest(List<Role> roles)
	{
		int oldest = -1;
		for (final Role role : roles)
		{
			oldest = Math.max(oldest, age(role));
		}
		final int age = oldest;
		final List<Role> freshest = new ArrayList<>(roles);
		freshest.removeIf(role -> age(role) < age);
		return freshest;
	}

	/** The line as it is read, its words drawn out and everything filled in. From now on it has been said. */
	String read(String line)
	{
		return read(line, Cry.MOST);
	}

	private String read(String line, int letters)
	{
		heard.say(line);
		String text = fill(Cry.out(line, letters, random), what.skill, what.level);
		if (name != null)
		{
			text = text.replace("{name}", name);
		}
		return shouted(text);
	}

	private String shouted(String text)
	{
		return what.big ? text.toUpperCase(Locale.ROOT) : text;
	}

	/** One of these, said the longest ago. */
	private String pick(List<String> pool)
	{
		return pick(pool, Cry.MOST);
	}

	private String pick(List<String> pool, int letters)
	{
		final List<String> from = heard.oldest(pool);
		return read(from.get(random.nextInt(from.size())), letters);
	}

	/** The guest's own lines and the theme's, but those that name the level: that is told by then. */
	private List<String> plainLines(Role role)
	{
		if (role.cape != null)
		{
			return Theme.LINES_AT_99;
		}
		final List<String> plain = new ArrayList<>(role.guest.lines());
		plain.addAll(theme.lines());
		plain.removeIf(line -> line.contains("{level}"));
		if (what.level == 99 || what.level == 126)
		{
			// there is no level after these
			plain.remove("{next} next!");
		}
		return plain;
	}

	/** "G" and 3 to 50 z's, another number each time, the way people really type it; a 99 is always shouted. */
	static String wild(boolean big, Random random)
	{
		return gz(big, MOST_Z, random);
	}

	private static String gz(boolean big, int most, Random random)
	{
		final int count = FEWEST_Z + random.nextInt(most - FEWEST_Z + 1);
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
}
