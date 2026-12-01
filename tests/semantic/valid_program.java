class Test {
    public static void main(String[] args) {
        Calculator c;
        int result;
        double decimal;

        c = new Calculator();
        result = c.add(10, 20);
        decimal = result;

        System.out.println(result);
        System.out.println(decimal);
    }
}

class Calculator {
    public int add(int x, int y) {
        int result;
        result = x + y;
        return result;
    }
}
