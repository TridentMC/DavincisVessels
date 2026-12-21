package com.tridevmc.davincisvessels.common.control;

public final class Banking {
    private float previous;
    private float angle;
    private float target;

    public void tick(float fullBank) {
        previous = angle;
        target += (fullBank - target) * .3F;
        angle += (target - angle) * .15F;
        if (fullBank == 0 && Math.abs(angle) < .001F && Math.abs(target) < .001F) {
            angle = target = 0;
        }
    }

    public float angle(float partialTick) {
        return previous + (angle - previous) * partialTick;
    }
}
