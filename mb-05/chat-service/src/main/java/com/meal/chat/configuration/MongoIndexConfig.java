package com.meal.chat.configuration;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;

@Configuration
public class MongoIndexConfig {

    @Bean
    ApplicationRunner chatIndexes(MongoTemplate mongoTemplate) {
        return args -> mongoTemplate.getCollection("support_conversations").createIndex(
                Indexes.ascending("customerId"),
                new IndexOptions()
                        .name("uniq_active_customer")
                        .unique(true)
                        .partialFilterExpression(Filters.eq("active", true)));
    }
}
