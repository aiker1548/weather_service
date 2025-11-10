import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Locale;

public class WeatherService {
    private final String apiKey;
    private final String apiUrl;

    public WeatherService(String configPath) throws IOException {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(configPath)) {
            props.load(fis);
        }
        this.apiKey = props.getProperty("api.key");
        this.apiUrl = props.getProperty("api.url", "https://api.weather.yandex.ru/v2/forecast");

        if ("YOUR_API_KEY_HERE".equals(apiKey)) {
            System.err.println("\n⚠️  ВНИМАНИЕ: Вставь API ключ в config.properties!");
            System.err.println("   Получи здесь: https://yandex.ru/pogoda/b2b/console/home\n");
        }
    }

    /**
     * Получить погоду по координатам
     */
    public WeatherData getWeather(double lat, double lon, int limit) throws IOException {
        String fullUrl = String.format(Locale.US,"%s?lat=%.2f&lon=%.2f&limit=%d", apiUrl, lat, lon, limit);
        System.out.println(fullUrl);
        // HTTP запрос
        HttpURLConnection connection = (HttpURLConnection) new URL(fullUrl).openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("X-Yandex-Weather-Key", apiKey);
        connection.setRequestProperty("Content-Type", "application/json");

        int responseCode = connection.getResponseCode();
        if (responseCode != 200) {
            throw new IOException("HTTP error: " + responseCode + ". Проверь API ключ!");
        }

        // Читаем ответ
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        String json = response.toString();

        // Парсим JSON вручную
        int currentTemp = extractCurrentTemp(json);
        double avgTemp = calculateAverageTemp(json, limit);

        return new WeatherData(json, currentTemp, avgTemp);
    }

    /**
     * Извлечь текущую температуру из fact.temp
     */
    private int extractCurrentTemp(String json) {
        // Ищем "fact":{...,"temp":VALUE,...}
        Pattern pattern = Pattern.compile("\"fact\"\\s*:\\s*\\{[^}]*\"temp\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        throw new RuntimeException("Не найдено поле fact.temp в ответе");
    }

    /**
     * Вычислить среднюю температуру по прогнозу
     * Берем forecasts[i].parts.day.temp_avg для первых limit дней
     */
    private double calculateAverageTemp(String json, int limit) {
        // Ищем все temp_avg в forecasts
        Pattern pattern = Pattern.compile("\"day\"\\s*:\\s*\\{[^}]*\"temp_avg\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json);

        List<Integer> temps = new ArrayList<>();
        while (matcher.find() && temps.size() < limit) {
            temps.add(Integer.parseInt(matcher.group(1)));
        }

        if (temps.isEmpty()) {
            return 0;
        }

        double sum = 0;
        for (int temp : temps) {
            sum += temp;
        }

        return sum / temps.size();
    }

    /**
     * Класс для хранения данных о погоде
     */
    public static class WeatherData {
        private final String fullJson;
        private final int currentTemp;
        private final double averageTemp;

        public WeatherData(String fullJson, int currentTemp, double averageTemp) {
            this.fullJson = fullJson;
            this.currentTemp = currentTemp;
            this.averageTemp = averageTemp;
        }

        public String getFullJson() {
            return fullJson;
        }

        public int getCurrentTemp() {
            return currentTemp;
        }

        public double getAverageTemp() {
            return averageTemp;
        }
    }
}