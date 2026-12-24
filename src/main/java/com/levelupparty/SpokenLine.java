package com.levelupparty;

/** One thing one guest says, ready to draw: {@link Speech} makes them, {@link SpeechOverlay} draws them. */
final class SpokenLine
{
	/** How long a line stays over a head, in ticks, unless it says otherwise. */
	static final int TICKS = 150;

	/** The {@link Role#number} of the guest who says it. */
	final int speaker;
	final String text;
	final TextFx fx;
	/** The party's tick at which it begins. */
	final int starts;
	/** How long it stays. */
	final int ticks;
	/** Twice as large as the others. */
	final boolean large;

	SpokenLine(int speaker, String text, TextFx fx, int starts)
	{
		this(speaker, text, fx, starts, TICKS, false);
	}

	SpokenLine(int speaker, String text, TextFx fx, int starts, int ticks, boolean large)
	{
		this.speaker = speaker;
		this.text = text;
		this.fx = fx;
		this.starts = starts;
		this.ticks = ticks;
		this.large = large;
	}

	/** The same line, staying until this tick. */
	SpokenLine until(int tick)
	{
		return new SpokenLine(speaker, text, fx, starts, tick - starts, large);
	}

	/** The same line in plain yellow. */
	SpokenLine plain()
	{
		return new SpokenLine(speaker, text, TextFx.YELLOW, starts, ticks, large);
	}
}
