package animation;

import java.awt.image.BufferedImage;

public class Animation {

    private final BufferedImage[] frames;
    private final int frameDelay;
    private final boolean loop;

    private int currentFrame = 0;
    private int counter = 0;
    private boolean finished = false;

    public Animation(BufferedImage[] frames, int frameDelay, boolean loop) {
        this.frames = frames;
        this.frameDelay = frameDelay;
        this.loop = loop;
    }

    public Animation(BufferedImage[] frames, int frameDelay) {
        this(frames, frameDelay, true);
    }

    public void update() {
        if (finished || frames.length <= 1) {
            return;
        }

        counter++;
        if (counter > frameDelay) {
            counter = 0;
            currentFrame++;

            if (currentFrame >= frames.length) {
                if (loop) {
                    currentFrame = 0;
                } else {
                    currentFrame = frames.length - 1;
                    finished = true;
                }
            }
        }
    }

    public void reset() {
        currentFrame = 0;
        counter = 0;
        finished = false;
    }

    public BufferedImage getCurrentFrame() {
        return frames[currentFrame];
    }

    public boolean isFinished() {
        return finished;
    }
}
