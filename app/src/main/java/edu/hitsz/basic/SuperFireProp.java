package edu.hitsz.basic;

import edu.hitsz.application.Main;

public class SuperFireProp extends  AbstractProp {
    public SuperFireProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= Main.WINDOW_HEIGHT) {
            vanish();
        }
    }
    @Override
    public  void effect(){
        System.out.println("Super Fire prop take effect!\n");

    }
}