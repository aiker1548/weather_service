import java.util.Scanner;

public class WeatherApp {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        try {
            // Загружаем сервис с конфигом
            WeatherService service = new WeatherService("config.properties");

            System.out.println("=== Яндекс.Погода API ===\n");

            // Запрашиваем координаты
            System.out.print("Широта (Enter для Москвы 55.75): ");
            String latInput = scanner.nextLine().trim();
            double lat = latInput.isEmpty() ? 55.75 : Double.parseDouble(latInput);

            System.out.print("Долгота (Enter для Москвы 37.62): ");
            String lonInput = scanner.nextLine().trim();
            double lon = lonInput.isEmpty() ? 37.62 : Double.parseDouble(lonInput);

            System.out.print("Количество дней прогноза (Enter для 7): ");
            String limitInput = scanner.nextLine().trim();
            int limit = limitInput.isEmpty() ? 7 : Integer.parseInt(limitInput);

            System.out.println("\n⏳ Получаю данные от Яндекс.Погода...\n");

            // Получаем данные
            WeatherService.WeatherData data = service.getWeather(lat, lon, limit);

            // 1. Полный JSON ответ
            System.out.println("=== ПОЛНЫЙ JSON ОТВЕТ ===");
            System.out.println(formatJson(data.getFullJson()));
            System.out.println("\n" + "=".repeat(80) + "\n");

            // 2. Текущая температура
            System.out.println("=== ТЕКУЩАЯ ПОГОДА ===");
            System.out.println("🌡️  Текущая температура (fact.temp): " + data.getCurrentTemp() + "°C");

            // 3. Средняя температура по прогнозу
            System.out.println("\n=== ПРОГНОЗ НА " + limit + " ДНЕЙ ===");
            System.out.printf("📈 Средняя температура (по forecasts[*].parts.day.temp_avg): %.1f°C%n",
                    data.getAverageTemp());

            System.out.println("\n✅ Данные успешно получены!");

        } catch (Exception e) {
            System.err.println("❌ Ошибка: " + e.getMessage());
            System.err.println("\nПроверь:");
            System.err.println("1. API ключ в config.properties");
            System.err.println("2. Файл config.properties в той же папке что и WeatherApp.class");
            System.err.println("3. Интернет соединение");
            e.printStackTrace();
        } finally {
            scanner.close();
        }
    }

    /**
     * Простое форматирование JSON для читаемости
     */
    private static String formatJson(String json) {
        StringBuilder formatted = new StringBuilder();
        int indent = 0;
        boolean inString = false;

        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);

            if (c == '"' && (i == 0 || json.charAt(i - 1) != '\\')) {
                inString = !inString;
            }

            if (!inString) {
                if (c == '{' || c == '[') {
                    formatted.append(c).append('\n');
                    indent++;
                    formatted.append("  ".repeat(indent));
                } else if (c == '}' || c == ']') {
                    formatted.append('\n');
                    indent--;
                    formatted.append("  ".repeat(indent)).append(c);
                } else if (c == ',') {
                    formatted.append(c).append('\n');
                    formatted.append("  ".repeat(indent));
                } else if (c == ':') {
                    formatted.append(c).append(' ');
                } else if (c != ' ' && c != '\n' && c != '\r') {
                    formatted.append(c);
                }
            } else {
                formatted.append(c);
            }
        }

        return formatted.toString();
    }
}