class Test {
    public static void main(String[] args) {
        Calculator c;
        c = new Calculator();

        System.out.println(c.add(true));
        System.out.println(c.subtract(5));
    }
}

class Calculator {
    public int add(int x) {
        return x;
    }
}
