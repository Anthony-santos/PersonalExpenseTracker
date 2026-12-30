package com.expensetracker.infrastructure.config;

import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.Operation;
import org.eclipse.microprofile.openapi.models.PathItem.HttpMethod;
import org.eclipse.microprofile.openapi.models.parameters.Parameter;

import java.math.BigDecimal;
import java.util.List;

import static org.eclipse.microprofile.openapi.OASFactory.*;
import static org.eclipse.microprofile.openapi.models.media.Schema.SchemaType.*;

/** Describe the shared ProblemMapper and strict query parsing in development Swagger. */
public class ApiDocumentation implements OASFilter {
    @Override
    public void filterOpenAPI(OpenAPI api) {
        api.getInfo().setDescription("Amounts are in BRL. Register or log in, then use Authorize with the access token "
                + "without the Bearer prefix. Tokens expire after 1800 seconds. Family access requires current membership.");
        var problem = createSchema().addType(OBJECT);
        for (String field : List.of("type", "title", "status", "detail", "instance")) {
            problem.addProperty(field, createSchema().addType(field.equals("status") ? INTEGER : STRING));
            problem.addRequired(field);
        }
        api.getComponents().addSchema("Problem", problem);
        var patch = api.getComponents().getSchemas().get("UpdateSavingPotRequest");
        patch.removeProperty("targetSpecified");
        patch.getProperties().get("targetAmount").addType(NULL)
                .description("Omit to keep the goal. Send null to clear it or a positive amount to set it.");
        api.getPaths().getPathItems().forEach((path, item) ->
                item.getOperations().forEach((method, operation) -> describe(path, method, operation)));
    }

    private static void describe(String path, HttpMethod method, Operation operation) {
        boolean login = path.endsWith("/auth/login");
        boolean register = path.endsWith("/auth/register");
        boolean family = path.contains("/families/") || path.contains("/family-invitations/");
        boolean write = method != HttpMethod.GET;
        if (path.endsWith("/reports/categories")) {
            operation.setDescription("The expense total already includes restrictedTotal for authored expenses "
                    + "from former families. Only visible categories have individual rows.");
        } else if (path.endsWith("/reports/monthly")) {
            operation.setDescription("Includes personal transactions and family transactions authored by the caller.");
        } else if (path.endsWith("/movements") && write) {
            operation.setDescription("Send an absolute balance and the current version. An unchanged balance returns 204.");
        }
        var responses = operation.getResponses();
        if (method == HttpMethod.POST && path.matches(".*/(archive|leave|transfer-ownership|accept|decline)")) {
            responses.removeAPIResponse("201");
            responses.addAPIResponse("204", createAPIResponse().description("Completed without a response body"));
        }
        if (operation.getParameters() != null) operation.getParameters().forEach(ApiDocumentation::parameter);
        if (operation.getParameters() != null || operation.getRequestBody() != null) {
            error(operation, "400", "Invalid request data");
        }
        if (!register) error(operation, "401", login ? "Invalid email or password" : "Valid bearer token required");
        responses.removeAPIResponse("403");
        if (family && write && (path.endsWith("/invitations") || path.endsWith("/transfer-ownership")
                || path.endsWith("/members/{userId}") || path.endsWith("/transactions/{id}")
                || path.endsWith("/families/{id}") || path.endsWith("/families/{id}/archive"))) {
            error(operation, "403", "Insufficient permission");
        }
        if (path.contains("{") || path.endsWith("/users/me") || path.endsWith("/transactions")) {
            error(operation, "404", "Resource not found or inaccessible");
        }
        if (write && !login && (register || family || path.contains("/categories"))) {
            error(operation, "409", "Duplicate, stale version or conflicting resource state");
        }
        error(operation, "500", "Unexpected failure");
    }

    private static void parameter(Parameter parameter) {
        if (parameter.getIn() != Parameter.In.QUERY) return;
        var schema = createSchema();
        switch (parameter.getName()) {
            case "month" -> {
                parameter.setRequired(true);
                schema.addType(STRING).pattern("^[0-9]{4}-(0[1-9]|1[0-2])$").examples(List.of("2026-12"));
            }
            case "startDate", "endDate" -> {
                schema.addType(STRING).format("date");
                parameter.setDescription("Inclusive calendar date. Movement dates use UTC.");
            }
            case "page" -> schema.addType(INTEGER).minimum(BigDecimal.ZERO).defaultValue(0);
            case "size" -> schema.addType(INTEGER).minimum(BigDecimal.ONE).maximum(BigDecimal.valueOf(100)).defaultValue(20);
            case "categoryId" -> schema.addType(STRING).format("uuid");
            case "type" -> schema.addType(STRING).enumeration(List.of("INCOME", "EXPENSE"));
            case "sort" -> schema.addType(STRING).enumeration(List.of("date,desc", "date,asc", "amount,desc", "amount,asc"));
            default -> { return; }
        }
        parameter.setSchema(schema);
    }

    private static void error(Operation operation, String code, String description) {
        var body = createMediaType().schema(createSchema().ref("#/components/schemas/Problem"));
        operation.getResponses().addAPIResponse(code, createAPIResponse().description(description)
                .content(createContent().addMediaType("application/problem+json", body)));
    }
}
