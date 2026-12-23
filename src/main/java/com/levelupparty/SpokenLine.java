package com.levelupparty;

/** One thing one guest says, ready to draw: {@link Speech} makes them, {@link SpeechOverlay} draws them. */
final class SpokenLine
{
	/** How long a line stays over a head, in ticks. */
	static final int TICKS = 150;

	/** The {@link Role#number} of the guest who says it. */
	final int speaker;
	final String text;
	final TextFx fx;
	/** The party's tick at which it begins. */
	final int starts;

	SpokenLine(int speaker, String text, TextFx fx, int starts)
	{
		this.speaker = speaker;
		this.text = text;
		this.fx = fx;
		this.starts = starts;
	}
}
