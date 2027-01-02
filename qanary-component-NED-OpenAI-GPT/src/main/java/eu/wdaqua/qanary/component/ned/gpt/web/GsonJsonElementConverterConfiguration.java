package eu.wdaqua.qanary.component.ned.gpt.web;

import org.springframework.boot.http.converter.autoconfigure.ServerHttpMessageConvertersCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.GsonHttpMessageConverter;

import com.google.gson.JsonElement;

/**
 * Lets the web endpoints of this component return Gson trees ({@link JsonElement}, e.g. the
 * {@code JsonArray} of {@link GptBasedNamedEntityDisambiguationController}) as JSON.
 * <p>
 * Jackson stays the JSON converter for everything else: the Qanary framework endpoints and the
 * actuator, whose health response the Qanary pipeline (Spring Boot Admin) reads. Making Gson the
 * JSON converter of the whole web layer ({@code spring.http.converters.preferred-json-mapper=gson})
 * would also let Gson write the actuator's health response, as {@code "status":{"code":"UP"}}
 * instead of {@code "status":"UP"}.
 */
@Configuration
public class GsonJsonElementConverterConfiguration {

	@Bean
	ServerHttpMessageConvertersCustomizer gsonJsonElementConverter() {
		return builder -> builder.addCustomConverter(new GsonJsonElementHttpMessageConverter());
	}

	/**
	 * Gson converter restricted to Gson's own JSON trees; Jackson cannot write them.
	 */
	static class GsonJsonElementHttpMessageConverter extends GsonHttpMessageConverter {
		@Override
		protected boolean supports(Class<?> clazz) {
			return JsonElement.class.isAssignableFrom(clazz);
		}
	}
}
