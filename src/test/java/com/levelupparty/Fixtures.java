package com.levelupparty;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** What several tests share: an open field and the ids read from the game's cache. */
final class Fixtures
{
	static final int SIZE = 104;
	static final int MIDDLE = 52;

	private Fixtures()
	{
	}

	static int[][] field()
	{
		return new int[SIZE][SIZE];
	}

	static Spots open()
	{
		return Spots.around(field(), MIDDLE, MIDDLE);
	}

	/** What everything really weighs: the last column of {@code ids.csv}, from the game's files. */
	static final Weights WEIGHTS = new Weights()
	{
		private final Map<Integer, String[]> npcs = rows("npc");
		private final Map<Integer, String[]> capes = rows("cape");

		@Override
		public int of(Guest guest)
		{
			return Integer.parseInt(npcs.get(guest.npc())[6]);
		}

		@Override
		public int of(CapeEmote cape)
		{
			return Integer.parseInt(capes.get(cape.emote())[6]);
		}

		private Map<Integer, String[]> rows(String kind)
		{
			try
			{
				return ids(kind);
			}
			catch (IOException e)
			{
				throw new UncheckedIOException(e);
			}
		}
	};

	/**
	 * The rows of one kind in {@code ids.csv}, by id: kind, id, name, skeleton, standing_animation, ticks, triangles.
	 * A cape's are kind, emote, skill, effect_model, effect_animation, ticks, the effect's triangles.
	 */
	static Map<Integer, String[]> ids(String kind) throws IOException
	{
		final Map<Integer, String[]> rows = new HashMap<>();
		try (InputStream in = Objects.requireNonNull(Fixtures.class.getClassLoader().getResourceAsStream("com/levelupparty/ids.csv"));
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = reader.readLine()) != null)
			{
				final String[] row = line.split(",", -1);
				if (row[0].equals(kind))
				{
					rows.put(Integer.parseInt(row[1]), row);
				}
			}
		}
		return rows;
	}
}
