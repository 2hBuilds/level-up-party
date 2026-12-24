package com.levelupparty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;

/**
 * The themes and everybody in them. RuneLite stores the NAMES, so they are frozen at the first release; the words the
 * player reads may change.
 */
public enum Theme
{
	HUMAN_PARTY("Human Party"),
	DRUNKEN_DWARVES("Drunken Dwarves"),
	ANIMAL_FARM("Animal Farm"),
	PENGUIN_BAND("Penguin Band"),
	GRAVEYARD_BASH("Graveyard Bash"),
	GOBLIN_MOB("Goblin Mob"),
	/** One of the six above; it has no cast of its own. */
	SURPRISE_ME("Surprise me");

	/** The eight unarmed humans, who do the cape emotes of a huge party. */
	static final List<Guest> CAPE_DANCERS = guests(
		human(NpcID.MONKADVENTURERPG, "Monk", AnimationID.HUMAN_READY),
		human(NpcID.WIZARD_FRUMSCONE, "Wizard Frumscone", AnimationID.HUMAN_READY),
		human(NpcID.W_ARDOUNGECITIZENLADY1, "Woman", AnimationID.HUMAN_READY),
		human(NpcID.JAIL_THIEF, "Thief", AnimationID.PRISONER_READY_CRYING),
		human(NpcID.MISC_BANKER, "Banker", AnimationID.HUMAN_READY),
		human(NpcID.AVAN_FITZHARMON_MAN, "Man", AnimationID.HUMAN_READY),
		human(NpcID.CHAOSMONK1, "Monk of Zamorak", AnimationID.HUMAN_READY),
		human(NpcID.DSKIN_W_ARDOUNGECITIZEN2, "Woman", AnimationID.HUMAN_READY));

	/** What the cape dancers say. */
	static final List<String> LINES_AT_99 = text("You did it!", "Cape time!", "What a legend!", "Finally!",
		"That'll be 99k for the cape!", "Now do it again!", "Somebody call their mom!",
		"I'm not crying, you're crying!", "Never doubted you!", "Put it on! Put it on!", "What do we do now?",
		"Best day ever!");
	/** At a 99 it is said over and over. */
	static final List<String> LEVEL_AT_99 = text("99 {skill}!", "G<z> 99 {skill}!", "Congrats on 99 {skill}!",
		"Grats on 99 {skill}!", "Congrats on level 99!", "G<z> 99!");

	/** What the cape dancers cry, see {@link Cry}. */
	static final List<String> CRIES_AT_99 = text("LETSG<O>!", "N<O> W<A>Y!", "Y<E>S!", "W<O>W!");

	/** How the cape dancers say the player's name. */
	static final List<String> CALLS_AT_99 = text("All hail {name}!", "{name}, you legend!", "Congrats {name}!");

	private static final List<Guest> HUMANS = humans();

	private static final List<Guest> DWARVES = guests(
		dwarf(NpcID.MACRO_DWARF, "Drunken Dwarf", AnimationID.DWARF_DRUNKREADY, AnimationID.DWARF_DRUNKWAVE,
			"*hic* Gz!", "Another round!").cries("G<z> *hic* <z>!").comesFirst(),
		dwarf(NpcID.DWARF_NORMAL, "Dwarf", AnimationID.DWARF_READY, AnimationID.FORGETTABLE_EVIL_DWARF_LAUGH,
			"Hahaha!").comesFirst(),
		dwarf(NpcID.FAI_BLACK_GUARD_01, "Black Guard", AnimationID.DWARF_READY, AnimationID.DWARF_CLINK_BEERGLASS),
		dwarf(NpcID.DWARF_MOUNTAIN, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE),
		dwarf(NpcID.FAI_FALADOR_DWARF_NORMAL1, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE),
		dwarf(NpcID.FAI_DWARF_WORKER_01, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE),
		dwarf(NpcID.FAI_FALADOR_DWARF_NORMAL2, "Dwarf", AnimationID.DWARF_READY,
			AnimationID.FORGETTABLE_EVIL_DWARF_LAUGH, "Hahaha!"),
		dwarf(NpcID.FAI_DWARF_WORKER_02, "Dwarf", AnimationID.DWARF_READY, AnimationID.DWARF_CLINK_BEERGLASS,
			"Cheers!"),
		dwarf(NpcID.FAI_DWARF_WORKER_PATROL_01, "Engineering assistant", AnimationID.FAI_DWARF_READY_CRATE,
			AnimationID.FORGETTABLE_EVIL_DWARF_LAUGH),
		dwarf(NpcID.MACRO_DWARF, "Drunken Dwarf", AnimationID.DWARF_DRUNKREADY, AnimationID.DWARF_DRUNKREADY,
			"*hic* ...what are we celebrating?").cries("G<z> *hic* <z>!"));

