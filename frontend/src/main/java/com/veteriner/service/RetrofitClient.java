package com.veteriner.service;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

public class RetrofitClient {
    private static final Path AYAR_DOSYASI = Path.of("ayarlar.properties");
    private static final String VARSAYILAN_ADRES = "http://127.0.0.1:8081/";
    private static Retrofit retrofit = null;

    // Backend alan adları snake_case (musteri_id), Java tarafı camelCase (musteriId)
    static final Gson GSON = new GsonBuilder()
        .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
        .registerTypeAdapter(LocalDateTime.class, new TypeAdapter<LocalDateTime>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

            @Override
            public void write(JsonWriter out, LocalDateTime value) throws IOException {
                out.value(formatter.format(value));
            }

            @Override
            public LocalDateTime read(JsonReader in) throws IOException {
                return LocalDateTime.parse(in.nextString(), formatter);
            }
        }.nullSafe())
        .registerTypeAdapter(LocalDate.class, new TypeAdapter<LocalDate>() {
            @Override
            public void write(JsonWriter out, LocalDate value) throws IOException {
                out.value(value.toString());
            }

            @Override
            public LocalDate read(JsonReader in) throws IOException {
                return LocalDate.parse(in.nextString());
            }
        }.nullSafe())
        .create();

    public static synchronized Retrofit getClient() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(sunucuAdresi())
                    .addConverterFactory(GsonConverterFactory.create(GSON))
                    .build();
        }
        return retrofit;
    }

    public static <T> T createService(Class<T> serviceClass) {
        return getClient().create(serviceClass);
    }

    // Adres ayarlar.properties dosyasından okunur; dosya yoksa bu bilgisayar kullanılır
    private static String sunucuAdresi() {
        Properties ayarlar = new Properties();
        if (Files.exists(AYAR_DOSYASI)) {
            try (Reader reader = Files.newBufferedReader(AYAR_DOSYASI)) {
                ayarlar.load(reader);
            } catch (IOException e) {
                System.err.println("Ayar dosyası okunamadı, varsayılan adres kullanılacak: " + e.getMessage());
            }
        }
        String adres = ayarlar.getProperty("sunucu.adresi", VARSAYILAN_ADRES).trim();
        return adres.endsWith("/") ? adres : adres + "/";
    }
}
