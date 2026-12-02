import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Самостійні перевірки правил; запускається без сторонніх бібліотек. */
public class RegistrationValidationTest {
    private static Map<String, String> valid() {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("login", "olegg");
        data.put("name", "Олег");
        data.put("email", "oleg@example.com");
        data.put("password", "Password1");
        data.put("phone", "+380991234567");
        data.put("birthDate", "2005-03-15");
        return data;
    }

    private static void expectError(String field, String value) {
        Map<String, String> data = valid();
        data.put(field, value);
        if (!RegistrationServer.validate(data).containsKey(field)) {
            throw new AssertionError("Очікувалася помилка поля " + field);
        }
    }

    public static void main(String[] args) {
        if (!RegistrationServer.validate(valid()).isEmpty()) throw new AssertionError("Коректні дані не пройшли перевірку");
        expectError("login", "oleg");
        expectError("login", "     ");
        expectError("name", "Олег123");
        expectError("email", "oleg@example");
        expectError("password", "password1");
        expectError("password", "Password");
        expectError("password", "Abc1");
        expectError("phone", "+380abc");
        expectError("birthDate", "2005-02-30");
        expectError("birthDate", LocalDate.now().plusDays(1).toString());
        expectError("birthDate", "1899-12-31");
        Map<String, String> missing = valid();
        missing.remove("email");
        if (!RegistrationServer.validate(missing).containsKey("email")) throw new AssertionError("Відсутня пошта має бути відхилена");
        System.out.println("Усі 13 перевірок валідації пройдено.");
    }
}
