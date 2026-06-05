package com.bhagwat.retail.community.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchConfiguration;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;
import org.springframework.data.elasticsearch.support.HttpHeaders;

import java.time.Duration;

@Configuration
@EnableElasticsearchRepositories(basePackages = "com.bhagwat.retail.community.repository")
public class ElasticSearchConfig extends ElasticsearchConfiguration {

    @Override
    public ClientConfiguration clientConfiguration() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization",
                "ApiKey STA4ZjA1d0I0V2F2QVYyTmxSM3o6NC1NUzQ3UW5SZmV4NEQxVG9HWkZPZw==");

        return ClientConfiguration.builder()
                .connectedTo("localhost:9200")
                .withDefaultHeaders(headers)
                .withConnectTimeout(Duration.ofSeconds(10))
                .withSocketTimeout(Duration.ofSeconds(30))
                .build();
    }
}
