class Main {
    public static void main(String[] args) {
        System.out.println(new Calculator().run());
    }
}

class Calculator {
    public int run() {
        int x = 20 / 4;
        int y = 5;
        if (x >= y) {
            x = x + 1;
        } else {
            x = x - 1;
        }
        return x;
    }
}