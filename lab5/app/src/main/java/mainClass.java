public class mainClass {

    public static void main(String[] args) {
        mainClass calculator = new mainClass();
        System.out.println("5 + 10 = " + calculator.plus(5, 10));
        System.out.println("5 - 10 = " + calculator.minus(5, 10));
    }

    public int plus(int number1, int number2) {
        return number1 + number2;
    }

    public int minus(int number1, int number2) {
        return number1 - number2;
    }
}
