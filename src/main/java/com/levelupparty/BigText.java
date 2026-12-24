package com.levelupparty;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * The big words of a 99: letters of gold, of fire, of a gem ... with a thick black edge. They come down much too large and
 * land with a jolt, and then a shine runs over them.
 */
final class BigText
{
	/** The thickness of the edge in px, and the square of how far it reaches round a dot. */
	private static final int EDGE = 3;
	private static final int REACH = 10;

	/** How high the letters are, over which the colour gets darker. */
	private static final int HEIGHT = 24;

	/** How long it falls and shakes, in ticks. */
	private static final int FALL = 25;
	private static final int SHAKE = 14;
	/** So many times its size it is too large at first. */
	private static final double TOO_LARGE = 1.5;
	private static final int[] JOLTS = {3, -3, 2, -2, 2, -1, 1};

	/** A shine begins every so many ticks, first when the words have landed, and takes so long to pass. */
	private static final int SHINE_EVERY = 90;
	private static final int SHINE = 45;
	private static final int SHINE_WIDTH = 34;

	private final TextFx look;
	private final BufferedImage image;
	private final int[] pixels;
	private final boolean[] letters;
	private final int base;
	private int painted = -1;

	/** @param look one of the big ones ({@link TextFx#big}) */
	BigText(String text, Font font, TextFx look)
	{
		this.look = look;
		final Graphics2D measure = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		final FontMetrics metrics = measure.getFontMetrics(font);
		measure.dispose();
		final int width = metrics.stringWidth(text) + 2 * EDGE;
		final int height = metrics.getHeight() + 2 * EDGE;
		base = EDGE + metrics.getAscent();
		image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
		graphics.setFont(font);
		graphics.setColor(Color.WHITE);
		graphics.drawString(text, EDGE, base);
		graphics.dispose();

		pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		letters = new boolean[pixels.length];
		for (int i = 0; i < pixels.length; i++)
		{
			letters[i] = pixels[i] != 0;
		}
		edge(width, height);
	}

	/** Every dot close to a letter is black. */
	private void edge(int width, int height)
	{
		for (int i = 0; i < letters.length; i++)
		{
			for (int down = -EDGE; letters[i] && down <= EDGE; down++)
			{
				for (int right = -EDGE; right <= EDGE; right++)
				{
					final int x = i % width + right;
					final int y = i / width + down;
					if (right * right + down * down <= REACH && x >= 0 && x < width && y >= 0 && y < height
						&& !letters[y * width + x])
					{
						pixels[y * width + x] = Color.BLACK.getRGB();
					}
				}
			}
		}
	}

	/**
	 * Draws the words.
	 *
	 * @param c the ticks since they began
	 * @param x where they begin, when they have landed
	 * @param y what they stand on then
	 */
	void draw(Graphics2D graphics, int c, int x, int y)
	{
		if (painted != c)
		{
			paint(c);
			painted = c;
		}
		final double size = size(c);
		final int width = (int) Math.round(image.getWidth() * size);
		final int height = (int) Math.round(image.getHeight() * size);
		// they grow out of the middle of the letters
		final double middleX = x - EDGE + image.getWidth() / 2.0;
		final double middleY = y - HEIGHT / 2.0;
		final int left = (int) Math.round(middleX - width / 2.0) + jolt(c);
		final int top = (int) Math.round(middleY - (base - HEIGHT / 2.0) * size);
		graphics.drawImage(image, left, top, width, height, null);
	}

	private void paint(int c)
	{
		final int width = image.getWidth();
		for (int i = 0; i < letters.length; i++)
		{
			if (letters[i])
			{
				pixels[i] = 0xFF000000 | colour(look, c, i % width, i / width - base + HEIGHT, width);
			}
		}
	}

	/** The colour of one dot of a letter, 0xRRGGBB: {@code x} from the left and {@code down} from the letters' top. */
	static int colour(TextFx look, int c, int x, int down, int width)
	{
		final double low = Math.max(0, Math.min(1, (double) down / HEIGHT));
		switch (look)
		{
			case FIRE:
				final double flicker = 0.5 + 0.5 * Math.sin(c * 0.33 + x * 0.12);
				return mix(mix(0xFFE040, 0xFFFFC0, flicker), mix(0xE01000, 0xFF7800, flicker), low);
			case SPECTRUM:
				return Color.HSBtoRGB(x / 200f - c / 100f, 0.85f, 1f) & 0xFFFFFF;
			case ICE:
				return shine(mix(0xFFFFFF, 0x2F9CFF, low), c, x, width);
			case RUBY:
				return shine(mix(0xFF9A8C, 0xB40018, low), c, x, width);
			case EMERALD:
				return shine(mix(0xB8FF9C, 0x0A8A2A, low), c, x, width);
			case DRAGONSTONE:
				return shine(mix(0xF0A8FF, 0x7A18B8, low), c, x, width);
			case PINK:
				return shine(mix(0xFFD0EC, 0xF03C9C, low), c, x, width);
			default:
				return shine(mix(0xFFF08C, 0xC86E00, low), c, x, width);
		}
	}

	/** The colour with the shine over it, which is white in its middle. */
	private static int shine(int colour, int c, int x, int width)
	{
		final int since = (c - FALL) % SHINE_EVERY;
		if (c < FALL || since > SHINE)
		{
			return colour;
		}
		final double at = (double) since / SHINE * (width + 2 * SHINE_WIDTH) - SHINE_WIDTH;
		return mix(0xFFFFFF, colour, Math.min(1, Math.abs(x - at) / SHINE_WIDTH));
	}

	/** From one colour to the other, {@code far} 0 to 1. */
	private static int mix(int from, int to, double far)
	{
		int mixed = 0;
		for (int shift = 16; shift >= 0; shift -= 8)
		{
			final int start = from >> shift & 255;
			mixed |= (int) Math.round(start + ((to >> shift & 255) - start) * far) << shift;
		}
		return mixed;
	}

	/** How many times their size the words are: quickly smaller at first, slower as they land. */
	static double size(int c)
	{
		final double left = Math.max(0, 1 - (double) c / FALL);
		return 1 + TOO_LARGE * left * left;
	}

	/** How far to the right they are knocked, for a moment after they landed. */
	static int jolt(int c)
	{
		final int since = c - FALL;
		return since < 0 || since >= SHAKE ? 0 : JOLTS[since / 2];
	}
}
