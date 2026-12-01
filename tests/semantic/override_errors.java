class Test {
    public static void main(String[] args) {
    }
}

class Parent {
    public int getValue() {
        return 10;
    }
}

class Child extends Parent {
    public boolean getValue() {
        return true;
    }
}
