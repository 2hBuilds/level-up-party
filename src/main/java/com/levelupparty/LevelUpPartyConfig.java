package com.levelupparty;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * The plugin's settings. Flat on purpose: every item is declared here and this interface extends {@link Config}
 * alone, because RuneLite stores defaults only for the methods declared on the interface it is given. The group and
 * the keys are frozen at first release; renaming one silently discards every player's setting.
 */
@ConfigGroup(LevelUpPartyConfig.GROUP)
public interface LevelUpPartyConfig extends Config
{
	String GROUP = "level-up-party";
	/** The keys, frozen at the first release. */
	String THEME = "theme";
	String DANCE = "dance";
	String WHEN = "when";
	String LEVELS = "levels";
	String GUESTS = "guests";
	String SECONDS = "seconds";
	String HUGE_AT_99 = "hugeAt99";
	String DURING_FIGHTS = "duringFights";
	String IN_RAIDS = "inRaids";
	String IN_PVP = "inPvp";
	String SPEECH = "speech";
	String TEXT_EFFECTS = "textEffects";
	String PAST_99 = "past99";
	String SHOW_SIDEBAR = "showSidebar";
	String SIDEBAR_ICON = "sidebarIcon";
	String SIDEBAR_COIN = "sidebarIconCoin";

	/** The shortest and the longest party, in seconds. */
	int SHORTEST = 5;
	int LONGEST = 20;

	@ConfigItem(
		keyName = THEME,
		name = "Theme",
		description = "Who comes to your party.",
		position = 1
	)
	default Theme theme()
	{
		return Theme.SURPRISE_ME;
	}

	@ConfigItem(
		keyName = DANCE,
		name = "Dance",
		description = "Used by the Human Party.",
		position = 2
	)
	default Dance dance()
	{
		return Dance.SURPRISE_ME;
	}

	@ConfigItem(
		keyName = WHEN,
		name = "When",
		description = "Which levels get a party.",
		position = 3
	)
	default When when()
	{
		return When.EVERY_LEVEL;
	}

	@ConfigItem(
		keyName = LEVELS,
		name = "My levels",
		description = "Used when you pick your own levels.",
		position = 4
	)
	default String levels()
	{
		return "50, 60, 70, 80, 90, 99";
	}

	@Range(min = 1, max = PartyPlan.MAX_GUESTS)
	@ConfigItem(
		keyName = GUESTS,
		name = "Guests",
		description = "How many guests come; fewer when they would slow your game down.",
		position = 5
	)
	default int guests()
	{
		return 8;
	}

	@Range(min = SHORTEST, max = LONGEST)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = SECONDS,
		name = "Length",
		description = "How long the party lasts.",
		position = 6
	)
	default int seconds()
	{
		return 5;
	}

	@ConfigItem(
		keyName = HUGE_AT_99,
		name = "Huge party at 99",
		description = "A 99 brings a crowd that does your skill's cape emote.",
		position = 7
	)
	default boolean hugeAt99()
	{
		return true;
	}

	@ConfigItem(
		keyName = DURING_FIGHTS,
		name = "Party during fights",
		description = "When off, the party waits until the fight is over.",
		position = 8
	)
	default boolean duringFights()
	{
		return true;
	}

	@ConfigItem(
		keyName = IN_RAIDS,
		name = "Party in raids and boss fights",
		description = "When off, the party waits until you leave the raid or the boss fight is over.",
		position = 9
	)
	default boolean inRaids()
	{
		return false;
	}

	@ConfigItem(
		keyName = IN_PVP,
		name = "Party in PvP areas",
		description = "When off, the party waits until you leave the Wilderness or a dangerous part of a PvP world.",
		position = 10
	)
	default boolean inPvp()
	{
		return false;
	}

	@ConfigItem(
		keyName = SPEECH,
		name = "Guests talk",
		description = "Your guests say things above their heads.",
		position = 11
	)
	default boolean speech()
	{
		return true;
	}

	@ConfigItem(
		keyName = TEXT_EFFECTS,
		name = "Glow and wave text",
		description = "When off, everything they say is plain yellow.",
		position = 12
	)
	default boolean textEffects()
	{
		return true;
	}

	@ConfigItem(
		keyName = PAST_99,
		name = "Levels past 99",
		description = "Levels 100 to 126 get a party too.",
		position = 13
	)
	default boolean past99()
	{
		return false;
	}

	@ConfigItem(
		keyName = SHOW_SIDEBAR,
		name = "Show the sidebar button",
		description = "When off, the button is hidden, and your parties go on with the settings you picked.",
		position = 14
	)
	default boolean showSidebar()
	{
		return true;
	}

	@ConfigItem(
		keyName = SIDEBAR_ICON,
		name = "Sidebar icon",
		description = "The picture on the sidebar button.",
		position = 98
	)
	default SidebarIcon sidebarIcon()
	{
		return SidebarIcon.GOBLIN;
	}

	@ConfigItem(
		keyName = SIDEBAR_COIN,
		name = "2h coin on the icon",
		description = "Show the 2h coin on the sidebar icon.",
		position = 99
	)
	default boolean sidebarIconCoin()
	{
		return true;
	}

	/** Which levels get a party. RuneLite stores the NAMES, so they are frozen at the first release. */
	enum When
	{
		EVERY_LEVEL("Every level"),
		LEVELS_I_PICK("Levels I pick");

		private final String words;

		When(String words)
		{
			this.words = words;
		}

		@Override
		public String toString()
		{
			return words;
		}
	}

	/** The pictures of the sidebar button. RuneLite stores the NAMES, so they are frozen at the first release. */
	enum SidebarIcon
	{
		GOBLIN("Goblin"),
		CHICKEN("Chicken"),
		COW("Cow"),
		PENGUIN("Penguin"),
		SKELETON("Skeleton"),
		PRESENT("Present"),
		DANCE_FLOOR("Dance floor"),
		SMOKE("Smoke");

		private final String words;

		SidebarIcon(String words)
		{
			this.words = words;
		}

		@Override
		public String toString()
		{
			return words;
		}
	}
}
