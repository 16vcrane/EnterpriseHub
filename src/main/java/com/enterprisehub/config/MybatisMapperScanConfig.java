package com.enterprisehub.config;

import org.mybatis.spring.annotation.MapperScan;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!local")
@MapperScan(basePackages = "com.enterprisehub", annotationClass = Mapper.class)
public class MybatisMapperScanConfig {
}
