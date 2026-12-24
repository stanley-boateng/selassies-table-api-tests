package com.amalitech.selassiestable.apitests.support;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.time.Clock;
import java.util.Set;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

/**
 * Gives tests what they need to talk to the API under test, as constructor or method
 * parameters:
 * <ul>
 *   <li>{@link RequestSpecification}: the base URL, JSON in and out, each response checked
 *       against the OpenAPI contract, and each request and response attached to the Allure
 *       report;</li>
 *   <li>{@link RestaurantCalendar}: dates relative to the restaurant's today.</li>
 * </ul>
 * The configuration and the contract are read once per test run.
 */
public class ApiParameterResolver implements ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(ApiParameterResolver.class);
    private static final Set<Class<?>> SUPPORTED =
            Set.of(RequestSpecification.class, RestaurantCalendar.class);

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return SUPPORTED.contains(parameter.getParameter().getType());
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        ExtensionContext.Store store = context.getRoot().getStore(NAMESPACE);
        ApiConfig config =
                store.computeIfAbsent(ApiConfig.class, key -> ApiConfig.load(), ApiConfig.class);
        if (parameter.getParameter().getType() == RestaurantCalendar.class) {
            return new RestaurantCalendar(Clock.system(config.restaurantZone()));
        }
        Filter contract = store.computeIfAbsent(OpenApiContract.class,
                key -> OpenApiContract.responseValidation(), Filter.class);
        return apiSpec(config, contract);
    }

    private static RequestSpecification apiSpec(ApiConfig config, Filter contract) {
        // The contract check runs outside the Allure filter, so a response that breaks the
        // contract is still attached to the report before the test fails.
        return new RequestSpecBuilder()
                .setBaseUri(config.baseUrl().toString())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(contract)
                .addFilter(new AllureRestAssured())
                .build();
    }
}
