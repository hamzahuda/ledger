package com.hamzahuda.ledger.common;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Adds an Authorize button to Swagger UI that sends the X-User-Id header. To be replaced by JWT. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Ledger API", version = "v1"),
        security = @SecurityRequirement(name = "userId"))
@SecurityScheme(
        name = "userId",
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        paramName = "X-User-Id")
class OpenApiConfig {
}