package com.levelupparty;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What was said at this party and at the last three, so that nobody says it again while there is something else. */
final class Heard
{
	private static final int PARTIES = 3;

	/** This party's lines first, then the last party's, and so on. */
	private final Deque<Set<String>> parties = new ArrayDeque<>();

	void newParty()
	{
		parties.addFirst(new HashSet<>());
		if (parties.size() > PARTIES + 1)
		{
			parties.removeLast();
		}
	}

	void say(String line)
	{
		parties.getFirst().add(line);
	}

	/** How many parties ago this was said last: 0 is this one, and more than three is long enough. */
	int age(String line)
	{
		int age = 0;
		for (final Set<String> party : parties)
		{
			if (party.contains(line))
			{
				return age;
			}
			age++;
		}
		return PARTIES + 1;
	}

	/** Those of these lines that were said the longest ago. */
	List<String> oldest(Collection<String> lines)
	{
		final int oldest = age(lines);
		final List<String> found = new ArrayList<>(lines);
		found.removeIf(line -> age(line) < oldest);
		return found;
	}

	/** The age of the line said the longest ago, or -1 when there is none. */
	int age(Collection<String> lines)
	{
		return lines.stream().mapToInt(this::age).max().orElse(-1);
	}
}
