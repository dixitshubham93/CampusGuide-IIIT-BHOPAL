package com.Shubham.CampusGuide.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.JedisPooled;


@Slf4j
@Configuration
public class RedisConfiguration {

    @Value("${spring.data.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

   
    @Bean
    public JedisPooled jedisPooled() {
        log.info("Connecting JedisPooled to Redis at {}:{}", redisHost, redisPort);
        return new JedisPooled(redisHost, redisPort);
    }
}
