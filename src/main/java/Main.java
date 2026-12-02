import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Введи логін: ");
        String login = scanner.nextLine();

        if (login.length() < 5) {
            System.out.println("Помилка: логін має містити мінімум 5 символів.");
        } else {
            System.out.println("Логін підходить!");
        }

        System.out.print("Введи ім'я: ");
        String name = scanner.nextLine();

        if (name.matches("\\p{L}+")) {
            System.out.println("Ім'я підходить!");
        } else {
            System.out.println("Помилка: ім'я має містити лише літери.");
        }

        System.out.print("Введи пароль: ");
        String password = scanner.nextLine();

        boolean hasUppercase = password.chars()
                .anyMatch(Character::isUpperCase);

        boolean hasDigit = password.chars()
                .anyMatch(Character::isDigit);

        if (password.length() < 8) {
            System.out.println("Помилка: пароль має містити мінімум 8 символів.");
        } else if (!hasUppercase) {
            System.out.println("Помилка: додай хоча б одну велику літеру.");
        } else if (!hasDigit) {
            System.out.println("Помилка: додай хоча б одну цифру.");
        } else {
            System.out.println("Пароль підходить!");
        }

        System.out.printf("Введи електронну пошту: ");
        String email = scanner.nextLine();

        if (email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            System.out.println("Пошта підходить!");
        } else {
            System.out.println("Помилка: введи пошту у форматі name@example.com.");
        }

        scanner.close();
    }
}