	private static final List<Guest> FARM = guests(
		animal(NpcID.COW, "Cow", AnimationID.COW_JUST_READY_UPDATE, Move.Extra.HOP,
			"Moo!", "Moo-ve over, {level} {skill}!").cries("M<o>!").calls("Moo-velous, {name}!").comesFirst(),
		Guest.of(NpcID.FARMER1, "Farmer", AnimationID.HUMAN_READY, Move.of(AnimationID.EMOTE_DANCE_SCOTTISH),
			"Gz on {level} {skill}!", "Good harvest!").cries("Y<e>haw!").calls("Proud of you, {name}!").comesFirst(),
		animal(NpcID.CHICKEN, "Chicken", AnimationID.LORE_CHICKEN_READY, Move.Extra.HOP_AND_SPIN,
			"Bawk!", "Egg-cellent!").cries("B<a>wk!").calls("Cluck yeah, {name}!").comesFirst(),
		animal(NpcID.ROOSTER, "Rooster", AnimationID.LORE_CHICKEN_READY, Move.Extra.HOP_AND_SPIN,
			"Cock-a-doodle-gz!").cries("Cock-a-doodle-g<z>!").calls("Wakey wakey, {name}!"),
		animal(NpcID.SHEEPSHEERED, "Sheep", AnimationID.GOAT_UPDATE_READY, Move.Extra.HOP, "Baaa-rilliant!")
			.cries("B<a>!").calls("Ewe did it, {name}!"),
		animal(NpcID.PIG_1, "Pig", AnimationID.FARMING_PIG_READY, Move.Extra.HOP, "Oink! Gz!")
			.cries("Sn<o>rt!").calls("Oink oink, {name}!").lit(15, 0),
		animal(NpcID.COW2_CALF, "Cow calf", AnimationID.COW_JUST_READY_UPDATE, Move.Extra.HOP, "Moo?")
			.cries("M<o>?").calls("Moo, {name}?"),
		animal(NpcID.KW_DUCK_GUY, "Duck", AnimationID.DUCK_REWORK_LAND_READY_EXTRA, Move.Extra.HOP, "Quack!")
			.cries("Qu<a>ck!").calls("Quacking job, {name}!"));

	private static final List<Guest> PENGUINS = guests(
		still(NpcID.PENG_PING_INSTRUMENT2, "Ping", AnimationID.PENG_COWBELL_READY, "Gz gz gz!").cries("P<i>ng!").comesFirst(),
		still(NpcID.PENG_PONG_INSTRUMENT2, "Pong", AnimationID.PENG_BONGO_READY, "This one's for you!")
			.cries("P<o>ng!").comesFirst(),
		penguin(AnimationID.PENG_EMOTE_SPIN),
		penguin(AnimationID.PENG_EMOTE_CHEER),
		penguin(AnimationID.PENG_EMOTE_CLAP),
		penguin(AnimationID.PENG_GENTOO_STARJUMP),
		Guest.of(NpcID.PENG_KGP_CUTSCENE, "KGP Guard", AnimationID.PENG_GENTOO_READY,
			Move.of(AnimationID.PENG_EMOTE_FLAP), "This party is top secret.").cries("Sh<h>!"),
		Guest.of(NpcID.PENG_NOODLE, "Noodle", AnimationID.PENG_GENTOO_READY, Move.of(AnimationID.PENG_EMOTE_CHEER),
			"Grats!"));

