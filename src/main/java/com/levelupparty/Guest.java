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
	private final boolean first;
	private final int size;
	private final int ambient;
	private final int contrast;

	private Guest(int npc, String name, int stand, @Nullable Move move, List<String> lines, boolean first, int size,
		int ambient, int contrast)
	{
		this.npc = npc;
		this.name = name;
		this.stand = stand;
		this.move = move;
		this.lines = lines;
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
		return new Guest(npc, name, stand, move, Collections.unmodifiableList(Arrays.asList(lines.clone())), false, 100,
			0, 0);
	}

	/** The same guest, one that always comes when there is room. */
	Guest comesFirst()
	{
		return new Guest(npc, name, stand, move, lines, true, size, ambient, contrast);
	}

	/** The same guest at another size, in per cent of the NPC's own. */
	Guest sized(int percent)
	{
		return new Guest(npc, name, stand, move, lines, first, percent, ambient, contrast);
	}

	/** The same guest with the extra light the game gives this NPC, which the client does not tell us either. */
	Guest lit(int moreAmbient, int moreContrast)
	{
		return new Guest(npc, name, stand, move, lines, first, size, moreAmbient, moreContrast);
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
