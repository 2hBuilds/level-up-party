package com.levelupparty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.runelite.api.gameval.AnimationID;

/**
 * The Human Party's dances. RuneLite stores the NAMES, so they are frozen at the first release; the words the player
 * reads may change.
 */
public enum Dance
{
	HEADBANG("Headbang", 0, AnimationID.EMOTE_DANCE_HEADBANG),
	TWIRL("Twirl", 5, AnimationID.EMOTE_DANCE_SPIN),
	/** Jump for Joy: a jump with the feet clapped together. */
	HEEL_CLICK("Heel click", 0, AnimationID.EMOTE_JUMP_WITH_JOY)
	{
		@Override
		int offset(int number)
		{
			return number % 2 == 0 ? 0 : 22;
		}
	},
	JIG("Jig", 0, AnimationID.EMOTE_DANCE_SCOTTISH),
	EVERYONE_DIFFERENT("Everyone different", 17, AnimationID.EMOTE_DANCE_SCOTTISH, AnimationID.EMOTE_DANCE_SPIN,
		AnimationID.EMOTE_DANCE_HEADBANG, AnimationID.EMOTE_JUMP_WITH_JOY, AnimationID.EMOTE_DANCE,
		AnimationID.EMOTE_AIR_GUITAR, AnimationID.EMOTE_CHEER, AnimationID.EMOTE_PARTY_LOOP, AnimationID.EMOTE_CLAP,
		AnimationID.ZOMBIE_DANCE)
	{
		@Override
		Move move(int number)
		{
			return Move.of(animations[number % animations.length]);
		}
	},
	/** Everybody switches on the same tick: one jig, three twirls, three heel clicks. */
	FLASH_MOB("Flash mob", 0, AnimationID.EMOTE_DANCE_SCOTTISH,
		AnimationID.EMOTE_DANCE_SPIN, AnimationID.EMOTE_DANCE_SPIN, AnimationID.EMOTE_DANCE_SPIN,
		AnimationID.EMOTE_JUMP_WITH_JOY, AnimationID.EMOTE_JUMP_WITH_JOY, AnimationID.EMOTE_JUMP_WITH_JOY),
	/** One of the six above; it has no move of its own. */
	SURPRISE_ME("Surprise me", 0);

	final int[] animations;
	private final String words;
	private final int ticksApart;

	Dance(String words, int ticksApart, int... animations)
	{
		this.words = words;
		this.ticksApart = ticksApart;
		this.animations = animations;
	}

	/** What guest {@code number} (0, 1, 2 ...) does. */
	Move move(int number)
	{
		return Move.of(animations);
	}

	/** How many ticks into its move guest {@code number} starts. */
	int offset(int number)
	{
		return number * ticksApart;
	}

	/** The dance asked for, or for Surprise me one of the six that was not the last one. */
	static Dance pick(Dance wanted, @Nullable Dance last, Random random)
	{
		if (wanted != SURPRISE_ME)
		{
			return wanted;
		}
		final List<Dance> others = new ArrayList<>(Arrays.asList(values()));
		others.remove(SURPRISE_ME);
		others.remove(last);
		return others.get(random.nextInt(others.size()));
	}

	@Override
	public String toString()
	{
		return words;
	}
}
