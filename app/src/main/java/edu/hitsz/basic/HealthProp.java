package edu.hitsz.basic;


public class HealthProp extends  AbstractProp{
    public HealthProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public  void effect(){
        System.out.println("Health prop take effect!\n");

    }
}
