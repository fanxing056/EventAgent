package com.eventagent.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.postgresql.util.PGobject;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class MyBatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.POSTGRE_SQL));
        return interceptor;
    }

    @Bean
    public JsonbTypeHandler jsonbTypeHandler() {
        return new JsonbTypeHandler();
    }

    public static class JsonbTypeHandler extends BaseTypeHandler<Map<String, Object>> {
        private static final ObjectMapper objectMapper = new ObjectMapper();

        @Override
        public void setNonNullParameter(PreparedStatement ps, int i,
                                       Map<String, Object> parameter, JdbcType jdbcType)
                throws SQLException {
            PGobject jsonObject = new PGobject();
            jsonObject.setType("jsonb");
            try {
                jsonObject.setValue(objectMapper.writeValueAsString(parameter));
            } catch (Exception e) {
                throw new SQLException("Error converting Map to JSONB", e);
            }
            ps.setObject(i, jsonObject);
        }

        @Override
        public Map<String, Object> getNullableResult(ResultSet rs, String columnName)
                throws SQLException {
            return parseJson(rs.getString(columnName));
        }

        @Override
        public Map<String, Object> getNullableResult(ResultSet rs, int columnIndex)
                throws SQLException {
            return parseJson(rs.getString(columnIndex));
        }

        @Override
        public Map<String, Object> getNullableResult(CallableStatement cs, int columnIndex)
                throws SQLException {
            return parseJson(cs.getString(columnIndex));
        }

        private Map<String, Object> parseJson(String json) {
            if (json == null || json.trim().isEmpty()) {
                return new HashMap<>();
            }
            try {
                return objectMapper.readValue(json,
                        new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                throw new RuntimeException("Error parsing JSONB", e);
            }
        }
    }
}
