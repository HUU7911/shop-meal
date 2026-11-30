package com.meal.contract;

import com.meal.contract.common.ApiResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContractServiceApplicationTests {

	@Test
	void builder_ShouldUseDefaultCode() {
		ApiResponse<String> response = ApiResponse.<String>builder().build();

		assertEquals(1000, response.getCode());
		assertNull(response.getMessage());
		assertNull(response.getResults());
	}

	@Test
	void builder_ShouldSetResponseValues() {
		ApiResponse<String> response = ApiResponse.<String>builder()
				.code(1001)
				.message("Success")
				.results("Test data")
				.build();

		assertEquals(1001, response.getCode());
		assertEquals("Success", response.getMessage());
		assertEquals("Test data", response.getResults());
	}
}
