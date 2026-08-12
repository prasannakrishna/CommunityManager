package com.bhagwat.retail.community;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import com.bhagwat.scm.observability.annotation.EnableObservability;

@SpringBootApplication(scanBasePackages = "com.bhagwat.retail")
@EnableJpaRepositories(basePackages = "com.bhagwat.retail.community.repository")
@EnableMongoRepositories(basePackages = "com.bhagwat.retail.community.repository")
@EnableJpaAuditing
@EnableObservability
@ComponentScan(basePackages = {
		"com.bhagwat.retail.community"
})
public class CommunityManagerApplication {

	public static void main(String[] args) {
		SpringApplication.run(CommunityManagerApplication.class, args);
	}

	/*@Bean
	CommandLineRunner dataInitializer(
			RedisService redisService,
			CommunityRepository communityRepository,
			ProductRepository productRepository,
			ProductCommunityWeightRepository weightRepository) {
		return args -> {
			// Create some sample data
			Community community1 = new Community();
			Community community2 = new Community();
			communityRepository.saveAll(List.of(community1, community2));

			Set<Product> products = new HashSet<>();
			for (int i = 1; i <= 60; i++) {
				products.add(new Product("P" + i, "Product " + i));
			}
			productRepository.saveAll(products);

			// Simulate loading top 50 products for each community
			System.out.println("Initializing Redis cache with top 50 products for each community...");

			// Create and save weights for Community 1
			products.stream().limit(50).forEach(product -> {
				ProductCommunityWeight pcw = new ProductCommunityWeight();
				pcw.setCommunity(community1);
				pcw.setProduct(product);
				pcw.setCommunityWeight(50.0 - products.stream().filter(p -> p.getProductCode().equals(product.getProductCode())).findFirst().get().getId()); // Assign a weight
				weightRepository.save(pcw);
			});

			// Create and save weights for Community 2
			products.stream().skip(10).limit(50).forEach(product -> {
				ProductCommunityWeight pcw = new ProductCommunityWeight();
				pcw.setCommunity(community2);
				pcw.setProduct(product);
				pcw.setCommunityWeight(50.0 - products.stream().filter(p -> p.getProductCode().equals(product.getProductCode())).findFirst().get().getId()); // Assign a different weight
				weightRepository.save(pcw);
			});

			// Call the service to populate Redis with the top 50 products
			System.out.println("Caching top 50 products in Redis...");
			redisService.cacheTopProductsForCommunity(community1.getId());
			redisService.cacheTopProductsForCommunity(community2.getId());

			System.out.println("Redis cache populated successfully.");
		};*/
}