	private static final List<Guest> UNDEAD = guests(
		zombie(NpcID.BREAK_ZOMB_NECK, "Zombie", "Braaains... and gz", "Graaats").cries("Br<a>ins!", "Gr<a>ts!").comesFirst(),
		zombie(NpcID.COUNT_DRAYNOR, "Count Draynor", "I vant to say... gz!").cries("Bl<e>h!").comesFirst(),
		zombie(NpcID.SKULL_SKELETON, "Skeleton", "Dead good!", "{level} {skill}? I'm rattled!").lit(5, 0),
		zombie(NpcID.BREAK_ZOMB_WAIST, "Zombie", "Graaats").cries("Br<a>ins!", "Gr<a>ts!"),
		zombie(NpcID.SOS_DEATH_ANKOU, "Ankou", "Gz from beyond!"),
		animal(NpcID.GHOST, "Ghost", AnimationID.GHOST_UPDATE_TENDRILL_READY, Move.Extra.BOB, "Boo!")
			.cries("W<o>!").lit(20, 20),
		animal(NpcID.DESERTTREASURE_MUMMY_1, "Mummy", AnimationID.MUMMY_UPDATE_CIVILLIAN_READY, Move.Extra.HOP,
			"That's a wrap!").cries("M<m>ph!"));

	private static final List<Guest> GOBLINS = guests(
		goblin(NpcID.GENERAL_BENTNOZE_RED, "General Bentnoze",
			AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_GENERALS_READY, "RED!", "Red party best party!").cries("R<E>D!")
			.lit(15, 0).comesFirst(),
		goblin(NpcID.GENERAL_WARTFACE_GREEN, "General Wartface",
			AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_GENERALS_READY, "GREEN!", "Green party best party!").cries("GR<E>N!")
			.lit(15, 0).comesFirst(),
		goblin(NpcID.GOBLIN_RED_SOLDIER_2, "Goblin", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY,
			"Gz gz gz!", "{level} {skill}? Big number!").lit(15, 0),
		goblin(NpcID.GOBLIN_RED_SOLDIER_3, "Goblin", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY_SPEAR,
			"Gz gz gz!", "{level} {skill}? Big number!").lit(15, 0),
		goblin(NpcID.CATWALK_GOBLIN_BROWN, "Grubfoot", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY,
			"Grubfoot happy!").lit(15, 0),
		goblin(NpcID.GOBLIN_COOK, "Goblin Cook", AnimationID.SLICE_SURFACE_GOBLIN_SQUAT_READY, "Cake ready!").cries("C<a>ke!"));

	private static final Guest VELDABAN = dwarf(NpcID.DWARF_CITY_BLACK_GUARD_LEADER_CUTSCENE, "Commander Veldaban",
		AnimationID.DWARF_READY, AnimationID.DWARF_DRUNKWAVE, "The Black Guard salutes you!").cries("SAL<U>TE!!").sized(150);
	private static final Guest BRUTUS = animal(NpcID.COWBOSS, "Brutus", AnimationID.COW_BOSS_IDLE, Move.Extra.BOB,
		"MOOOO!").cries("M<O>!!");
	private static final Guest PAX = Guest.of(NpcID.PENG_PESCALING_CUTSCENE, "Pescaling Pax",
		AnimationID.PENG_GENTOO_READY, Move.of(AnimationID.PENG_EMOTE_CHEER), "Splendid work, comrade!")
		.cries("SPLEND<I>D!!").sized(200);
	private static final Guest DEATH = still(NpcID.DEATH_OFFICE_DEATH, "Death", AnimationID.GRIM_REAPER_READY,
		"NOT YET.").cries("NOT YET.");
	private static final Guest GRAARDOR = animal(NpcID.GODWARS_BANDOS_AVATAR, "General Graardor",
		AnimationID.GODWARS_BANDOS_READY, Move.Extra.BOB, "WELL FOUGHT!").cries("WELL F<O>UGHT!!");

