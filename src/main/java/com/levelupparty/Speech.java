package com.levelupparty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;

/**
 * Who says what, and when. The first four congratulate, so that everybody sees at once what the party is for; then come
 * the talk, the joke and whatever else they like to say, at least one line of each {@link Kind} as far as there is room.
 */
final class Speech
{
	private static final int FIRST_LINE = 25;
	private static final int SHORTEST_GAP = 25;
	/** When there is no time for everybody like that, they start sooner after one another. */
	private static final int HURRIED_GAP = 2;
	/** The last words begin so long before the end, and stay until the smoke has taken who says them. */
	private static final int LAST_WORDS = 80;
	/** What the gap leaves out of the party's length: the first wait and the last line. */
	private static final int NOT_SPREAD = 175;
	/** So many congratulate before anybody says anything else. */
	private static final int CONGRATULATE = 4;
	/** One guest in so many names the level and the skill; the first one always does. */
	private static final int GUESTS_A_TOAST = 10;
	/** Such a line is among the first so many of its part of the party. */
	private static final int TOAST_BY = 3;
	/** One party in so many has a {@link Talk}. */
	private static final int PARTIES_A_TALK = 3;
	/** Which lines get their speaker first: those of the first wave, then the plain ones, while somebody has news. */
	private static final List<Kind> FIRST_PICK = Collections.unmodifiableList(
		Arrays.asList(Kind.SKILL, Kind.NAME, Kind.PLAIN, Kind.GZ, Kind.CRY));

	private final List<Role> quiet;
	private final Phrases phrases;
	private final Random random;
	private final int[] starts;
	private final int length;
	/** One of each of these is said after the congratulations. */
	private final List<Kind> musts;
	/** Who says each line, and what; null while nobody does. */
	private final Role[] speakers;
	private final String[] texts;
	/** The talk has told the level already. */
	private boolean levelTold;

	private Speech(List<Role> roles, Phrases phrases, int length, Random random)
	{
		this.quiet = new ArrayList<>(roles);
		this.phrases = phrases;
		this.random = random;
		this.starts = starts(roles.size(), length);
		this.length = length;
		this.musts = Kind.musts(phrases.named(), phrases.jokes());
		// these two are among the congratulations
		musts.remove(Kind.NAME);
		musts.remove(Kind.GZ);
		this.speakers = new Role[starts.length];
		this.texts = new String[starts.length];
	}

