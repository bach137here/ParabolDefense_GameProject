package entity;

import animation.Animation;

public class Entity {

    public int x, y;
    public int speed;

    public Animation walkDown, walkLeft, walkUp, walkRight;
    public Animation currentAnimation;
    public String direction;
}
