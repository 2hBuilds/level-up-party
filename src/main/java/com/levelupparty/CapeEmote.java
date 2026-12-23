package com.levelupparty;

import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;
import net.runelite.api.gameval.AnimationID;

/**
 * The 24 skill cape emotes. Each is an animation for a human and an effect, the dock, the anvil or the cocoon, that is
 * a second object on the same tile, facing the same way and started on the same tick. The effects' models have no
 * names in RuneLite; their numbers and their extra light were read from the game's cache (1.13.10, 2026-12-21).
 */
enum CapeEmote
{
	ATTACK(Skill.ATTACK, AnimationID.SKILL_CAPE_ATTACK, 19071, AnimationID.SKILL_CAPE_ATTACK_SPOTANIM, 60),
	DEFENCE(Skill.DEFENCE, AnimationID.SKILL_CAPE_DEFEND, 19075, AnimationID.SKILLCAPE_DEFEND_SPOTANIM, 30),
	STRENGTH(Skill.STRENGTH, AnimationID.SKILLCAPES_HUMAN_STRENGTH, 19090, AnimationID.SKILLCAPES_SPOT_STRENGTH, 0),
	HITPOINTS(Skill.HITPOINTS, AnimationID.SKILLCAPES_HUMAN_HITPOINTS, 19081, AnimationID.SKILLCAPES_SPOT_HITPOINTS, 0),
	RANGED(Skill.RANGED, AnimationID.SKILLCAPES_HUMAN_RANGE, 19087, AnimationID.SKILLCAPES_SPOT_RANGE, 60),
	PRAYER(Skill.PRAYER, AnimationID.SKILLCAPES_HUMAN_PRAYER, 19085, AnimationID.SKILLCAPES_SPOT_PRAYER, 60),
	MAGIC(Skill.MAGIC, AnimationID.SKILLCAPES_PLAYER_MAGIC, 19083, AnimationID.SKILLCAPES_MAGIC_SPOTANIM, 0),
	COOKING(Skill.COOKING, AnimationID.SKILLCAPES_COOKING_PLAYER_ANIM, 19073,
		AnimationID.SKILLCAPES_COOKING_SPOTANIM, 0),
	WOODCUTTING(Skill.WOODCUTTING, AnimationID.SKILLCAPES_WOODCUTTING_PLAYER_ANIM, 19092,
		AnimationID.SKILLCAPES_WOODCUTTING_SPOTANIM, 0),
	FLETCHING(Skill.FLETCHING, AnimationID.SKILLCAPES_PLAYER_FLETCHING_BOW, 19079,
		AnimationID.SKILLCAPES_FLETCHING_BOW_SPOTANIM, 0),
	FISHING(Skill.FISHING, AnimationID.SKILLCAPES_FISHING_PLAYER_ANIM, 19078,
		AnimationID.SKILLCAPES_FISHING_SPOTANIM, 0),
	FIREMAKING(Skill.FIREMAKING, AnimationID.SKILLCAPES_HUMAN_FIREMAKING, 19077,
		AnimationID.SKILLCAPES_SPOT_FIREMAKING, 60),
	CRAFTING(Skill.CRAFTING, AnimationID.SKILLCAPES_CRAFTING_PLAYER_ANIM, 19074,
		AnimationID.SKILLCAPES_CRAFTING_SPOTANIM, 0),
	SMITHING(Skill.SMITHING, AnimationID.SKILLCAPES_PLAYER_SMITHING, 19089,
		AnimationID.SKILLCAPES_SMITHING_SPOTANIM, 0),
	MINING(Skill.MINING, AnimationID.SKILLCAPES_PLAYER_MINING, 19084, AnimationID.SKILLCAPES_MINING_SPOTANIM, 0),
	HERBLORE(Skill.HERBLORE, AnimationID.SKILLCAPES_HUMAN_HERBLORE, 19080, AnimationID.SKILLCAPES_SPOT_HERBLORE, 40),
	AGILITY(Skill.AGILITY, AnimationID.SKILLCAPES_HUMAN_AGILITY, 19070, AnimationID.SKILLCAPES_SPOT_AGILITY, 0),
	THIEVING(Skill.THIEVING, AnimationID.SKILL_CAPE_THIEVING, 19091, AnimationID.SKILL_CAPE_THIEVING_SPOTANIM, 0),
	SLAYER(Skill.SLAYER, AnimationID.SKILL_CAPE_SLAYER, 19088, AnimationID.SKILL_CAPE_SLAYER_SPOTANIM, 30),
	FARMING(Skill.FARMING, AnimationID.SKILLCAPE_FARMING, 19076, AnimationID.SKILLCAPE_FARMING_SPOTANIM, 30),
	RUNECRAFT(Skill.RUNECRAFT, AnimationID.SKILLCAPES_PLAYER_RUNECRAFTING, 19069,
		AnimationID.SKILLCAPES_RUNECRAFTING_SPOTANIM, 40),
	HUNTER(Skill.HUNTER, AnimationID.SKILLCAPES_HUMAN_HUNTING, 19978, AnimationID.SKILLCAPES_SPOT_HUNTING, 0),
	CONSTRUCTION(Skill.CONSTRUCTION, AnimationID.SKILLCAPES_CONSTRUCTION_PLAYER_ANIM, 19072,
		AnimationID.SKILLCAPES_CONSTRUCTION_SPOTANIM, 0),
	SAILING(Skill.SAILING, AnimationID.HUMAN_SKILLCAPE_SAILING, 59819, AnimationID.VFX_SAILING_SKILLCAPE, 0);

	private static final Map<Skill, CapeEmote> BY_SKILL = new EnumMap<>(Skill.class);

	static
	{
		for (final CapeEmote cape : values())
		{
			BY_SKILL.put(cape.skill, cape);
		}
	}

	private final Skill skill;
	private final int emote;
	private final int effectModel;
	private final int effectAnimation;
	private final int effectAmbient;

	CapeEmote(Skill skill, int emote, int effectModel, int effectAnimation, int effectAmbient)
	{
		this.skill = skill;
		this.emote = emote;
		this.effectModel = effectModel;
		this.effectAnimation = effectAnimation;
		this.effectAmbient = effectAmbient;
	}

	static CapeEmote of(Skill skill)
	{
		return BY_SKILL.get(skill);
	}

	/** What the guest does. */
	int emote()
	{
		return emote;
	}

	int effectModel()
	{
		return effectModel;
	}

	int effectAnimation()
	{
		return effectAnimation;
	}

	/** The extra light the game gives the effect. */
	int effectAmbient()
	{
		return effectAmbient;
	}
}
