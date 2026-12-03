/*
 * Copyright 2012-2023 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.boot.autoconfigure.web;

import org.junit.After;
import org.junit.Test;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.context.PropertyPlaceholderAutoConfiguration;
import org.springframework.boot.autoconfigure.web.WebMvcAutoConfiguration.WelcomePageHandlerMapping;
import org.springframework.boot.autoconfigure.web.WebMvcAutoConfiguration.WelcomePageNotAcceptableHandlerMapping;
import org.springframework.boot.context.embedded.AnnotationConfigEmbeddedWebApplicationContext;
import org.springframework.boot.context.embedded.MockEmbeddedServletContainerFactory;
import org.springframework.boot.test.util.EnvironmentTestUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for {@link WelcomePageNotAcceptableHandlerMapping}.
 *
 * @author Phillip Webb
 */
public class WelcomePageNotAcceptableHandlerMappingTests {

	private AnnotationConfigWebApplicationContext context;

	private AnnotationConfigEmbeddedWebApplicationContext autoConfiguredContext;

	@After
	public void close() {
		if (this.context != null) {
			this.context.close();
		}
		if (this.autoConfiguredContext != null) {
			this.autoConfiguredContext.close();
		}
	}

	@Test
	public void welcomePageHandlerMappingIsAutoConfigured() {
		this.autoConfiguredContext = new AnnotationConfigEmbeddedWebApplicationContext();
		EnvironmentTestUtils.addEnvironment(this.autoConfiguredContext,
				"spring.resources.static-locations:classpath:/welcome-page/");
		this.autoConfiguredContext.register(ContainerConfiguration.class, WebMvcAutoConfiguration.class,
				HttpMessageConvertersAutoConfiguration.class, PropertyPlaceholderAutoConfiguration.class);
		this.autoConfiguredContext.refresh();
		assertThat(this.autoConfiguredContext.getBean(WelcomePageHandlerMapping.class).getRootHandler()).isNotNull();
		assertThat(this.autoConfiguredContext.getBean(WelcomePageNotAcceptableHandlerMapping.class).getRootHandler())
				.isNotNull();
	}

	@Test
	public void isOrderedAtLowPriorityButAboveResourceHandlerRegistry() {
		load(StaticResourceConfiguration.class);
		WelcomePageNotAcceptableHandlerMapping handler = this.context
				.getBean(WelcomePageNotAcceptableHandlerMapping.class);
		ResourceHandlerRegistry registry = new ResourceHandlerRegistry(this.context, null);
		Integer resourceOrder = (Integer) ReflectionTestUtils.getField(registry, "order");
		assertThat(handler.getOrder()).isEqualTo(Ordered.LOWEST_PRECEDENCE - 10);
		assertThat(handler.getOrder()).isLessThan(resourceOrder);
	}

	@Test
	public void handlesRequestForStaticPageThatAcceptsTextHtml() throws Exception {
		load(StaticResourceConfiguration.class);
		MockMvcBuilders.webAppContextSetup(this.context).build().perform(get("/").accept(MediaType.TEXT_HTML))
				.andExpect(status().isNotAcceptable());
	}

	@Test
	public void handlesRequestForStaticPagetThatDoesNotAcceptTextHtml() throws Exception {
		load(StaticResourceConfiguration.class);
		MockMvcBuilders.webAppContextSetup(this.context).build().perform(get("/").accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isNotAcceptable());
	}

	@Test
	public void handlesRequestWithNoAcceptHeader() throws Exception {
		load(StaticResourceConfiguration.class);
		MockMvcBuilders.webAppContextSetup(this.context).build().perform(get("/"))
				.andExpect(status().isNotAcceptable());
	}

	@Test
	public void handlesRequestWithEmptyAcceptHeader() throws Exception {
		load(StaticResourceConfiguration.class);
		MockMvcBuilders.webAppContextSetup(this.context).build().perform(get("/").header(HttpHeaders.ACCEPT, ""))
				.andExpect(status().isNotAcceptable());
	}

	@Test
	public void rootHandlerIsNotRegisteredWhenStaticPathPatternIsNotSlashStarStar() {
		load(StaticResourceConfiguration.class, "static-path-pattern=/foo/**");
		assertThat(this.context.getBean(WelcomePageNotAcceptableHandlerMapping.class).getRootHandler()).isNull();
	}

	@Test
	public void producesNotFoundResponseWhenThereIsNoWelcomePage() throws Exception {
		load(null);
		MockMvcBuilders.webAppContextSetup(this.context).build().perform(get("/").accept(MediaType.TEXT_HTML))
				.andExpect(status().isNotFound());
	}

	private void load(Class<?> config, String... environment) {
		this.context = new AnnotationConfigWebApplicationContext();
		this.context.setServletContext(new MockServletContext());
		EnvironmentTestUtils.addEnvironment(this.context, environment);
		this.context.register(HandlerMappingConfiguration.class, PropertyPlaceholderAutoConfiguration.class);
		if (config != null) {
			this.context.register(config);
		}
		this.context.refresh();
	}

	@Configuration
	static class HandlerMappingConfiguration {

		@Bean
		public WelcomePageNotAcceptableHandlerMapping handlerMapping(ObjectProvider<Resource> staticIndexPage,
				@Value("${static-path-pattern:/**}") String staticPathPattern) {
			return new WelcomePageNotAcceptableHandlerMapping(staticIndexPage.getIfAvailable(), staticPathPattern);
		}

	}

	@Configuration
	static class StaticResourceConfiguration {

		@Bean
		public Resource staticIndexPage() {
			return new FileSystemResource("src/test/resources/welcome-page/index.html");
		}

	}

	@Configuration
	static class ContainerConfiguration {

		@Bean
		public MockEmbeddedServletContainerFactory containerFactory() {
			return new MockEmbeddedServletContainerFactory();
		}

	}

}
