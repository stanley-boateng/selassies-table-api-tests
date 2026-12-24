package com.amalitech.selassiestable.apitests.support;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

/**
 * Hands every test that declares a {@link RequestSpecification} parameter the spec for the API
 * under test: its base URL, JSON in and out, and each request and response attached to the
 * Allure report. The spec is built once per test run.
 */
public class ApiSpecResolver implements ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(ApiSpecResolver.class);

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == RequestSpecification.class;
    }

    @Override
    public RequestSpecification resolveParameter(ParameterContext parameter,
            ExtensionContext context) {
        return context.getRoot().getStore(NAMESPACE).computeIfAbsent(
                RequestSpecification.class, key -> apiSpec(ApiConfig.load()),
                RequestSpecification.class);
    }

    private static RequestSpecification apiSpec(ApiConfig config) {
        return new RequestSpecBuilder()
                .setBaseUri(config.baseUrl().toString())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .build();
    }
}
