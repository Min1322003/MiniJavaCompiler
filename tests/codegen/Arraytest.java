
class ArrayTest {
    public static void main(String[] args) {
        int[] numbers;
        int i;

        numbers = new int[5];

        numbers[0] = 10;
        numbers[1] = 20;
        numbers[2] = 30;

        System.out.println(numbers[0]);
        System.out.println(numbers[1]);
        System.out.println(numbers.length);

        i = 0;

        while (i < numbers.length) {
            System.out.println(numbers[i]);
            i = i + 1;
        }
    }
    
}
