package org.aulune.rajtigo
package api


import sttp.apispec.openapi.OpenAPI
import sttp.tapir.AnyEndpoint
import sttp.tapir.AttributeKey
import sttp.tapir.docs.openapi.OpenAPIDocsInterpreter
import sttp.tapir.docs.openapi.OpenAPIDocsOptions
import sttp.tapir.stringToPath


private[rajtigo] object OpenApiDocumentation:
  val CustomMethodSuffix: AttributeKey[String] = AttributeKey[String]

  def generate(
      endpoints: List[AnyEndpoint],
      title: String,
      version: String,
  ): OpenAPI =
    // Tapir groups operations by path. Keep custom methods distinct during grouping.
    val documentedEndpoints = endpoints.map { endpoint =>
      endpoint.attribute(CustomMethodSuffix) match
        case Some(suffix) => endpoint.in(stringToPath(suffix))
        case None         => endpoint
    }
    val openApi = OpenAPIDocsInterpreter(
      OpenAPIDocsOptions.default.copy(markOptionsAsNullable = true),
    ).toOpenAPI(documentedEndpoints, title, version)
    val paths = openApi.paths.pathItems.map { case (path, operation) =>
      (path.replace("}/:", "}:"), operation)
    }
    openApi.paths(openApi.paths.pathItems(paths))
