package com.levelupparty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * A huge party goes crazy: the first wave roars the news, everybody shouts at once, the crowd chants the player's name,
 * a wave runs round the circle, and all shout together until they are gone. The last three are counted from the end.
 */
final class Frenzy
{
	private static final String NEWS = "99 {SKILL}!!";
	/** The first wave stands there by now. */
	private static final int ROAR = 50;
	private static final int ROAR_TICKS = 90;

	private static final int CHAOS = ROAR + ROAR_TICKS;
	private static final int CHAOS_TICKS = 90;
	/** A new line every so many ticks: twelve or thirteen at once. */
	private static final int CHAOS_APART = 7;
	/** The joke and the name are among the first so many lines: their speakers are of the first wave, and free then. */
	private static final int SOON = 5;
	/** One line in so many of the chaos says "99" and the skill again. */
	private static final int LINES_A_LEVEL = 5;

	private static final int CHANT = 380;
	private static final TextFx[] BEATS = {TextFx.YELLOW, TextFx.GLOW1, TextFx.RAINBOW};
	private static final int BEAT = 40;

	private static final int WAVE = 260;
	private static final int ROUNDS = 2;
	private static final int ROUND = 70;
	/** How long a word of the chant and of the wave stays: gone before the next one. */
	private static final int SHOUT_TICKS = 34;

	/** All together, one last time; and then the last words, by one of them. */
	private static final int LAST = 85;
	private static final int LAST_WORDS = 40;

	private static final int JUMP_TICKS = 25;
	private static final int JUMP_HEIGHT = 60;

	private final List<Role> crowd;
	private final Phrases phrases;
	private final int length;
	private final Random random;
	private final List<SpokenLine> script = new ArrayList<>();
	/** The tick from which each guest is silent again, by its number, and how often it has spoken in the chaos. */
	private final int[] silent;
	private final int[] spoken;

	private Frenzy(List<Role> roles, Phrases phrases, int length, Random random)
	{
		this.crowd = new ArrayList<>(roles);
		this.phrases = phrases;
		this.length = length;
		this.random = random;
		this.silent = new int[roles.size()];
		this.spoken = new int[roles.size()];
		crowd.removeIf(role -> !role.jumps);
	}

	/** Every line of a huge party, in the order they begin. */
	static List<SpokenLine> script(List<Role> roles, Phrases phrases, int length, Random random)
	{
		final Frenzy frenzy = new Frenzy(roles, phrases, length, random);
		if (frenzy.crowd.isEmpty())
		{
			return Collections.emptyList();
		}
		frenzy.roar();
		frenzy.chaos();
		roles.stream().filter(role -> !role.jumps).forEach(frenzy::special);
		// the special guest stands behind all the others: its words are above them
		frenzy.together(roles.stream().filter(role -> !role.jumps).findFirst().orElse(frenzy.crowd.get(0)));
		frenzy.script.sort(Comparator.comparingInt(line -> line.starts));
		return frenzy.script;
	}

	/** The tick from which the whole crowd shouts together. */
	static int chant(int length)
	{
		return length - CHANT;
	}

	/** How high one of the crowd jumps: with every beat of the chant, when the wave reaches it, and to the very end. */
	static int jump(Role role, int t, int length)
	{
		if (!role.jumps)
		{
			return 0;
		}
		if (t >= length - LAST)
		{
			return jump((t - length + LAST) % JUMP_TICKS);
		}
		for (int round = ROUNDS - 1; round >= 0; round--)
		{
			final int since = t - waveAt(role, length, round);
			if (since >= 0)
			{
				return jump(since);
			}
		}
		final int since = t - length + CHANT;
		return since >= 0 && since < BEATS.length * BEAT ? jump(since % BEAT) : 0;
	}

	private static int jump(int since)
	{
		return since < JUMP_TICKS ? (int) Math.round(JUMP_HEIGHT * Math.sin(Math.PI * since / JUMP_TICKS)) : 0;
	}

	/** The tick the wave reaches a guest: it runs round the circle, so those behind one another jump together. */
	private static int waveAt(Role role, int length, int round)
	{
		return length - WAVE + round * ROUND + Moves.facing(role.east, role.north, 0, 0) * ROUND / Moves.FULL_TURN;
	}

	/** The first ones all shout it at once, everybody in another look. */
	private void roar()
	{
		int shouts = 0;
		for (final Role role : crowd)
		{
			if (role.firstWave())
			{
				say(role, phrases.read(NEWS), TextFx.ofShout(shouts++), ROAR, ROAR_TICKS, true);
			}
		}
	}

