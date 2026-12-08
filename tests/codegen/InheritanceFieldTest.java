class InheritanceFieldTest {
    public static void main(String[] args) {
        Child c;
        int result;

        c = new Child();

        result = c.setValue(20);
        System.out.println(result);

        result = c.doubleValue();
        System.out.println(result);
    }
}

class Parent {
    int value;

    public int setValue(int x) {
        value = x;
        return value;
    }
}

class Child extends Parent {
    public int doubleValue() {
        return value * 2;
    }
}