package com.levelupparty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A few lines that belong together: one guest says something, another answers. */
final class Talk
{
	/** Any guest who has no line of its own in the talk. */
	static final int ANYBODY = -1;

	/** Which NPC says each line. */
	final List<Integer> who;
	final List<String> lines;

	private Talk(List<Integer> who, List<String> lines)
	{
		this.who = Collections.unmodifiableList(who);
		this.lines = Collections.unmodifiableList(lines);
	}

	static Talk of(int npc, String line)
	{
		return new Talk(Collections.singletonList(npc), Collections.singletonList(line));
	}

	/** The same talk with one more line. */
	Talk then(int npc, String line)
	{
		final List<Integer> speakers = new ArrayList<>(who);
		final List<String> all = new ArrayList<>(lines);
		speakers.add(npc);
		all.add(line);
		return new Talk(speakers, all);
	}

	/** Whether somebody in it says what was gained. */
	boolean namesTheLevel()
	{
		return lines.stream().anyMatch(line -> line.contains("{skill}") || line.contains("{SKILL}"));
	}
}
