package edu.hitsz.basic;


public class FireProp extends  AbstractProp {
    public FireProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public  void effect(){
        System.out.println("Fire prop take effect!\n");

    }
}
