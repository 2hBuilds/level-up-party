package com.levelupparty;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;

/** One guest of a theme: which NPC it is, what it does and what only it says. Data; {@link Theme} holds them all. */
final class Guest
{
	private final int npc;
	private final String name;
	private final int stand;
	@Nullable
	private final Move move;
	private final List<String> lines;
	private final List<String> cries;
	private final List<String> calls;
	private final boolean first;
	private final int size;
	private final int ambient;
	private final int contrast;

	private Guest(int npc, String name, int stand, @Nullable Move move, List<String> lines, List<String> cries,
		List<String> calls, boolean first, int size, int ambient, int contrast)
	{
		this.npc = npc;
		this.name = name;
		this.stand = stand;
		this.move = move;
		this.lines = lines;
		this.cries = cries;
		this.calls = calls;
		this.first = first;
		this.size = size;
		this.ambient = ambient;
		this.contrast = contrast;
	}

	/**
	 * @param stand the NPC's own standing animation, which the client does not tell us
	 * @param move what it does at a party, or null when the chosen dance decides
	 * @param lines what only this guest says; none for one that says the theme's lines
	 */
	static Guest of(int npc, String name, int stand, @Nullable Move move, String... lines)
	{
		return new Guest(npc, name, stand, move, Collections.unmodifiableList(Arrays.asList(lines.clone())),
			Collections.emptyList(), Collections.emptyList(), false, 100, 0, 0);
	}

	/** The same guest with cries of its own, see {@link Cry}; one without says the theme's. */
	Guest cries(String... own)
	{
		return new Guest(npc, name, stand, move, lines, Collections.unmodifiableList(Arrays.asList(own.clone())), calls,
			first, size, ambient, contrast);
	}

	/** The same guest with its own ways to say the player's name; one without uses the theme's. */
	Guest calls(String... own)
	{
		return new Guest(npc, name, stand, move, lines, cries, Collections.unmodifiableList(Arrays.asList(own.clone())),
			first, size, ambient, contrast);
	}

	/** The same guest, one that always comes when there is room. */
	Guest comesFirst()
	{
		return new Guest(npc, name, stand, move, lines, cries, calls, true, size, ambient, contrast);
	}

	/** The same guest at another size, in per cent of the NPC's own. */
	Guest sized(int percent)
	{
		return new Guest(npc, name, stand, move, lines, cries, calls, first, percent, ambient, contrast);
	}

	/** The same guest with the extra light the game gives this NPC, which the client does not tell us either. */
	Guest lit(int moreAmbient, int moreContrast)
	{
		return new Guest(npc, name, stand, move, lines, cries, calls, first, size, moreAmbient, moreContrast);
	}

	int npc()
	{
		return npc;
	}

	int stand()
	{
		return stand;
	}

	@Nullable
	Move move()
	{
		return move;
	}

	List<String> lines()
	{
		return lines;
	}

	List<String> cries()
	{
		return cries;
	}

	List<String> calls()
	{
		return calls;
	}

	boolean isFirst()
	{
		return first;
	}

	int size()
	{
		return size;
	}

	int ambient()
	{
		return ambient;
	}

	int contrast()
	{
		return contrast;
	}

	@Override
	public String toString()
	{
		return name;
	}
}
