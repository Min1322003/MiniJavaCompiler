class Test {
    public static void main(String[] args) {
    }
}

class MissingChild extends DoesNotExist {
}

class A extends B {
    public int calculate(int x) {
        return x;
    }
}

class B extends A {
    public int calculate(boolean x) {
        return 1;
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