	/** The ticks at which a party's lines begin, each one early enough to be read to the end. */
	static int[] starts(int guests, int length)
	{
		if (guests <= 0)
		{
			return new int[0];
		}
		final int room = length - FIRST_LINE - SpokenLine.TICKS;
		final int gap = (guests - 1) * SHORTEST_GAP <= room ? Math.max(SHORTEST_GAP, (length - NOT_SPREAD) / guests)
			: Math.max(HURRIED_GAP, room / (guests - 1));
		int count = 0;
		while (count < guests && count * gap <= room)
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
	 * Every line of one party, in the order they begin; each guest speaks once at most, but at a huge party, see
	 * {@link Frenzy}. The talk, the level, the player's name and the joke are given to guests of the first wave: the second
	 * one may never come.
	 *
	 * @param name    the player's name, or null when the game does not tell it: then nobody says it
	 * @param effects whether the text glows and waves
	 * @param heard   what the last parties said; this one is added to it
	 */
	static List<SpokenLine> script(List<Role> roles, Theme theme, Celebration what, @Nullable String name, int length,
		boolean effects, Heard heard, Random random)
	{
		heard.newParty();
		final Phrases phrases = new Phrases(theme, what, name, heard, random);
		final List<SpokenLine> script = what.big ? Frenzy.script(roles, phrases, length, random)
			: new Speech(roles, phrases, length, random).script();
		if (!effects)
		{
			script.replaceAll(SpokenLine::plain);
		}
		return script;
	}

	private List<SpokenLine> script()
	{
		final int guests = quiet.size();
		if (starts.length > 0)
		{
			// the first to come: it says what happened as soon as it is there
			say(0, quiet.get(0), phrases.greeting());
		}
		talk();
		congratulate();
		toasts(guests);
		others();
		if (starts.length == 0)
		{
			return Collections.emptyList();
		}
		final List<SpokenLine> script = new ArrayList<>();
		for (int i = 0; i < starts.length; i++)
		{
			// in a short party some of the second wave would speak before they are here
			final int start = speakers[i].firstWave() ? starts[i] : Math.max(starts[i], speakers[i].arrives + Role.SEEN_AFTER);
			script.add(new SpokenLine(speakers[i].number, texts[i], fx(texts[i], i), start,
				Math.min(SpokenLine.TICKS, length - start), false));
		}
		script.sort(Comparator.comparingInt(line -> line.starts));
		// whoever came first has the last word too
		final int last = Math.max(FIRST_LINE + SpokenLine.TICKS, length - LAST_WORDS);
		script.add(new SpokenLine(speakers[0].number, phrases.lastWords(), TextFx.RAINBOW, last,
			length + Role.SEEN_AFTER - last, false));
		return script;
	}

	private void say(int line, Role speaker, String text)
	{
		speakers[line] = speaker;
		texts[line] = text;
		quiet.remove(speaker);
	}

	/** One party in three has a talk, after the congratulations. */
	private void talk()
	{
		if (random.nextInt(PARTIES_A_TALK) != 0)
		{
			return;
		}
		// its lines are the theme's own: they stand for the plain one and the cry
		final List<Kind> besides = new ArrayList<>(musts);
		besides.remove(Kind.PLAIN);
		besides.remove(Kind.CRY);
		for (final Talk talk : phrases.talks())
		{
			final int needed = CONGRATULATE + talk.lines.size() + besides.size();
			final List<Role> cast = needed <= starts.length ? cast(talk) : Collections.emptyList();
			if (cast.isEmpty())
			{
				continue;
			}
			for (int i = 0; i < cast.size(); i++)
			{
				say(CONGRATULATE + i, cast.get(i), phrases.read(talk.lines.get(i)));
			}
			musts.retainAll(besides);
			levelTold = talk.namesTheLevel();
			return;
		}
	}

	/** Who says each line of a talk, or nobody when one of them is not here. */
	private List<Role> cast(Talk talk)
	{
		final Role[] cast = new Role[talk.who.size()];
		final List<Role> free = firstWave();
		for (int pass = 0; pass < 2; pass++)
		{
			for (int i = 0; i < cast.length; i++)
			{
				final int npc = talk.who.get(i);
				// those the talk asks for by name first, then anybody
				if (npc == Talk.ANYBODY != (pass == 1))
				{
					continue;
				}
				final List<Role> could = new ArrayList<>(free);
				could.removeIf(role -> npc != Talk.ANYBODY && role.guest.npc() != npc);
				if (could.isEmpty())
				{
					return Collections.emptyList();
				}
				cast[i] = speaker(could, starts[CONGRATULATE + i], random);
				free.remove(cast[i]);
			}
		}
		return List.of(cast);
	}

	/** The next to come after the first: the player's name, a "Gzzz" and the level once more, in any order. */
	private void congratulate()
	{
		final List<Kind> kinds = new ArrayList<>(Arrays.asList(phrases.named() ? Kind.NAME : Kind.GZ, Kind.GZ, Kind.PLAIN));
		final List<Kind> now = kinds.subList(0, Math.max(0, Math.min(CONGRATULATE, starts.length) - 1));
		Collections.shuffle(now, random);
		for (int i = 0; i < now.size(); i++)
		{
			final Role speaker = quiet.get(0);
			say(1 + i, speaker, now.get(i) == Kind.NAME ? phrases.congrats() : now.get(i) == Kind.GZ ? phrases.gz()
				: phrases.toast(speaker));
		}
	}

	/** Those of a bigger party who name the level and the skill once more, spread over it. */
	private void toasts(int guests)
	{
		final int lines = starts.length;
		final int count = Math.min(lines, (guests + GUESTS_A_TOAST - 1) / GUESTS_A_TOAST);
		for (int i = levelTold ? 3 : 2; i < count; i++)
		{
			final int from = i * lines / count;
			final int to = (i + 1) * lines / count;
			final List<Integer> free = free(from, from + Math.min(TOAST_BY, to - from));
			final int line = free.get(random.nextInt(free.size()));
			// the first wave has said it: these are for the second one
			final List<Role> later = new ArrayList<>(quiet);
			later.removeIf(Role::firstWave);
			final Role speaker = speaker(later.isEmpty() ? quiet : later, starts[line], random);
			say(line, speaker, phrases.toast(speaker));
		}
	}

	/** Everybody else, in random order: at least one of every kind, then by weight. */
	private void others()
	{
		final List<Integer> free = free(0, starts.length);
		final List<Kind> kinds = Kind.mix(free.size(), musts, phrases.named(), random);
		Collections.shuffle(kinds, random);
		final Kind[] kindOf = new Kind[starts.length];
		for (int i = 0; i < kinds.size(); i++)
		{
			kindOf[free.get(i)] = kinds.get(i);
		}
		free.sort(Comparator.comparingInt(line -> FIRST_PICK.indexOf(kindOf[line])));
		for (final int line : free)
		{
			final Kind kind = kindOf[line];
			final Role speaker = speaker(kind == Kind.SKILL || kind == Kind.NAME ? firstWave()
				: kind == Kind.PLAIN ? phrases.freshest(quiet) : quiet, starts[line], random);
			switch (kind)
			{
				case SKILL:
					say(line, speaker, phrases.joke());
					break;
				case NAME:
					say(line, speaker, phrases.call(speaker, false));
					break;
				case GZ:
					say(line, speaker, phrases.gz());
					break;
				case CRY:
					say(line, speaker, phrases.cry(speaker));
					break;
				default:
					say(line, speaker, phrases.plain(speaker));
					break;
			}
		}
		inTime(free);
	}

	/** A guest of the second wave swaps with somebody who is here already and would speak later. */
	private void inTime(List<Integer> lines)
	{
		Collections.sort(lines);
		for (int i = 0; i < lines.size(); i++)
		{
			final int early = lines.get(i);
			if (speakers[early].firstWave() || speakers[early].arrives + Role.SEEN_AFTER <= starts[early])
			{
				continue;
			}
			for (int k = lines.size() - 1; k > i; k--)
			{
				final int late = lines.get(k);
				if (speakers[late].firstWave())
				{
					final Role speaker = speakers[late];
					final String text = texts[late];
					say(late, speakers[early], texts[early]);
					say(early, speaker, text);
					break;
				}
			}
		}
	}

	/** The lines from {@code from} up to {@code to} that nobody says yet. */
	private List<Integer> free(int from, int to)
	{
		final List<Integer> free = new ArrayList<>();
		for (int i = from; i < to; i++)
		{
			if (texts[i] == null)
			{
				free.add(i);
			}
		}
		return free;
	}

	/** Who of the first wave has said nothing yet, or everybody who has not when the first wave is done. */
	private List<Role> firstWave()
	{
		final List<Role> first = new ArrayList<>(quiet);
		first.removeIf(role -> !role.firstWave());
		return first.isEmpty() ? new ArrayList<>(quiet) : first;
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

	/** The effect of a party's line number {@code number}; the goblins' two colours are always their own. */
	private static TextFx fx(String text, int number)
	{
		if (text.matches("RE+D!"))
		{
			return TextFx.FLASH1;
		}
		if (text.matches("GRE+N!"))
		{
			return TextFx.GLOW3;
		}
		return TextFx.ofLine(number);
	}
}
