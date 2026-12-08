class MethodTest {
    public static void main(String[] args) {
        Calculator c;
        int result;

        c = new Calculator();
        result = c.add(10, 20);

        System.out.println(result);
    }
}

class Calculator {
    public int add(int a, int b) {
        int sum;
        sum = a + b;
        return sum;
    }
}