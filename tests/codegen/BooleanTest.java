class BooleanTest {
    public static void main(String[] args) {
        boolean result;
        boolean another;

        result = true;
        another = false;

        System.out.println(result);
        System.out.println(another);

        if (result) {
            System.out.println(10);
        } else {
            System.out.println(20);
        }

        if (another) {
            System.out.println(30);
        } else {
            System.out.println(40);
        }

        result = false;

        if (!result && true) {
            System.out.println(50);
        } else {
            System.out.println(60);
        }

        while (result) {
            System.out.println(70);
        }
    }
}
