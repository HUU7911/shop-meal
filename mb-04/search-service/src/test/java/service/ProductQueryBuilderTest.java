package com.meal.search.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductQueryBuilderTest {

    private ProductQueryBuilder builder;

    @BeforeEach
    void setUp() {
        builder = new ProductQueryBuilder();
    }

    @Test
    void build_returnsBoolQueryForKeywordAndFilters() {
        var query = builder.build("  ca phe  ", "CAFE", null,
                new BigDecimal("10000"), new BigDecimal("50000"));

        assertNotNull(query);
        assertEquals(co.elastic.clients.elasticsearch._types.query_dsl.Query.Kind.Bool, query._kind());
        assertNotNull(query.bool());
        assertEquals(2, query.bool().filter().size());
        assertEquals(co.elastic.clients.elasticsearch._types.query_dsl.Query.Kind.MultiMatch,
                query.bool().must().get(0)._kind());
    }

    @Test
    void build_withoutOptionalFilters_returnsBoolQueryWithNoFilters() {
        var query = builder.build("   ", null, null, null, null);

        assertNotNull(query);
        assertEquals(co.elastic.clients.elasticsearch._types.query_dsl.Query.Kind.Bool, query._kind());
        assertTrue(query.bool().filter().isEmpty());
    }
}
