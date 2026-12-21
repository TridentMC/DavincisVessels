package com.tridevmc.davincisvessels.common.control;

public final class VesselControllerCommon {
    private double forward;
    private double sideways;
    private double vertical;
    private double yawRate;

    public double steer(int direction, boolean powered) {
        yawRate = (yawRate + direction * .5 * (powered ? 1.25 : 1)) * .7;
        return yawRate;
    }

    public void advance(double turn, int throttle, int lift, boolean flying, boolean powered, boolean brake) {
        double radians = Math.toRadians(turn);
        double along = forward * Math.cos(radians) + sideways * Math.sin(radians);
        sideways = (sideways * Math.cos(radians) - forward * Math.sin(radians)) * .9;
        double thrust = .005 * (powered ? 1.5 : 1) * (flying ? .5 : 1);
        forward = along + throttle * thrust;
        double limit = powered ? .15 : .075;
        double drag = .994 * (brake ? .9 : 1) / Math.max(1, Math.hypot(forward, sideways) / limit);
        forward *= drag;
        sideways *= drag;
        vertical = Math.clamp(vertical + lift * .004, -limit, limit) * .95;
        if (brake && flying) vertical *= .9;
        if (Math.abs(forward) < .00001) forward = 0;
        if (Math.abs(sideways) < .00001) sideways = 0;
        if (Math.abs(vertical) < .00001) vertical = 0;
    }

    public void stop() {
        forward = sideways = vertical = yawRate = 0;
    }

    public void blockTurn() {
        yawRate = 0;
    }

    public void blockHorizontal() {
        forward = sideways = 0;
    }

    public void settle(double distance) {
        vertical = -Math.min(distance, Math.max(.005, Math.min(.06, distance * .2)));
    }

    public void blockVertical() {
        vertical = 0;
    }

    public double forward() { return forward; }
    public double sideways() { return sideways; }
    public double vertical() { return vertical; }
}
