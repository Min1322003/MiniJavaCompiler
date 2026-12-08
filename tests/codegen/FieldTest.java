class FieldTest {
    public static void main(String[] args) {
        Calculator c;
        int result;

        c = new Calculator();

        result = c.add(10);
        System.out.println(result);

        result = c.add(5);
        System.out.println(result);
    }
}

class Calculator {
    int value;

    public int add(int x) {
        value = value + x;
        return value;
    }
}