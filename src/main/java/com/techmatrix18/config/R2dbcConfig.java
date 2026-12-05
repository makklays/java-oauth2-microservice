package com.techmatrix18.config;

import com.techmatrix18.enums.Role;
import io.r2dbc.spi.ConnectionFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.convert.WritingConverter;
import org.springframework.data.r2dbc.config.AbstractR2dbcConfiguration;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * R2dbcConfig - передача конвертеров для работы с R2DBC и базой данных.
 * В данном случае для поля roles Set<Role>, которое хранится в базе данных как массив строк, но в приложении используется как Set<Role>.
 * (в стандартной конфигурации Spring Data R2DBC нет поддержки типа Role для кастомного Set<Role> ).
 *
 * @author Alexander Kuziv <makklays@gmail.com>
 * @company TechMatrix18
 * @version 0.0.1
 * @since 05.12.2026
 */

@Configuration
public class R2dbcConfig extends AbstractR2dbcConfiguration {

    private final ConnectionFactory connectionFactory;

    public R2dbcConfig(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public ConnectionFactory connectionFactory() {
        return connectionFactory;
    }

    @Override
    protected List<Object> getCustomConverters() {
        return List.of(
                new StringToRoleConverter(),
                new RoleToStringConverter(),
                new StringArrayToRoleSetConverter(),
                new RoleSetToStringArrayConverter()
        );
    }

    @ReadingConverter
    static class StringToRoleConverter implements Converter<String, Role> {
        @Override
        public Role convert(String source) {
            return Role.valueOf(source);
        }
    }

    @WritingConverter
    static class RoleToStringConverter implements Converter<Role, String> {
        @Override
        public String convert(Role source) {
            return source.name();
        }
    }

    @ReadingConverter
    static class StringArrayToRoleSetConverter implements Converter<String[], Set<Role>> {
        @Override
        public Set<Role> convert(String[] source) {
            if (source == null) {
                return Set.of();
            }
            return Arrays.stream(source)
                    .map(Role::valueOf)
                    .collect(Collectors.toSet());
        }
    }

    @WritingConverter
    static class RoleSetToStringArrayConverter implements Converter<Set<Role>, String[]> {
        @Override
        public String[] convert(Set<Role> source) {
            if (source == null) {
                return new String[0];
            }
            return source.stream()
                    .map(Enum::name)
                    .toArray(String[]::new);
        }
    }
}

