package com.pkoka5.ironmanbankarchitect.guide;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RearrangeModeTest
{
	@Test
	public void chargesOneClickOnlyForTheInactiveMode()
	{
		for (RearrangeMode active : RearrangeMode.values())
		{
			RearrangeMode other = active == RearrangeMode.SWAP ? RearrangeMode.INSERT : RearrangeMode.SWAP;
			assertFalse(active.shouldSwitch(10, 10, other));
			assertTrue(active.shouldSwitch(10, 8, active));
			assertFalse(active.shouldSwitch(10, 9, active));
			assertTrue(active.shouldSwitch(10, 9, other));
			assertFalse(other.shouldSwitch(9, 10, active));
			assertFalse(active.shouldSwitch(0, 0, other));
			assertFalse(active.shouldSwitch(10, -1, other));
			assertFalse(active.shouldSwitch(-1, 10, other));
		}
	}
}
