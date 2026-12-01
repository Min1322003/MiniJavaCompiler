class Main {
    public static void main(String[] args) {
        Calculator c;
        int result;
        c = new Calculator();
        result = c.calculate(5);
        System.out.println(result);
    }
}

class Calculator {
    public int calculate(int n) {
        return n + 1;
    }
}
