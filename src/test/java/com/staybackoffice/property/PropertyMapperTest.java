package com.staybackoffice.property;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PropertyMapperTest {

	@Autowired
	private PropertyMapper propertyMapper;

	@Test
	void findsInsertedProperty() {
		LocalDateTime createdAt = LocalDateTime.of(2027, 1, 1, 12, 0, 0, 123_456_000);
		Property property = new Property("테스트 숙소", createdAt);

		propertyMapper.insert(property);

		assertThat(property.getId()).isNotNull();
		Property found = propertyMapper.findById(property.getId()).orElseThrow();
		assertThat(found.getId()).isEqualTo(property.getId());
		assertThat(found.getName()).isEqualTo("테스트 숙소");
		assertThat(found.getCreatedAt()).isEqualTo(createdAt);
	}

	@Test
	void returnsEmptyWhenPropertyDoesNotExist() {
		assertThat(propertyMapper.findById(-1L)).isEmpty();
	}

}
