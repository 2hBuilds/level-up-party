package com.levelupparty;

import javax.annotation.Nullable;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.RuneLiteObjectController;

/**
 * One model in the scene whose frame we choose, so that dances stay in time. The client calls {@link #getModel} and
 * {@link #tick} on every frame: they load, create and register nothing.
 */
final class GuestObject extends RuneLiteObjectController
{
	private final Client client;
	private final Model base;
	@Nullable
	private Animation animation;
	private int frame;

	GuestObject(Client client, ModelShop.Figure figure)
	{
		this.client = client;
		this.base = figure.model;
	}

	void show(@Nullable Animation shown, int shownFrame)
	{
		animation = shown;
		frame = shownFrame;
	}

	@Override
	public Model getModel()
	{
		return animation == null ? base : client.applyTransformations(base, animation, frame, null, 0);
	}

	@Override
	public void tick(int ticksSinceLastFrame)
	{
		// the frame is chosen in show()
	}
}
