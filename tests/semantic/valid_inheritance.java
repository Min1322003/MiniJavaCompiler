class Test {
    public static void main(String[] args) {
        Parent p;
        Child c;

        c = new Child();
        p = c;

        System.out.println(p.getValue());
    }
}

class Parent {
    public int getValue() {
        return 10;
    }
}

class Child extends Parent {
    public int calculate() {
        return 20;
    }
}