	private static final List<String> HUMAN_LINES = text("Grats!", "Gz on {level} {skill}!", "{level} {skill}, nice!",
		"Woohoo!", "Party time!", "Big gz!", "{next} next!");
	private static final List<String> DWARF_LINES = text("Cheers!", "Drinks are on you!",
		"{level} {skill}? I'll drink to that!", "To the hero of the hour!");

	private static final List<String> GREETINGS = text("Grats on {level} {skill}!", "Gz on {level} {skill}!",
		"G<z>, {level} {skill}!");
	/** What every party ends with. */
	static final String LAST_WORDS = "Congrats on {level} {skill}!";
	private static final List<String> HUMAN_TOASTS = text("Gz on {level} {skill}!", "{level} {skill}, nice!",
		"Grats on {level} {skill}!", "{level} {skill}! Let's go!");
	private static final List<String> DWARF_TOASTS = text("{level} {skill}? I'll drink to that!",
		"A toast to {level} {skill}!");
	private static final List<String> FARM_TOASTS = text("{level} {skill}! Holy cow!", "Gz on {level} {skill}!");
	private static final List<String> PENGUIN_TOASTS = text("Cool, {level} {skill}!", "{level} {skill}? Ice one!");
	private static final List<String> UNDEAD_TOASTS = text("{level} {skill}? Dead good!",
		"{level} {skill}? To die for!");
	private static final List<String> GOBLIN_TOASTS = text("{level} {skill}? Big number!",
		"{level} {skill}! Goblins happy!");

	private static final List<String> HUMAN_CRIES = text("Letsg<o>!", "W<o>h<o>!", "Y<e>s!", "W<o>w!");
	private static final List<String> DWARF_CRIES = text("Ch<e>rs!", "Ha<ha>!", "Dr<i>nks!");
	private static final List<String> PENGUIN_CRIES = text("N<o>t!", "N<o>t n<o>t!");
	private static final List<String> UNDEAD_CRIES = text("Sp<o>ky!");
	private static final List<String> GOBLIN_CRIES = text("G<Z> G<Z> G<Z>!", "Y<a>y!");

	private static final List<String> HUMAN_CALLS = text("Congrats {name}!", "Nice one, {name}!", "That's our {name}!",
		"Go {name}!");
	private static final List<String> DWARF_CALLS = text("A round for {name}!", "To {name}!", "{name} drinks free!");
	private static final List<String> PENGUIN_CALLS = text("Ice one, {name}!", "Cool, {name}!", "Bravo, comrade {name}!");
	private static final List<String> UNDEAD_CALLS = text("{name} lives!", "Graaats, {name}!", "Dead proud of {name}!");
	private static final List<String> GOBLIN_CALLS = text("{name} strong!", "Goblins like {name}!",
		"{name} smart like goblin!");

	private static final List<Talk> HUMAN_TALKS = talks(
		Talk.of(Talk.ANYBODY, "What did they get?").then(Talk.ANYBODY, "{level} {skill}!")
			.then(Talk.ANYBODY, "Ohhh, g<z>!"),
		Talk.of(Talk.ANYBODY, "Who invited us?").then(Talk.ANYBODY, "{level} {skill} did!"));
	private static final List<Talk> DWARF_TALKS = talks(
		Talk.of(NpcID.MACRO_DWARF, "*hic* ...what are we celebrating?").then(Talk.ANYBODY, "{level} {skill}!")
			.then(Talk.ANYBODY, "I'll drink to that!"),
		Talk.of(Talk.ANYBODY, "Who's buying?").then(Talk.ANYBODY, "Not me!"));
	private static final List<Talk> FARM_TALKS = talks(
		Talk.of(NpcID.COW, "Moo!").then(NpcID.FARMER1, "She says gz."),
		Talk.of(NpcID.ROOSTER, "Is it morning?").then(NpcID.CHICKEN, "No, it's {level} {skill}!"));
	private static final List<Talk> PENGUIN_TALKS = talks(
		Talk.of(NpcID.PENG_KGP_CUTSCENE, "This party is top secret.").then(NpcID.PENG_GENERIC_SURFACE, "N<O>T!"),
		Talk.of(NpcID.PENG_PING_INSTRUMENT2, "Ready, Pong?")
			.then(NpcID.PENG_PONG_INSTRUMENT2, "This one's for {level} {skill}!"));
	private static final List<Talk> UNDEAD_TALKS = talks(
		Talk.of(NpcID.BREAK_ZOMB_NECK, "Braaains...").then(NpcID.SKULL_SKELETON, "Don't look at me."),
		Talk.of(Talk.ANYBODY, "Who woke us up?").then(Talk.ANYBODY, "{level} {skill} did!"));
	private static final List<Talk> GOBLIN_TALKS = talks(
		Talk.of(NpcID.GENERAL_BENTNOZE_RED, "RED!").then(NpcID.GENERAL_WARTFACE_GREEN, "GREEN!")
			.then(NpcID.CATWALK_GOBLIN_BROWN, "Grubfoot here for cake."),
		Talk.of(Talk.ANYBODY, "How big is {level}?").then(Talk.ANYBODY, "Bigger than goblin can count!"));

