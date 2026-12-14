package edu.hitsz.basic;


public class SuperFireProp extends  AbstractProp {
    public SuperFireProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public  void effect(){
        System.out.println("Super Fire prop take effect!\n");

    }
}