	/** One line on top of another, at least one of every kind, by guests who are silent just then. */
	private void chaos()
	{
		// a small crowd cannot say more: everybody must have finished before
		final int apart = Math.max(CHAOS_APART, CHAOS_TICKS / crowd.size() + 1);
		final int lines = Math.max(0, (length - CHANT - CHAOS_TICKS - CHAOS) / apart + 1);
		final Set<Integer> levels = new HashSet<>();
		for (int from = 0; from < lines; from += LINES_A_LEVEL)
		{
			levels.add(from + random.nextInt(Math.min(LINES_A_LEVEL, lines - from)));
		}
		final List<Kind> kinds = Kind.mix(lines - levels.size(), Kind.musts(phrases.named(), phrases.jokes()),
			phrases.named(), random);
		Collections.shuffle(kinds, random);
		soon(kinds, Kind.SKILL);
		soon(kinds, Kind.NAME);
		boolean gz = random.nextBoolean();
		final Iterator<Kind> next = kinds.iterator();
		for (int i = 0; i < lines; i++)
		{
			final int t = CHAOS + i * apart;
			if (levels.contains(i))
			{
				final Role role = speaker(Kind.GZ, t);
				if (role != null)
				{
					shout(role, phrases.level(), i, t);
				}
				continue;
			}
			final Kind kind = next.next();
			final Role role = speaker(kind, t);
			if (role == null)
			{
				continue;
			}
			final String text;
			switch (kind)
			{
				case NAME:
					text = phrases.call(role, gz);
					gz = !gz;
					break;
				case SKILL:
					text = phrases.joke();
					break;
				case GZ:
					text = phrases.gz();
					break;
				case CRY:
					text = phrases.cry(role);
					break;
				default:
					text = phrases.plain(role);
					break;
			}
			shout(role, text, i, t);
		}
	}

	/** One line of the chaos. */
	private void shout(Role role, String text, int number, int t)
	{
		spoken[role.number]++;
		say(role, text, TextFx.ofLine(number), t, CHAOS_TICKS, false);
	}

	/** Moves the first line of this kind to one of the first places. */
	private void soon(List<Kind> kinds, Kind kind)
	{
		final int at = kinds.indexOf(kind);
		if (at >= SOON)
		{
			int to = random.nextInt(SOON);
			while (kinds.get(to) == Kind.SKILL)
			{
				to = random.nextInt(SOON);
			}
			Collections.swap(kinds, at, to);
		}
	}

	/** A guest who is here and silent, one of those who have said the least; or null when there is none. */
	private Role speaker(Kind kind, int t)
	{
		List<Role> could = new ArrayList<>(crowd);
		could.removeIf(role -> silent[role.number] > t || role.arrives + Role.SEEN_AFTER > t);
		if (kind == Kind.SKILL || kind == Kind.NAME)
		{
			// the second wave may never come
			final List<Role> first = new ArrayList<>(could);
			first.removeIf(role -> !role.firstWave());
			could = first.isEmpty() ? could : first;
		}
		if (kind == Kind.PLAIN)
		{
			could = phrases.freshest(could);
		}
		final int least = could.stream().mapToInt(role -> spoken[role.number]).min().orElse(0);
		could.removeIf(role -> spoken[role.number] > least);
		return could.isEmpty() ? null : could.get(random.nextInt(could.size()));
	}

	/** The special guest says its line, and then loses it too, twice as big; it takes no part in what the crowd does. */
	private void special(Role role)
	{
		final int first = CHAOS + CHAOS_APART;
		say(role, phrases.read(role.guest.lines().get(0)), TextFx.ofLine(0), first, CHAOS_TICKS, false);
		say(role, phrases.largeCry(role), TextFx.GLOW1, first + CHAOS_TICKS, CHAOS_TICKS, true);
	}

	/** @param speaker who has the last word, in large letters, until the smoke has taken everybody */
	private void together(Role speaker)
	{
		say(speaker, phrases.lastWords(), TextFx.GOLD, length - LAST_WORDS, LAST_WORDS + Role.SEEN_AFTER, true);
		for (final Role role : crowd)
		{
			for (int beat = 0; beat < BEATS.length; beat++)
			{
				say(role, phrases.chant(), BEATS[beat], length - CHANT + beat * BEAT, SHOUT_TICKS, false);
			}
			for (int round = 0; round < ROUNDS; round++)
			{
				say(role, "G" + "Z".repeat(4 + random.nextInt(4)), TextFx.WAVE, waveAt(role, length, round), SHOUT_TICKS,
					false);
			}
			say(role, role.number % 2 == 0 ? phrases.read(NEWS) : "G" + "Z".repeat(6 + random.nextInt(7)) + "!!",
				TextFx.RAINBOW, length - LAST, LAST - LAST_WORDS, false);
		}
	}

	private void say(Role role, String text, TextFx fx, int starts, int ticks, boolean large)
	{
		silent[role.number] = starts + ticks;
		script.add(new SpokenLine(role.number, text, "NOT YET.".equals(text) ? TextFx.YELLOW : fx, starts, ticks, large));
	}
}
