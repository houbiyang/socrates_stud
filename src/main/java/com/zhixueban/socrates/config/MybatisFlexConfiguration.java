package com.zhixueban.socrates.config;

import com.mybatisflex.spring.FlexSqlSessionFactoryBean;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.mapper.MapperScannerConfigurer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * MyBatis-Flex Mapper 扫描配置。
 *
 * <p>当前工程显式注册 SqlSessionFactory、SqlSessionTemplate 与 Mapper 扫描器，
 * 以确保 MyBatis-Flex 在本地 MVP 环境下稳定装配。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Configuration(proxyBeanMethods = false)
public class MybatisFlexConfiguration {

    /**
     * 创建 MyBatis-Flex 会话工厂。
     *
     * @param dataSource 数据源
     * @return 会话工厂
     * @throws Exception 创建异常
     */
    @Bean("sqlSessionFactory")
    @ConditionalOnMissingBean(SqlSessionFactory.class)
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
        FlexSqlSessionFactoryBean factoryBean = new FlexSqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);
        return factoryBean.getObject();
    }

    /**
     * 创建 MyBatis 会话模板。
     *
     * @param sqlSessionFactory 会话工厂
     * @return 会话模板
     */
    @Bean("sqlSessionTemplate")
    @ConditionalOnMissingBean(SqlSessionTemplate.class)
    public SqlSessionTemplate sqlSessionTemplate(SqlSessionFactory sqlSessionFactory) {
        return new SqlSessionTemplate(sqlSessionFactory);
    }

    /**
     * 注册 Mapper 扫描器。
     *
     * @return Mapper 扫描配置器
     */
    @Bean
    public static MapperScannerConfigurer mapperScannerConfigurer() {
        MapperScannerConfigurer configurer = new MapperScannerConfigurer();
        configurer.setAnnotationClass(Mapper.class);
        configurer.setBasePackage("com.zhixueban.socrates.mapper");
        configurer.setSqlSessionTemplateBeanName("sqlSessionTemplate");
        return configurer;
    }

}
