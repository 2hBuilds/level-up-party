package com.levelupparty;

import java.awt.Color;
import java.awt.Cursor;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** How the sidebar's buttons look: whatever can be clicked stands out from the ground, and lights up under the mouse. */
final class Look
{
	static final Color BUTTON = new Color(55, 55, 55);
	static final Color LIT = new Color(72, 72, 72);
	static final Color EDGE = new Color(90, 90, 90);
	static final Color WORDS = ColorScheme.LIGHT_GRAY_COLOR;
	/** Words on orange or white. */
	static final Color ON_LIGHT = new Color(30, 30, 30);

	private static final String FLAT = "arc: 4; focusWidth: 0; innerFocusWidth: 0; borderWidth: 1; margin: 0,4,0,4;";
	private static final String GREY = FLAT + " borderColor: #5a5a5a; hoverBorderColor: #a5a5a5; hoverBackground: #484848;"
		+ " pressedBackground: #5a5a5a;";
	private static final String ORANGE = FLAT + " borderColor: #dc8a00; hoverBorderColor: #ffffff;"
		+ " hoverBackground: #f29d14; pressedBackground: #b87300;";
	private static final String HALF = GREY + " selectedBackground: #dcdcdc; selectedForeground: #1e1e1e;";

	private Look()
	{
	}

	/** The one thing to press first. */
	static JButton first(String text)
	{
		final JButton button = new JButton(text);
		style(button, ORANGE, ColorScheme.BRAND_ORANGE, ON_LIGHT);
		button.setFont(FontManager.getDefaultBoldFont().deriveFont(14f));
		return button;
	}

	static JButton second(String text)
	{
		final JButton button = new JButton(text);
		style(button, GREY, BUTTON, Color.WHITE);
		return button;
	}

	/** One of a few choices side by side; the chosen one is light. */
	static JToggleButton choice(String text)
	{
		final JToggleButton button = new JToggleButton(text);
		style(button, HALF, BUTTON, Color.WHITE);
		return button;
	}

	private static void style(AbstractButton button, String style, Color ground, Color words)
	{
		button.setFont(FontManager.getDefaultFont().deriveFont(12f));
		button.setBackground(ground);
		button.setForeground(words);
		button.putClientProperty("FlatLaf.style", style);
		button.setFocusable(false);
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}
}
