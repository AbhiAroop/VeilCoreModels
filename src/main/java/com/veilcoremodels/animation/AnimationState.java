package com.veilcoremodels.animation;

import com.veilcoremodels.bbmodel.BBAnimation;

public class AnimationState {

    private final BBAnimation animation;
    private float currentTime = 0;
    private float speed = 1.0f;
    private float weight = 1.0f;
    private boolean playing = true;
    private boolean finished = false;

    public AnimationState(BBAnimation animation) {
        this.animation = animation;
    }

    public void tick(float deltaTime) {
        if (!playing || finished) return;

        currentTime += deltaTime * speed;

        if (currentTime >= animation.getLength()) {
            switch (animation.getLoopMode()) {
                case LOOP -> currentTime %= animation.getLength();
                case HOLD -> {
                    currentTime = animation.getLength();
                    finished = true;
                }
                case ONCE -> {
                    finished = true;
                    playing = false;
                }
            }
        }
    }

    public BBAnimation getAnimation() { return animation; }
    public float getCurrentTime() { return currentTime; }
    public void setCurrentTime(float currentTime) { this.currentTime = currentTime; }

    public float getSpeed() { return speed; }
    public void setSpeed(float speed) { this.speed = speed; }

    public float getWeight() { return weight; }
    public void setWeight(float weight) { this.weight = weight; }

    public boolean isPlaying() { return playing; }
    public void setPlaying(boolean playing) { this.playing = playing; }

    public boolean isFinished() { return finished; }

    public void reset() {
        currentTime = 0;
        finished = false;
        playing = true;
    }
}
