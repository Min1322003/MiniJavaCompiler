class Hello5 {
    public static void main(String[] args) {
        int x;
        x = 10;

        if (x > 0 && x < 20) {
            System.out.println(1);
        } else {
            System.out.println(0);
        }

        if (!(x == 5)) {
            System.out.println(2);
        } else {
            System.out.println(3);
        }

        if (true && !false) {
            System.out.println(4);
        } else {
            System.out.println(5);
        }
    }
}