	private final String words;

	Theme(String words)
	{
		this.words = words;
	}

	/** Who can come, in the table's order; the special guest is not among them. */
	List<Guest> cast()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMANS;
			case DRUNKEN_DWARVES:
				return DWARVES;
			case ANIMAL_FARM:
				return FARM;
			case PENGUIN_BAND:
				return PENGUINS;
			case GRAVEYARD_BASH:
				return UNDEAD;
			case GOBLIN_MOB:
				return GOBLINS;
			default:
				return Collections.emptyList();
		}
	}

	/** The lines anybody in the theme may say; none for a theme whose guests each have their own. */
	List<String> lines()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMAN_LINES;
			case DRUNKEN_DWARVES:
				return DWARF_LINES;
			default:
				return Collections.emptyList();
		}
	}

	/**
	 * The lines that name the level and the skill. At every party somebody says one, whoever it is; none for Surprise me,
	 * which throws no party of its own.
	 */
	List<String> toasts()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMAN_TOASTS;
			case DRUNKEN_DWARVES:
				return DWARF_TOASTS;
			case ANIMAL_FARM:
				return FARM_TOASTS;
			case PENGUIN_BAND:
				return PENGUIN_TOASTS;
			case GRAVEYARD_BASH:
				return UNDEAD_TOASTS;
			case GOBLIN_MOB:
				return GOBLIN_TOASTS;
			default:
				return Collections.emptyList();
		}
	}

	/** What the first guest may say as soon as it is there: everybody has to see at once what the party is for. */
	List<String> greetings()
	{
		final List<String> greetings = new ArrayList<>(GREETINGS);
		for (final String toast : toasts())
		{
			if (!toast.startsWith("G"))
			{
				greetings.add("Gz! " + toast);
			}
		}
		return greetings;
	}

	/** What anybody in the theme may cry, see {@link Cry}; a guest with cries of its own says only those. */
	List<String> cries()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMAN_CRIES;
			case DRUNKEN_DWARVES:
				return DWARF_CRIES;
			case PENGUIN_BAND:
				return PENGUIN_CRIES;
			case GRAVEYARD_BASH:
				return UNDEAD_CRIES;
			case GOBLIN_MOB:
				return GOBLIN_CRIES;
			default:
				// on the farm everybody has its own
				return Collections.emptyList();
		}
	}

	/** How anybody in the theme says the player's name; a guest with its own ways uses only those. */
	List<String> calls()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMAN_CALLS;
			case DRUNKEN_DWARVES:
				return DWARF_CALLS;
			case PENGUIN_BAND:
				return PENGUIN_CALLS;
			case GRAVEYARD_BASH:
				return UNDEAD_CALLS;
			case GOBLIN_MOB:
				return GOBLIN_CALLS;
			default:
				// on the farm everybody has its own
				return Collections.emptyList();
		}
	}

	/** What the theme's guests may say to each other. */
	List<Talk> talks()
	{
		switch (this)
		{
			case HUMAN_PARTY:
				return HUMAN_TALKS;
			case DRUNKEN_DWARVES:
				return DWARF_TALKS;
			case ANIMAL_FARM:
				return FARM_TALKS;
			case PENGUIN_BAND:
				return PENGUIN_TALKS;
			case GRAVEYARD_BASH:
				return UNDEAD_TALKS;
			case GOBLIN_MOB:
				return GOBLIN_TALKS;
			default:
				return Collections.emptyList();
		}
	}

	/** The guest who comes only to a huge party, or null. */
	@Nullable
	Guest special()
	{
		switch (this)
		{
			case DRUNKEN_DWARVES:
				return VELDABAN;
			case ANIMAL_FARM:
				return BRUTUS;
			case PENGUIN_BAND:
				return PAX;
			case GRAVEYARD_BASH:
				return DEATH;
			case GOBLIN_MOB:
				return GRAARDOR;
			default:
				return null;
		}
	}

	/** The theme asked for, or for Surprise me one of the six that was not the last one. */
	static Theme pick(Theme wanted, @Nullable Theme last, Random random)
	{
		if (wanted != SURPRISE_ME)
		{
			return wanted;
		}
		final List<Theme> others = new ArrayList<>(Arrays.asList(values()));
		others.remove(SURPRISE_ME);
		others.remove(last);
		return others.get(random.nextInt(others.size()));
	}

	@Override
	public String toString()
	{
		return words;
	}

	private static List<Guest> humans()
	{
		final List<Guest> all = new ArrayList<>(CAPE_DANCERS);
		all.add(human(NpcID.HOS_TOWN_GUARD_01, "Guard", AnimationID.HUMAN_READY));
		all.add(human(NpcID.KNIGHT_OF_ARDOUGNE, "Knight of Ardougne", AnimationID.HUMAN_READY));
		all.add(human(NpcID.ARDOUGNE_PALADIN2, "Paladin", AnimationID.HUMAN_READY));
		all.add(human(NpcID.FAI_BARBARIAN_1, "Barbarian", AnimationID.BARROW_DHAROK_READY));
		all.add(human(NpcID.FARMER1, "Farmer", AnimationID.HUMAN_READY));
		all.add(human(NpcID.HERO, "Hero", AnimationID.HUMAN_READY));
		all.add(human(NpcID.BLACK_KNIGHT, "Black Knight", AnimationID.HUMAN_READY));
		all.add(human(NpcID.WIZARDADVENTUTERPG, "Wizard", AnimationID.HUMAN_STAFFREADY));
		return Collections.unmodifiableList(all);
	}

	private static List<Guest> guests(Guest... guests)
	{
		return Collections.unmodifiableList(Arrays.asList(guests));
	}

	private static List<Talk> talks(Talk... talks)
	{
		return Collections.unmodifiableList(Arrays.asList(talks));
	}

	private static List<String> text(String... lines)
	{
		return Collections.unmodifiableList(Arrays.asList(lines));
	}

	/** A human of the Human Party: the dance decides what it does. */
	private static Guest human(int npc, String name, int stand)
	{
		return Guest.of(npc, name, stand, null);
	}

	private static Guest dwarf(int npc, String name, int stand, int move, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(move), lines);
	}

	/** A guest with no dance of its own: it stands, and the code moves it. */
	private static Guest animal(int npc, String name, int stand, Move.Extra extra, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(stand).with(extra), lines);
	}

	/** A guest whose standing animation is all it does. */
	private static Guest still(int npc, String name, int stand, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(stand), lines);
	}

	private static Guest penguin(int move)
	{
		return Guest.of(NpcID.PENG_GENERIC_SURFACE, "Penguin", AnimationID.PENG_GENTOO_READY, Move.of(move),
			"Noot!", "Ice one!", "Cool, {level} {skill}!");
	}

	private static Guest zombie(int npc, String name, String... lines)
	{
		return Guest.of(npc, name, AnimationID.HUMAN_READY, Move.of(AnimationID.ZOMBIE_DANCE), lines);
	}

	private static Guest goblin(int npc, String name, int stand, String... lines)
	{
		return Guest.of(npc, name, stand, Move.of(AnimationID.SURFACE_GOBLIN_UPDATE_DANCE), lines);
	}
}
