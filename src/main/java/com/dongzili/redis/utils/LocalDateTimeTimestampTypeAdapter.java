package com.dongzili.redis.utils;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * 自定义GSON适配器：处理long型毫秒时间戳 ↔ LocalDateTime的转换
 * 核心：LocalDateTime ↔ Instant ↔ 时间戳（需指定时区，默认东八区）
 */
public class LocalDateTimeTimestampTypeAdapter extends TypeAdapter<LocalDateTime> {
    // 全局默认时区（可根据业务调整，如ZoneId.of("UTC")）
    private static final ZoneId DEFAULT_ZONE_ID = ZoneId.systemDefault(); // 或直接指定：ZoneId.of("Asia/Shanghai")

    // 反序列化：JSON数字时间戳 → LocalDateTime（核心：时间戳→Instant→LocalDateTime）
    @Override
    public LocalDateTime read(JsonReader reader) throws IOException {
        // 仅处理数字类型的时间戳（若需兼容字符串日期，可扩展）
        if (reader.peek() == JsonToken.NUMBER) {
            long timestamp = reader.nextLong(); // 读取毫秒时间戳
            // 毫秒时间戳→Instant→LocalDateTime（指定时区）
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), DEFAULT_ZONE_ID);
        }else if (reader.peek() == JsonToken.STRING) {
            String datetimeStr = reader.nextString();
            try{
                return LocalDateTime.parse(datetimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }catch (Exception ignore){
                return null;
            }

        }
        // 若JSON中是null，返回null
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull();
            return null;
        }
        // 非数字类型抛出异常（或返回null，根据业务选择）
        throw new IOException("LocalDateTime字段仅支持数字毫秒时间戳，当前值类型：" + reader.peek());
    }

    // 序列化：LocalDateTime → JSON数字时间戳（核心：LocalDateTime→Instant→时间戳）
    @Override
    public void write(JsonWriter writer, LocalDateTime localDateTime) throws IOException {
        if (localDateTime == null) {
            writer.nullValue();
            return;
        }
        // LocalDateTime→Instant→毫秒时间戳（指定时区）
//        long timestamp = localDateTime.atZone(DEFAULT_ZONE_ID).toInstant().toEpochMilli();
        String datetimeStr = localDateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        writer.value(datetimeStr);
    }
}