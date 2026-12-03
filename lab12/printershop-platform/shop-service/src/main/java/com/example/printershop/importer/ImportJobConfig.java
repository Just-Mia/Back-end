package com.example.printershop.importer;

import com.example.printershop.domain.model.Product;
import com.example.printershop.repository.ProductRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.JobOperatorFactoryBean;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@EnableConfigurationProperties(ImportProperties.class)
public class ImportJobConfig {

    public static final String JOB_NAME = "productImportJob";

    @Bean
    public Job productImportJob(JobRepository jobRepository, Step productImportStep, ImportProperties properties) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .listener(new ImportIdentityListener(properties.identity()))
                .start(productImportStep)
                .build();
    }

    @Bean
    public Step productImportStep(JobRepository jobRepository,
                                  PlatformTransactionManager transactionManager,
                                  ImportProperties properties,
                                  FlatFileItemReader<ProductCsvRow> productCsvReader,
                                  ProductImportProcessor productImportProcessor,
                                  ProductImportWriter productImportWriter) {
        return new StepBuilder("productImportStep", jobRepository)
                .<ProductCsvRow, Product>chunk(properties.chunkSize())
                .transactionManager(transactionManager)
                .reader(productCsvReader)
                .processor(productImportProcessor)
                .writer(productImportWriter)
                .faultTolerant()
                .skip(FlatFileParseException.class)
                .skip(ImportRowException.class)
                .skipLimit(properties.skipLimit())
                .listener(new ImportSkipListener())
                .build();
    }

    @Bean
    @StepScope
    public FlatFileItemReader<ProductCsvRow> productCsvReader(@Value("#{jobParameters['path']}") String path) {
        return new FlatFileItemReaderBuilder<ProductCsvRow>()
                .name("productCsvReader")
                .resource(new FileSystemResource(path))
                .encoding("UTF-8")
                .linesToSkip(1)
                .lineMapper(new ProductLineMapper())
                .build();
    }

    @Bean
    @StepScope
    public ProductImportProcessor productImportProcessor(ProductRepository productRepository) {
        return new ProductImportProcessor(productRepository);
    }

    @Bean
    public ProductImportWriter productImportWriter(ProductRepository productRepository) {
        return new ProductImportWriter(productRepository);
    }

    @Bean
    public JobOperatorFactoryBean importJobOperator(JobRepository jobRepository) {
        JobOperatorFactoryBean factory = new JobOperatorFactoryBean();
        factory.setJobRepository(jobRepository);
        factory.setTaskExecutor(new SimpleAsyncTaskExecutor("import-"));
        return factory;
    }
}
